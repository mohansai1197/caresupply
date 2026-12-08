package com.caresupply;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name="stock_batches")
public class StockBatch extends BaseEntity {
    @ManyToOne(optional=false) public Item item;
    @OneToOne @JoinColumn(unique=true) public Delivery delivery;
    @Column(nullable=false, length=80) public String batchNumber;
    @Column(nullable=false) public LocalDate expiresOn;
    public int initialQuantity;
    public int availableQuantity;
}
