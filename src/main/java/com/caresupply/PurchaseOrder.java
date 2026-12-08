package com.caresupply;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name="purchase_orders")
public class PurchaseOrder extends BaseEntity {
    @OneToOne(optional=false) @JoinColumn(unique=true) public SupplyRequest request;
    @ManyToOne(optional=false) public Quotation quotation;
    @ManyToOne(optional=false) public Supplier supplier;
    @ManyToOne(optional=false) public Item item;
    @ManyToOne(optional=false) public AppUser buyer;
    public int quantity;
    public int acceptedQuantity;
    public int rejectedQuantity;
    @Column(nullable=false, precision=14, scale=2) public BigDecimal unitPrice;
    @Column(nullable=false) public LocalDate promisedDate;
    public LocalDate completedOn;
    @Column(nullable=false, length=500) public String selectionReason;
    @Column(nullable=false) public Instant createdAt = Instant.now();
    public int outstanding() { return quantity - acceptedQuantity; }
    public BigDecimal total() { return unitPrice.multiply(BigDecimal.valueOf(quantity)); }
}
