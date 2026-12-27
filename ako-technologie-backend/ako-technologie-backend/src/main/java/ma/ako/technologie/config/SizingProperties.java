package ma.ako.technologie.config;

import ma.ako.technologie.devis.entity.BackupTier;
import ma.ako.technologie.devis.entity.FirewallTier;
import ma.ako.technologie.devis.entity.SocSla;
import ma.ako.technologie.devis.entity.VulnScanFrequency;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.util.Map;

/** Rates bound from {@code ako.sizing.*}. A missing rate stops the application at startup. */
@ConfigurationProperties(prefix = "ako.sizing")
public record SizingProperties(
    String currency,
    BigDecimal dayRate,
    Effort effort,
    Telemetry telemetry,
    Monthly monthly
) {
    /** Man-days. */
    public record Effort(
        BigDecimal base,
        BigDecimal perBranch,
        BigDecimal vlanSegmentation,
        BigDecimal perVpnTunnel,
        BigDecimal wifiPerBranch,
        Map<FirewallTier, BigDecimal> firewall,
        BigDecimal perLinuxServer,
        BigDecimal perWindowsServer,
        BigDecimal activeDirectory,
        BigDecimal virtualizationCluster,
        Map<BackupTier, BigDecimal> backup,
        BigDecimal perEndpoint,
        BigDecimal siemOnboarding
    ) {}

    /** Log volume in GB per day. */
    public record Telemetry(
        Map<FirewallTier, BigDecimal> firewallPerBranch,
        BigDecimal wifiPerBranch,
        BigDecimal perVpnTunnel,
        BigDecimal perLinuxServer,
        BigDecimal perWindowsServer,
        BigDecimal activeDirectory,
        BigDecimal virtualizationCluster,
        BigDecimal perEndpoint
    ) {}

    /** Recurring monthly fees. */
    public record Monthly(
        Map<SocSla, BigDecimal> slaBase,
        BigDecimal perEndpoint,
        BigDecimal perServer,
        BigDecimal ingestPerDailyGb,
        BigDecimal storagePerGb,
        Map<VulnScanFrequency, BigDecimal> vulnScan
    ) {}
}
