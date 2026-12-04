package com.polet.panoltli.dto;

import java.util.UUID;

public class UserProfileResponseDto {
    private UUID id;
    private String name;
    private String email;

    public UserProfileResponseDto(UUID id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }

    // Getters
    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
}