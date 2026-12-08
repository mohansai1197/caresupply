package com.caresupply;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name="invoices")
public class Invoice extends BaseEntity {
    @ManyToOne(optional=false) public PurchaseOrder purchaseOrder;
    @ManyToOne(optional=false) public Supplier supplier;
    @Column(nullable=false, length=80) public String reference;
    public int quantity;
    @Column(nullable=false, precision=14, scale=2) public BigDecimal unitPrice;
    @Column(nullable=false, precision=14, scale=2) public BigDecimal totalAmount;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) public Domain.InvoiceStatus status;
    @Column(nullable=false, length=1000) public String findings;
    @ManyToOne public AppUser approvedBy;
    @Column(nullable=false) public Instant createdAt = Instant.now();
}
