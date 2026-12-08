package com.caresupply;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name="deliveries")
public class Delivery extends BaseEntity {
    @ManyToOne(optional=false) public PurchaseOrder purchaseOrder;
    @ManyToOne(optional=false) public AppUser receivedBy;
    @Column(nullable=false, unique=true, length=60) public String submissionKey;
    public int accepted;
    public int rejected;
    @Column(nullable=false, length=80) public String batchNumber;
    @Column(nullable=false) public LocalDate expiresOn;
    @Column(nullable=false, length=500) public String inspectionNote;
    @Column(nullable=false) public Instant receivedAt = Instant.now();
}
