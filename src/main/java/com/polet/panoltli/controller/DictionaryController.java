package com.polet.panoltli.controller;

import com.polet.panoltli.dto.DictionaryResponseDto;
import com.polet.panoltli.service.DictionaryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/dictionary")
public class DictionaryController {

    private static final Logger log = LoggerFactory.getLogger(DictionaryController.class);
    private final DictionaryService dictionaryService;

    public DictionaryController(DictionaryService dictionaryService) {
        this.dictionaryService = dictionaryService;
    }

    @GetMapping
    public ResponseEntity<List<DictionaryResponseDto>> getAllTerms(
            @RequestParam(required = false) String search) {
        log.info("GET /api/v1/dictionary recibido con búsqueda: {}", search);
        List<DictionaryResponseDto> terms = (search != null && !search.isBlank())
                ? dictionaryService.searchTerms(search)
                : dictionaryService.getAllTerms();
        return ResponseEntity.ok(terms);
    }

    @GetMapping("/{id}")
    public ResponseEntity<DictionaryResponseDto> getTermById(@PathVariable UUID id) {
        return ResponseEntity.ok(dictionaryService.getTermById(id));
    }
}