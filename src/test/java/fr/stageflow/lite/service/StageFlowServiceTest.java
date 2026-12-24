package fr.stageflow.lite.service;

import fr.stageflow.lite.domain.*;
import fr.stageflow.lite.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StageFlowServiceTest {
    @Mock UserAccountRepository users;
    @Mock InternshipOfferRepository offers;
    @Mock InternshipApplicationRepository applications;
    @Mock StatusHistoryRepository history;
    StageFlowService service;

    private UserAccount student;
    private UserAccount otherStudent;
    private UserAccount tutor;
    private UserAccount otherTutor;
    private UserAccount manager;
    private UserAccount otherManager;

    @BeforeEach
    void setUp() {
        service = new StageFlowService(users, offers, applications, history);
        student = new UserAccount("student", "hash", Role.STUDENT, "Étudiant", "Informatique", null);
        otherStudent = new UserAccount("otherStudent", "hash", Role.STUDENT, "Autre", "Génie industriel", null);
        tutor = new UserAccount("tutor", "hash", Role.TUTOR, "Tuteur", null, "Nova");
        otherTutor = new UserAccount("otherTutor", "hash", Role.TUTOR, "Autre tuteur", null, "Autre");
        manager = new UserAccount("manager", "hash", Role.PROGRAM_MANAGER, "Responsable", "Informatique", null);
        otherManager = new UserAccount("otherManager", "hash", Role.PROGRAM_MANAGER, "Autre responsable", "Génie industriel", null);
        ReflectionTestUtils.setField(student, "id", 1L);
        ReflectionTestUtils.setField(otherStudent, "id", 2L);
        ReflectionTestUtils.setField(tutor, "id", 3L);
        ReflectionTestUtils.setField(otherTutor, "id", 4L);
        ReflectionTestUtils.setField(manager, "id", 5L);
        ReflectionTestUtils.setField(otherManager, "id", 6L);
        when(users.findByUsername("student")).thenReturn(Optional.of(student));
        when(users.findByUsername("otherStudent")).thenReturn(Optional.of(otherStudent));
        when(users.findByUsername("tutor")).thenReturn(Optional.of(tutor));
        when(users.findByUsername("otherTutor")).thenReturn(Optional.of(otherTutor));
        when(users.findByUsername("manager")).thenReturn(Optional.of(manager));
        when(users.findByUsername("otherManager")).thenReturn(Optional.of(otherManager));
        lenient().when(users.findLockedByUsername("student")).thenReturn(Optional.of(student));
        lenient().when(users.findByRoleAndFiliere(Role.PROGRAM_MANAGER, "Informatique")).thenReturn(List.of(manager));
    }

    @Test
    void accountAndRoleGuardAreEnforced() {
        assertSame(student, service.account("student"));
        assertThrows(AccessDeniedException.class, () -> service.account("missing"));
        assertThrows(AccessDeniedException.class, () -> service.studentApplications("tutor"));
        when(offers.findByFiliereAndStatusOrderByIdDesc("Informatique", OfferStatus.PUBLISHED)).thenReturn(List.of());
        assertTrue(service.publishedOffers("student", null, null).isEmpty());
    }

    @Test
    void offerSearchFiltersByKeywordAndLocationWithoutCaseSensitivity() {
        InternshipOffer rabat = offer(tutor, "Développement Java", "Concevoir une API", "Informatique", 2, OfferStatus.PUBLISHED);
        InternshipOffer casa = offer(tutor, "Tests qualité", "Tester les parcours", "Informatique", 1, OfferStatus.PUBLISHED);
        when(offers.findByFiliereAndStatusOrderByIdDesc("Informatique", OfferStatus.PUBLISHED)).thenReturn(List.of(rabat, casa));

        assertEquals(List.of(rabat), service.publishedOffers("student", " JAVA ", "RABAT"));
        assertEquals(List.of(casa), service.publishedOffers("student", "qualité", null));
    }

    @Test
    void roleSpecificReadOperationsAndDashboardCalculateFiliereMetrics() {
        when(applications.findByStudentUsernameOrderByIdDesc("student")).thenReturn(List.of());
        when(offers.findByTutorUsernameOrderByIdDesc("tutor")).thenReturn(List.of());
        when(applications.findByOfferTutorUsernameOrderByIdDesc("tutor")).thenReturn(List.of());
        when(offers.findByFiliereOrderByIdDesc("Informatique")).thenReturn(List.of());
        when(users.findByRoleAndFiliere(Role.STUDENT, "Informatique")).thenReturn(List.of(student, student));
        when(applications.countByOfferFiliereAndStatus("Informatique", ApplicationStatus.ACCEPTED)).thenReturn(1L);
        when(applications.countByOfferFiliere("Informatique")).thenReturn(3L);

        assertTrue(service.studentApplications("student").isEmpty());
        assertTrue(service.tutorOffers("tutor").isEmpty());
        assertTrue(service.tutorApplications("tutor").isEmpty());
        assertTrue(service.managerOffers("manager").isEmpty());
        StageFlowService.Dashboard dashboard = service.dashboard("manager");
        assertEquals(50.0, dashboard.placementRate());
        assertEquals(3L, dashboard.applicationCount());
        assertEquals(1L, dashboard.placedCount());
        assertThrows(AccessDeniedException.class, () -> service.dashboard("student"));
    }

    @Test
    void tutorCreatesUpdatesAndSubmitsDraftOffers() {
        StageFlowService.OfferDetails details = details("Développeur", "Informatique");
        InternshipOffer created = offer(tutor, "Développeur", "Description", "Informatique", 1, OfferStatus.DRAFT);
        when(offers.save(any(InternshipOffer.class))).thenReturn(created);
        when(offers.findById(1L)).thenReturn(Optional.of(created));
        assertSame(created, service.createOffer("tutor", details));
        verify(history).save(any(StatusHistory.class));
        assertThrows(IllegalArgumentException.class, () -> service.createOffer("tutor",
                new StageFlowService.OfferDetails("", "Description", "Info", 4, "Rabat", 1)));
        assertThrows(IllegalArgumentException.class, () -> service.createOffer("tutor", details("Développeur", "Inconnue")));
        assertThrows(AccessDeniedException.class, () -> service.createOffer("student", details));

        service.updateOffer("tutor", 1L, details);
        created.setStatus(OfferStatus.SUBMITTED);
        assertThrows(IllegalStateException.class, () -> service.updateOffer("tutor", 1L, details));
        assertThrows(AccessDeniedException.class, () -> service.updateOffer("otherTutor", 1L, details));
        created.setStatus(OfferStatus.DRAFT);
        service.submitOffer("tutor", 1L);
        assertEquals(OfferStatus.SUBMITTED, created.getStatus());
        assertThrows(IllegalStateException.class, () -> service.submitOffer("tutor", 1L));
    }

    @Test
    void managerCanPublishOrRefuseOnlySubmittedOffersInOwnFiliere() {
        InternshipOffer submitted = offer(tutor, "Offre", "Description", "Informatique", 1, OfferStatus.SUBMITTED);
        when(offers.findById(1L)).thenReturn(Optional.of(submitted));
        service.publishOffer("manager", 1L);
        assertEquals(OfferStatus.PUBLISHED, submitted.getStatus());
        assertThrows(IllegalStateException.class, () -> service.publishOffer("manager", 1L));

        submitted.setStatus(OfferStatus.SUBMITTED);
        service.refuseOffer("manager", 1L, "Préciser les missions");
        assertEquals(OfferStatus.DRAFT, submitted.getStatus());
        assertEquals("Préciser les missions", submitted.getRefusalReason());
        submitted.setStatus(OfferStatus.SUBMITTED);
        assertThrows(IllegalArgumentException.class, () -> service.refuseOffer("manager", 1L, "  "));
        assertThrows(AccessDeniedException.class, () -> service.publishOffer("otherManager", 1L));
    }

    @Test
    void applicationsRequirePublishedSameTrackOfferAndActiveLimit() {
        InternshipOffer published = offer(tutor, "Offre", "Description", "Informatique", 1, OfferStatus.PUBLISHED);
        when(offers.findById(1L)).thenReturn(Optional.of(published));
        when(applications.existsByStudentUsernameAndOfferId("student", 1L)).thenReturn(false);
        when(applications.countByStudentUsernameAndStatusIn(eq("student"), anyList())).thenReturn(4L);
        when(applications.save(any(InternshipApplication.class))).thenAnswer(invocation -> invocation.getArgument(0));
        service.apply("student", 1L, "Ma motivation");
        verify(history).save(any(StatusHistory.class));

        when(applications.countByStudentUsernameAndStatusIn(eq("student"), anyList())).thenReturn(5L);
        assertThrows(IllegalStateException.class, () -> service.apply("student", 1L, "Motivation"));
        when(applications.countByStudentUsernameAndStatusIn(eq("student"), anyList())).thenReturn(0L);
        when(applications.existsByStudentUsernameAndOfferId("student", 1L)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.apply("student", 1L, "Motivation"));
        assertThrows(IllegalArgumentException.class, () -> service.apply("student", 1L, " "));
        assertThrows(AccessDeniedException.class, () -> service.apply("otherStudent", 1L, "Motivation"));
        published.setStatus(OfferStatus.DRAFT);
        assertThrows(AccessDeniedException.class, () -> service.apply("student", 1L, "Motivation"));
    }

    @Test
    void tutorMustFollowApplicationReviewFlowAndOwnTheApplication() {
        InternshipOffer offer = offer(tutor, "Offre", "Description", "Informatique", 1, OfferStatus.PUBLISHED);
        InternshipApplication application = application(student, offer, ApplicationStatus.SUBMITTED);
        when(applications.findById(7L)).thenReturn(Optional.of(application));
        when(offers.findLockedById(1L)).thenReturn(Optional.of(offer));
        service.updateApplicationStatus("tutor", 7L, ApplicationStatus.UNDER_REVIEW);
        assertEquals(ApplicationStatus.UNDER_REVIEW, application.getStatus());
        service.updateApplicationStatus("tutor", 7L, ApplicationStatus.SELECTED);
        assertEquals(ApplicationStatus.SELECTED, application.getStatus());
        assertThrows(IllegalStateException.class,
                () -> service.updateApplicationStatus("tutor", 7L, ApplicationStatus.REJECTED));
        application.setStatus(ApplicationStatus.UNDER_REVIEW);
        when(applications.countByOfferIdAndStatusIn(1L,
                List.of(ApplicationStatus.SELECTED, ApplicationStatus.ACCEPTED))).thenReturn(1L);
        assertThrows(IllegalStateException.class,
                () -> service.updateApplicationStatus("tutor", 7L, ApplicationStatus.SELECTED));
        assertThrows(AccessDeniedException.class,
                () -> service.updateApplicationStatus("otherTutor", 7L, ApplicationStatus.UNDER_REVIEW));
        assertThrows(AccessDeniedException.class,
                () -> service.updateApplicationStatus("student", 7L, ApplicationStatus.UNDER_REVIEW));
    }

    @Test
    void studentCanWithdrawOwnUnselectedApplicationOnly() {
        InternshipOffer offer = offer(tutor, "Offre", "Description", "Informatique", 1, OfferStatus.PUBLISHED);
        InternshipApplication application = application(student, offer, ApplicationStatus.SUBMITTED);
        when(applications.findById(7L)).thenReturn(Optional.of(application));
        service.withdrawApplication("student", 7L);
        assertEquals(ApplicationStatus.WITHDRAWN, application.getStatus());
        assertThrows(IllegalStateException.class, () -> service.withdrawApplication("student", 7L));
        application.setStatus(ApplicationStatus.SELECTED);
        assertThrows(IllegalStateException.class, () -> service.withdrawApplication("student", 7L));
        assertThrows(AccessDeniedException.class, () -> service.withdrawApplication("otherStudent", 7L));
        assertThrows(AccessDeniedException.class, () -> service.withdrawApplication("tutor", 7L));
    }

    @Test
    void acceptingSelectionWithdrawsOtherActiveApplicationsAndFillsLastPosition() {
        InternshipOffer offer = offer(tutor, "Offre retenue", "Description", "Informatique", 1, OfferStatus.PUBLISHED);
        InternshipApplication selected = application(student, offer, ApplicationStatus.SELECTED);
        InternshipApplication other = application(student, offer, ApplicationStatus.UNDER_REVIEW);
        ReflectionTestUtils.setField(other, "id", 8L);
        when(applications.findById(7L)).thenReturn(Optional.of(selected));
        when(offers.findLockedById(1L)).thenReturn(Optional.of(offer));
        when(applications.countByOfferIdAndStatus(1L, ApplicationStatus.ACCEPTED)).thenReturn(0L);
        when(applications.findByStudentUsernameAndStatusIn(eq("student"), anyList())).thenReturn(List.of(selected, other));
        service.acceptApplication("student", 7L);
        assertEquals(ApplicationStatus.ACCEPTED, selected.getStatus());
        assertEquals(ApplicationStatus.WITHDRAWN, other.getStatus());
        assertEquals(OfferStatus.FILLED, offer.getStatus());
        verify(history, atLeast(3)).save(any(StatusHistory.class));
    }

    @Test
    void acceptingRequiresSelectionAndAvailableCapacity() {
        InternshipOffer offer = offer(tutor, "Offre", "Description", "Informatique", 1, OfferStatus.PUBLISHED);
        InternshipApplication application = application(student, offer, ApplicationStatus.SUBMITTED);
        when(applications.findById(7L)).thenReturn(Optional.of(application));
        when(offers.findLockedById(1L)).thenReturn(Optional.of(offer));
        assertThrows(IllegalStateException.class, () -> service.acceptApplication("student", 7L));
        application.setStatus(ApplicationStatus.SELECTED);
        when(applications.countByOfferIdAndStatus(1L, ApplicationStatus.ACCEPTED)).thenReturn(1L);
        assertThrows(IllegalStateException.class, () -> service.acceptApplication("student", 7L));
        assertThrows(AccessDeniedException.class, () -> service.acceptApplication("otherStudent", 7L));
        when(offers.findLockedById(1L)).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> service.acceptApplication("student", 7L));
    }

    @Test
    void historyAccessIsScopedToTheRelevantUser() {
        InternshipOffer offer = offer(tutor, "Offre", "Description", "Informatique", 1, OfferStatus.PUBLISHED);
        InternshipApplication application = application(student, offer, ApplicationStatus.SUBMITTED);
        when(offers.findById(1L)).thenReturn(Optional.of(offer));
        when(applications.findById(7L)).thenReturn(Optional.of(application));
        when(history.findByEntityTypeAndEntityIdOrderByChangedAtAsc(anyString(), anyLong())).thenReturn(List.of());
        assertTrue(service.offerHistory("tutor", 1L).isEmpty());
        assertTrue(service.offerHistory("manager", 1L).isEmpty());
        assertTrue(service.offerHistory("student", 1L).isEmpty());
        assertTrue(service.applicationHistory("student", 7L).isEmpty());
        assertTrue(service.applicationHistory("tutor", 7L).isEmpty());
        assertTrue(service.applicationHistory("manager", 7L).isEmpty());
        assertThrows(AccessDeniedException.class, () -> service.offerHistory("otherTutor", 1L));
        assertThrows(AccessDeniedException.class, () -> service.offerHistory("otherManager", 1L));
        offer.setStatus(OfferStatus.DRAFT);
        assertThrows(AccessDeniedException.class, () -> service.offerHistory("student", 1L));
        assertThrows(AccessDeniedException.class, () -> service.applicationHistory("otherStudent", 7L));
    }

    private static InternshipOffer offer(UserAccount owner, String title, String description, String track,
                                         int positions, OfferStatus status) {
        InternshipOffer offer = new InternshipOffer(owner, title, description, track, 12, "Rabat", positions);
        ReflectionTestUtils.setField(offer, "id", 1L);
        offer.setStatus(status);
        return offer;
    }

    private static InternshipApplication application(UserAccount owner, InternshipOffer offer, ApplicationStatus status) {
        InternshipApplication application = new InternshipApplication(owner, offer, "Motivation");
        ReflectionTestUtils.setField(application, "id", 7L);
        application.setStatus(status);
        return application;
    }

    private static StageFlowService.OfferDetails details(String title, String track) {
        return new StageFlowService.OfferDetails(title, "Description", track, 12, "Rabat", 1);
    }
}
