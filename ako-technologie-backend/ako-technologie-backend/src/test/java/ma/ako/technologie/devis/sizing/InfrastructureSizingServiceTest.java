package ma.ako.technologie.devis.sizing;

import ma.ako.technologie.config.SizingProperties;
import ma.ako.technologie.devis.entity.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** No Spring context. Rates are fixed here so changing commercial rates does not break the test. */
class InfrastructureSizingServiceTest {

    private static BigDecimal n(String v) {
        return new BigDecimal(v);
    }

    private final InfrastructureSizingService service = new InfrastructureSizingService(
        new SizingProperties("MAD", n("3500"),
            new SizingProperties.Effort(n("2"), n("1"), n("2"), n("0.5"), n("1"),
                Map.of(FirewallTier.NONE, n("0"), FirewallTier.BASIC, n("0.5"),
                       FirewallTier.NGFW, n("1.5"), FirewallTier.NGFW_HA, n("3")),
                n("0.5"), n("0.75"), n("3"), n("5"),
                Map.of(BackupTier.NONE, n("0"), BackupTier.STANDARD, n("1"),
                       BackupTier.OFFSITE, n("2"), BackupTier.IMMUTABLE, n("3")),
                n("0.05"), n("5")),
            new SizingProperties.Telemetry(
                Map.of(FirewallTier.NONE, n("0"), FirewallTier.BASIC, n("1"),
                       FirewallTier.NGFW, n("4"), FirewallTier.NGFW_HA, n("5")),
                n("0.3"), n("0.1"), n("0.5"), n("1"), n("2"), n("1.5"), n("0.05")),
            new SizingProperties.Monthly(
                Map.of(SocSla.NONE, n("0"), SocSla.BUSINESS_HOURS, n("6000"),
                       SocSla.EXTENDED, n("12000"), SocSla.H24, n("25000")),
                n("30"), n("200"), n("250"), n("1"),
                Map.of(VulnScanFrequency.NONE, n("0"), VulnScanFrequency.QUARTERLY, n("1000"),
                       VulnScanFrequency.MONTHLY, n("2500"), VulnScanFrequency.WEEKLY, n("6000")))));

    @Test
    void sizesAMultiSiteEnvironment() {
        SizingReport report = service.size(
            new NetworkScope(3, true, 2, FirewallTier.NGFW, true),
            new SystemsScope(4, 2, true, true, BackupTier.OFFSITE),
            new SecurityScope(40, true, 90, SocSla.BUSINESS_HOURS, VulnScanFrequency.MONTHLY));

        assertThat(report.estimate().estimatedManDays()).isEqualByComparingTo("36");
        assertThat(report.estimate().estimatedDailyLogGb()).isEqualByComparingTo("22.60");
        assertThat(report.estimate().estimatedSetupCost()).isEqualByComparingTo("126000");
        assertThat(report.estimate().estimatedMonthlySocCost()).isEqualByComparingTo("18584");
        assertThat(report.risks()).extracting(SizingReport.RiskFlag::code).containsExactly("FIREWALL_SPOF");
    }

    @Test
    void flagsAnUnprotectedEnvironment() {
        SizingReport report = service.size(
            new NetworkScope(1, false, 0, FirewallTier.NONE, false),
            new SystemsScope(1, 0, false, false, BackupTier.NONE),
            new SecurityScope(0, false, 30, SocSla.NONE, VulnScanFrequency.NONE));

        assertThat(report.estimate().estimatedMonthlySocCost()).isEqualByComparingTo("0");
        assertThat(report.risks()).extracting(SizingReport.RiskFlag::code)
            .containsExactly("NO_FIREWALL", "FLAT_NETWORK", "NO_BACKUP", "NO_VULN_SCAN");
    }
}
