package tn.fst.eventservice;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import tn.fst.shared.dto.ParticipantResponse;

@FeignClient(name = "participant-service", url = "${app.clients.participant-url:}")
public interface ParticipantClient {
  @GetMapping("/participants")
  List<ParticipantResponse> all();
}
