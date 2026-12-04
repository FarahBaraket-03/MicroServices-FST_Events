package tn.fst.shared.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Body of the logistics create/update commands. */
public record LogisticsRequest(
    @NotBlank @Size(max = 255) String description,
    boolean reserve,
    @NotNull @DecimalMin("0.0") @Digits(integer = 10, fraction = 2) BigDecimal prixUnit,
    @Min(1) int quantite) {}
