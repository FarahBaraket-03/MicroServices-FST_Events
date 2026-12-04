package tn.fst.apigateway;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

class GatewayCorsConfigurationTest {
  @Test
  void allowsOnlyTheAngularDevOrigin() {
    var filter = new GatewayCorsConfiguration().corsWebFilter();
    var allowed = preflight("http://localhost:4200");
    filter.filter(allowed, e -> reactor.core.publisher.Mono.empty()).block();
    assertEquals(
        "http://localhost:4200",
        allowed.getResponse().getHeaders().getAccessControlAllowOrigin());
    var denied = preflight("http://evil.example");
    filter.filter(denied, e -> reactor.core.publisher.Mono.empty()).block();
    assertNull(denied.getResponse().getHeaders().getAccessControlAllowOrigin());
  }

  static MockServerWebExchange preflight(String origin) {
    return MockServerWebExchange.from(
        MockServerHttpRequest.options("http://localhost:8090/api/events")
            .header(HttpHeaders.ORIGIN, origin)
            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"));
  }
}
