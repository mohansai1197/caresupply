package com.caresupply;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name="audit_events")
public class AuditEvent extends BaseEntity {
    @Column(nullable=false, length=60) public String actor;
    @Column(nullable=false, length=60) public String action;
    @Column(nullable=false, length=60) public String target;
    @Column(nullable=false, length=1000) public String detail;
    @Column(nullable=false) public Instant occurredAt = Instant.now();
}
