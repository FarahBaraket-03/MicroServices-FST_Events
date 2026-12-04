package tn.fst.eventservice;

import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.annotation.Observed;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.fst.shared.dto.*;

@Service
public class EventService {
  private final EventRepository repository;
  private final RemoteCatalogService remote;

  private final BookingNotices notices;
  private final MeterRegistry metrics;

  public EventService(
      EventRepository repository,
      RemoteCatalogService remote,
      BookingNotices notices,
      MeterRegistry metrics) {
    this.notices = notices;
    this.metrics = metrics;
    this.repository = repository;
    this.remote = remote;
  }

  public List<EventResponse> all() {
    return repository.findAll().stream().map(EventMapper::toResponse).toList();
  }

  public EventResponse get(Long id) {
    return EventMapper.toResponse(find(id));
  }

  @Transactional(isolation = Isolation.READ_COMMITTED)
  public EventResponse create(EventRequest input) {
    validate(input);
    checkAvailability(input, null);
    EventEntity e = new EventEntity();
    EventMapper.apply(input, e);
    repository.save(e);
    for (String resource : e.logisticsIds) notices.save(new BookingNotice(e, resource, true));
    metrics.counter("events.created").increment();
    return EventMapper.toResponse(e);
  }

  @Transactional(isolation = Isolation.READ_COMMITTED)
  public EventResponse update(Long id, EventRequest input) {
    EventEntity e = find(id);
    validate(input);
    checkAvailability(input, id);
    Set<String> old = Set.copyOf(e.logisticsIds);
    boolean datesChanged = !e.dateDebut.equals(input.dateDebut()) || !e.dateFin.equals(input.dateFin());
    for (String resource : old)
      if (!input.logisticsIds().contains(resource) || datesChanged)
        notices.save(new BookingNotice(e, resource, false));
    EventMapper.apply(input, e);
    for (String resource : e.logisticsIds)
      if (!old.contains(resource) || datesChanged)
        notices.save(new BookingNotice(e, resource, true));
    e.cout = null;
    e.costUpdatedAt = null;
    return EventMapper.toResponse(repository.save(e));
  }

  @Transactional
  public void delete(Long id) {
    var event = find(id);
    for (String resource : event.logisticsIds) notices.save(new BookingNotice(event, resource, false));
    repository.delete(event);
  }

  private EventEntity find(Long id) {
    return repository
        .findById(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
  }

  private void checkAvailability(EventRequest input, Long currentEvent) {
    if (input.logisticsIds().isEmpty()) return;
    // A stable lock per resource also protects the first booking. Ordering prevents
    // competing multi-resource requests from taking these locks in opposite order.
    for (String id : new TreeSet<>(input.logisticsIds())) {
      repository.lockBookingResource(id);
    }
    if (repository.overlappingBookings(
            input.logisticsIds(), input.dateDebut(), input.dateFin(), currentEvent) > 0) {
      throw new ResponseStatusException(HttpStatus.CONFLICT,
          "Une ressource logistique est déjà affectée à un événement sur cette période.");
    }
  }

  private void validate(EventRequest input) {
    if (input.dateFin().isBefore(input.dateDebut()))
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End date precedes start date");
    if (!input.participantIds().isEmpty()) {
      var p = remote.participants();
      if (p.degraded())
        throw new ResponseStatusException(
            HttpStatus.SERVICE_UNAVAILABLE, "Cannot validate participant references");
      Set<Long> ids = new HashSet<>();
      p.data().forEach(x -> ids.add(x.idPart()));
      if (!ids.containsAll(input.participantIds()))
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown participant reference");
    }
    if (!input.logisticsIds().isEmpty()) {
      var l = remote.logistics();
      if (l.degraded())
        throw new ResponseStatusException(
            HttpStatus.SERVICE_UNAVAILABLE, "Cannot validate logistics references");
      Set<String> ids = new HashSet<>();
      l.data().forEach(x -> ids.add(x.idLog()));
      if (!ids.containsAll(input.logisticsIds()))
        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST, "Unknown logistics reference or projection pending");
    }
  }

