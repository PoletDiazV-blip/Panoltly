package com.polet.panoltli.service.vision;

/**
 * Características extraídas de un frame (del contorno más grande).
 * Son las mismas claves que guarda movement_vectors en sign_dictionary.
 */
public record FrameFeatures(
        double areaRel,
        double aspect,
        double centroidX,
        double centroidY,
        double score,
        int contours
) {
}
