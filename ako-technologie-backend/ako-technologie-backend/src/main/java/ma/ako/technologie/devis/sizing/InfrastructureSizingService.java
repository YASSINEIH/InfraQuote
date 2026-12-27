package ma.ako.technologie.devis.sizing;

import ma.ako.technologie.config.SizingProperties;
import ma.ako.technologie.devis.entity.*;
import ma.ako.technologie.devis.sizing.SizingReport.BomLine;
import ma.ako.technologie.devis.sizing.SizingReport.RiskFlag;
import ma.ako.technologie.devis.sizing.SizingReport.Severity;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Pure, deterministic sizing: same scope and same rates always give the same result.
 * Man-days and GB/day totals are the sums of the BOM lines, so the three never disagree.
 */
@Service
public class InfrastructureSizingService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal TWO = BigDecimal.valueOf(2);

    private final SizingProperties rates;

    public InfrastructureSizingService(SizingProperties rates) {
        this.rates = rates;
        requireAll(FirewallTier.values(), rates.effort().firewall(), "effort.firewall");
        requireAll(FirewallTier.values(), rates.telemetry().firewallPerBranch(), "telemetry.firewall-per-branch");
        requireAll(BackupTier.values(), rates.effort().backup(), "effort.backup");
        requireAll(SocSla.values(), rates.monthly().slaBase(), "monthly.sla-base");
        requireAll(VulnScanFrequency.values(), rates.monthly().vulnScan(), "monthly.vuln-scan");
    }

    public String currency() {
        return rates.currency();
    }

    public SizingReport size(NetworkScope net, SystemsScope sys, SecurityScope sec) {
        List<BomLine> bom = bom(net, sys, sec);

        BigDecimal manDays = roundUpToHalf(sum(bom, BomLine::manDays));
        BigDecimal dailyGb = money(sum(bom, BomLine::dailyLogGb));
        BigDecimal setup = money(manDays.multiply(rates.dayRate()));
        BigDecimal monthly = money(monthlyCost(sys, sec, dailyGb));

        return new SizingReport(
            new SizingEstimate(dailyGb, manDays, setup, monthly),
            bom,
            risks(net, sys, sec));
    }

    private List<BomLine> bom(NetworkScope net, SystemsScope sys, SecurityScope sec) {
        var e = rates.effort();
        var t = rates.telemetry();
        int sites = net.branchCount();
        List<BomLine> lines = new ArrayList<>();

        lines.add(line("Projet", "Cadrage et documentation", 1, e.base(), ZERO));
        lines.add(line("Réseau", "Site à raccorder", sites, times(e.perBranch(), sites), ZERO));

        FirewallTier fw = net.firewallTier();
        if (fw != FirewallTier.NONE) {
            lines.add(line("Réseau", "Pare-feu " + fw + " (par site)", sites,
                times(e.firewall().get(fw), sites), times(t.firewallPerBranch().get(fw), sites)));
        }
        if (net.vlanSegmentation()) {
            lines.add(line("Réseau", "Segmentation VLAN", 1, e.vlanSegmentation(), ZERO));
        }
        int vpn = net.vpnTunnelCount();
        if (vpn > 0) {
            lines.add(line("Réseau", "Tunnel VPN", vpn,
                times(e.perVpnTunnel(), vpn), times(t.perVpnTunnel(), vpn)));
        }
        if (net.managedWifi()) {
            lines.add(line("Réseau", "Wi-Fi managé (par site)", sites,
                times(e.wifiPerBranch(), sites), times(t.wifiPerBranch(), sites)));
        }

        int linux = sys.linuxServerCount();
        if (linux > 0) {
            lines.add(line("Systèmes", "Serveur Linux", linux,
                times(e.perLinuxServer(), linux), times(t.perLinuxServer(), linux)));
        }
        int windows = sys.windowsServerCount();
        if (windows > 0) {
            lines.add(line("Systèmes", "Serveur Windows", windows,
                times(e.perWindowsServer(), windows), times(t.perWindowsServer(), windows)));
        }
        if (sys.activeDirectoryRequired()) {
            lines.add(line("Systèmes", "Active Directory", 1, e.activeDirectory(), t.activeDirectory()));
        }
        if (sys.virtualizationCluster()) {
            lines.add(line("Systèmes", "Cluster de virtualisation", 1,
                e.virtualizationCluster(), t.virtualizationCluster()));
        }
        if (sys.backupTier() != BackupTier.NONE) {
            lines.add(line("Systèmes", "Sauvegarde " + sys.backupTier(), 1,
                e.backup().get(sys.backupTier()), ZERO));
        }

        int endpoints = sec.endpointCount();
        if (endpoints > 0) {
            lines.add(line("Sécurité", "Poste de travail / endpoint", endpoints,
                times(e.perEndpoint(), endpoints), times(t.perEndpoint(), endpoints)));
        }
        if (sec.siemMonitoring()) {
            lines.add(line("Sécurité", "Intégration SIEM", 1, e.siemOnboarding(), ZERO));
        }
        return List.copyOf(lines);
    }

    private BigDecimal monthlyCost(SystemsScope sys, SecurityScope sec, BigDecimal dailyGb) {
        var m = rates.monthly();
        BigDecimal total = m.vulnScan().get(sec.vulnScanFrequency());

        if (sec.socSla() != SocSla.NONE) {
            int servers = sys.linuxServerCount() + sys.windowsServerCount();
            total = total.add(m.slaBase().get(sec.socSla()))
                .add(times(m.perEndpoint(), sec.endpointCount()))
                .add(times(m.perServer(), servers));
        }
        if (sec.siemMonitoring()) {
            // Ingestion is billed on GB/day, storage on the total volume held (GB/day x retention).
            BigDecimal storedGb = times(dailyGb, sec.logRetentionDays());
            total = total.add(dailyGb.multiply(m.ingestPerDailyGb()))
                .add(storedGb.multiply(m.storagePerGb()));
        }
        return total;
    }

    private List<RiskFlag> risks(NetworkScope net, SystemsScope sys, SecurityScope sec) {
        int servers = sys.linuxServerCount() + sys.windowsServerCount();
        boolean multiSite = net.branchCount() > 1;
        List<RiskFlag> flags = new ArrayList<>();

        flag(flags, net.firewallTier() == FirewallTier.NONE, Severity.HIGH, "NO_FIREWALL",
            "Aucun pare-feu prévu.");
        flag(flags, !net.vlanSegmentation(), Severity.HIGH, "FLAT_NETWORK",
            "Réseau à plat : aucune segmentation VLAN (risque de mouvement latéral).");
        flag(flags, servers > 0 && sys.backupTier() == BackupTier.NONE, Severity.HIGH, "NO_BACKUP",
            "Serveurs sans sauvegarde.");
        flag(flags, servers > 0 && sys.backupTier() == BackupTier.STANDARD, Severity.MEDIUM, "LOCAL_BACKUP_ONLY",
            "Sauvegarde locale uniquement : exposée aux rançongiciels et aux sinistres.");
        flag(flags, multiSite && net.vpnTunnelCount() < net.branchCount() - 1, Severity.MEDIUM, "UNLINKED_BRANCHES",
            "Moins de tunnels VPN que de sites distants.");
        flag(flags, multiSite && net.firewallTier() != FirewallTier.NONE
                && net.firewallTier() != FirewallTier.NGFW_HA, Severity.MEDIUM, "FIREWALL_SPOF",
            "Multi-sites sans pare-feu en haute disponibilité.");
        flag(flags, sec.siemMonitoring() && sec.socSla() == SocSla.NONE, Severity.HIGH, "SIEM_UNATTENDED",
            "SIEM sans SLA SOC : les alertes ne seront traitées par personne.");
        flag(flags, !sec.siemMonitoring() && sec.socSla() != SocSla.NONE, Severity.MEDIUM, "SOC_WITHOUT_SIEM",
            "SLA SOC sans SIEM : visibilité limitée pour les analystes.");
        flag(flags, sec.siemMonitoring() && sec.logRetentionDays() < 90, Severity.MEDIUM, "SHORT_RETENTION",
            "Rétention des logs inférieure à 90 jours.");
        flag(flags, sec.vulnScanFrequency() == VulnScanFrequency.NONE, Severity.MEDIUM, "NO_VULN_SCAN",
            "Aucun scan de vulnérabilités planifié.");
        flag(flags, !sys.activeDirectoryRequired()
                && (sys.windowsServerCount() > 0 || sec.endpointCount() > 25), Severity.LOW, "NO_CENTRAL_IDENTITY",
            "Pas d'annuaire central demandé : vérifier la gestion des identités existante.");
        return List.copyOf(flags);
    }

    private static void flag(List<RiskFlag> flags, boolean when, Severity severity, String code, String message) {
        if (when) flags.add(new RiskFlag(severity, code, message));
    }

    private static BomLine line(String category, String item, int qty, BigDecimal days, BigDecimal gb) {
        return new BomLine(category, item, qty, days, gb);
    }

    private static BigDecimal times(BigDecimal rate, int quantity) {
        return rate.multiply(BigDecimal.valueOf(quantity));
    }

    private static BigDecimal sum(List<BomLine> lines, Function<BomLine, BigDecimal> field) {
        return lines.stream().map(field).reduce(ZERO, BigDecimal::add);
    }

    private static BigDecimal money(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal roundUpToHalf(BigDecimal v) {
        return v.multiply(TWO).setScale(0, RoundingMode.CEILING).divide(TWO, 1, RoundingMode.UNNECESSARY);
    }

    private static <K> void requireAll(K[] keys, Map<K, BigDecimal> map, String path) {
        for (K key : keys) {
            if (map == null || map.get(key) == null) {
                throw new IllegalStateException("Missing sizing rate: ako.sizing." + path + "." + key);
            }
        }
    }
}
