package ma.ako.technologie.devis.mail;

import ma.ako.technologie.devis.entity.*;
import ma.ako.technologie.devis.sizing.InfrastructureSizingService;
import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class ClientMailBuilder {

    public record Row(String label, String value) {}

    public record Section(String title, List<Row> rows) {}

    private final TemplateEngine engine;
    private final InfrastructureSizingService sizing;

    public ClientMailBuilder(TemplateEngine engine, InfrastructureSizingService sizing) {
        this.engine = engine;
        this.sizing = sizing;
    }

    public String subject(Devis d) {
        String ref = d.getQuoteReference();
        return "ar".equals(d.getLang())
            ? "نطاق البنية التحتية وعرض السعر — " + ref
            : "Périmètre d'architecture et devis — " + ref;
    }

    public String html(Devis d) {
        boolean ar = "ar".equals(d.getLang());

        Map<String, String> urgencyMap = ar
            ? Map.of("faible","منخفضة","normale","عادية","elevee","مرتفعة","critique","حرجة")
            : Map.of("faible","Faible","normale","Normale","elevee","Élevée","critique","Critique");

        List<String> services = d.getServices().stream()
            .map(ar ? Service::getLabelAr : Service::getLabelFr)
            .toList();

        Context ctx = new Context();
        ctx.setVariable("d", d);
        ctx.setVariable("isAr", ar);
        ctx.setVariable("dir", ar ? "rtl" : "ltr");
        ctx.setVariable("lang", ar ? "ar" : "fr");
        ctx.setVariable("services", services);
        ctx.setVariable("urgencyLabel", urgencyMap.get(d.getNiveauUrgence().name()));
        ctx.setVariable("sections", scopeSections(d, ar));
        ctx.setVariable("estimateRows", estimateRows(d.getEstimate(), ar));
        return engine.process("mail/client", ctx);
    }

    private List<Section> scopeSections(Devis d, boolean ar) {
        List<Section> sections = new ArrayList<>();
        NetworkScope n = d.getNetwork();
        SystemsScope s = d.getSystems();
        SecurityScope c = d.getSecurity();
        if (n == null || s == null || c == null) return sections;

        sections.add(new Section(t(ar, "Réseau", "الشبكة"), List.of(
            new Row(t(ar, "Sites", "المواقع"), String.valueOf(n.branchCount())),
            new Row(t(ar, "Segmentation VLAN", "تقسيم VLAN"), yesNo(n.vlanSegmentation(), ar)),
            new Row(t(ar, "Tunnels VPN", "أنفاق VPN"), String.valueOf(n.vpnTunnelCount())),
            new Row(t(ar, "Pare-feu", "جدار الحماية"), firewall(n.firewallTier(), ar)),
            new Row(t(ar, "Wi-Fi managé", "Wi-Fi مُدار"), yesNo(n.managedWifi(), ar)))));

        sections.add(new Section(t(ar, "Systèmes", "الأنظمة"), List.of(
            new Row(t(ar, "Serveurs Linux", "خوادم Linux"), String.valueOf(s.linuxServerCount())),
            new Row(t(ar, "Serveurs Windows", "خوادم Windows"), String.valueOf(s.windowsServerCount())),
            new Row("Active Directory", yesNo(s.activeDirectoryRequired(), ar)),
            new Row(t(ar, "Cluster de virtualisation", "عنقود المحاكاة الافتراضية"),
                yesNo(s.virtualizationCluster(), ar)),
            new Row(t(ar, "Sauvegarde", "النسخ الاحتياطي"), backup(s.backupTier(), ar)))));

        sections.add(new Section(t(ar, "Sécurité et SOC", "الأمن ومركز العمليات"), List.of(
            new Row(t(ar, "Postes et terminaux", "الأجهزة الطرفية"), String.valueOf(c.endpointCount())),
            new Row(t(ar, "Supervision SIEM", "مراقبة SIEM"), yesNo(c.siemMonitoring(), ar)),
            new Row(t(ar, "Rétention des logs (jours)", "مدة حفظ السجلات (أيام)"),
                String.valueOf(c.logRetentionDays())),
            new Row(t(ar, "SLA SOC", "اتفاقية خدمة SOC"), sla(c.socSla(), ar)),
            new Row(t(ar, "Scan de vulnérabilités", "فحص الثغرات"), scan(c.vulnScanFrequency(), ar)))));
        return sections;
    }

    private List<Row> estimateRows(SizingEstimate e, boolean ar) {
        if (e == null) return List.of();
        String cur = sizing.currency();
        return List.of(
            new Row(t(ar, "Charge de mise en œuvre", "مجهود التنفيذ"),
                MailFormat.number(e.estimatedManDays()) + t(ar, " jours-homme", " يوم عمل")),
            new Row(t(ar, "Mise en place (estimation)", "تكلفة الإعداد (تقديرية)"),
                MailFormat.number(e.estimatedSetupCost()) + " " + cur),
            new Row(t(ar, "Services mensuels (estimation)", "الخدمات الشهرية (تقديرية)"),
                MailFormat.number(e.estimatedMonthlySocCost()) + " " + cur));
    }

    private static String t(boolean ar, String fr, String arabic) {
        return ar ? arabic : fr;
    }

    private static String yesNo(boolean value, boolean ar) {
        return value ? t(ar, "Oui", "نعم") : t(ar, "Non", "لا");
    }

    private static String firewall(FirewallTier v, boolean ar) {
        return switch (v) {
            case NONE -> t(ar, "Aucun", "بدون");
            case BASIC -> t(ar, "Standard", "أساسي");
            case NGFW -> t(ar, "Nouvelle génération (NGFW)", "الجيل الجديد (NGFW)");
            case NGFW_HA -> t(ar, "NGFW en haute disponibilité", "NGFW بتوافر عالٍ");
        };
    }

    private static String backup(BackupTier v, boolean ar) {
        return switch (v) {
            case NONE -> t(ar, "Aucune", "بدون");
            case STANDARD -> t(ar, "Locale", "محلي");
            case OFFSITE -> t(ar, "Externalisée", "خارج الموقع");
            case IMMUTABLE -> t(ar, "Immuable", "غير قابل للتعديل");
        };
    }

    private static String sla(SocSla v, boolean ar) {
        return switch (v) {
            case NONE -> t(ar, "Aucun", "بدون");
            case BUSINESS_HOURS -> t(ar, "Heures ouvrables", "ساعات العمل");
            case EXTENDED -> t(ar, "Horaires étendus", "ساعات ممتدة");
            case H24 -> "24/7";
        };
    }

    private static String scan(VulnScanFrequency v, boolean ar) {
        return switch (v) {
            case NONE -> t(ar, "Aucun", "بدون");
            case QUARTERLY -> t(ar, "Trimestriel", "ربع سنوي");
            case MONTHLY -> t(ar, "Mensuel", "شهري");
            case WEEKLY -> t(ar, "Hebdomadaire", "أسبوعي");
        };
    }
}
