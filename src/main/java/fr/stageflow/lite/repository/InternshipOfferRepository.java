package fr.stageflow.lite.repository;

import fr.stageflow.lite.domain.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface InternshipOfferRepository extends JpaRepository<InternshipOffer, Long> {
    @EntityGraph(attributePaths = "tutor")
    List<InternshipOffer> findByTutorUsernameOrderByIdDesc(String username);
    @EntityGraph(attributePaths = "tutor")
    List<InternshipOffer> findByFiliereAndStatusOrderByIdDesc(String filiere, OfferStatus status);
    @EntityGraph(attributePaths = "tutor")
    List<InternshipOffer> findByFiliereOrderByIdDesc(String filiere);
    @EntityGraph(attributePaths = "tutor")
    List<InternshipOffer> findByFiliereAndStatus(String filiere, OfferStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from InternshipOffer o where o.id = :id")
    Optional<InternshipOffer> findLockedById(@Param("id") Long id);
}
