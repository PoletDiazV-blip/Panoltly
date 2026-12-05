package com.polet.panoltli;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.hbm2ddl.create_namespaces=true",
        "jwt.secret=9a4f2c8d3b7a1e6f5c8a9d2b3f4e1a6c8d3b7a1e6f5c8a9d2b3f4e1a6c8d3b7a",
        "jwt.expiration=86400000",
        "spring.mail.host=localhost",
        "spring.mail.port=1025",
        "spring.mail.username=dummy",
        "spring.mail.password=dummy",
        "app.brevo.from-email=test@example.com",
        "google.client-id=dummy.apps.googleusercontent.com"
})
class PanoltliApplicationTests {

    @Test
    void contextLoads() {
    }
}