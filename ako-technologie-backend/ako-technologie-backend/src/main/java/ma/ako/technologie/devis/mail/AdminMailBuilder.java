package ma.ako.technologie.devis.mail;

import ma.ako.technologie.devis.entity.Devis;
import ma.ako.technologie.devis.entity.Service;
import ma.ako.technologie.devis.sizing.InfrastructureSizingService;
import ma.ako.technologie.devis.sizing.SizingReport;
import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Component
public class AdminMailBuilder {

    private static final Map<String, String> URGENCY_FR = Map.of(
        "faible", "Faible", "normale", "Normale", "elevee", "Élevée", "critique", "Critique");
    private static final Map<String, String> URGENCY_COLOR = Map.of(
        "faible", "#16a34a", "normale", "#2563eb", "elevee", "#f97316", "critique", "#dc2626");

    private final TemplateEngine engine;

    private final InfrastructureSizingService sizing;

    public AdminMailBuilder(TemplateEngine engine, InfrastructureSizingService sizing) {
        this.engine = engine;
        this.sizing = sizing;
    }

    public String subject(Devis d) {
        String urgency = URGENCY_FR.get(d.getNiveauUrgence().name());
        String who = (d.getEntreprise() == null || d.getEntreprise().isBlank())
            ? d.getPrenom() + " " + d.getNom() : d.getEntreprise();
        return "[" + d.getQuoteReference() + "] " + urgency + " · " + who + " · " + d.getLocalisation();
    }

    public String html(Devis d) {
        Context ctx = new Context();
        ctx.setVariable("d", d);
        ctx.setVariable("services", d.getServices().stream().map(Service::getLabelFr).toList());
        ctx.setVariable("urgencyFr", URGENCY_FR.get(d.getNiveauUrgence().name()));
        ctx.setVariable("urgencyColor", URGENCY_COLOR.get(d.getNiveauUrgence().name()));
        ctx.setVariable("receivedAt",
            d.getCreatedAt().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        addSizing(ctx, d);
        return engine.process("mail/admin", ctx);
    }

    private void addSizing(Context ctx, Devis d) {
        boolean sized = d.getEstimate() != null;
        ctx.setVariable("sized", sized);
        if (!sized) return;

        SizingReport report = sizing.size(d.getNetwork(), d.getSystems(), d.getSecurity());
        BigDecimal daily = d.getEstimate().estimatedDailyLogGb();
        ctx.setVariable("bom", report.bom());
        ctx.setVariable("risks", report.risks());
        ctx.setVariable("currency", sizing.currency());
        ctx.setVariable("manDays", MailFormat.number(d.getEstimate().estimatedManDays()));
        ctx.setVariable("setupCost", MailFormat.number(d.getEstimate().estimatedSetupCost()));
        ctx.setVariable("monthlyCost", MailFormat.number(d.getEstimate().estimatedMonthlySocCost()));
        ctx.setVariable("dailyGb", MailFormat.number(daily));
        ctx.setVariable("monthlyGb", MailFormat.number(daily.multiply(BigDecimal.valueOf(30))));
        ctx.setVariable("retentionDays", d.getSecurity().logRetentionDays());
        ctx.setVariable("retainedGb", MailFormat.number(
            daily.multiply(BigDecimal.valueOf(d.getSecurity().logRetentionDays()))));
        ctx.setVariable("siem", d.getSecurity().siemMonitoring());
    }
}