package ma.ako.technologie.devis;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import ma.ako.technologie.common.IpHasher;
import ma.ako.technologie.devis.dto.DevisRequest;
import ma.ako.technologie.devis.dto.DevisResponse;
import ma.ako.technologie.devis.dto.SizingPreviewRequest;
import ma.ako.technologie.devis.dto.SizingPreviewResponse;
import ma.ako.technologie.devis.entity.Devis;
import ma.ako.technologie.devis.mail.MailService;
import ma.ako.technologie.devis.sizing.InfrastructureSizingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class DevisController {

    private static final Logger log = LoggerFactory.getLogger(DevisController.class);

    private final DevisService service;
    private final MailService mail;
    private final IpHasher ipHasher;

    private final InfrastructureSizingService sizing;

    public DevisController(DevisService service, MailService mail, IpHasher ipHasher,
                           InfrastructureSizingService sizing) {
        this.service = service;
        this.mail = mail;
        this.ipHasher = ipHasher;
        this.sizing = sizing;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    /** Live calculation: nothing is stored or emailed. */
    @PostMapping("/devis/preview")
    public SizingPreviewResponse preview(@Valid @RequestBody SizingPreviewRequest req) {
        var report = sizing.size(req.network(), req.systems(), req.security());
        return SizingPreviewResponse.of(sizing.currency(), report.estimate());
    }

    @PostMapping("/devis")
    public ResponseEntity<DevisResponse> createDevis(
            @Valid @RequestBody DevisRequest req,
            HttpServletRequest httpReq) {

        // Honeypot: pretend success, do nothing
        if (req.website() != null && !req.website().isEmpty()) {
            return ResponseEntity.status(201)
                .body(DevisResponse.ok(null, null, "Merci, votre demande a bien été envoyée."));
        }

        String ip = clientIp(httpReq);
        String ipHash = ipHasher.hash(ip);

        Devis saved = service.save(req, ipHash);

        // The devis is stored at this point: nothing below may turn it into an error for the visitor.
        // Each email is tried on its own, so a failing admin mailbox does not block the client copy.
        boolean adminSent = trySend("admin", saved.getId(), () -> mail.sendAdmin(saved));
        boolean clientSent = trySend("client", saved.getId(), () -> mail.sendClient(saved));
        try {
            service.markEmailStatus(saved.getId(), adminSent && clientSent ? "sent" : "failed");
        } catch (Exception e) {
            log.error("Could not record the email status of devis {}", saved.getId(), e);
        }

        String msg = "ar".equals(saved.getLang())
            ? "شكراً! تم إرسال طلبكم. سنرد عليكم خلال 24 ساعة."
            : "Merci ! Votre demande a bien été envoyée. Nous vous répondons sous 24 h.";

        return ResponseEntity.status(201).body(DevisResponse.ok(saved.getId(), saved.getQuoteReference(), msg));
    }

    private boolean trySend(String recipient, Long id, Runnable send) {
        try {
            send.run();
            return true;
        } catch (Exception e) {
            log.error("Email to {} failed for devis {}", recipient, id, e);
            return false;
        }
    }

    private String clientIp(HttpServletRequest req) {
        // Resolved by Tomcat from the trusted proxy; never read X-Forwarded-For directly.
        return req.getRemoteAddr();
    }
}