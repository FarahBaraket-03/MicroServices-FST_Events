package tn.fst.shared.dto;

import jakarta.validation.constraints.*;

/** Body of POST/PUT /participants. */
public record ParticipantRequest(
    @NotBlank @Size(max = 255) String nom,
    @NotBlank @Size(max = 255) String prenom,
    @NotNull Tache tache) {}
