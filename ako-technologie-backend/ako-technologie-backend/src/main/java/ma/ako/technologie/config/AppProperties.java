package ma.ako.technologie.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ako")
public record AppProperties(
    Mail mail,
    Cors cors,
    Security security,
    RateLimit rateLimit
) {
    public record Mail(String from, String to) {}
    public record Cors(String allowedOrigins) {}
    public record Security(String ipHashSalt) {}
    public record RateLimit(int devisPerHourPerIp) {}
}