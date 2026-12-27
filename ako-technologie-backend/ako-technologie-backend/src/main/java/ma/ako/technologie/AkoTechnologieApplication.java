package ma.ako.technologie;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AkoTechnologieApplication {
    public static void main(String[] args) {
        SpringApplication.run(AkoTechnologieApplication.class, args);
    }
}