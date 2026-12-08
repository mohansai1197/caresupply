package com.caresupply;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name="comparison_runs")
public class ComparisonRun extends BaseEntity {
    @ManyToOne(optional=false) public SupplyRequest request;
    @Column(nullable=false, length=60) public String actor;
    @Column(nullable=false, length=40) public String mode;
    @Column(nullable=false, length=120) public String modelName;
    @Lob @Column(nullable=false, columnDefinition="LONGTEXT") public String evidenceJson;
    @Lob @Column(nullable=false, columnDefinition="LONGTEXT") public String explanationJson;
    @Column(nullable=false) public Instant createdAt = Instant.now();
}
