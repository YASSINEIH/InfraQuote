package ma.ako.technologie.devis.mail;

import jakarta.mail.internet.MimeMessage;
import ma.ako.technologie.config.AppProperties;
import ma.ako.technologie.devis.entity.Devis;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final JavaMailSender sender;
    private final AppProperties props;
    private final AdminMailBuilder adminBuilder;
    private final ClientMailBuilder clientBuilder;

    public MailService(JavaMailSender sender,
                       AppProperties props,
                       AdminMailBuilder adminBuilder,
                       ClientMailBuilder clientBuilder) {
        this.sender = sender;
        this.props = props;
        this.adminBuilder = adminBuilder;
        this.clientBuilder = clientBuilder;
    }

    public void sendAdmin(Devis d) {
        send(
            props.mail().to(),
            replyTo(d),
            adminBuilder.subject(d),
            adminBuilder.html(d)
        );
    }

    public void sendClient(Devis d) {
        send(
            sanitizeHeader(d.getEmail()),
            null,
            clientBuilder.subject(d),
            clientBuilder.html(d)
        );
    }

    private void send(String to, String replyTo, String subject, String html) {
        try {
            MimeMessage msg = sender.createMimeMessage();
            MimeMessageHelper h = new MimeMessageHelper(msg, false, StandardCharsets.UTF_8.name());
            h.setFrom(props.mail().from());
            h.setTo(to);
            if (replyTo != null) h.setReplyTo(replyTo);
            h.setSubject(subject);
            h.setText(html, true);
            sender.send(msg);
        } catch (Exception e) {
            log.error("Mail send failed (to={}, subject={})", to, subject, e);
            throw new RuntimeException("Mail send failed", e);
        }
    }

    private String replyTo(Devis d) {
        String name = sanitizeHeader((d.getPrenom() + " " + d.getNom()).trim());
        String email = sanitizeHeader(d.getEmail());
        return "\"" + name + "\" <" + email + ">";
    }

    /** Prevents header injection via CR/LF in any header-bound value. */
    private static String sanitizeHeader(String s) {
        return s == null ? "" : s.replaceAll("[\\r\\n]+", " ").trim();
    }
}