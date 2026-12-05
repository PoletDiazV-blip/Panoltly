package com.polet.panoltli.service;

import com.polet.panoltli.dto.DictionaryResponseDto;
import com.polet.panoltli.entity.DictionaryEntity;
import com.polet.panoltli.exception.ResourceNotFoundException;
import com.polet.panoltli.repository.DictionaryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class DictionaryService {

    private static final Logger log = LoggerFactory.getLogger(DictionaryService.class);
    private final DictionaryRepository dictionaryRepository;

    public DictionaryService(DictionaryRepository dictionaryRepository) {
        this.dictionaryRepository = dictionaryRepository;
    }

    public List<DictionaryResponseDto> getAllTerms() {
        log.info("Consultando todas las señas del diccionario");
        return dictionaryRepository.findAll().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    public List<DictionaryResponseDto> searchTerms(String keyword) {
        log.info("Buscando señas con la palabra: {}", keyword);
        // Usamos el método que creamos en el Repository
        return dictionaryRepository.findByWordContainingIgnoreCaseOrCategoryContainingIgnoreCase(keyword.trim(), keyword.trim()).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    public DictionaryResponseDto getTermById(UUID id) {
        DictionaryEntity entity = dictionaryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Seña no encontrada"));
        return mapToDto(entity);
    }

    private DictionaryResponseDto mapToDto(DictionaryEntity entity) {
        // El DTO ahora tiene 4 argumentos (id, word, category, videoUrl)
        return new DictionaryResponseDto(
                entity.getId(),
                entity.getWord(),
                entity.getCategory(),
                entity.getVideoUrl()
        );
    }
}