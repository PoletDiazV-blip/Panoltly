package com.polet.panoltli.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(name = "HistoryPageRequest", description = "Parámetros de paginación del historial")
public class HistoryPageRequestDto {

    @NotNull(message = "La página es obligatoria")
    @Min(value = 0, message = "La página no puede ser negativa")
    @Schema(description = "Número de página (0-based)", example = "0", defaultValue = "0", minimum = "0")
    private Integer page = 0;

    @NotNull(message = "El tamaño de página es obligatorio")
    @Min(value = 1, message = "El tamaño de página debe ser al menos 1")
    @Max(value = 100, message = "El tamaño de página no puede superar 100")
    @Schema(description = "Tamaño de página", example = "20", defaultValue = "20",
            minimum = "1", maximum = "100")
    private Integer size = 20;

    @Size(max = 100, message = "El orden no puede superar los 100 caracteres")
    @Schema(description = "Orden en formato campo,dirección", example = "createdAt,desc",
            defaultValue = "createdAt")
    private String sort = "createdAt";

    public Integer getPage() { return page; }
    public void setPage(Integer page) { this.page = page; }

    public Integer getSize() { return size; }
    public void setSize(Integer size) { this.size = size; }

    public String getSort() { return sort; }
    public void setSort(String sort) { this.sort = sort; }
}
