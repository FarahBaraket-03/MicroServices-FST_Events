package tn.fst.logisticsservice;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class LogisticsMetricsTest {
  @Test
  void countsEventsByTypeAndGaugesReservedResources() {
    var registry = new SimpleMeterRegistry();
    var repository = mock(LogisticsReadRepository.class);
    when(repository.countByReserveTrue()).thenReturn(3L);
    var metrics = new LogisticsMetrics(registry, repository);

    metrics.on(new LogisticsMessages.Created("a", "Chairs", true, BigDecimal.ONE, 4));
    metrics.on(new LogisticsMessages.Reserved("a", false));
    metrics.on(new LogisticsMessages.Reserved("a", true));

    assertEquals(1, registry.counter("logistics.events", "type", "Created").count());
    assertEquals(2, registry.counter("logistics.events", "type", "Reserved").count());
    assertEquals(3, registry.get("logistics.reserved").gauge().value());
  }
}
