package com.polet.panoltli.controller;

import com.polet.panoltli.dto.CustomErrorResponse;
import com.polet.panoltli.dto.DictionaryResponseDto;
import com.polet.panoltli.service.DictionaryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Diccionario", description = "Catálogo de señas de Lengua de Señas Mexicana")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/dictionary")
public class DictionaryController {

    private static final Logger log = LoggerFactory.getLogger(DictionaryController.class);
    private final DictionaryService dictionaryService;

    public DictionaryController(DictionaryService dictionaryService) {
        this.dictionaryService = dictionaryService;
    }

    @Operation(summary = "Listar señas",
            description = "Devuelve todas las señas o filtra por palabra/categoría cuando se envía 'search'.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de señas",
                    content = @Content(array = @ArraySchema(
                            schema = @Schema(implementation = DictionaryResponseDto.class)))),
            @ApiResponse(responseCode = "403", description = "JWT ausente o inválido",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class)))
    })
    @GetMapping
    public ResponseEntity<List<DictionaryResponseDto>> getAllTerms(
            @Parameter(description = "Texto a buscar en palabra o categoría", example = "saludos")
            @RequestParam(required = false) String search) {
        log.info("GET /api/v1/dictionary recibido con búsqueda: {}", search);
        List<DictionaryResponseDto> terms = (search != null && !search.isBlank())
                ? dictionaryService.searchTerms(search)
                : dictionaryService.getAllTerms();
        return ResponseEntity.ok(terms);
    }

    @Operation(summary = "Obtener una seña por ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Seña encontrada",
                    content = @Content(schema = @Schema(implementation = DictionaryResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Seña no encontrada",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "JWT ausente o inválido",
                    content = @Content(schema = @Schema(implementation = CustomErrorResponse.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<DictionaryResponseDto> getTermById(@PathVariable UUID id) {
        return ResponseEntity.ok(dictionaryService.getTermById(id));
    }
}
