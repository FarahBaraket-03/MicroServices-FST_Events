package tn.fst.logisticsservice;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LogisticsReadRepository extends JpaRepository<LogisticsReadModel, String> {
  long countByReserveTrue();
}
