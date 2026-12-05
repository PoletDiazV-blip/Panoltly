package com.polet.panoltli.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.polet.panoltli.entity.DictionaryEntity;
import com.polet.panoltli.repository.DictionaryRepository;
import com.polet.panoltli.service.SignDictionaryCache;
import com.polet.panoltli.service.vision.FrameFeatures;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Persiste la calibración de una seña: promedia las características de los
 * frames capturados, actualiza movement_vectors y recarga la caché.
 *
 * Sin esto, los vectores semilla del diccionario son inventados y el matcher
 * elige una seña al azar (siempre la "menos lejana").
 */
@Component
public class SignCalibrationRecorder {

    private static final Logger log = LoggerFactory.getLogger(SignCalibrationRecorder.class);

    private final DictionaryRepository dictionaryRepository;
    private final SignDictionaryCache dictionaryCache;
    private final ObjectMapper objectMapper;

    public SignCalibrationRecorder(DictionaryRepository dictionaryRepository,
                                   SignDictionaryCache dictionaryCache,
                                   ObjectMapper objectMapper) {
        this.dictionaryRepository = dictionaryRepository;
        this.dictionaryCache = dictionaryCache;
        this.objectMapper = objectMapper;
    }

    /**
     * Devuelve el nombre tal como está guardado en el diccionario, para
     * conservar tildes y mayúsculas ("Sí", "Adiós").
     */
    public Optional<String> findCanonicalWord(String word) {
        if (word == null || word.isBlank()) {
            return Optional.empty();
        }
        return dictionaryRepository.findByWordIgnoreCase(word.trim())
                .map(DictionaryEntity::getWord);
    }

    /**
     * Promedia las muestras y guarda el vector resultante en Supabase.
     * Después recarga la caché para que el próximo frame ya compare contra
     * el vector real.
     */
    public FrameFeatures save(String word, List<FrameFeatures> samples) {
        if (samples == null || samples.isEmpty()) {
            throw new IllegalArgumentException("No hay muestras para calibrar " + word);
        }

        DictionaryEntity entity = dictionaryRepository.findByWordIgnoreCase(word)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La seña '" + word + "' no existe en el diccionario"));

        FrameFeatures average = average(samples);

        try {
            ObjectNode vector = objectMapper.createObjectNode();
            vector.put("areaRel", round(average.areaRel()));
            vector.put("aspect", round(average.aspect()));
            vector.put("centroidX", round(average.centroidX()));
            vector.put("centroidY", round(average.centroidY()));
            vector.put("score", round(average.score()));
            vector.put("contours", average.contours());
            vector.put("calibrated", true);

            entity.setMovementVectors(objectMapper.writeValueAsString(vector));
            entity.setUpdatedAt(OffsetDateTime.now());
            dictionaryRepository.save(entity);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "No se pudo guardar la calibración de '" + word + "'", e);
        }

        dictionaryCache.reload();

        log.info("Seña calibrada: palabra={} muestras={} areaRel={} aspect={} cx={} cy={} score={}",
                word, samples.size(), round(average.areaRel()), round(average.aspect()),
                round(average.centroidX()), round(average.centroidY()), round(average.score()));

        return average;
    }

    public static FrameFeatures average(List<FrameFeatures> samples) {
        double areaRel = 0.0;
        double aspect = 0.0;
        double centroidX = 0.0;
        double centroidY = 0.0;
        double score = 0.0;
        double contours = 0.0;

        for (FrameFeatures sample : samples) {
            areaRel += sample.areaRel();
            aspect += sample.aspect();
            centroidX += sample.centroidX();
            centroidY += sample.centroidY();
            score += sample.score();
            contours += sample.contours();
        }

        double n = samples.size();
        return new FrameFeatures(
                areaRel / n,
                aspect / n,
                centroidX / n,
                centroidY / n,
                score / n,
                (int) Math.round(contours / n)
        );
    }

    /** Para calibración de una sola pose: se queda con la muestra de mayor área. */
    public static FrameFeatures maxArea(List<FrameFeatures> samples) {
        FrameFeatures best = null;
        for (FrameFeatures sample : samples) {
            if (best == null || sample.areaRel() > best.areaRel()) {
                best = sample;
            }
        }
        if (best == null) {
            throw new IllegalArgumentException("No hay muestras para calibrar");
        }
        return best;
    }

    private double round(double value) {
        return Math.round(value * 10_000.0) / 10_000.0;
    }
}
