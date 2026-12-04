package tn.fst.participantservice;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import tn.fst.shared.dto.*;

class ParticipantMapperTest {
  @Test
  void trimsInputAndMapsBack() {
    var p = new Participant();
    p.id = 7L;
    ParticipantMapper.apply(new ParticipantRequest("  Ben Ali ", " Sara", Tache.SERVEUR), p);
    assertEquals(
        new ParticipantResponse(7L, "Ben Ali", "Sara", Tache.SERVEUR),
        ParticipantMapper.toResponse(p));
  }
}
