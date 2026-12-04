package tn.fst.apigateway;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class FallbackControllerTest {
  @Test
  void answers503WithTheFailedService() {
    var r = new FallbackController().fallback("logistics-service");
    assertEquals(503, r.getStatusCode().value());
    assertEquals("logistics-service", r.getBody().getProperties().get("service"));
    assertTrue(r.getBody().getDetail().startsWith("logistics-service"));
  }
}
