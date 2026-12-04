package tn.fst.eventservice;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tn.fst.shared.dto.*;

class EventMapperTest {
  @Test
  void appliesRequestAndMapsResponse() {
    var day = LocalDate.of(2027, 3, 1);
    var e = new EventEntity();
    e.id = 4L;
    EventMapper.apply(new EventRequest("  Gala ", day, day.plusDays(2), Set.of(1L), Set.of("a")), e);
    var r = EventMapper.toResponse(e);
    assertEquals(new EventResponse(4L, "Gala", day, day.plusDays(2), Set.of(1L), Set.of("a"), null), r);
    e.participantIds.add(2L);
    assertEquals(Set.of(1L), r.participantIds(), "response must not share the entity's set");
  }
}
