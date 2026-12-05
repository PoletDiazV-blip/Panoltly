package com.polet.panoltli.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.polet.panoltli.dto.MotionResponseDto;
import com.polet.panoltli.service.SignDictionaryCache;
import com.polet.panoltli.service.SignRecognitionService;
import com.polet.panoltli.service.vision.FrameFeatureExtractor;
import com.polet.panoltli.service.vision.FrameFeatures;
import com.polet.panoltli.service.vision.SessionMotionState;
import com.polet.panoltli.service.vision.SignMatcher;
import com.polet.panoltli.service.vision.SignVector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Caso de uso del traductor: valida el frame, mantiene el estado por sesión,
 * compara contra el diccionario y arma la respuesta. No conoce WebSocket.
 */
@Service
public class SignRecognitionServiceImpl implements SignRecognitionService {

    private static final Logger log = LoggerFactory.getLogger(SignRecognitionServiceImpl.class);
    private static final double MIN_MOTION = 0.03;
    /** Si el contorno más grande ocupa menos de 2% del frame, no es una mano. */
    private static final double MIN_HAND_AREA_REL = 0.02;
    /** Frames que se promedian para calibrar una seña (unos 5 s a 2 fps). */
    private static final int CALIBRATION_SAMPLES = 10;
    /** Ventana de captura para calibración de una sola pose (frames:1). */
    private static final int SINGLE_CAPTURE_WINDOW = 5;

    private final SignDictionaryCache dictionaryCache;
    private final SignMatcher signMatcher;
    private final FrameFeatureExtractor featureExtractor;
    private final TranslationHistoryRecorder historyRecorder;
    private final SignCalibrationRecorder calibrationRecorder;
    private final ObjectMapper objectMapper;

    private final Map<String, SessionMotionState> sessions = new ConcurrentHashMap<>();
    private final Map<String, CalibrationState> calibrations = new ConcurrentHashMap<>();

    public SignRecognitionServiceImpl(SignDictionaryCache dictionaryCache,
                                      SignMatcher signMatcher,
                                      FrameFeatureExtractor featureExtractor,
                                      TranslationHistoryRecorder historyRecorder,
                                      SignCalibrationRecorder calibrationRecorder,
                                      ObjectMapper objectMapper) {
        this.dictionaryCache = dictionaryCache;
        this.signMatcher = signMatcher;
        this.featureExtractor = featureExtractor;
        this.historyRecorder = historyRecorder;
        this.calibrationRecorder = calibrationRecorder;
        this.objectMapper = objectMapper;
    }

    @Override
    public MotionResponseDto recognize(String sessionId, UUID userId, byte[] jpegBytes) {
        if (!isJpeg(jpegBytes)) {
            log.warn("Frame inválido: sesión={} bytes={}",
                    sessionId, jpegBytes == null ? 0 : jpegBytes.length);
            return MotionResponseDto.error("Frame inválido");
        }

        try {
            SessionMotionState state = sessions.computeIfAbsent(
                    sessionId, id -> new SessionMotionState(featureExtractor));

            SessionMotionState.FrameAnalysis analysis = state.process(jpegBytes);
            if (!analysis.valid()) {
                log.warn("Frame no decodificable: sesión={} bytes={}", sessionId, jpegBytes.length);
                return MotionResponseDto.error("Frame inválido");
            }

            double score = analysis.score();

            if (!analysis.firstFrame() && score <= MIN_MOTION) {
                state.resetStability();
                return MotionResponseDto.adjusting(score, "Mueve la mano frente a la camara");
            }

            FrameFeatures features = analysis.features();
            log.info("DIAG frame: first={} score={} areaRel={} aspect={} cx={} cy={} contours={}",
                    analysis.firstFrame(), round(score), round(features.areaRel()),
                    round(features.aspect()), round(features.centroidX()),
                    round(features.centroidY()), features.contours());

            // El primer frame solo inicializa el fondo de MOG2. La ruta
            // estática (Otsu) generaba falsos positivos como "Por favor".
            if (analysis.firstFrame()) {
                state.resetStability();
                return MotionResponseDto.adjusting(score, "Inicializando cámara, mantén la seña");
            }

            if (features.areaRel() < MIN_HAND_AREA_REL) {
                state.resetStability();
                return MotionResponseDto.adjusting(score, "Mueve la mano frente a la camara");
            }

            CalibrationState calibration = calibrations.get(sessionId);
            if (calibration != null) {
                return collectCalibrationSample(sessionId, calibration, features, score);
            }

            List<SignVector> signs = dictionaryCache.getCalibratedSigns();
            if (signs.isEmpty()) {
                state.resetStability();
                return MotionResponseDto.adjusting(score,
                        "No hay señas calibradas: usa el comando calibrate");
            }

            Optional<String> match = signMatcher.match(features, signs);

            if (match.isEmpty()) {
                state.resetStability();
                return MotionResponseDto.adjusting(score,
                        "Seña no reconocida, ajústala y prueba de nuevo");
            }

            String word = match.get();

            // Exige 3 frames seguidos con la misma palabra y una pose similar.
            boolean stable = state.isStable(word, features);
            if (!stable) {
                return MotionResponseDto.adjusting(score, "Mantén la seña un momento");
            }

            historyRecorder.record(sessionId, userId, word);
            log.info("Seña detectada: sesión={} palabra={} score={}",
                    sessionId, word, Math.round(score * 100.0) / 100.0);
            return MotionResponseDto.success(score, word);
        } catch (Exception e) {
            log.error("Error procesando frame: sesión={} error={}",
                    sessionId, e.getMessage(), e);
            return MotionResponseDto.error("Error procesando frame");
        }
    }

