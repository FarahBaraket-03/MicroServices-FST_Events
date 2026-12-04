package tn.fst.logisticsservice;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

/**
 * Business metrics for the CQRS side: one counter per domain event type applied by the aggregate,
 * and a gauge of reserved resources read from the projection.
 */
@Component
@ProcessingGroup(LogisticsMetrics.GROUP)
public class LogisticsMetrics {
  // Subscribing (see ProjectionErrorConfiguration): counts live events only, never a replay.
  static final String GROUP = "logistics-metrics";

  private final MeterRegistry registry;

  public LogisticsMetrics(MeterRegistry registry, LogisticsReadRepository repository) {
    this.registry = registry;
    Gauge.builder("logistics.reserved", repository, LogisticsReadRepository::countByReserveTrue)
        .description("Logistics resources currently reserved (read model)")
        .register(registry);
  }

  @EventHandler
  public void on(Object event) {
    registry.counter("logistics.events", "type", event.getClass().getSimpleName()).increment();
  }
}
