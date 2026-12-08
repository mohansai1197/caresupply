package com.caresupply;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name="supply_requests")
public class SupplyRequest extends BaseEntity {
    @ManyToOne(optional=false) public Item item;
    @ManyToOne(optional=false) public AppUser requester;
    @ManyToOne public AppUser approver;
    public int quantity;
    public int issuedQuantity;
    @Column(nullable=false, length=100) public String department;
    @Column(nullable=false, length=500) public String reason;
    @Column(length=500) public String decisionReason;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) public Domain.RequestStatus status;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) public Domain.Urgency urgency;
    @Column(nullable=false) public LocalDate neededBy;
    @Column(nullable=false) public Instant createdAt = Instant.now();
    public int remaining() { return quantity - issuedQuantity; }
}