    @Override
    public MotionResponseDto handleTextCommand(String sessionId, UUID userId, String payload) {
        if (payload == null || payload.isBlank()) {
            return MotionResponseDto.error("Comando vacío");
        }

        JsonNode command;
        try {
            command = objectMapper.readTree(payload);
        } catch (Exception e) {
            log.warn("Comando inválido: sesión={} payload={}", sessionId, payload);
            return MotionResponseDto.error("Comando inválido, debe ser JSON");
        }

        String action = command.path("command").asText("").trim().toLowerCase();

        return switch (action) {
            case "calibrate" -> startCalibration(sessionId, userId,
                    command.path("word").asText(""),
                    command.path("frames").asInt(0));
            case "cancel" -> {
                calibrations.remove(sessionId);
                log.info("Calibración cancelada: sesión={}", sessionId);
                yield MotionResponseDto.adjusting(0.0, "Calibración cancelada");
            }
            case "status" -> {
                CalibrationState active = calibrations.get(sessionId);
                yield active == null
                        ? MotionResponseDto.adjusting(0.0, "Sin calibración activa")
                        : MotionResponseDto.calibrating(0.0, active.word,
                                active.samples.size(), CALIBRATION_SAMPLES);
            }
            default -> MotionResponseDto.error(
                    "Comando desconocido: '" + action + "'");
        };
    }

    private MotionResponseDto startCalibration(String sessionId, UUID userId, String requestedWord, int frames) {
        if (userId == null) {
            return MotionResponseDto.error("Inicia sesión para calibrar señas");
        }

        Optional<String> canonical = calibrationRecorder.findCanonicalWord(requestedWord);
        if (canonical.isEmpty()) {
            return MotionResponseDto.error(
                    "La seña '" + requestedWord + "' no existe en el diccionario");
        }

        String word = canonical.get();
        int samplesTarget = frames > 0 ? frames : CALIBRATION_SAMPLES;
        calibrations.put(sessionId, new CalibrationState(word, samplesTarget));
        log.info("Calibración iniciada: sesión={} palabra={} muestras={}",
                sessionId, word, samplesTarget);

        int window = (samplesTarget <= 1) ? SINGLE_CAPTURE_WINDOW : samplesTarget;
        return MotionResponseDto.calibrating(0.0, word, 0, window);
    }

    private MotionResponseDto collectCalibrationSample(String sessionId,
                                                       CalibrationState calibration,
                                                       FrameFeatures features,
                                                       double score) {
        synchronized (calibration) {
            calibration.samples.add(features);
            int collected = calibration.samples.size();
            int window = calibration.captureWindow;

            log.info("DIAG calibración: sesión={} palabra={} muestra={}/{} areaRel={} aspect={}",
                    sessionId, calibration.word, collected, window,
                    round(features.areaRel()), round(features.aspect()));

            if (collected < window) {
                return MotionResponseDto.calibrating(
                        score, calibration.word, collected, window);
            }

            try {
                FrameFeatures toSave = calibration.singleCapture
                        ? SignCalibrationRecorder.maxArea(calibration.samples)
                        : SignCalibrationRecorder.average(calibration.samples);
                calibrationRecorder.save(calibration.word, List.of(toSave));
                calibrations.remove(sessionId);
                return MotionResponseDto.calibrated(score, calibration.word);
            } catch (Exception e) {
                log.error("No se pudo guardar la calibración: sesión={} palabra={} error={}",
                        sessionId, calibration.word, e.getMessage(), e);
                calibrations.remove(sessionId);
                return MotionResponseDto.error(
                        "No se pudo guardar la calibración de " + calibration.word);
            }
        }
    }

    @Override
    public void closeSession(String sessionId) {
        calibrations.remove(sessionId);

        SessionMotionState state = sessions.remove(sessionId);
        if (state != null) {
            state.release();
        }
        historyRecorder.clear(sessionId);
    }

    private double round(double value) {
        return Math.round(value * 1000.0) / 1000.0;
    }

    private boolean isJpeg(byte[] bytes) {
        return bytes != null && bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF;
    }

    /** Muestras acumuladas de una calibración en curso. */
    private static final class CalibrationState {
        private final String word;
        private final int samplesTarget;
        private final boolean singleCapture;
        private final int captureWindow;
        private final List<FrameFeatures> samples = new ArrayList<>();

        private CalibrationState(String word, int samplesTarget) {
            this.word = word;
            this.samplesTarget = samplesTarget;
            this.singleCapture = samplesTarget <= 1;
            this.captureWindow = singleCapture ? SINGLE_CAPTURE_WINDOW : samplesTarget;
        }
    }
}
