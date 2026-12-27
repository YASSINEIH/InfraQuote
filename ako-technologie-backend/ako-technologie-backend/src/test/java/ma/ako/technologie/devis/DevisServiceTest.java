package ma.ako.technologie.devis;

import ma.ako.technologie.devis.dto.DevisRequest;
import ma.ako.technologie.devis.entity.Devis;
import ma.ako.technologie.devis.entity.*;
import ma.ako.technologie.devis.mail.AdminMailBuilder;
import ma.ako.technologie.devis.mail.ClientMailBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
class DevisServiceTest {

    @Container
    @SuppressWarnings("resource")
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        // === Datasource (Testcontainers) ===
        r.add("spring.datasource.url", pg::getJdbcUrl);
        r.add("spring.datasource.username", pg::getUsername);
        r.add("spring.datasource.password", pg::getPassword);

        // === ✅ Flyway EXPLICITEMENT activé ===
        r.add("spring.flyway.enabled", () -> "true");
        r.add("spring.flyway.locations", () -> "classpath:db/migration");
        r.add("spring.flyway.baseline-on-migrate", () -> "true");
        r.add("spring.flyway.clean-disabled", () -> "false");

        // === ✅ JPA laisse Flyway créer le schéma ===
        r.add("spring.jpa.hibernate.ddl-auto", () -> "validate");

        // === Mail (pas de vrai serveur en test) ===
        r.add("spring.mail.host", () -> "localhost");
        r.add("spring.mail.port", () -> "3025");
        r.add("spring.mail.username", () -> "test");
        r.add("spring.mail.password", () -> "test");
        r.add("ako.mail.to", () -> "test@example.com");
    }

    @Autowired DevisService service;
    @Autowired ServiceRepository serviceRepo;

    @Test
    void savesDevisWithServices() {
        // Diagnostic — va s'afficher dans les logs CI
        long count = serviceRepo.count();
        System.out.println(">>> Services en base: " + count);
        assertThat(count)
            .as("Les services doivent être chargés par Flyway V1__init.sql")
            .isEqualTo(10);

        DevisRequest req = new DevisRequest(
            "Youssef", "Amrani", "y@example.com", "Hôtel Atlas",
            "Agadir", "Panne variateur sur climatisation industrielle.",
            List.of("service5", "service10"), NiveauUrgence.critique, "fr", "",
            null, null, null
        );

        Devis saved = service.save(req, "hash");

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getServices()).hasSize(2);
        assertThat(saved.getEmailStatus()).isEqualTo("pending");
    }

    @Autowired DevisRepository devisRepo;
    @Autowired AdminMailBuilder adminMail;
    @Autowired ClientMailBuilder clientMail;

    @Test
    void persistsScopeAndRendersBothEmails() {
        for (String lang : List.of("fr", "ar")) {
            Devis saved = service.save(new DevisRequest(
                "Sara", "Idrissi", "s@example.com", "", "Agadir",
                "Refonte réseau et supervision.", List.of(), NiveauUrgence.normale, lang, "",
                new NetworkScope(2, true, 1, FirewallTier.NGFW, true),
                new SystemsScope(2, 1, true, false, BackupTier.OFFSITE),
                new SecurityScope(20, true, 180, SocSla.H24, VulnScanFrequency.WEEKLY)), "hash");

            Devis reloaded = devisRepo.findById(saved.getId()).orElseThrow();
            assertThat(reloaded.getQuoteReference()).isEqualTo(saved.getQuoteReference()).startsWith("AKO-");
            assertThat(reloaded.getNetwork().branchCount()).isEqualTo(2);
            assertThat(reloaded.getEstimate().estimatedDailyLogGb()).isPositive();

            service.markEmailStatus(saved.getId(), "sent");
            assertThat(devisRepo.findById(saved.getId()).orElseThrow().getEmailStatus()).isEqualTo("sent");

            assertThat(clientMail.html(saved)).contains(saved.getQuoteReference());
            assertThat(adminMail.html(saved)).contains("BILL OF MATERIALS", "FIREWALL_SPOF");
        }
    }

    @Test
    void rendersEmailsForLegacyQuoteWithoutScope() {
        Devis saved = service.save(new DevisRequest(
            "Ali", "Alaoui", "a@example.com", null, "Agadir",
            "Demande sans périmètre technique.", List.of(), NiveauUrgence.faible, "fr", "",
            null, null, null), "hash");

        assertThat(saved.getEstimate()).isNull();
        assertThat(clientMail.html(saved)).contains(saved.getQuoteReference());
        assertThat(adminMail.html(saved)).doesNotContain("BILL OF MATERIALS");
    }
}
