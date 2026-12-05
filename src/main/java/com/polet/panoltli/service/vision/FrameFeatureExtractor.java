package com.polet.panoltli.service.vision;

import org.bytedeco.opencv.opencv_core.Mat;
import org.bytedeco.opencv.opencv_core.MatVector;
import org.bytedeco.opencv.opencv_core.Rect;
import org.bytedeco.opencv.global.opencv_imgproc;
import org.springframework.stereotype.Component;

/**
 * Extrae las 6 características de comparación a partir de los contornos
 * del frame. No tiene estado: recibe los contornos y devuelve un record.
 *
 * Los contornos diminutos se ignoran: antes el ruido de cámara producía
 * cientos de blobs y el "más grande" terminaba siendo un pixel de ruido.
 */
@Component
public class FrameFeatureExtractor {

    private static final double FRAME_WIDTH = 640.0;
    private static final double FRAME_HEIGHT = 480.0;
    private static final double TOTAL_PIXELS = FRAME_WIDTH * FRAME_HEIGHT;

    /** Un contorno debe ocupar al menos 0.5% del frame para contar. */
    private static final double MIN_CONTOUR_AREA_REL = 0.005;

    public FrameFeatures extract(MatVector contours, double score) {
        double maxArea = 0;
        Rect bestRect = null;
        int validContours = 0;

        for (long i = 0; i < contours.size(); i++) {
            Mat contour = contours.get(i);
            double area = opencv_imgproc.contourArea(contour);
            if (area / TOTAL_PIXELS < MIN_CONTOUR_AREA_REL) {
                continue;
            }

            validContours++;
            if (area > maxArea) {
                maxArea = area;
                bestRect = opencv_imgproc.boundingRect(contour);
            }
        }

        double areaRel = maxArea / TOTAL_PIXELS;
        double aspect = (bestRect != null && bestRect.height() > 0)
                ? (double) bestRect.width() / bestRect.height()
                : 1.0;
        double centroidX = bestRect != null
                ? (bestRect.x() + bestRect.width() / 2.0) / FRAME_WIDTH
                : 0.5;
        double centroidY = bestRect != null
                ? (bestRect.y() + bestRect.height() / 2.0) / FRAME_HEIGHT
                : 0.5;

        return new FrameFeatures(areaRel, aspect, centroidX, centroidY, score, validContours);
    }
}
