package com.polet.panoltli.service.vision;

import org.bytedeco.opencv.global.opencv_core;
import org.bytedeco.opencv.global.opencv_imgcodecs;
import org.bytedeco.opencv.global.opencv_imgproc;
import org.bytedeco.opencv.global.opencv_video;
import org.bytedeco.opencv.opencv_core.Mat;
import org.bytedeco.opencv.opencv_core.MatVector;
import org.bytedeco.opencv.opencv_core.Size;
import org.bytedeco.opencv.opencv_video.BackgroundSubtractorMOG2;

/**
 * Estado de visión de UNA sesión de WebSocket.
 *
 * Antes el MOG2 era un singleton compartido y sincronizado: dos clientes
 * contaminaban el mismo fondo. Ahora cada conexión tiene su propio MOG2,
 * su máscara y su kernel, y se liberan al cerrar la sesión.
 */
public class SessionMotionState {

    private static final double STATIC_SCORE = 0.15;
    private static final int MATCH_STREAK_REQUIRED = 3;
    private static final double FRAME_WIDTH = 640.0;
    private static final double FRAME_HEIGHT = 480.0;
    private static final double TOTAL_PIXELS = FRAME_WIDTH * FRAME_HEIGHT;

    /** Dos poses consecutivas deben parecerse para contar la misma racha. */
    private static final double POSE_STABILITY_RADIUS = 0.18;

    // MOG2 más exigente: 32 reduce el ruido de cámara/JPEG. Sin sombras:
    // las sombras generaban cientos de contornos falsos.
    private static final double MOG2_VAR_THRESHOLD = 32.0;
    private static final int BLUR_SIZE = 7;
    private static final int KERNEL_SIZE = 7;

    private final FrameFeatureExtractor featureExtractor;
    private final BackgroundSubtractorMOG2 mog2;
    private final Mat fgMask = new Mat();
    private final Mat kernel;

    private int frameCount = 0;
    private String lastWord = null;
    private int matchStreak = 0;
    private FrameFeatures lastFeatures = null;
    private boolean released = false;

    public SessionMotionState(FrameFeatureExtractor featureExtractor) {
        this.featureExtractor = featureExtractor;
        this.mog2 = opencv_video.createBackgroundSubtractorMOG2(
                500, MOG2_VAR_THRESHOLD, false);
        this.kernel = opencv_imgproc.getStructuringElement(
                opencv_imgproc.MORPH_ELLIPSE, new Size(KERNEL_SIZE, KERNEL_SIZE));
    }

    public synchronized FrameAnalysis process(byte[] jpegBytes) {
        if (released) {
            return FrameAnalysis.invalid();
        }

        Mat encoded = null;
        Mat frame = null;
        Mat blurred = null;
        MatVector contours = null;
        Mat hierarchy = null;

        try {
            encoded = new Mat(jpegBytes);
            frame = opencv_imgcodecs.imdecode(encoded, opencv_imgcodecs.IMREAD_REDUCED_GRAYSCALE_2);
            if (frame == null || frame.empty()) {
                return FrameAnalysis.invalid();
            }

            opencv_imgproc.resize(frame, frame, new Size(640, 480));

            boolean firstFrame = frameCount == 0;

            // Suaviza antes de MOG2 para que el ruido de la cámara no se
            // convierta en cientos de contornos.
            blurred = new Mat();
            opencv_imgproc.GaussianBlur(frame, blurred, new Size(BLUR_SIZE, BLUR_SIZE), 0);

            // Inicializa el fondo desde el primer frame, incluso si usamos
            // la ruta estática para reconocer una foto de un solo frame.
            mog2.apply(blurred, fgMask);

            contours = new MatVector();
            hierarchy = new Mat();

            double score;
            FrameFeatures features;

            if (firstFrame) {
                score = STATIC_SCORE;
                features = extractStaticFeatures(frame, contours, hierarchy);
            } else {
                // Deja solo foreground fuerte, cierra huecos y elimina ruido.
                opencv_imgproc.threshold(fgMask, fgMask, 200, 255, opencv_imgproc.THRESH_BINARY);
                opencv_imgproc.morphologyEx(fgMask, fgMask, opencv_imgproc.MORPH_CLOSE, kernel);
                opencv_imgproc.morphologyEx(fgMask, fgMask, opencv_imgproc.MORPH_OPEN, kernel);

                double changedPixels = opencv_core.countNonZero(fgMask);
                score = changedPixels / TOTAL_PIXELS;
                opencv_imgproc.findContours(fgMask, contours, hierarchy,
                        opencv_imgproc.RETR_EXTERNAL, opencv_imgproc.CHAIN_APPROX_SIMPLE);
                features = featureExtractor.extract(contours, score);
            }

            frameCount++;
            return new FrameAnalysis(true, score, features, firstFrame);
        } catch (Exception e) {
            return FrameAnalysis.invalid();
        } finally {
            if (contours != null) {
                contours.close();
            }
            if (hierarchy != null) {
                hierarchy.release();
            }
            if (blurred != null) {
                blurred.release();
            }
            if (frame != null) {
                frame.release();
            }
            if (encoded != null) {
                encoded.release();
            }
        }
    }

