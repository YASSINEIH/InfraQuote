package ma.ako.technologie.devis;

import ma.ako.technologie.devis.entity.Service;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceRepository extends JpaRepository<Service, String> {
}