package tn.fst.apigateway;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class FallbackControllerTest {
  FallbackController controller = new FallbackController();

  @Test
  void readsAndWritesBothAnswer503WithTheFailedService() {
    for (var r :
        java.util.List.of(
            controller.readFallback("logistics-service"),
            controller.writeFallback("logistics-service"))) {
      assertEquals(503, r.getStatusCode().value());
      assertEquals("logistics-service", r.getBody().getProperties().get("service"));
      assertTrue(r.getBody().getDetail().startsWith("logistics-service"));
    }
  }
}