    /**
     * Ruta de un solo frame (foto): Otsu + contorno mayor, sin depender del
     * historial de MOG2. Es best-effort; con 3-5 frames se usa la ruta MOG2.
     */
    private FrameFeatures extractStaticFeatures(Mat frame, MatVector contours, Mat hierarchy) {
        Mat blurred = new Mat();
        Mat mask = new Mat();
        try {
            opencv_imgproc.GaussianBlur(frame, blurred, new Size(BLUR_SIZE, BLUR_SIZE), 0);
            opencv_imgproc.threshold(blurred, mask, 0, 255,
                    opencv_imgproc.THRESH_BINARY + opencv_imgproc.THRESH_OTSU);
            opencv_imgproc.morphologyEx(mask, mask, opencv_imgproc.MORPH_CLOSE, kernel);
            opencv_imgproc.morphologyEx(mask, mask, opencv_imgproc.MORPH_OPEN, kernel);
            opencv_imgproc.findContours(mask, contours, hierarchy,
                    opencv_imgproc.RETR_EXTERNAL, opencv_imgproc.CHAIN_APPROX_SIMPLE);
            return featureExtractor.extract(contours, STATIC_SCORE);
        } finally {
            blurred.release();
            mask.release();
        }
    }

    /**
     * Exige que la misma palabra se repita en frames consecutivos Y que la
     * pose no cambie bruscamente. Así, mover la mano entre señas no dispara
     * detecciones aisladas: hay que sostener la pose para confirmarla.
     */
    public synchronized boolean isStable(String word, FrameFeatures features) {
        boolean sameWord = word.equals(lastWord);
        boolean samePose = lastFeatures != null
                && poseDistance(lastFeatures, features) <= POSE_STABILITY_RADIUS;

        if (sameWord && samePose) {
            matchStreak++;
        } else {
            lastWord = word;
            matchStreak = 1;
        }

        lastFeatures = features;
        return matchStreak >= MATCH_STREAK_REQUIRED;
    }

    /** Corta la racha cuando el frame no coincide, no hay mano o no hay movimiento. */
    public synchronized void resetStability() {
        lastWord = null;
        lastFeatures = null;
        matchStreak = 0;
    }

    private double poseDistance(FrameFeatures a, FrameFeatures b) {
        double dArea = (a.areaRel() - b.areaRel()) / 0.35;
        double dAspect = (a.aspect() - b.aspect()) / 2.7;
        double dCx = a.centroidX() - b.centroidX();
        double dCy = a.centroidY() - b.centroidY();
        return Math.sqrt((dArea * dArea + dAspect * dAspect + dCx * dCx + dCy * dCy) / 4.0);
    }

    public synchronized void release() {
        if (released) {
            return;
        }
        released = true;
        fgMask.release();
        kernel.release();
        mog2.close();
        lastWord = null;
        lastFeatures = null;
        matchStreak = 0;
    }

    public record FrameAnalysis(boolean valid, double score, FrameFeatures features, boolean firstFrame) {
        public static FrameAnalysis invalid() {
            return new FrameAnalysis(false, 0.0, null, false);
        }
    }
}
