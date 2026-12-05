package com.polet.panoltli.service.vision;

/**
 * Seña del diccionario ya parseada desde movement_vectors (JSONB).
 * Se guarda en caché para no volver a consultar ni parsear en cada frame.
 *
 * {@code calibrated} indica que el vector fue medido con la cámara del
 * usuario. Los vectores semilla (inventados) no cuentan para reconocer:
 * antes provocaban detecciones aleatorias ("Amor", "Sí", "No").
 */
public record SignVector(
        String word,
        double areaRel,
        double aspect,
        double centroidX,
        double centroidY,
        double score,
        int contours,
        boolean calibrated
) {
}
