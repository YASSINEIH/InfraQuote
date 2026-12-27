package ma.ako.technologie.devis.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import ma.ako.technologie.devis.entity.NetworkScope;
import ma.ako.technologie.devis.entity.NiveauUrgence;
import ma.ako.technologie.devis.entity.SecurityScope;
import ma.ako.technologie.devis.entity.SystemsScope;

import java.util.List;

public record DevisRequest(

    @NotBlank(message = "Ce champ est obligatoire")
    @Size(max = 80)
    String prenom,

    @NotBlank(message = "Ce champ est obligatoire")
    @Size(max = 80)
    String nom,

    @NotBlank(message = "Ce champ est obligatoire")
    @Email(message = "Adresse email invalide")
    @Size(max = 160)
    String email,

    @Size(max = 120)
    String entreprise,

    @NotBlank(message = "Ce champ est obligatoire")
    @Size(max = 120)
    String localisation,

    @NotBlank(message = "Ce champ est obligatoire")
    @Size(min = 10, max = 2000)
    String description,

    @NotNull
    @Size(max = 10)
    List<@Pattern(regexp = "^service\\d{1,2}$") String> services,

    @NotNull
    NiveauUrgence niveauUrgence,

    @Pattern(regexp = "^(fr|ar)$")
    String lang,

    // honeypot — must remain empty. Named "website" to match the frontend.
    String website,

    // Technical scope: all three blocks, or none (legacy form).
    @Valid NetworkScope network,
    @Valid SystemsScope systems,
    @Valid SecurityScope security
) {
    public boolean hasScope() {
        return network != null && systems != null && security != null;
    }

    @JsonIgnore
    @AssertTrue(message = "Les sections réseau, systèmes et sécurité doivent être fournies ensemble")
    public boolean isScopeComplete() {
        return hasScope() || (network == null && systems == null && security == null);
    }
}
