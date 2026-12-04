package tn.fst.logisticsservice;

import tn.fst.shared.dto.LogisticsResponse;

/** Converts the CQRS read model into its HTTP DTO. */
final class LogisticsMapper {
  private LogisticsMapper() {}

  static LogisticsResponse toResponse(LogisticsReadModel row) {
    return new LogisticsResponse(row.id, row.description, row.reserve, row.prixUnit, row.quantite);
  }
}
