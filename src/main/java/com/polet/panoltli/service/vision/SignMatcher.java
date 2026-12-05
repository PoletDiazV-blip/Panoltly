package com.polet.panoltli.service.vision;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Compara las características de un frame contra las señas calibradas.
 * La distancia es euclidiana, normalizada por el rango de cada feature.
 */
@Component
public class SignMatcher {

    private static final Logger log = LoggerFactory.getLogger(SignMatcher.class);

    /**
     * Umbral de coincidencia: 0 = idéntico, 1 = totalmente distinto.
     * Con señas calibradas la distancia correcta suele ser < 0.15, así que
     * 0.22 deja margen para la variación natural sin aceptar poses ajenas.
     */
    private static final double MATCH_THRESHOLD = 0.22;

    /**
     * La mejor seña debe ser claramente mejor que la segunda. Evita que dos
     * poses parecidas se turnen frame a frame mientras la mano se mueve.
     */
    private static final double MIN_MARGIN = 0.05;

    public Optional<String> match(FrameFeatures features, List<SignVector> signs) {
        if (signs == null || signs.isEmpty()) {
            return Optional.empty();
        }

        String bestWord = null;
        double bestDistance = Double.MAX_VALUE;
        double secondDistance = Double.MAX_VALUE;

        for (SignVector sign : signs) {
            double distance = distance(features, sign);
            if (distance < bestDistance) {
                secondDistance = bestDistance;
                bestDistance = distance;
                bestWord = sign.word();
            } else if (distance < secondDistance) {
                secondDistance = distance;
            }
        }

        boolean hasMargin = signs.size() < 2
                || secondDistance - bestDistance >= MIN_MARGIN;
        boolean matched = bestWord != null
                && bestDistance < MATCH_THRESHOLD
                && hasMargin;

        String second = secondDistance == Double.MAX_VALUE
                ? "n/a"
                : Double.toString(secondDistance);

        log.info("DIAG matcher: mejor={} distancia={} segunda={} margenOk={} umbral={} -> {}",
                bestWord, round(bestDistance), second, hasMargin,
                MATCH_THRESHOLD, matched ? "MATCH" : "NO_MATCH");

        return matched ? Optional.of(bestWord) : Optional.empty();
    }

    private double round(double value) {
        return Math.round(value * 1000.0) / 1000.0;
    }

    private double distance(FrameFeatures f, SignVector v) {
        double dArea = (f.areaRel() - v.areaRel()) / 0.35;
        double dAspect = (f.aspect() - v.aspect()) / 2.7;
        double dCx = (f.centroidX() - v.centroidX()) / 1.0;
        double dCy = (f.centroidY() - v.centroidY()) / 1.0;

        // "contours" y "score" se excluyen a propósito: el primero lo domina
        // el ruido de cámara y el segundo mide movimiento, no la forma de la
        // seña. Con ellos la distancia daba 30+ aunque la mano fuera correcta.
        double sumSquares = dArea * dArea + dAspect * dAspect + dCx * dCx + dCy * dCy;
        return Math.sqrt(sumSquares / 4.0);
    }
}