  @Observed(name = "events.stats", contextualName = "event-stats-list")
  public List<EventStatsResponse> stats(LocalDate from, LocalDate to) {
    if (from != null && to != null && from.isAfter(to))
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid date interval");
    var p = remote.participants();
    var l = remote.logistics();
    countDegraded(p, l);
    return repository.findAll().stream()
        .filter(
            e ->
                (from == null || !e.dateDebut.isBefore(from))
                    && (to == null || !e.dateDebut.isAfter(to)))
        .sorted(Comparator.comparing(e -> e.dateDebut))
        .map(e -> build(e, p, l))
        .toList();
  }

  @Observed(name = "events.stats", contextualName = "event-stats-one")
  public EventStatsResponse stats(Long id) {
    var e = find(id);
    var p = remote.participants();
    var l = remote.logistics();
    countDegraded(p, l);
    return build(e, p, l);
  }

  @Observed(name = "events.stats", contextualName = "event-stats-summary")
  public GlobalStatsResponse summary() {
    var p = remote.participants();
    var l = remote.logistics();
    countDegraded(p, l);
    var events = repository.findAll();
    return new GlobalStatsResponse(
        events.size(),
        events.stream().filter(e -> !e.dateDebut.isBefore(LocalDate.now())).count(),
        p.available() ? (long) p.data().size() : null,
        l.available() ? (long) l.data().size() : null,
        l.available() ? l.data().stream().filter(LogisticsResponse::reserve).count() : null,
        l.available() ? sum(l.data()) : null,
        p.degraded() || l.degraded(),
        warnings(p, l));
  }

  private EventStatsResponse build(
      EventEntity e, RemoteResult<ParticipantResponse> p, RemoteResult<LogisticsResponse> l) {
    var selectedP = p.data().stream().filter(x -> e.participantIds.contains(x.idPart())).toList();
    var selectedL = l.data().stream().filter(x -> e.logisticsIds.contains(x.idLog())).toList();
    boolean pValid = p.available() && selectedP.size() == e.participantIds.size();
    boolean lValid = l.available() && selectedL.size() == e.logisticsIds.size();
    var warning = warnings(p, l);
    if (p.available() && !pValid) warning.add("Some participant references no longer exist");
    if (l.available() && !lValid)
      warning.add("Some logistics references no longer exist or projection is pending");
    Map<Tache, Long> tasks = new EnumMap<>(Tache.class);
    for (Tache t : Tache.values())
      tasks.put(t, selectedP.stream().filter(x -> x.tache() == t).count());
    return new EventStatsResponse(
        e.id,
        e.description,
        e.dateDebut,
        e.dateFin,
        ChronoUnit.DAYS.between(e.dateDebut, e.dateFin) + 1,
        pValid ? selectedP.size() : null,
        pValid ? tasks : null,
        lValid ? selectedL.size() : null,
        lValid ? (int) selectedL.stream().filter(LogisticsResponse::reserve).count() : null,
        lValid ? sum(selectedL) : null,
        !pValid || !lValid || p.stale() || l.stale(),
        warning);
  }

  private static BigDecimal sum(List<LogisticsResponse> rows) {
    return rows.stream()
        .filter(LogisticsResponse::reserve)
        .map(x -> x.prixUnit().multiply(BigDecimal.valueOf(x.quantite())))
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  private static List<String> warnings(RemoteResult<?>... results) {
    List<String> w = new ArrayList<>();
    for (var r : results) if (r.degraded()) w.add(r.warning());
    return w;
  }

  private void countDegraded(
      RemoteResult<ParticipantResponse> p, RemoteResult<LogisticsResponse> l) {
    if (p.degraded())
      metrics.counter("events.stats.degraded", "dependency", "participant-service").increment();
    if (l.degraded())
      metrics.counter("events.stats.degraded", "dependency", "logistics-service").increment();
  }

  // A degraded dependency never overwrites a valid persisted cost with zero.
  public void refreshCosts() {
    var rows = remote.logistics();
    // A stale snapshot is not fresh enough to persist as the event cost.
    if (rows.degraded()) return;
    for (var e : repository.findAll()) {
      var selected = rows.data().stream().filter(l -> e.logisticsIds.contains(l.idLog())).toList();
      if (selected.size() != e.logisticsIds.size()) continue;
      e.cout = sum(selected);
      e.costUpdatedAt = Instant.now();
      repository.save(e);
    }
  }
}
