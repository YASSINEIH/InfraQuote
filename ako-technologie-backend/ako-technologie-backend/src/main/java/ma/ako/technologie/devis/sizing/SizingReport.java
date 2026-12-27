package ma.ako.technologie.devis.sizing;

import ma.ako.technologie.devis.entity.SizingEstimate;

import java.math.BigDecimal;
import java.util.List;

public record SizingReport(SizingEstimate estimate, List<BomLine> bom, List<RiskFlag> risks) {

    public record BomLine(String category, String item, int quantity,
                          BigDecimal manDays, BigDecimal dailyLogGb) {}

    public enum Severity { HIGH, MEDIUM, LOW }

    public record RiskFlag(Severity severity, String code, String message) {}
}
