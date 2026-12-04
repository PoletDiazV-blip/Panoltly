package com.polet.panoltli.repository;

import com.polet.panoltli.entity.TranslationHistoryEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TranslationHistoryRepository extends JpaRepository<TranslationHistoryEntity, UUID> {

    Page<TranslationHistoryEntity> findAllByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Optional<TranslationHistoryEntity> findByIdAndUserId(UUID id, UUID userId);

    void deleteByIdAndUserId(UUID id, UUID userId);
}