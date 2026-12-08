package com.caresupply;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Supplier s where s.id = :id")
    java.util.Optional<Supplier> lockById(@Param("id") Long id);

}
