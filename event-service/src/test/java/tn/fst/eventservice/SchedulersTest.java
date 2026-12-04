package tn.fst.eventservice;

import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import tn.fst.shared.dto.BookingChange;

class SchedulersTest {
  @Test
  void publisherDeletesANoticeOnlyAfterDelivery() {
    var notices = mock(BookingNotices.class);
    var logistics = mock(LogisticsClient.class);
    var event = new EventEntity();
    event.id = 3L;
    event.dateDebut = LocalDate.of(2027, 1, 1);
    event.dateFin = event.dateDebut;
    var notice = new BookingNotice(event, "a", true);
    notice.id = 9L;
    when(notices.findTop50ByOrderByIdAsc()).thenReturn(List.of(notice));
    new BookingPublisher(notices, logistics).deliver();
    var order = inOrder(logistics, notices);
    order.verify(logistics).recordBooking(any(BookingChange.class));
    order.verify(notices).deleteById(9L);
  }

  @Test
  void costJobRefreshesCosts() {
    var service = mock(EventService.class);
    new CostScheduler(service).run();
    verify(service).refreshCosts();
  }
}
