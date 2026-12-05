package com.polet.panoltli.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.polet.panoltli.entity.DictionaryEntity;
import com.polet.panoltli.repository.DictionaryRepository;
import com.polet.panoltli.service.vision.SignVector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Carga el diccionario UNA vez y deja los movement_vectors ya parseados.
 * Antes MotionService hacía dictionaryRepository.findAll() en cada frame,
 * lo que añadía un round-trip a Supabase por frame.
 */
@Component
public class SignDictionaryCache {

    private static final Logger log = LoggerFactory.getLogger(SignDictionaryCache.class);

    private final DictionaryRepository dictionaryRepository;
    private final ObjectMapper objectMapper;

    private volatile List<SignVector> signs = List.of();
    private volatile List<SignVector> calibratedSigns = List.of();

    public SignDictionaryCache(DictionaryRepository dictionaryRepository, ObjectMapper objectMapper) {
        this.dictionaryRepository = dictionaryRepository;
        this.objectMapper = objectMapper;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void load() {
        reload();
    }

    public void reload() {
        List<SignVector> loaded = new ArrayList<>();

        for (DictionaryEntity entry : dictionaryRepository.findAll()) {
            try {
                JsonNode vector = objectMapper.readTree(entry.getMovementVectors());
                loaded.add(new SignVector(
                        entry.getWord(),
                        vector.path("areaRel").asDouble(0.0),
                        vector.path("aspect").asDouble(1.0),
                        vector.path("centroidX").asDouble(0.5),
                        vector.path("centroidY").asDouble(0.5),
                        vector.path("score").asDouble(0.0),
                        vector.path("contours").asInt(1),
                        isCalibrated(vector, entry)
                ));
            } catch (Exception e) {
                log.warn("Seña '{}' ignorada: movement_vectors inválido", entry.getWord());
            }
        }

        List<SignVector> calibrated = loaded.stream()
                .filter(SignVector::calibrated)
                .toList();

        this.signs = List.copyOf(loaded);
        this.calibratedSigns = List.copyOf(calibrated);
        log.info("Diccionario cargado: {} señas ({} calibradas)",
                this.signs.size(), this.calibratedSigns.size());
    }

    /**
     * Un vector cuenta como calibrado si lo marca el JSON o si la fila tiene
     * updated_at (lo que escriben las calibraciones). Los seeds originales
     * no tienen ninguna de las dos cosas.
     */
    private boolean isCalibrated(JsonNode vector, DictionaryEntity entry) {
        return vector.path("calibrated").asBoolean(false) || entry.getUpdatedAt() != null;
    }

    public List<SignVector> getSigns() {
        return signs;
    }

    public List<SignVector> getCalibratedSigns() {
        return calibratedSigns;
    }
}
