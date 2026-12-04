package tn.fst.shared.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.Set;

/** Body of POST/PUT /events; participants and resources are referenced by ID. */
public record EventRequest(
    @NotBlank @Size(max = 255) String description,
    @NotNull LocalDate dateDebut,
    @NotNull LocalDate dateFin,
    @NotNull Set<@NotNull @Positive Long> participantIds,
    @NotNull Set<@NotBlank String> logisticsIds) {}
