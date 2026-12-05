package com.polet.panoltli.repository;

import com.polet.panoltli.entity.DictionaryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DictionaryRepository extends JpaRepository<DictionaryEntity, UUID> {
    List<DictionaryEntity> findByWordContainingIgnoreCaseOrCategoryContainingIgnoreCase(String word, String category);

    Optional<DictionaryEntity> findByWordIgnoreCase(String word);
}
