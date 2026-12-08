package com.caresupply;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name="suppliers")
public class Supplier extends BaseEntity {
    @Column(nullable=false, unique=true, length=120) public String name;
    @Column(nullable=false, length=120) public String contact;
    public boolean approved = true;
}
