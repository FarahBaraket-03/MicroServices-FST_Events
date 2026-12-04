package tn.fst.logisticsservice;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;

class DemoFaultFilterTest {
  DemoFaultFilter filter = new DemoFaultFilter();

  MockHttpServletResponse call(String method, String uri, String mode, MockFilterChain chain)
      throws Exception {
    var req = new MockHttpServletRequest(method, uri);
    if (mode != null) req.setParameter("mode", mode);
    var res = new MockHttpServletResponse();
    filter.doFilter(req, res, chain);
    return res;
  }

  @Test
  void injectsFaultsOnlyOnLogisticsReads() throws Exception {
    assertEquals(400, call("POST", "/demo/fault", "boom", null).getStatus());
    call("POST", "/demo/fault", "error", null);
    assertEquals(503, call("GET", "/logistics/queries", null, new MockFilterChain()).getStatus());
    call("POST", "/demo/fault", "invalid", null);
    assertEquals(
        "[{\"invalid\":true}]",
        call("GET", "/logistics/queries", null, new MockFilterChain()).getContentAsString());
    var chain = new MockFilterChain();
    call("POST", "/logistics/commands", null, chain);
    assertNotNull(chain.getRequest());
    assertEquals("{\"mode\":\"invalid\"}", call("GET", "/demo/fault", null, null).getContentAsString());
  }
}
