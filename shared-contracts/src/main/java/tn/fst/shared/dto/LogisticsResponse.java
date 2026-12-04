package tn.fst.shared.dto;

import java.math.BigDecimal;

/** Logistics resource as read from the CQRS projection. */
public record LogisticsResponse(
    String idLog, String description, boolean reserve, BigDecimal prixUnit, int quantite) {}
