package tn.fst.eventservice;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.*;
import tn.fst.shared.dto.*;

class EventServiceTest {
  EventRepository repository;
  RemoteCatalogService remote;
  EventService service;
  EventEntity event;
  SimpleMeterRegistry registry;

  @BeforeEach
  void setup() {
    repository = mock(EventRepository.class);
    remote = mock(RemoteCatalogService.class);
    service = new EventService(repository, remote, mock(BookingNotices.class), registry = new SimpleMeterRegistry());
    event = new EventEntity();
    event.id = 1L;
    event.description = "Conference";
    event.dateDebut = LocalDate.of(2027, 1, 1);
    event.dateFin = event.dateDebut.plusDays(1);
    event.participantIds.add(1L);
    event.logisticsIds.add("a");
    when(repository.findById(1L)).thenReturn(Optional.of(event));
    when(repository.findAll()).thenReturn(List.of(event));
  }

  @Test
  void unavailableLogisticsProducesUnknownCost() {
    when(remote.participants())
        .thenReturn(
            RemoteResult.ok(List.of(new ParticipantResponse(1L, "Test", "Ahmed", Tache.ORGANISATEUR))));
    when(remote.logistics()).thenReturn(RemoteResult.unavailable("logistics"));
    var stats = service.stats(1L);
    assertTrue(stats.degraded());
    assertNull(stats.coutLogistiqueReservee());
    assertEquals(1, stats.nbParticipants());
  }

  @Test
  void calculatesExactReservedCost() {
    when(remote.participants())
        .thenReturn(
            RemoteResult.ok(List.of(new ParticipantResponse(1L, "Test", "Ahmed", Tache.ORGANISATEUR))));
    when(remote.logistics())
        .thenReturn(
            RemoteResult.ok(
                List.of(new LogisticsResponse("a", "Chairs", true, new BigDecimal("0.10"), 3))));
    var stats = service.stats(1L);
    assertFalse(stats.degraded());
    assertEquals(new BigDecimal("0.30"), stats.coutLogistiqueReservee());
  }

  @Test
  void missingReferenceIsDegraded() {
    when(remote.participants()).thenReturn(RemoteResult.ok(List.of()));
    when(remote.logistics()).thenReturn(RemoteResult.ok(List.of()));
    var stats = service.stats(1L);
    assertTrue(stats.degraded());
    assertNull(stats.coutLogistiqueReservee());
    assertNull(stats.nbParticipants());
  }

  @Test
  void failedDependencyDoesNotOverwritePreviousCost() {
    event.cout = new BigDecimal("123.45");
    when(remote.logistics()).thenReturn(RemoteResult.unavailable("logistics"));
    service.refreshCosts();
    verify(repository, never()).save(any());
    assertEquals(new BigDecimal("123.45"), event.cout);
  }

  @Test
  void rejectsInvalidDatesBeforeRemoteCalls() {
    assertThrows(
        org.springframework.web.server.ResponseStatusException.class,
        () ->
            service.create(
                new EventRequest(
                    "Conference",
                    LocalDate.of(2027, 2, 2),
                    LocalDate.of(2027, 2, 1),
                    Set.of(),
                    Set.of())));
    verifyNoInteractions(remote);
  }

  static final ParticipantResponse AHMED = new ParticipantResponse(1L, "Test", "Ahmed", Tache.ORGANISATEUR);
  static final LogisticsResponse CHAIRS = new LogisticsResponse("a", "Chairs", true, new BigDecimal("12.50"), 4);

  @Test
  void staleSnapshotKeepsValuesButFlagsDegradedAndCounts() {
    when(remote.participants()).thenReturn(RemoteResult.ok(List.of(AHMED)));
    when(remote.logistics())
        .thenReturn(RemoteResult.stale(List.of(CHAIRS), "logistics-service", java.time.Duration.ofSeconds(30)));
    var stats = service.stats(1L);
    assertTrue(stats.degraded());
    assertEquals(new BigDecimal("50.00"), stats.coutLogistiqueReservee());
    assertTrue(stats.warnings().get(0).contains("cached 30 s ago"));
    assertEquals(1, registry.counter("events.stats.degraded", "dependency", "logistics-service").count());
  }

  @Test
  void summaryAggregatesAllEvents() {
    when(remote.participants()).thenReturn(RemoteResult.ok(List.of(AHMED)));
    when(remote.logistics()).thenReturn(RemoteResult.ok(List.of(CHAIRS)));
    var summary = service.summary();
    assertEquals(1, summary.nbEvents());
    assertEquals(1L, summary.nbLogisticsReservees());
    assertEquals(new BigDecimal("50.00"), summary.coutTotalLogistiqueReservee());
    assertFalse(summary.degraded());
    when(remote.participants()).thenReturn(RemoteResult.unavailable("participant-service"));
    summary = service.summary();
    assertTrue(summary.degraded());
    assertNull(summary.nbParticipants());
    assertEquals(1, registry.counter("events.stats.degraded", "dependency", "participant-service").count());
  }

  @Test
  void statsListFiltersByStartDate() {
    when(remote.participants()).thenReturn(RemoteResult.ok(List.of(AHMED)));
    when(remote.logistics()).thenReturn(RemoteResult.ok(List.of(CHAIRS)));
    assertEquals(1, service.stats(event.dateDebut, event.dateDebut).size());
    assertEquals(0, service.stats(event.dateDebut.plusDays(1), null).size());
    assertThrows(
        org.springframework.web.server.ResponseStatusException.class,
        () -> service.stats(event.dateDebut.plusDays(1), event.dateDebut));
  }

  @Test
  void writesRefuseToValidateAgainstStaleOrMissingData() {
    when(remote.participants())
        .thenReturn(RemoteResult.stale(List.of(AHMED), "participant-service", java.time.Duration.ZERO));
    var day = LocalDate.of(2027, 2, 1);
    var e = assertThrows(
        org.springframework.web.server.ResponseStatusException.class,
        () -> service.create(new EventRequest("Conf", day, day, Set.of(1L), Set.of())));
    assertEquals(503, e.getStatusCode().value());
  }

  @Test
  void refreshPersistsFreshCost() {
    when(remote.logistics()).thenReturn(RemoteResult.ok(List.of(CHAIRS)));
    service.refreshCosts();
    assertEquals(new BigDecimal("50.00"), event.cout);
    verify(repository).save(event);
  }
}
