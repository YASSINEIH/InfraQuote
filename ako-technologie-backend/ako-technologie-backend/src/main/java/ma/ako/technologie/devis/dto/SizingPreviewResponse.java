package ma.ako.technologie.devis.dto;

import ma.ako.technologie.devis.entity.SizingEstimate;

import java.math.BigDecimal;

public record SizingPreviewResponse(
    boolean success,
    String currency,
    BigDecimal estimatedDailyLogGb,
    BigDecimal estimatedManDays,
    BigDecimal estimatedSetupCost,
    BigDecimal estimatedMonthlySocCost
) {
    public static SizingPreviewResponse of(String currency, SizingEstimate e) {
        return new SizingPreviewResponse(true, currency, e.estimatedDailyLogGb(),
            e.estimatedManDays(), e.estimatedSetupCost(), e.estimatedMonthlySocCost());
    }
}
