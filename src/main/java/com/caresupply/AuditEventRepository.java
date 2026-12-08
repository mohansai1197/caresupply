package com.caresupply;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {
    java.util.List<AuditEvent> findTop100ByOrderByIdDesc();
}
