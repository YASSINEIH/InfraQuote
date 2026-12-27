package ma.ako.technologie.devis;

import ma.ako.technologie.devis.dto.DevisRequest;
import ma.ako.technologie.devis.entity.Devis;
import ma.ako.technologie.devis.sizing.InfrastructureSizingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class DevisService {

    private final DevisRepository devisRepo;
    private final ServiceRepository serviceRepo;

    private final InfrastructureSizingService sizing;

    public DevisService(DevisRepository devisRepo, ServiceRepository serviceRepo,
                        InfrastructureSizingService sizing) {
        this.devisRepo = devisRepo;
        this.serviceRepo = serviceRepo;
        this.sizing = sizing;
    }

    @Transactional
    public Devis save(DevisRequest req, String ipHash) {
        Devis d = new Devis();
        d.setPrenom(req.prenom().trim());
        d.setNom(req.nom().trim());
        d.setEmail(req.email().trim());
        d.setEntreprise(req.entreprise() == null ? "" : req.entreprise().trim());
        d.setLocalisation(req.localisation().trim());
        d.setDescription(req.description().trim());
        d.setNiveauUrgence(req.niveauUrgence());
        d.setLang(req.lang() == null ? "fr" : req.lang());
        d.setIpHash(ipHash);

        if (req.services() != null && !req.services().isEmpty()) {
            List<ma.ako.technologie.devis.entity.Service> found =
                serviceRepo.findAllById(req.services());

            Set<ma.ako.technologie.devis.entity.Service> ordered = new LinkedHashSet<>();
            for (String key : req.services()) {
                found.stream()
                    .filter(s -> s.getKey().equals(key))
                    .findFirst()
                    .ifPresent(ordered::add);
            }
            d.setServices(ordered);
        }

        if (req.hasScope()) {
            d.setNetwork(req.network());
            d.setSystems(req.systems());
            d.setSecurity(req.security());
            d.setEstimate(sizing.size(req.network(), req.systems(), req.security()).estimate());
        }

        Devis saved = devisRepo.save(d);
        saved.assignQuoteReference(); // flushed by dirty checking at commit
        return saved;
    }

    @Transactional
    public void markEmailStatus(Long id, String status) {
        devisRepo.updateEmailStatus(id, status);
    }
}