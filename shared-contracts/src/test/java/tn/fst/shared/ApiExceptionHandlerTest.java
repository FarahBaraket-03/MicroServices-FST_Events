package tn.fst.shared;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;

class ApiExceptionHandlerTest {
  ApiExceptionHandler handler = new ApiExceptionHandler();

  @Test
  void keepsStatusAndReason() {
    var r = handler.status(new ResponseStatusException(HttpStatus.CONFLICT, "busy"));
    assertEquals(409, r.getStatusCode().value());
    assertEquals("busy", r.getBody().getDetail());
  }

  @Test
  void defaultsMissingReason() {
    var r = handler.status(new ResponseStatusException(HttpStatus.NOT_FOUND));
    assertEquals("Request failed", r.getBody().getDetail());
  }

  @Test
  void joinsDistinctFieldErrors() {
    var binding = new BeanPropertyBindingResult(new Object(), "input");
    binding.addError(new FieldError("input", "nom", "must not be blank"));
    binding.addError(new FieldError("input", "nom", "must not be blank"));
    binding.addError(new FieldError("input", "tache", "must not be null"));
    var r = handler.validation(new MethodArgumentNotValidException(null, binding));
    assertEquals(400, r.getStatusCode().value());
    assertEquals("nom: must not be blank; tache: must not be null", r.getBody().getDetail());
  }

  @Test
  void mapsIllegalArgumentToBadRequest() {
    var r = handler.invalid(new IllegalArgumentException("Price cannot be negative"));
    assertEquals(400, r.getStatusCode().value());
    assertEquals("Price cannot be negative", r.getBody().getDetail());
  }
}
