package ma.ako.technologie.devis.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "services")
public class Service {

    @Id
    @Column(length = 20)
    private String key;

    @Column(name = "label_fr", nullable = false, length = 120)
    private String labelFr;

    @Column(name = "label_ar", nullable = false, length = 120)
    private String labelAr;

    protected Service() {}

    public Service(String key, String labelFr, String labelAr) {
        this.key = key;
        this.labelFr = labelFr;
        this.labelAr = labelAr;
    }

    public String getKey() { return key; }
    public String getLabelFr() { return labelFr; }
    public String getLabelAr() { return labelAr; }
}