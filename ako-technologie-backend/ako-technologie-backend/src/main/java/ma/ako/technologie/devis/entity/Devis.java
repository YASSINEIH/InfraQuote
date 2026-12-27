package ma.ako.technologie.devis.entity;

import jakarta.persistence.*;

import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "devis")
public class Devis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String prenom;

    @Column(nullable = false, length = 80)
    private String nom;

    @Column(nullable = false, length = 160)
    private String email;

    @Column(length = 120)
    private String entreprise;

    @Column(nullable = false, length = 120)
    private String localisation;

    @Column(nullable = false, length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "niveau_urgence", nullable = false, length = 10)
    private NiveauUrgence niveauUrgence;

    @Column(nullable = false, length = 2)
    private String lang;

    @Column(nullable = false, length = 12)
    private String status = "new";

    @Column(name = "email_status", nullable = false, length = 10)
    private String emailStatus = "pending";

    @Column(name = "ip_hash", length = 64)
    private String ipHash;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @ManyToMany(cascade = CascadeType.PERSIST)
    @JoinTable(
        name = "devis_service",
        joinColumns = @JoinColumn(name = "devis_id"),
        inverseJoinColumns = @JoinColumn(name = "service_key")
    )
    @OrderBy("key ASC")
    private Set<Service> services = new LinkedHashSet<>();

    @Column(name = "quote_reference", length = 32, unique = true)
    private String quoteReference;

    // Each embedded block is null for quotes submitted without a technical scope.
    @Embedded
    private NetworkScope network;

    @Embedded
    private SystemsScope systems;

    @Embedded
    private SecurityScope security;

    @Embedded
    private SizingEstimate estimate;

    // getters / setters ------------------------------------------------

    public Long getId() { return id; }
    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getEntreprise() { return entreprise; }
    public void setEntreprise(String entreprise) { this.entreprise = entreprise; }
    public String getLocalisation() { return localisation; }
    public void setLocalisation(String localisation) { this.localisation = localisation; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public NiveauUrgence getNiveauUrgence() { return niveauUrgence; }
    public void setNiveauUrgence(NiveauUrgence n) { this.niveauUrgence = n; }
    public String getLang() { return lang; }
    public void setLang(String lang) { this.lang = lang; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getEmailStatus() { return emailStatus; }
    public void setEmailStatus(String s) { this.emailStatus = s; }
    public String getIpHash() { return ipHash; }
    public void setIpHash(String ipHash) { this.ipHash = ipHash; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public Set<Service> getServices() { return services; }
    public void setServices(Set<Service> s) { this.services = s; }

    public String getQuoteReference() { return quoteReference; }
    public NetworkScope getNetwork() { return network; }
    public void setNetwork(NetworkScope network) { this.network = network; }
    public SystemsScope getSystems() { return systems; }
    public void setSystems(SystemsScope systems) { this.systems = systems; }
    public SecurityScope getSecurity() { return security; }
    public void setSecurity(SecurityScope security) { this.security = security; }
    public SizingEstimate getEstimate() { return estimate; }
    public void setEstimate(SizingEstimate estimate) { this.estimate = estimate; }

    /** Requires a persisted entity: the reference is derived from the generated id. */
    public void assignQuoteReference() {
        this.quoteReference = String.format("AKO-%d-%06d", createdAt.getYear(), id);
    }
}
