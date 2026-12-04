package tn.fst.participantservice;

import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.fst.shared.dto.*;

@RestController
@RequestMapping("/participants")
public class ParticipantController {
  private final ParticipantRepository repository;

  public ParticipantController(ParticipantRepository repository) {
    this.repository = repository;
  }

  @GetMapping
  public List<ParticipantResponse> all(@RequestParam(required = false) Set<Long> ids) {
    return (ids == null ? repository.findAll() : repository.findAllById(ids))
        .stream().map(ParticipantMapper::toResponse).toList();
  }

  @GetMapping("/{id}")
  public ParticipantResponse get(@PathVariable Long id) {
    return ParticipantMapper.toResponse(find(id));
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public ParticipantResponse create(@Valid @RequestBody ParticipantRequest input) {
    Participant p = new Participant();
    ParticipantMapper.apply(input, p);
    return ParticipantMapper.toResponse(repository.save(p));
  }

  @PutMapping("/{id}")
  public ParticipantResponse update(@PathVariable Long id, @Valid @RequestBody ParticipantRequest input) {
    Participant p = find(id);
    ParticipantMapper.apply(input, p);
    return ParticipantMapper.toResponse(repository.save(p));
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable Long id) {
    repository.delete(find(id));
  }

  private Participant find(Long id) {
    return repository
        .findById(id)
        .orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participant not found"));
  }
}
