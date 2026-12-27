package ma.ako.technologie.devis.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Embeddable
public record SecurityScope(
    @NotNull @Min(0) @Max(10000) @Column(name = "endpoint_count")
    Integer endpointCount,

    @NotNull @Column(name = "siem_monitoring")
    Boolean siemMonitoring,

    @NotNull @Min(7) @Max(1095) @Column(name = "log_retention_days")
    Integer logRetentionDays,

    @NotNull @Enumerated(EnumType.STRING) @Column(name = "soc_sla", length = 16)
    SocSla socSla,

    @NotNull @Enumerated(EnumType.STRING) @Column(name = "vuln_scan_frequency", length = 16)
    VulnScanFrequency vulnScanFrequency
) {}
