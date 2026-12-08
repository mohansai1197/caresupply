package com.caresupply;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PurchaseOrder p where p.id = :id")
    java.util.Optional<PurchaseOrder> lockById(@Param("id") Long id);
    boolean existsByRequestId(Long requestId);
    java.util.List<PurchaseOrder> findBySupplierIdAndCompletedOnIsNotNull(Long supplierId);
    java.util.List<PurchaseOrder> findAllByOrderByIdDesc();
}
