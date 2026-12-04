package tn.fst.logisticsservice;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.messaging.responsetypes.ResponseType;
import org.axonframework.modelling.command.AggregateNotFoundException;
import org.axonframework.queryhandling.QueryGateway;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.function.Executable;
import org.springframework.web.server.ResponseStatusException;
import tn.fst.shared.dto.*;

/** HTTP status mapping of command outcomes and queries, with mocked Axon gateways. */
class LogisticsControllerTest {
  CommandGateway commands;
  QueryGateway queries;
  LogisticsController api;
  LogisticsResponse chairs = new LogisticsResponse("a", "Chairs", true, BigDecimal.TEN, 4);

  @BeforeEach
  void setup() {
    commands = mock(CommandGateway.class);
    queries = mock(QueryGateway.class);
    api = new LogisticsController(commands, queries);
  }

  void outcome(Object result) {
    when(commands.send(any())).thenReturn(CompletableFuture.completedFuture(result));
  }

  void failure(Throwable error) {
    when(commands.send(any())).thenReturn(CompletableFuture.failedFuture(error));
  }

  int status(Executable call) {
    return assertThrows(ResponseStatusException.class, call).getStatusCode().value();
  }

  @Test
  void acceptsCommandsWithReceipt() {
    outcome("DELETED");
    var in = new LogisticsRequest("Chairs", false, BigDecimal.ONE, 2);
    assertEquals("ACCEPTED", api.create(in).status());
    assertEquals("a", api.update("a", in).idLog());
    assertEquals("a", api.reserve("a", true).idLog());
    assertEquals("a", api.delete("a").idLog());
    verify(commands, times(4)).send(any());
  }

  @Test
  void refusedDeleteIsConflict() {
    outcome("RESERVED_DELETE_CONFLICT");
    assertEquals(409, status(() -> api.delete("a")));
  }

  @Test
  void mapsAxonFailuresToHttpStatus() {
    failure(new AggregateNotFoundException("a", "missing"));
    assertEquals(404, status(() -> api.delete("a")));
    setup();
    failure(new IllegalArgumentException("Price cannot be negative"));
    assertEquals(409, status(() -> api.reserve("a", true)));
    setup();
    failure(new IllegalStateException("database down"));
    assertEquals(503, status(() -> api.reserve("a", true)));
  }

  @Test
  @SuppressWarnings("unchecked")
  void queriesReadTheProjection() {
    doReturn(CompletableFuture.completedFuture(new LogisticsMessages.LogisticsList(List.of(chairs))))
        .when(queries)
        .query(any(LogisticsMessages.FindAll.class), any(ResponseType.class));
    doReturn(CompletableFuture.completedFuture(chairs), CompletableFuture.completedFuture(null))
        .when(queries)
        .query(any(LogisticsMessages.FindOne.class), any(ResponseType.class));
    assertEquals(List.of(chairs), api.all());
    assertEquals(chairs, api.get("a"));
    assertEquals(404, status(() -> api.get("b")));
  }
}
