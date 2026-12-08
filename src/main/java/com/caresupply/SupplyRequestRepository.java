package com.caresupply;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface SupplyRequestRepository extends JpaRepository<SupplyRequest, Long> {
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from SupplyRequest r where r.id = :id")
    java.util.Optional<SupplyRequest> lockById(@Param("id") Long id);
    java.util.List<SupplyRequest> findAllByOrderByIdDesc();
}
