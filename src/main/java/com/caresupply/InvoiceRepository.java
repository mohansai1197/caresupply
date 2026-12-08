package com.caresupply;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    @Query("select coalesce(sum(i.quantity),0) from Invoice i where i.purchaseOrder.id = :orderId and i.status = :status")
    long quantityByStatus(@Param("orderId") Long orderId, @Param("status") Domain.InvoiceStatus status);
    java.util.List<Invoice> findAllByOrderByIdDesc();
}
