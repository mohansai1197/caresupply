package com.caresupply;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface ItemRepository extends JpaRepository<Item, Long> {
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Item i where i.id = :id")
    java.util.Optional<Item> lockById(@Param("id") Long id);
}
