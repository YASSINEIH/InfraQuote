package ma.ako.technologie.common;

import ma.ako.technologie.config.AppProperties;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Component
public class IpHasher {
    private final String salt;

    public IpHasher(AppProperties props) {
        this.salt = props.security().ipHashSalt();
    }

    /** SHA-256(ip + salt) as hex — one-way, GDPR-friendly. */
    public String hash(String ip) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] out = md.digest((ip + salt).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(out);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}