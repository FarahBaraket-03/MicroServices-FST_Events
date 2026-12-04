package tn.fst.eventservice;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import tn.fst.shared.dto.*;

class EventControllerTest {
  EventService service = mock(EventService.class);
  EventController api = new EventController(service);
  LocalDate day = LocalDate.of(2027, 1, 1);
  EventRequest in = new EventRequest("Conf", day, day, Set.of(), Set.of());
  EventResponse out = new EventResponse(1L, "Conf", day, day, Set.of(), Set.of(), null);

  @Test
  void delegatesCrudToService() {
    when(service.all()).thenReturn(List.of(out));
    when(service.get(1L)).thenReturn(out);
    when(service.create(in)).thenReturn(out);
    when(service.update(1L, in)).thenReturn(out);
    assertEquals(List.of(out), api.all());
    assertEquals(out, api.get(1L));
    assertEquals(out, api.create(in));
    assertEquals(out, api.update(1L, in));
    api.delete(1L);
    verify(service).delete(1L);
  }

  @Test
  void delegatesStatistics() {
    var global = new GlobalStatsResponse(1, 1, 1L, 1L, 1L, null, false, List.of());
    when(service.summary()).thenReturn(global);
    when(service.stats(day, day)).thenReturn(List.of());
    assertEquals(global, api.summary());
    assertEquals(List.of(), api.stats(day, day));
    api.one(1L);
    verify(service).stats(1L);
  }

  @Test
  void rateLimiterFallbacksAnswer429() {
    for (Runnable call :
        List.<Runnable>of(
            () -> api.limitedStats(null, null, null),
            () -> api.limitedOne(1L, null),
            () -> api.limitedSummary(null))) {
      var e = assertThrows(ResponseStatusException.class, call::run);
      assertEquals(429, e.getStatusCode().value());
    }
  }
}
