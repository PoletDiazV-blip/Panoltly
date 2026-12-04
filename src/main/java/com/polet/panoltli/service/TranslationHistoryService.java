package com.polet.panoltli.service;

import com.polet.panoltli.dto.TranslationHistoryRequestDto;
import com.polet.panoltli.dto.TranslationHistoryResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface TranslationHistoryService {

    TranslationHistoryResponseDto saveTranslation(UUID userId, TranslationHistoryRequestDto request);

    Page<TranslationHistoryResponseDto> getHistoryByUser(UUID userId, Pageable pageable);

    void deleteHistoryEntry(UUID userId, UUID entryId);
}