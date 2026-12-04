package tn.fst.eventservice;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import feign.FeignException;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import tn.fst.shared.dto.*;

class RemoteCatalogServiceTest {
  ParticipantClient p = mock(ParticipantClient.class);
  LogisticsClient l = mock(LogisticsClient.class);
  SimpleMeterRegistry registry = new SimpleMeterRegistry();
  RemoteCatalogService remote = new RemoteCatalogService(p, l, registry);

  @Test
  void rejectsSemanticallyCorruptHttp200Payload() {
    when(p.all()).thenReturn(List.of(new ParticipantResponse(null, "Test", "Ahmed", Tache.INVITE)));
    assertThrows(RemoteDependencyException.class, remote::participants);
  }

  @Test
  void rejectsNegativeLogisticsPriceAndNullBody() {
    when(l.all())
        .thenReturn(List.of(new LogisticsResponse("a", "Chairs", true, BigDecimal.valueOf(-1), 1)))
        .thenReturn(null);
    assertThrows(RemoteDependencyException.class, remote::logistics);
    assertThrows(RemoteDependencyException.class, remote::logistics);
  }

  @Test
  void wrapsFeignErrorsSoRetryAndBreakerRecordThem() {
    when(l.all()).thenThrow(mock(FeignException.class));
    assertThrows(RemoteDependencyException.class, remote::logistics);
  }

  @Test
  void returnsValidPayload() {
    var row = new LogisticsResponse("a", "Chairs", true, BigDecimal.ONE, 4);
    when(l.all()).thenReturn(List.of(row));
    var result = remote.logistics();
    assertTrue(result.available());
    assertFalse(result.degraded());
    assertEquals(List.of(row), result.data());
  }

  @Test
  void fallbackServesLastValidPayloadAsStale() {
    var row = new LogisticsResponse("a", "Chairs", true, BigDecimal.ONE, 4);
    when(l.all()).thenReturn(List.of(row));
    remote.logistics();
    var result = remote.logisticsFallback(new RemoteDependencyException("down"));
    assertTrue(result.available());
    assertTrue(result.stale());
    assertTrue(result.degraded());
    assertEquals(List.of(row), result.data());
  }

  @Test
  void cacheExpiresAndEmptyCacheIsUnavailable() {
    var now = java.time.Instant.parse("2027-01-01T10:00:00Z");
    var old = new RemoteCatalogService.Snapshot<>(List.of("x"), now.minus(RemoteCatalogService.MAX_STALE_AGE));
    assertTrue(RemoteCatalogService.fromCache(old, "dep", now).stale());
    assertFalse(RemoteCatalogService.fromCache(old, "dep", now.plusSeconds(1)).available());
    assertFalse(RemoteCatalogService.fromCache(null, "dep", now).available());
  }

  @Test
  void fallbackIsDegradedAndCountedPerDependencyAndReason() {
    assertTrue(remote.participantFallback(new RemoteDependencyException("x")).degraded());
    assertTrue(remote.logisticsFallback(new RemoteDependencyException("x")).degraded());
    remote.logisticsFallback(new IllegalStateException());
    assertEquals(
        1,
        registry
            .counter("events.fallback", "dependency", "logistics-service", "reason", "RemoteDependencyException")
            .count());
    assertEquals(
        1,
        registry
            .counter("events.fallback", "dependency", "logistics-service", "reason", "IllegalStateException")
            .count());
  }
}
