package com.caresupply;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name="app_users")
public class AppUser extends BaseEntity {
    @Column(nullable=false, unique=true, length=60) public String username;
    @Column(nullable=false, length=120) public String displayName;
    @Column(nullable=false) public String passwordHash;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) public Domain.Role role;
    @Column(nullable=false, length=100) public String department;
    public boolean enabled = true;
}
