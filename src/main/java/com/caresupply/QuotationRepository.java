package com.caresupply;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface QuotationRepository extends JpaRepository<Quotation, Long> {
    java.util.List<Quotation> findByRequestIdOrderByIdAsc(Long requestId);
}
