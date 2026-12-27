package ma.ako.technologie.devis;

import ma.ako.technologie.devis.entity.Devis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DevisRepository extends JpaRepository<Devis, Long> {

    /** Updates one column without loading the entity. */
    @Modifying
    @Query("update Devis d set d.emailStatus = :status where d.id = :id")
    int updateEmailStatus(@Param("id") Long id, @Param("status") String status);
}
