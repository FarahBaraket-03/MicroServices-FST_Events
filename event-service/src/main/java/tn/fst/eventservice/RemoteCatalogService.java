package tn.fst.eventservice;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.stereotype.Service;
import tn.fst.shared.dto.*;

@Service
public class RemoteCatalogService {
  /** Last payload that passed validation, kept for the fallback. */
  record Snapshot<T>(List<T> data, Instant at) {}

  static final Duration MAX_STALE_AGE = Duration.ofMinutes(2);

  private final ParticipantClient participants;
  private final LogisticsClient logistics;
  private final MeterRegistry metrics;
  private final AtomicReference<Snapshot<ParticipantResponse>> lastParticipants =
      new AtomicReference<>();
  private final AtomicReference<Snapshot<LogisticsResponse>> lastLogistics =
      new AtomicReference<>();

  public RemoteCatalogService(
      ParticipantClient participants, LogisticsClient logistics, MeterRegistry metrics) {
    this.participants = participants;
    this.logistics = logistics;
    this.metrics = metrics;
  }

  // Retry is outside CircuitBreaker; each HTTP attempt is counted by the breaker.
  // Only the outer Retry owns fallback: failed attempts must reach both policies.
  @Retry(name = "participantRead", fallbackMethod = "participantFallback")
  @CircuitBreaker(name = "participantRead")
  public RemoteResult<ParticipantResponse> participants() {
    try {
      List<ParticipantResponse> rows = participants.all();
      if (rows == null
          || rows.stream()
              .anyMatch(
                  p ->
                      p == null
                          || p.idPart() == null
                          || p.nom() == null
                          || p.nom().isBlank()
                          || p.prenom() == null
                          || p.tache() == null))
        throw new RemoteDependencyException("Invalid participant payload");
      lastParticipants.set(new Snapshot<>(List.copyOf(rows), Instant.now()));
      return RemoteResult.ok(rows);
    } catch (FeignException e) {
      throw new RemoteDependencyException("Participant HTTP call failed", e);
    }
  }

  @Retry(name = "logisticsRead", fallbackMethod = "logisticsFallback")
  @CircuitBreaker(name = "logisticsRead")
  public RemoteResult<LogisticsResponse> logistics() {
    try {
      List<LogisticsResponse> rows = logistics.all();
      if (rows == null
          || rows.stream()
              .anyMatch(
                  l ->
                      l == null
                          || l.idLog() == null
                          || l.idLog().isBlank()
                          || l.description() == null
                          || l.prixUnit() == null
                          || l.prixUnit().signum() < 0
                          || l.quantite() < 1))
        throw new RemoteDependencyException("Invalid logistics payload");
      lastLogistics.set(new Snapshot<>(List.copyOf(rows), Instant.now()));
      return RemoteResult.ok(rows);
    } catch (FeignException e) {
      throw new RemoteDependencyException("Logistics HTTP call failed", e);
    }
  }

  public RemoteResult<ParticipantResponse> participantFallback(Throwable error) {
    countFallback("participant-service", error);
    return fromCache(lastParticipants.get(), "participant-service", Instant.now());
  }

  public RemoteResult<LogisticsResponse> logisticsFallback(Throwable error) {
    countFallback("logistics-service", error);
    return fromCache(lastLogistics.get(), "logistics-service", Instant.now());
  }

  private void countFallback(String dependency, Throwable error) {
    metrics
        .counter(
            "events.fallback", "dependency", dependency, "reason", error.getClass().getSimpleName())
        .increment();
  }

  /**
   * Decides what the fallback returns when the dependency fails: the last valid snapshot marked
   * stale, or no data at all. Callers flag both outcomes as degraded.
   */
  static <T> RemoteResult<T> fromCache(Snapshot<T> last, String dependency, Instant now) {
    if (last == null) return RemoteResult.unavailable(dependency);
    Duration age = Duration.between(last.at(), now);
    // Past this age the copy may hide real changes (deleted or released resources).
    if (age.compareTo(MAX_STALE_AGE) > 0) return RemoteResult.unavailable(dependency);
    return RemoteResult.stale(last.data(), dependency, age);
  }
}
