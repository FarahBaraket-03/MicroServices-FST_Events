package tn.fst.apigateway;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

/**
 * Target of the Gateway CircuitBreaker filters when a whole service is down or its breaker is open.
 * The forward keeps the client's method, so reads and writes each get an explicit handler.
 */
@RestController
class FallbackController {
  @GetMapping("/fallback/{service}")
  ResponseEntity<ProblemDetail> readFallback(@PathVariable String service) {
    return unavailable(service);
  }

  @RequestMapping(
      value = "/fallback/{service}",
      method = {RequestMethod.POST, RequestMethod.PUT, RequestMethod.DELETE, RequestMethod.PATCH})
  ResponseEntity<ProblemDetail> writeFallback(@PathVariable String service) {
    return unavailable(service);
  }

  private static ResponseEntity<ProblemDetail> unavailable(String service) {
    ProblemDetail p =
        ProblemDetail.forStatusAndDetail(
            HttpStatus.SERVICE_UNAVAILABLE,
            service + " est momentanément indisponible. Réessayez dans quelques secondes.");
    p.setTitle("Service indisponible");
    p.setProperty("service", service);
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(p);
  }
}
