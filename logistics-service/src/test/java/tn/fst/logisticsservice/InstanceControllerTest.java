package tn.fst.logisticsservice;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class InstanceControllerTest {
  @Test
  void reportsServiceAndInstanceForLoadBalancingDemo() {
    var env =
        new MockEnvironment()
            .withProperty("spring.application.name", "logistics-service")
            .withProperty("eureka.instance.instance-id", "logistics-service:2");
    var body = new InstanceController(env).instance();
    assertEquals("logistics-service:2", body.get("instance"));
    assertEquals("local", new InstanceController(new MockEnvironment()).instance().get("instance"));
  }
}
