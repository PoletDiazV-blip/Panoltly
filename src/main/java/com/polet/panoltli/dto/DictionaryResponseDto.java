package com.polet.panoltli.dto;

import java.util.UUID;

public class DictionaryResponseDto {
    private UUID id;
    private String word;
    private String category;
    private String videoUrl;

    public DictionaryResponseDto(UUID id, String word, String category, String videoUrl) {
        this.id = id;
        this.word = word;
        this.category = category;
        this.videoUrl = videoUrl;
    }

    public UUID getId() { return id; }
    public String getWord() { return word; }
    public String getCategory() { return category; }
    public String getVideoUrl() { return videoUrl; }
}