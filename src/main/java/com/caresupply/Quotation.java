package com.caresupply;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name="quotations")
public class Quotation extends BaseEntity {
    @ManyToOne(optional=false) public SupplyRequest request;
    @ManyToOne(optional=false) public Supplier supplier;
    @Column(nullable=false, length=80) public String reference;
    public int quantity;
    @Column(nullable=false, precision=14, scale=2) public BigDecimal unitPrice;
    @Column(nullable=false) public LocalDate deliveryDate;
    @Column(nullable=false) public LocalDate validUntil;
    @Column(nullable=false, length=1000) public String terms;
    @Column(nullable=false) public Instant createdAt = Instant.now();
}
