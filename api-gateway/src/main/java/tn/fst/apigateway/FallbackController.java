package tn.fst.apigateway;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Target of the Gateway CircuitBreaker filters when a whole service is down or its breaker is open. */
@RestController
class FallbackController {
  @RequestMapping("/fallback/{service}")
  ResponseEntity<ProblemDetail> fallback(@PathVariable String service) {
    ProblemDetail p =
        ProblemDetail.forStatusAndDetail(
            HttpStatus.SERVICE_UNAVAILABLE,
            service + " est momentanément indisponible. Réessayez dans quelques secondes.");
    p.setTitle("Service indisponible");
    p.setProperty("service", service);
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(p);
  }
}
