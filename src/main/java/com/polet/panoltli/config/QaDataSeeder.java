package com.polet.panoltli.config;

import com.polet.panoltli.entity.DictionaryEntity;
import com.polet.panoltli.entity.UserEntity;
import com.polet.panoltli.repository.DictionaryRepository;
import com.polet.panoltli.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

/**
 * Datos deterministas para la suite de pruebas QA local.
 * Solo se ejecuta con el perfil "qa"; nunca en produccion.
 */
@Component
@Profile("qa")
public class QaDataSeeder implements CommandLineRunner {

    public static final String QA_PASSWORD = "QaPanoltli2026!";
    public static final String QA_PRIMARY_EMAIL = "qa.user@panoltli.test";
    public static final String QA_SECONDARY_EMAIL = "qa.second@panoltli.test";
    public static final String QA_PENDING_EMAIL = "qa.pending@panoltli.test";

    private static final Logger log = LoggerFactory.getLogger(QaDataSeeder.class);

    private final UserRepository userRepository;
    private final DictionaryRepository dictionaryRepository;
    private final PasswordEncoder passwordEncoder;

    public QaDataSeeder(UserRepository userRepository,
                        DictionaryRepository dictionaryRepository,
                        PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.dictionaryRepository = dictionaryRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedUser(QA_PRIMARY_EMAIL, "Usuario QA", true);
        seedUser(QA_SECONDARY_EMAIL, "Usuario QA Secundario", true);
        seedUser(QA_PENDING_EMAIL, "Usuario QA Pendiente", false);
        seedDictionary();
        log.info("Perfil QA listo: usuarios={} senas={}",
                userRepository.count(), dictionaryRepository.count());
    }

    private void seedUser(String email, String name, boolean enabled) {
        if (userRepository.existsByEmail(email)) {
            return;
        }
        UserEntity user = new UserEntity();
        user.setUsername(email);
        user.setName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(QA_PASSWORD));
        user.setEnabled(enabled);
        userRepository.save(user);
        log.info("Usuario QA sembrado: {} (enabled={})", email, enabled);
    }

    private void seedDictionary() {
        if (dictionaryRepository.count() > 0) {
            return;
        }
        seedSign("Hola", "SALUDOS", "https://example.com/hola.mp4",
                "{\"area\":0.14,\"aspect\":0.90,\"cx\":0.50,\"cy\":0.45,\"score\":0.18,\"contours\":1}");
        seedSign("Gracias", "SALUDOS", "https://example.com/gracias.mp4",
                "{\"area\":0.22,\"aspect\":1.10,\"cx\":0.48,\"cy\":0.52,\"score\":0.21,\"contours\":1}");
        seedSign("Adios", "SALUDOS", "https://example.com/adios.mp4",
                "{\"area\":0.19,\"aspect\":0.80,\"cx\":0.55,\"cy\":0.40,\"score\":0.17,\"contours\":1}");
        seedSign("A", "ALFABETO", "https://example.com/a.mp4",
                "{\"area\":0.10,\"aspect\":1.30,\"cx\":0.50,\"cy\":0.50,\"score\":0.12,\"contours\":1}");
    }

    private void seedSign(String word, String category, String videoUrl, String movementVectors) {
        DictionaryEntity sign = new DictionaryEntity();
        sign.setWord(word);
        sign.setCategory(category);
        sign.setVideoUrl(videoUrl);
        sign.setMovementVectors(movementVectors);
        sign.setCreatedAt(OffsetDateTime.now());
        sign.setUpdatedAt(OffsetDateTime.now());
        dictionaryRepository.save(sign);
    }
}
