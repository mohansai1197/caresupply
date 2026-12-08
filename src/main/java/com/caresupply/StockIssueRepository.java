package com.caresupply;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface StockIssueRepository extends JpaRepository<StockIssue, Long> {
    java.util.List<StockIssue> findByRequestIdOrderByIdDesc(Long requestId);
}
