package com.polet.panoltli.service.impl;

import com.polet.panoltli.dto.TranslationHistoryRequestDto;
import com.polet.panoltli.dto.TranslationHistoryResponseDto;
import com.polet.panoltli.entity.TranslationHistoryEntity;
import com.polet.panoltli.exception.ResourceNotFoundException;
import com.polet.panoltli.repository.TranslationHistoryRepository;
import com.polet.panoltli.service.TranslationHistoryService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TranslationHistoryServiceImpl implements TranslationHistoryService {

    private static final Logger log = LoggerFactory.getLogger(TranslationHistoryServiceImpl.class);

    private final TranslationHistoryRepository historyRepository;

    @Override
    @Transactional
    public TranslationHistoryResponseDto saveTranslation(UUID userId, TranslationHistoryRequestDto request) {
        log.info("Guardando historial para usuario UUID: {}", userId);

        TranslationHistoryEntity entity = new TranslationHistoryEntity();
        entity.setUserId(userId);
        entity.setInputText(request.getInputText());
        entity.setTranslatedOutput(request.getTranslatedOutput());
        entity.setStatus("SUCCESS");

        TranslationHistoryEntity saved = historyRepository.save(entity);
        return mapToDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TranslationHistoryResponseDto> getHistoryByUser(UUID userId, Pageable pageable) {
        log.info("Consultando historial para usuario UUID: {} (page {})", userId, pageable.getPageNumber());
        return historyRepository.findAllByUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(this::mapToDto);
    }

    @Override
    @Transactional
    public void deleteHistoryEntry(UUID userId, UUID entryId) {
        log.info("Borrando entrada {} del historial del usuario {}", entryId, userId);
        historyRepository.findByIdAndUserId(entryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Entrada de historial no encontrada o no pertenece al usuario"));
        historyRepository.deleteByIdAndUserId(entryId, userId);
    }

    private TranslationHistoryResponseDto mapToDto(TranslationHistoryEntity entity) {
        return new TranslationHistoryResponseDto(
                entity.getId(),
                entity.getUserId(),
                entity.getInputText(),
                entity.getTranslatedOutput(),
                entity.getStatus(),
                entity.getCreatedAt()
        );
    }
}