package ma.ako.technologie.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())                       // stateless JSON API, CORS-protected
            .cors(cors -> {})                                    // uses CorsFilter bean
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/devis", "/api/devis/preview", "/api/health", "/actuator/health").permitAll()
                .anyRequest().authenticated())
            .httpBasic(hb -> hb.disable())
            .formLogin(f -> f.disable());
        return http.build();
    }
}