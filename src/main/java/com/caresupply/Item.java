package com.caresupply;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name="items")
public class Item extends BaseEntity {
    @Column(nullable=false, unique=true, length=40) public String sku;
    @Column(nullable=false, length=120) public String name;
    @Column(nullable=false, length=30) public String unit;
    public int minimumStock;

    /** Representative catalogue photos, matched only to the four known demo SKUs. */
    @Transient
    public String getImagePath() {
        if (sku == null) return null;
        return switch (sku) {
            case "PPE-GLV" -> "/assets/images/gloves.jpg";
            case "PPE-MASK" -> "/assets/images/masks.jpg";
            case "SUP-SAL" -> "/assets/images/saline.jpg";
            case "SUP-SYR" -> "/assets/images/syringes.jpg";
            default -> null;
        };
    }
}
