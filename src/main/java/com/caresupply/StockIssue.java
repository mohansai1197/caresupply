package com.caresupply;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name="stock_issues")
public class StockIssue extends BaseEntity {
    @ManyToOne(optional=false) public SupplyRequest request;
    @ManyToOne(optional=false) public StockBatch batch;
    @ManyToOne(optional=false) public AppUser issuedBy;
    public int quantity;
    @Column(nullable=false) public Instant issuedAt = Instant.now();
}
