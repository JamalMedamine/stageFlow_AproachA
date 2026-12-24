package fr.stageflow.lite.repository;

import fr.stageflow.lite.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface InternshipApplicationRepository extends JpaRepository<InternshipApplication, Long> {
    @Query("select distinct a from InternshipApplication a join fetch a.offer o join fetch o.tutor "
            + "where a.student.username = :username order by a.id desc")
    List<InternshipApplication> findByStudentUsernameOrderByIdDesc(@Param("username") String username);
    @Query("select distinct a from InternshipApplication a join fetch a.student "
            + "join fetch a.offer o join fetch o.tutor where o.tutor.username = :username order by a.id desc")
    List<InternshipApplication> findByOfferTutorUsernameOrderByIdDesc(@Param("username") String username);
    boolean existsByStudentUsernameAndOfferId(String username, Long offerId);
    long countByStudentUsernameAndStatusIn(String username, List<ApplicationStatus> statuses);
    long countByOfferIdAndStatus(Long offerId, ApplicationStatus status);
    long countByOfferIdAndStatusIn(Long offerId, List<ApplicationStatus> statuses);
    long countByOfferFiliereAndStatus(String filiere, ApplicationStatus status);
    @Query("select distinct a from InternshipApplication a join fetch a.offer o join fetch o.tutor "
            + "where a.student.username = :username and a.status in :statuses")
    List<InternshipApplication> findByStudentUsernameAndStatusIn(@Param("username") String username,
                                                                  @Param("statuses") List<ApplicationStatus> statuses);
    long countByOfferFiliere(String filiere);
}
