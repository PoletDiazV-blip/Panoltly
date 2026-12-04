package com.polet.panoltli.config;

import com.polet.panoltli.entity.DictionaryEntity;
import com.polet.panoltli.repository.DictionaryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Siembra inicial del diccionario de Lengua de Señas Mexicana (LSM) en la
 * tabla translation.sign_dictionary. Solo inserta si la tabla está vacía,
 * así que nunca duplica señas aunque la app se reinicie.
 *
 * IMPORTANTE — VALORES INICIALES DE ARRANQUE: los movement_vectors de abajo
 * son valores iniciales diferenciados por seña para que el traductor pueda
 * arrancar y distinguirlas. NO son mediciones reales: cada seña se calibra
 * capturándola una vez con la cámara y guardando sus características reales
 * (paso futuro, no implementado aquí). Mientras no se calibren, señas
 * parecidas pueden confundirse entre sí; el umbral de coincidencia está en
 * MotionService.MATCH_THRESHOLD.
 *
 * FORMATO DE movement_vectors (ver MotionService para el detalle):
 * {"areaRel":0.14,"aspect":0.90,"centroidX":0.50,"centroidY":0.45,"score":0.18,"contours":1}
 */
@Component
public class DictionarySeeder implements CommandLineRunner {

    private final DictionaryRepository dictionaryRepository;

    public DictionarySeeder(DictionaryRepository dictionaryRepository) {
        this.dictionaryRepository = dictionaryRepository;
    }

    @Override
    public void run(String... args) {
        if (dictionaryRepository.count() > 0) {
            return; // Ya hay señas: no se siembra nada
        }

        List<DictionaryEntity> seeds = List.of(
                // Saludos: mano abierta saludando, tamaño mediano, centrada
                // NOTA: las categorías son las que acepta la tabla
                // (chk_category_finite) y usa el filtro del diccionario
                // en la app: SALUDOS, ALFABETO, NUMEROS, COMUNIDAD,
                // VERBOS y OTROS. "Cortesía", "Respuestas", "Emociones"
                // y "Emergencia" NO las acepta la tabla.
                seed("Hola", "SALUDOS",
                        "{\"areaRel\":0.14,\"aspect\":0.90,\"centroidX\":0.50,\"centroidY\":0.45,\"score\":0.18,\"contours\":1}"),
                // Cortesía: mano al pecho, un poco a la derecha, más alta que ancha
                seed("Gracias", "SALUDOS",
                        "{\"areaRel\":0.11,\"aspect\":0.70,\"centroidX\":0.55,\"centroidY\":0.50,\"score\":0.14,\"contours\":1}"),
                // Cortesía: movimiento circular al centro, casi cuadrada
                seed("Por favor", "SALUDOS",
                        "{\"areaRel\":0.12,\"aspect\":1.00,\"centroidX\":0.50,\"centroidY\":0.50,\"score\":0.16,\"contours\":1}"),
                // Saludos: mano saludando de lado a lado, a la izquierda
                seed("Adiós", "SALUDOS",
                        "{\"areaRel\":0.13,\"aspect\":0.85,\"centroidX\":0.40,\"centroidY\":0.42,\"score\":0.20,\"contours\":1}"),
                // Respuestas: puño asintiendo, pequeña, centro-bajo
                seed("Sí", "OTROS",
                        "{\"areaRel\":0.08,\"aspect\":0.75,\"centroidX\":0.50,\"centroidY\":0.55,\"score\":0.10,\"contours\":1}"),
                // Respuestas: dedo índice de lado a lado, pequeña y ancha
                seed("No", "OTROS",
                        "{\"areaRel\":0.07,\"aspect\":1.20,\"centroidX\":0.50,\"centroidY\":0.48,\"score\":0.12,\"contours\":1}"),
                // Emociones: manos cruzadas en el pecho, grande, dos contornos
                seed("Amor", "OTROS",
                        "{\"areaRel\":0.18,\"aspect\":1.10,\"centroidX\":0.50,\"centroidY\":0.52,\"score\":0.13,\"contours\":2}"),
                // Emergencia: una mano levantada, alta y estrecha, arriba del encuadre
                seed("Ayuda", "OTROS",
                        "{\"areaRel\":0.10,\"aspect\":0.60,\"centroidX\":0.50,\"centroidY\":0.35,\"score\":0.15,\"contours\":1}")
        );

        dictionaryRepository.saveAll(seeds);
        System.out.println("DictionarySeeder: sembradas " + seeds.size() + " señas iniciales de LSM.");
    }

    private DictionaryEntity seed(String word, String category, String movementVectors) {
        DictionaryEntity entity = new DictionaryEntity();
        entity.setWord(word);
        entity.setCategory(category);
        entity.setMovementVectors(movementVectors);
        // videoUrl, createdAt y updatedAt quedan en null: son opcionales.
        return entity;
    }
}
