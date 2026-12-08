package com.caresupply;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface StockBatchRepository extends JpaRepository<StockBatch, Long> {
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from StockBatch b where b.item.id = :itemId and b.expiresOn > :today and b.availableQuantity > 0 order by b.expiresOn, b.id")
    java.util.List<StockBatch> lockUsable(@Param("itemId") Long itemId, @Param("today") java.time.LocalDate today);
    @Query("select coalesce(sum(b.availableQuantity),0) from StockBatch b where b.item.id = :itemId and b.expiresOn > :today")
    long usableQuantity(@Param("itemId") Long itemId, @Param("today") java.time.LocalDate today);
    java.util.List<StockBatch> findAllByOrderByExpiresOnAsc();
}
