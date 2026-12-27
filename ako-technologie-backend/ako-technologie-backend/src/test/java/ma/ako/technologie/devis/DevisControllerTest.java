package ma.ako.technologie.devis;

import com.fasterxml.jackson.databind.ObjectMapper;
import ma.ako.technologie.devis.dto.DevisRequest;
import ma.ako.technologie.devis.entity.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class DevisControllerTest {

    @Container
    @SuppressWarnings("resource")
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", pg::getJdbcUrl);
        r.add("spring.datasource.username", pg::getUsername);
        r.add("spring.datasource.password", pg::getPassword);
        r.add("spring.mail.host", () -> "localhost");
        r.add("spring.mail.port", () -> "3025");
        r.add("spring.mail.username", () -> "test");
        r.add("spring.mail.password", () -> "test");
        r.add("ako.mail.to", () -> "test@example.com");
        r.add("ako.rate-limit.devis-per-hour-per-ip", () -> "100");
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @MockBean ma.ako.technologie.devis.mail.MailService mailService;

    @Test
    void rejectsInvalidPayload() throws Exception {
        DevisRequest bad = new DevisRequest(
            "", "", "not-an-email", null, "",
            "short", List.of(), null, "fr", "",
            null, null, null
        );

        mvc.perform(post("/api/devis")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(bad)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.errors").isMap());
    }

    @Test
    void acceptsValidPayload() throws Exception {
        doNothing().when(mailService).sendAdmin(any());
        doNothing().when(mailService).sendClient(any());

        DevisRequest ok = new DevisRequest(
            "Youssef", "Amrani", "y@example.com", "Hôtel Atlas",
            "Agadir", "Panne variateur sur climatisation industrielle.",
            List.of("service5"), NiveauUrgence.critique, "fr", "",
            null, null, null
        );

        mvc.perform(post("/api/devis")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(ok)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.id").isNumber());
    }

    @Test
    void honeypotReturnsFakeSuccess() throws Exception {
        DevisRequest bot = new DevisRequest(
            "Bot", "Bot", "bot@spam.com", null, "Nowhere",
            "spam spam spam spam", List.of(), NiveauUrgence.faible, "fr", "filled",
            null, null, null
        );

        mvc.perform(post("/api/devis")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(bot)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").doesNotExist());
    }

    private static final String SCOPE = """
        "network":{"branchCount":2,"vlanSegmentation":true,"vpnTunnelCount":1,
                   "firewallTier":"NGFW","managedWifi":false},
        "systems":{"linuxServerCount":2,"windowsServerCount":1,"activeDirectoryRequired":true,
                   "virtualizationCluster":false,"backupTier":"IMMUTABLE"},
        "security":{"endpointCount":20,"siemMonitoring":true,"logRetentionDays":180,
                    "socSla":"EXTENDED","vulnScanFrequency":"MONTHLY"}
        """;

    private static final String CONTACT = """
        "prenom":"Sara","nom":"Idrissi","email":"s@example.com","localisation":"Agadir",
        "description":"Refonte réseau et supervision.","services":[],
        "niveauUrgence":"normale","lang":"fr","website":""
        """;

    @Test
    void previewReturnsEstimate() throws Exception {
        mvc.perform(post("/api/devis/preview")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{" + SCOPE + "}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.currency").value("MAD"))
            .andExpect(jsonPath("$.estimatedDailyLogGb").isNumber())
            .andExpect(jsonPath("$.estimatedSetupCost").isNumber());
    }

    @Test
    void previewRejectsUnknownEnumValue() throws Exception {
        mvc.perform(post("/api/devis/preview")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{" + SCOPE.replace("\"NGFW\"", "\"MAGIC\"") + "}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void acceptsScopedQuote() throws Exception {
        mvc.perform(post("/api/devis")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{" + CONTACT + "," + SCOPE + "}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.quoteReference").isString());
    }

    @Test
    void rejectsPartialScope() throws Exception {
        String networkOnly = SCOPE.substring(0, SCOPE.indexOf("\"systems\"")).trim();
        mvc.perform(post("/api/devis")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{" + CONTACT + "," + networkOnly.substring(0, networkOnly.length() - 1) + "}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.scopeComplete").exists());
    }

    @Test
    void storedQuoteIsAcceptedEvenIfBothEmailsFail() throws Exception {
        doThrow(new RuntimeException("smtp down")).when(mailService).sendAdmin(any());
        doThrow(new RuntimeException("smtp down")).when(mailService).sendClient(any());

        mvc.perform(post("/api/devis")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{" + CONTACT + "," + SCOPE + "}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.quoteReference").isString());
    }
}
