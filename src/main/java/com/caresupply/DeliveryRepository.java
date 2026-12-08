package com.caresupply;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface DeliveryRepository extends JpaRepository<Delivery, Long> {
    java.util.Optional<Delivery> findBySubmissionKey(String submissionKey);
    java.util.List<Delivery> findByPurchaseOrderIdOrderByIdDesc(Long orderId);
}
