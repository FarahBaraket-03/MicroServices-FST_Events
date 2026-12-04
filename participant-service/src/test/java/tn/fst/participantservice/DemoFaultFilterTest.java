package tn.fst.participantservice;

import static org.junit.jupiter.api.Assertions.*;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;

class DemoFaultFilterTest {
  DemoFaultFilter filter = new DemoFaultFilter();

  MockHttpServletResponse call(String method, String uri, String mode, FilterChain chain)
      throws Exception {
    var req = new MockHttpServletRequest(method, uri);
    if (mode != null) req.setParameter("mode", mode);
    var res = new MockHttpServletResponse();
    filter.doFilter(req, res, chain);
    return res;
  }

  @Test
  void switchesAndReportsMode() throws Exception {
    assertEquals("{\"mode\":\"none\"}", call("GET", "/demo/fault", null, null).getContentAsString());
    assertEquals(
        "{\"mode\":\"error\"}", call("POST", "/demo/fault", "error", null).getContentAsString());
  }

  @Test
  void rejectsUnknownModeAndMethod() throws Exception {
    assertEquals(400, call("POST", "/demo/fault", "boom", null).getStatus());
    assertEquals(400, call("POST", "/demo/fault", null, null).getStatus());
    assertEquals(405, call("DELETE", "/demo/fault", null, null).getStatus());
  }

  @Test
  void injectsErrorAndInvalidPayloadOnReads() throws Exception {
    call("POST", "/demo/fault", "error", null);
    assertEquals(503, call("GET", "/participants", null, new MockFilterChain()).getStatus());
    call("POST", "/demo/fault", "invalid", null);
    assertEquals(
        "[{\"invalid\":true}]",
        call("GET", "/participants", null, new MockFilterChain()).getContentAsString());
  }

  @Test
  void passesThroughWritesAndNormalMode() throws Exception {
    call("POST", "/demo/fault", "error", null);
    var chain = new MockFilterChain();
    call("POST", "/participants", null, chain);
    assertNotNull(chain.getRequest());
    call("POST", "/demo/fault", "none", null);
    chain = new MockFilterChain();
    call("GET", "/participants", null, chain);
    assertNotNull(chain.getRequest());
  }
}
