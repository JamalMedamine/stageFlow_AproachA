package fr.stageflow.lite.service;

import fr.stageflow.lite.domain.*;
import fr.stageflow.lite.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.*;

@Service
@Transactional
public class StageFlowService {
    private static final List<ApplicationStatus> ACTIVE_APPLICATIONS =
            List.of(ApplicationStatus.SUBMITTED, ApplicationStatus.UNDER_REVIEW, ApplicationStatus.SELECTED);

    private final UserAccountRepository users;
    private final InternshipOfferRepository offers;
    private final InternshipApplicationRepository applications;
    private final StatusHistoryRepository history;

    public StageFlowService(UserAccountRepository users, InternshipOfferRepository offers,
                            InternshipApplicationRepository applications, StatusHistoryRepository history) {
        this.users = users;
        this.offers = offers;
        this.applications = applications;
        this.history = history;
    }

    @Transactional(readOnly = true)
    public UserAccount account(String username) {
        return users.findByUsername(username).orElseThrow(() -> new AccessDeniedException("Compte introuvable."));
    }

    @Transactional(readOnly = true)
    public List<InternshipOffer> publishedOffers(String username, String keyword, String location) {
        UserAccount student = requireRole(username, Role.STUDENT);
        String query = normalize(keyword);
        String place = normalize(location);
        return offers.findByFiliereAndStatusOrderByIdDesc(student.getFiliere(), OfferStatus.PUBLISHED).stream()
                .filter(o -> query.isEmpty() || contains(o.getTitle(), query) || contains(o.getDescription(), query))
                .filter(o -> place.isEmpty() || contains(o.getLocation(), place))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<InternshipApplication> studentApplications(String username) {
        requireRole(username, Role.STUDENT);
        return applications.findByStudentUsernameOrderByIdDesc(username);
    }

    @Transactional(readOnly = true)
    public List<InternshipOffer> tutorOffers(String username) {
        requireRole(username, Role.TUTOR);
        return offers.findByTutorUsernameOrderByIdDesc(username);
    }

    @Transactional(readOnly = true)
    public List<InternshipApplication> tutorApplications(String username) {
        requireRole(username, Role.TUTOR);
        return applications.findByOfferTutorUsernameOrderByIdDesc(username);
    }

    @Transactional(readOnly = true)
    public List<InternshipOffer> managerOffers(String username) {
        UserAccount manager = requireRole(username, Role.PROGRAM_MANAGER);
        return offers.findByFiliereOrderByIdDesc(manager.getFiliere());
    }

    @Transactional(readOnly = true)
    public Dashboard dashboard(String username) {
        UserAccount manager = requireRole(username, Role.PROGRAM_MANAGER);
        List<InternshipOffer> ownOffers = offers.findByFiliereOrderByIdDesc(manager.getFiliere());
        Map<OfferStatus, Long> offersByStatus = new EnumMap<>(OfferStatus.class);
        for (OfferStatus status : OfferStatus.values()) {
            offersByStatus.put(status, ownOffers.stream().filter(o -> o.getStatus() == status).count());
        }
        long studentCount = users.findByRoleAndFiliere(Role.STUDENT, manager.getFiliere()).size();
        long placed = applications.countByOfferFiliereAndStatus(manager.getFiliere(), ApplicationStatus.ACCEPTED);
        double placementRate = studentCount == 0 ? 0 : (100.0 * placed / studentCount);
        return new Dashboard(ownOffers, offersByStatus,
                applications.countByOfferFiliere(manager.getFiliere()), studentCount, placed, placementRate);
    }

    public InternshipOffer createOffer(String username, OfferDetails details) {
        UserAccount tutor = requireRole(username, Role.TUTOR);
        validateOffer(details);
        InternshipOffer offer = offers.save(new InternshipOffer(tutor, details.title().trim(), details.description().trim(),
                details.filiere().trim(), details.durationWeeks(), details.location().trim(), details.positions()));
        record("OFFER", offer.getId(), null, OfferStatus.DRAFT.name(), tutor);
        return offer;
    }

    public InternshipOffer updateOffer(String username, Long offerId, OfferDetails details) {
        UserAccount tutor = requireRole(username, Role.TUTOR);
        InternshipOffer offer = ownedOffer(tutor, offerId);
        if (offer.getStatus() != OfferStatus.DRAFT) {
            throw new IllegalStateException("Seule une offre en brouillon peut être modifiée.");
        }
        validateOffer(details);
        offer.updateDetails(details.title().trim(), details.description().trim(), details.filiere().trim(),
                details.durationWeeks(), details.location().trim(), details.positions());
        return offer;
    }

    public void submitOffer(String username, Long offerId) {
        UserAccount tutor = requireRole(username, Role.TUTOR);
        InternshipOffer offer = ownedOffer(tutor, offerId);
        transitionOffer(offer, OfferStatus.DRAFT, OfferStatus.SUBMITTED, tutor);
        offer.setRefusalReason(null);
    }

    public void publishOffer(String username, Long offerId) {
        UserAccount manager = requireRole(username, Role.PROGRAM_MANAGER);
        InternshipOffer offer = getOffer(offerId);
        requireFiliere(manager, offer);
        transitionOffer(offer, OfferStatus.SUBMITTED, OfferStatus.PUBLISHED, manager);
        offer.setRefusalReason(null);
    }

    public void refuseOffer(String username, Long offerId, String reason) {
        UserAccount manager = requireRole(username, Role.PROGRAM_MANAGER);
        InternshipOffer offer = getOffer(offerId);
        requireFiliere(manager, offer);
        if (offer.getStatus() != OfferStatus.SUBMITTED) {
            throw new IllegalStateException("Seule une offre soumise peut être refusée.");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Un motif de refus est obligatoire.");
        }
        transitionOffer(offer, OfferStatus.SUBMITTED, OfferStatus.DRAFT, manager);
        offer.setRefusalReason(reason.trim());
    }

    public InternshipApplication apply(String username, Long offerId, String coverLetter) {
        requireRole(username, Role.STUDENT);
        UserAccount student = users.findLockedByUsername(username)
                .orElseThrow(() -> new AccessDeniedException("Compte introuvable."));
        InternshipOffer offer = getOffer(offerId);
        if (offer.getStatus() != OfferStatus.PUBLISHED || !Objects.equals(student.getFiliere(), offer.getFiliere())) {
            throw new AccessDeniedException("Cette offre n'est pas accessible pour votre filière.");
        }
        if (coverLetter == null || coverLetter.isBlank()) {
            throw new IllegalArgumentException("La lettre de motivation est obligatoire.");
        }
        if (coverLetter.length() > 5000) {
            throw new IllegalArgumentException("La lettre de motivation ne peut pas dépasser 5 000 caractères.");
        }
        if (applications.existsByStudentUsernameAndOfferId(username, offerId)) {
            throw new IllegalStateException("Vous avez déjà candidaté à cette offre.");
        }
        if (applications.countByStudentUsernameAndStatusIn(username, ACTIVE_APPLICATIONS) >= 5) {
            throw new IllegalStateException("Vous avez atteint la limite de 5 candidatures actives.");
        }
        InternshipApplication application = applications.save(new InternshipApplication(student, offer, coverLetter.trim()));
        record("APPLICATION", application.getId(), null, ApplicationStatus.SUBMITTED.name(), student);
        return application;
    }

    public void updateApplicationStatus(String username, Long applicationId, ApplicationStatus nextStatus) {
        UserAccount tutor = requireRole(username, Role.TUTOR);
        InternshipApplication application = getApplication(applicationId);
        if (!Objects.equals(application.getOffer().getTutor().getId(), tutor.getId())) {
            throw new AccessDeniedException("Cette candidature ne concerne pas votre entreprise.");
        }
        ApplicationStatus current = application.getStatus();
        boolean valid = (current == ApplicationStatus.SUBMITTED && nextStatus == ApplicationStatus.UNDER_REVIEW)
                || (current == ApplicationStatus.UNDER_REVIEW
                && (nextStatus == ApplicationStatus.SELECTED || nextStatus == ApplicationStatus.REJECTED));
        if (!valid) {
            throw new IllegalStateException("Transition de candidature non autorisée.");
        }
        if (nextStatus == ApplicationStatus.SELECTED) {
            InternshipOffer offer = offers.findLockedById(application.getOffer().getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Offre introuvable."));
            long allocatedPositions = applications.countByOfferIdAndStatusIn(offer.getId(),
                    List.of(ApplicationStatus.SELECTED, ApplicationStatus.ACCEPTED));
            if (offer.getStatus() != OfferStatus.PUBLISHED || allocatedPositions >= offer.getPositions()) {
                throw new IllegalStateException("Tous les postes de cette offre sont déjà retenus ou attribués.");
            }
        }
        transitionApplication(application, nextStatus, tutor);
    }

    public void withdrawApplication(String username, Long applicationId) {
        UserAccount student = requireRole(username, Role.STUDENT);
        InternshipApplication application = getApplication(applicationId);
        requireStudent(student, application);
        if (application.getStatus() == ApplicationStatus.SELECTED || application.getStatus() == ApplicationStatus.ACCEPTED) {
            throw new IllegalStateException("Une candidature retenue ne peut pas être retirée.");
        }
        if (application.getStatus() == ApplicationStatus.WITHDRAWN) {
            throw new IllegalStateException("Cette candidature est déjà retirée.");
        }
        transitionApplication(application, ApplicationStatus.WITHDRAWN, student);
    }

    public void acceptApplication(String username, Long applicationId) {
        requireRole(username, Role.STUDENT);
        UserAccount student = users.findLockedByUsername(username)
                .orElseThrow(() -> new AccessDeniedException("Compte introuvable."));
        InternshipApplication application = getApplication(applicationId);
        requireStudent(student, application);
        InternshipOffer offer = offers.findLockedById(application.getOffer().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Offre introuvable."));
        if (application.getStatus() != ApplicationStatus.SELECTED) {
            throw new IllegalStateException("Seule une candidature retenue peut être acceptée.");
        }
        long occupied = applications.countByOfferIdAndStatus(offer.getId(), ApplicationStatus.ACCEPTED);
        if (occupied >= offer.getPositions()) {
            throw new IllegalStateException("Tous les postes de cette offre sont déjà attribués.");
        }
        for (InternshipApplication other : applications.findByStudentUsernameAndStatusIn(username, ACTIVE_APPLICATIONS)) {
            if (!Objects.equals(other.getId(), application.getId())) {
                transitionApplication(other, ApplicationStatus.WITHDRAWN, student);
            }
        }
        transitionApplication(application, ApplicationStatus.ACCEPTED, student);
        if (occupied + 1 == offer.getPositions()) {
            transitionOffer(offer, OfferStatus.PUBLISHED, OfferStatus.FILLED, student);
        }
    }

    @Transactional(readOnly = true)
    public List<StatusHistory> offerHistory(String username, Long offerId) {
        UserAccount account = account(username);
        InternshipOffer offer = getOffer(offerId);
        switch (account.getRole()) {
            case STUDENT -> {
                if (!Objects.equals(account.getFiliere(), offer.getFiliere())
                        || offer.getStatus() != OfferStatus.PUBLISHED && offer.getStatus() != OfferStatus.FILLED) {
                    throw new AccessDeniedException("Historique inaccessible.");
                }
            }
            case TUTOR -> ownedOffer(account, offerId);
            case PROGRAM_MANAGER -> requireFiliere(account, offer);
        }
        return history.findByEntityTypeAndEntityIdOrderByChangedAtAsc("OFFER", offerId);
    }

    @Transactional(readOnly = true)
    public List<StatusHistory> applicationHistory(String username, Long applicationId) {
        UserAccount account = account(username);
        InternshipApplication application = getApplication(applicationId);
        if (account.getRole() == Role.STUDENT) {
            requireStudent(account, application);
        } else if (account.getRole() == Role.TUTOR) {
            if (!Objects.equals(account.getId(), application.getOffer().getTutor().getId())) {
                throw new AccessDeniedException("Historique inaccessible.");
            }
        } else {
            if (!Objects.equals(account.getFiliere(), application.getOffer().getFiliere())) {
                throw new AccessDeniedException("Historique inaccessible.");
            }
        }
        return history.findByEntityTypeAndEntityIdOrderByChangedAtAsc("APPLICATION", applicationId);
    }

    private UserAccount requireRole(String username, Role expected) {
        UserAccount user = account(username);
        if (user.getRole() != expected) {
            throw new AccessDeniedException("Rôle non autorisé.");
        }
        return user;
    }

    private InternshipOffer getOffer(Long id) {
        return offers.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Offre introuvable."));
    }

    private InternshipOffer ownedOffer(UserAccount tutor, Long id) {
        InternshipOffer offer = getOffer(id);
        if (!Objects.equals(offer.getTutor().getId(), tutor.getId())) {
            throw new AccessDeniedException("Cette offre ne concerne pas votre entreprise.");
        }
        return offer;
    }

    private InternshipApplication getApplication(Long id) {
        return applications.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidature introuvable."));
    }

    private void requireFiliere(UserAccount manager, InternshipOffer offer) {
        if (!Objects.equals(manager.getFiliere(), offer.getFiliere())) {
            throw new AccessDeniedException("Cette offre ne concerne pas votre filière.");
        }
    }

    private void requireStudent(UserAccount student, InternshipApplication application) {
        if (!Objects.equals(student.getId(), application.getStudent().getId())) {
            throw new AccessDeniedException("Cette candidature ne vous appartient pas.");
        }
    }

    private void transitionOffer(InternshipOffer offer, OfferStatus expected, OfferStatus next, UserAccount actor) {
        if (offer.getStatus() != expected) {
            throw new IllegalStateException("Transition d'offre non autorisée.");
        }
        offer.setStatus(next);
        record("OFFER", offer.getId(), expected.name(), next.name(), actor);
    }

    private void transitionApplication(InternshipApplication application, ApplicationStatus next, UserAccount actor) {
        ApplicationStatus previous = application.getStatus();
        application.setStatus(next);
        record("APPLICATION", application.getId(), previous.name(), next.name(), actor);
    }

    private void record(String type, Long entityId, String previous, String next, UserAccount actor) {
        history.save(new StatusHistory(type, entityId, previous, next, actor));
    }

    private void validateOffer(OfferDetails details) {
        if (details == null || details.title() == null || details.title().isBlank()
                || details.description() == null || details.description().isBlank()
                || details.filiere() == null || details.filiere().isBlank()
                || details.location() == null || details.location().isBlank()
                || details.title().length() > 160 || details.description().length() > 4000
                || details.filiere().length() > 100 || details.location().length() > 120
                || details.durationWeeks() < 1 || details.durationWeeks() > 104
                || details.positions() < 1 || details.positions() > 100) {
            throw new IllegalArgumentException("Les champs de l'offre sont invalides.");
        }
        if (users.findByRoleAndFiliere(Role.PROGRAM_MANAGER, details.filiere().trim()).isEmpty()) {
            throw new IllegalArgumentException("Aucun responsable n'est rattaché à cette filière.");
        }
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean contains(String value, String query) {
        return value.toLowerCase(Locale.ROOT).contains(query);
    }

    public record OfferDetails(String title, String description, String filiere, int durationWeeks, String location, int positions) {}
    public record Dashboard(List<InternshipOffer> offers, Map<OfferStatus, Long> offersByStatus,
                            long applicationCount, long studentCount, long placedCount, double placementRate) {}
}
