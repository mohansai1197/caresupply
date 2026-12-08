package com.caresupply;

import org.springframework.stereotype.Component;

/** Repository access for read models and fixtures; business mutations go through ProcurementService. */
@Component
public class DataStore {
    final ItemRepository items;
    final SupplierRepository suppliers;
    final SupplyRequestRepository requests;
    final QuotationRepository quotes;
    final PurchaseOrderRepository orders;
    final DeliveryRepository deliveries;
    final StockBatchRepository batches;
    final StockIssueRepository issues;
    final InvoiceRepository invoices;
    final AuditEventRepository audit;
    public DataStore(ItemRepository items,
            SupplierRepository suppliers,
            SupplyRequestRepository requests,
            QuotationRepository quotes,
            PurchaseOrderRepository orders,
            DeliveryRepository deliveries,
            StockBatchRepository batches,
            StockIssueRepository issues,
            InvoiceRepository invoices,
            AuditEventRepository audit) {
        this.items=items;
        this.suppliers=suppliers;
        this.requests=requests;
        this.quotes=quotes;
        this.orders=orders;
        this.deliveries=deliveries;
        this.batches=batches;
        this.issues=issues;
        this.invoices=invoices;
        this.audit=audit;
    }
}
