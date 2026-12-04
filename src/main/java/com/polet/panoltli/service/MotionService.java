package com.polet.panoltli.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.polet.panoltli.entity.DictionaryEntity;
import com.polet.panoltli.repository.DictionaryRepository;
import org.bytedeco.opencv.opencv_core.Mat;
import org.bytedeco.opencv.opencv_core.Size;
import org.bytedeco.opencv.opencv_core.MatVector;
import org.bytedeco.opencv.opencv_core.Rect;
import org.bytedeco.opencv.opencv_video.BackgroundSubtractorMOG2;
import org.bytedeco.opencv.global.opencv_imgcodecs;
import org.bytedeco.opencv.global.opencv_imgproc;
import org.bytedeco.opencv.global.opencv_video;
import org.bytedeco.opencv.global.opencv_core;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MotionService {

    private final BackgroundSubtractorMOG2 mog2 = opencv_video.createBackgroundSubtractorMOG2(500, 16.0, true);
    private final Mat fgMask = new Mat();
    private final Mat kernel = opencv_imgproc.getStructuringElement(opencv_imgproc.MORPH_RECT, new Size(3, 3));

    private final DictionaryRepository dictionaryRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Umbral de coincidencia: distancia euclidiana normalizada (0 = idéntico,
     * 1 = totalmente distinto) entre las características del frame y el
     * movement_vectors de una seña del diccionario. Solo si la mejor
     * coincidencia está por debajo de este umbral se devuelve EXITO.
     * Las señas iniciales del diccionario están cerca entre sí, así que este
     * valor es de arranque: al calibrar los vectores se puede bajar para
     * exigir más parecido.
     */
    private static final double MATCH_THRESHOLD = 0.30;

    public MotionService(DictionaryRepository dictionaryRepository) {
        this.dictionaryRepository = dictionaryRepository;
    }

    public synchronized String processFrame(byte[] jpegBytes) {
        try {
            Mat frame = opencv_imgcodecs.imdecode(new Mat(jpegBytes), opencv_imgcodecs.IMREAD_GRAYSCALE);
            if (frame.empty()) return null;

            opencv_imgproc.resize(frame, frame, new Size(640, 480));
            mog2.apply(frame, fgMask);
            opencv_imgproc.morphologyEx(fgMask, fgMask, opencv_imgproc.MORPH_OPEN, kernel);

            double changedPixels = opencv_core.countNonZero(fgMask);
            double totalPixels = 640 * 480;
            double score = changedPixels / totalPixels;

            String status = "AJUSTANDO";
            String message = "Mueve la mano frente a la camara";
            String detectedSign = null;

            if (score > 0.02) { // Hay movimiento
                // Buscar el contorno más grande (tu mano)
                Mat hierarchy = new Mat();
                MatVector contours = new MatVector();
                opencv_imgproc.findContours(fgMask, contours, hierarchy, opencv_imgproc.RETR_EXTERNAL, opencv_imgproc.CHAIN_APPROX_SIMPLE);

                if (contours.size() > 0) {
                    // Lógica simple para el feedback
                    if (score < 0.05) {
                        message = "Acercate un poco mas a la camara";
                    } else if (score > 0.30) {
                        message = "Alejate un poco, estas muy cerca";
                    } else {
                        // Tamaño correcto: comparar el frame contra el diccionario
                        FrameFeatures features = extractFeatures(contours, score);
                        String match = findBestMatch(features);
                        if (match != null) {
                            status = "EXITO";
                            message = "¡Seña detectada!";
                            detectedSign = match;
                        } else {
                            message = "Seña no reconocida, ajústala y prueba de nuevo";
                        }
                    }
                }
            }

            frame.release();

            return String.format(
                    "{\"motion\": %b, \"score\": %.2f, \"status\": \"%s\", \"message\": \"%s\", \"detectedSign\": %s}",
                    score > 0.02, score, status, message, detectedSign != null ? "\"" + detectedSign + "\"" : "null"
            );
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Características que se extraen del frame (del contorno más grande).
     * Son las mismas claves que guarda movement_vectors en sign_dictionary:
     *
     * FORMATO DE movement_vectors (JSON):
     * {
     *   "areaRel":   0.14,  // área del contorno mayor / área total del frame (640x480). Rango 0..1
     *   "aspect":    0.90,  // ancho / alto del rectángulo envolvente del contorno mayor. Rango ~0.3..3.0
     *   "centroidX": 0.50,  // centro del rectángulo envolvente en X, normalizado 0..1
     *   "centroidY": 0.45,  // centro del rectángulo envolvente en Y, normalizado 0..1
     *   "score":     0.18,  // movimiento: píxeles cambiados / píxeles totales. Rango 0..1
     *   "contours":  1      // número de contornos externos detectados
     * }
     *
     * La comparación es una distancia euclidiana sobre esas 6 características,
     * cada una normalizada por su rango para que todas pesen parecido.
     */
    private record FrameFeatures(
            double areaRel,
            double aspect,
            double centroidX,
            double centroidY,
            double score,
            int contours
    ) {
    }

    private FrameFeatures extractFeatures(MatVector contours, double score) {
        double maxArea = 0;
        Rect bestRect = null;
        for (long i = 0; i < contours.size(); i++) {
            Mat contour = contours.get(i);
            double area = opencv_imgproc.contourArea(contour);
            if (area > maxArea) {
                maxArea = area;
                bestRect = opencv_imgproc.boundingRect(contour);
            }
        }

        double totalPixels = 640 * 480;
        double areaRel = maxArea / totalPixels;
        double aspect = (bestRect != null && bestRect.height() > 0)
                ? (double) bestRect.width() / bestRect.height()
                : 1.0;
        // Centro del rectángulo envolvente como aproximación del centroide
        double centroidX = bestRect != null
                ? (bestRect.x() + bestRect.width() / 2.0) / 640.0
                : 0.5;
        double centroidY = bestRect != null
                ? (bestRect.y() + bestRect.height() / 2.0) / 480.0
                : 0.5;

        return new FrameFeatures(areaRel, aspect, centroidX, centroidY, score, (int) contours.size());
    }

    /**
     * Busca en sign_dictionary la seña cuyo movement_vectors esté más cerca
     * de las características del frame. Devuelve su word solo si la distancia
     * es menor que MATCH_THRESHOLD; si no, null (sin coincidencia clara).
     * Las entradas con movement_vectors inválido se ignoran.
     */
    private String findBestMatch(FrameFeatures features) {
        List<DictionaryEntity> entries = dictionaryRepository.findAll();
        String bestWord = null;
        double bestDistance = Double.MAX_VALUE;

        for (DictionaryEntity entry : entries) {
            try {
                JsonNode vector = objectMapper.readTree(entry.getMovementVectors());
                double distance = distance(features, vector);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    bestWord = entry.getWord();
                }
            } catch (Exception e) {
                // Vector inválido: se ignora esa entrada y se sigue con las demás
            }
        }

        if (bestWord != null && bestDistance < MATCH_THRESHOLD) {
            return bestWord;
        }
        return null;
    }

    private double distance(FrameFeatures f, JsonNode v) {
        double dArea = (f.areaRel() - v.path("areaRel").asDouble(0.0)) / 0.35;
        double dAspect = (f.aspect() - v.path("aspect").asDouble(1.0)) / 2.7;
        double dCx = (f.centroidX() - v.path("centroidX").asDouble(0.5)) / 1.0;
        double dCy = (f.centroidY() - v.path("centroidY").asDouble(0.5)) / 1.0;
        double dScore = (f.score() - v.path("score").asDouble(0.0)) / 0.35;
        double dContours = (f.contours() - v.path("contours").asDouble(1.0)) / 5.0;
        double sumSquares = dArea * dArea + dAspect * dAspect + dCx * dCx
                + dCy * dCy + dScore * dScore + dContours * dContours;
        return Math.sqrt(sumSquares / 6.0);
    }
}
