package ma.ako.technologie.devis.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;

/** Server-calculated outputs. Never accepted from the client. */
@Embeddable
public record SizingEstimate(
    @Column(name = "estimated_daily_log_gb", precision = 12, scale = 2)
    BigDecimal estimatedDailyLogGb,

    @Column(name = "estimated_man_days", precision = 10, scale = 1)
    BigDecimal estimatedManDays,

    @Column(name = "estimated_setup_cost", precision = 14, scale = 2)
    BigDecimal estimatedSetupCost,

    @Column(name = "estimated_monthly_soc_cost", precision = 14, scale = 2)
    BigDecimal estimatedMonthlySocCost
) {}
