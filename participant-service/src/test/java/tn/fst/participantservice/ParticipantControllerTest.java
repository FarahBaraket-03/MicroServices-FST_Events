package tn.fst.participantservice;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.*;
import tn.fst.shared.dto.Tache;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(
    controllers = ParticipantController.class,
    properties = {
      "spring.config.location=optional:classpath:/test-application.yml",
      "spring.cloud.config.enabled=false",
      "eureka.client.enabled=false"
    })
class ParticipantControllerTest {
  @Autowired MockMvc mvc;
  @MockitoBean ParticipantRepository repository;

  @Test
  void rejectsBlankNames() throws Exception {
    mvc.perform(
            post("/participants")
                .contentType("application/json")
                .content("{\"nom\":\"\",\"prenom\":\"Ahmed\",\"tache\":\"INVITE\"}"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(repository);
  }

  @Test
  void returns404ForUnknownParticipant() throws Exception {
    when(repository.findById(99L)).thenReturn(Optional.empty());
    mvc.perform(get("/participants/99")).andExpect(status().isNotFound());
  }

  static Participant sara() {
    var p = new Participant();
    p.id = 1L;
    p.nom = "Ben Ali";
    p.prenom = "Sara";
    p.tache = Tache.INVITE;
    return p;
  }

  @Test
  void listsAllOrSelectedIds() throws Exception {
    when(repository.findAll()).thenReturn(List.of(sara()));
    when(repository.findAllById(Set.of(1L))).thenReturn(List.of(sara()));
    mvc.perform(get("/participants")).andExpect(jsonPath("$[0].idPart").value(1));
    mvc.perform(get("/participants").param("ids", "1"))
        .andExpect(jsonPath("$[0].prenom").value("Sara"));
  }

  @Test
  void createsUpdatesAndDeletes() throws Exception {
    when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
    when(repository.findById(1L)).thenReturn(Optional.of(sara()));
    String body = "{\"nom\":\" Trabelsi \",\"prenom\":\"Ali\",\"tache\":\"ANIMATEUR\"}";
    mvc.perform(post("/participants").contentType("application/json").content(body))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.nom").value("Trabelsi"));
    mvc.perform(put("/participants/1").contentType("application/json").content(body))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.idPart").value(1))
        .andExpect(jsonPath("$.tache").value("ANIMATEUR"));
    mvc.perform(delete("/participants/1")).andExpect(status().isNoContent());
    verify(repository).delete(any(Participant.class));
  }
}
