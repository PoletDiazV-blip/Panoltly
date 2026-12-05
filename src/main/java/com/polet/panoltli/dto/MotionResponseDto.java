package com.polet.panoltli.dto;

/**
 * Contrato de respuesta del WebSocket del traductor.
 * Debe incluir SIEMPRE las 5 claves, aunque detectedSign sea null.
 */
public record MotionResponseDto(
        boolean motion,
        double score,
        String status,
        String message,
        String detectedSign
) {

    public static MotionResponseDto error(String message) {
        return new MotionResponseDto(false, 0.0, "ERROR", message, null);
    }

    public static MotionResponseDto adjusting(double score, String message) {
        return new MotionResponseDto(score > 0.02, round(score), "AJUSTANDO", message, null);
    }

    public static MotionResponseDto success(double score, String word) {
        return new MotionResponseDto(true, round(score), "EXITO", "¡Seña detectada!", word);
    }

    public static MotionResponseDto calibrating(double score, String word, int collected, int total) {
        return new MotionResponseDto(true, round(score), "CALIBRANDO",
                "Calibrando " + word + " (" + collected + "/" + total + ")", word);
    }

    public static MotionResponseDto calibrated(double score, String word) {
        return new MotionResponseDto(true, round(score), "CALIBRADO",
                "Seña " + word + " calibrada", word);
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
