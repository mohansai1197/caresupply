package com.caresupply;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface ComparisonRunRepository extends JpaRepository<ComparisonRun, Long> {
    java.util.Optional<ComparisonRun> findFirstByRequestIdOrderByIdDesc(Long requestId);
}
