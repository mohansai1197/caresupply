package com.caresupply;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.*;
import static com.caresupply.Domain.*;
import static com.caresupply.Domain.Role.*;

/** Transaction boundaries live here, rather than in browser controllers. */
@Service
@Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
public class ProcurementService {
    @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager entityManager;
    private final Access access;
    private final ItemRepository items;
    private final SupplierRepository suppliers;
    private final SupplyRequestRepository requests;
    private final QuotationRepository quotes;
    private final PurchaseOrderRepository orders;
    private final DeliveryRepository deliveries;
    private final StockBatchRepository batches;
    private final StockIssueRepository issues;
    private final InvoiceRepository invoices;
    private final AuditEventRepository audit;

    public ProcurementService(Access access, ItemRepository items, SupplierRepository suppliers,
            SupplyRequestRepository requests, QuotationRepository quotes, PurchaseOrderRepository orders,
            DeliveryRepository deliveries, StockBatchRepository batches, StockIssueRepository issues,
            InvoiceRepository invoices, AuditEventRepository audit) {
        this.access=access; this.items=items; this.suppliers=suppliers; this.requests=requests;
        this.quotes=quotes; this.orders=orders; this.deliveries=deliveries; this.batches=batches;
        this.issues=issues; this.invoices=invoices; this.audit=audit;
    }

    public SupplyRequest createRequest(Long itemId, int quantity, LocalDate neededBy, Urgency urgency, String reason) {
        var user=access.require(REQUESTER);
        positive(quantity, "Requested quantity"); futureOrToday(neededBy, "Required date");
        var r=new SupplyRequest(); r.item=item(itemId); r.requester=user; r.quantity=quantity;
        r.department=user.department; r.reason=text(reason,500,"Reason");
        r.neededBy=neededBy; r.urgency=Objects.requireNonNull(urgency); r.status=RequestStatus.SUBMITTED;
        requests.saveAndFlush(r);
        record(user,"REQUEST_CREATED","REQ-"+r.id,quantity+" "+r.item.unit+" requested by "+r.department);
        return r;
    }

    public void decide(Long requestId, boolean approve, String reason) {
        var user=access.require(APPROVER); var r=lockRequest(requestId); access.view(r);
        check(r.status==RequestStatus.SUBMITTED,"Only submitted requests can be reviewed.");
        check(!r.requester.id.equals(user.id),"You cannot approve or reject your own request.");
        r.approver=user; r.decisionReason=text(reason,500,"Decision reason");
        r.status=approve?RequestStatus.APPROVED:RequestStatus.REJECTED;
        record(user,approve?"REQUEST_APPROVED":"REQUEST_REJECTED","REQ-"+r.id,r.decisionReason);
    }

    /** Locks the item as well as its batches, serializing stock changes for that item. */
    public int issueStock(Long requestId) {
        var user=access.require(RECEIVER); var r=lockRequest(requestId); approved(r);
        items.lockById(r.item.id).orElseThrow();
        int issued=0;
        for(var batch:batches.lockUsable(r.item.id,LocalDate.now())) {
            int take=Math.min(r.remaining(),batch.availableQuantity);
            if(take==0) break;
            batch.availableQuantity-=take; r.issuedQuantity+=take; issued+=take;
            var issue=new StockIssue(); issue.request=r; issue.batch=batch; issue.issuedBy=user; issue.quantity=take;
            issues.save(issue);
        }
        check(issued>0,"No usable stock is available. Continue with purchasing.");
        if(r.remaining()==0) r.status=RequestStatus.FULFILLED;
        record(user,"STOCK_ISSUED","REQ-"+r.id,issued+" units issued using earliest-expiry-first allocation");
        return issued;
    }

    public Quotation addQuote(Long requestId, Long supplierId, String reference, int quantity,
            BigDecimal price, LocalDate delivery, LocalDate validUntil, String terms) {
        var user=access.require(PROCUREMENT); var r=lockRequest(requestId); approved(r);
        check(!orders.existsByRequestId(r.id),"This request already has a purchase order.");
        positive(quantity,"Offered quantity"); futureOrToday(delivery,"Delivery date"); futureOrToday(validUntil,"Quotation validity");
        var q=new Quotation(); q.request=r; q.supplier=supplier(supplierId); q.quantity=quantity;
        q.reference=text(reference,80,"Quotation reference"); q.unitPrice=money(price,"Unit price");
        q.deliveryDate=delivery; q.validUntil=validUntil; q.terms=text(terms,1000,"Quotation terms");
        quotes.saveAndFlush(q); record(user,"QUOTE_RECORDED","QUOTE-"+q.id,"Supplier "+q.supplier.name+", request REQ-"+r.id);
        return q;
    }

    public PurchaseOrder placeOrder(Long quoteId, String reason) {
        var user=access.require(PROCUREMENT);
        var q=quotes.findById(quoteId).orElseThrow(()->new BusinessException("Quotation not found."));
        var r=lockRequest(q.request.id); approved(r);
        items.lockById(r.item.id).orElseThrow();
        check(!orders.existsByRequestId(r.id),"This request already has a purchase order.");
        check(batches.usableQuantity(r.item.id,LocalDate.now())==0,"Issue available stock first, then purchase the remaining quantity.");
        q.supplier=suppliers.lockById(q.supplier.id).orElseThrow();
        entityManager.refresh(q.supplier);
        var problems=eligibility(q,r);
        check(problems.isEmpty(),String.join(" ",problems));
        var p=new PurchaseOrder(); p.request=r; p.quotation=q; p.supplier=q.supplier; p.item=r.item; p.buyer=user;
        p.quantity=r.remaining(); p.unitPrice=q.unitPrice; p.promisedDate=q.deliveryDate;
        p.selectionReason=text(reason,500,"Selection reason");
        orders.saveAndFlush(p); record(user,"ORDER_PLACED","PO-"+p.id,"Selected "+p.supplier.name+": "+p.selectionReason);
        return p;
    }

    public List<String> eligibility(Quotation q, SupplyRequest r) {
        var reasons=new ArrayList<String>(); var today=LocalDate.now();
        if(!q.supplier.approved) reasons.add("Supplier is not approved for purchasing.");
        if(q.quantity<r.remaining()) reasons.add("Offered quantity does not cover the shortage.");
        if(q.validUntil.isBefore(today)) reasons.add("Quotation has expired.");
        if(q.deliveryDate.isBefore(today)) reasons.add("Promised delivery date has passed.");
        if(q.deliveryDate.isAfter(r.neededBy)) reasons.add("Delivery misses the required date.");
        return reasons;
    }

    public Delivery receive(Long orderId, int accepted, int rejected, String batchNumber, LocalDate expiresOn,
            String note, String submissionKey) {
        var user=access.require(RECEIVER); var p=lockOrder(orderId);
        var key=text(submissionKey,60,"Submission key");
        var normalizedBatch=text(batchNumber,80,"Batch number");
        var normalizedNote=text(note,500,"Inspection note");
        var previous=deliveries.findBySubmissionKey(key);
        if(previous.isPresent()) {
            var d=previous.get();
            check(d.purchaseOrder.id.equals(orderId) && d.accepted==accepted && d.rejected==rejected
                && Objects.equals(d.batchNumber,normalizedBatch) && Objects.equals(d.expiresOn,expiresOn)
                && Objects.equals(d.inspectionNote,normalizedNote),"A submission key cannot be reused with different delivery details.");
            return d;
        }
        check(accepted>=0 && rejected>=0 && accepted<=1_000_000 && rejected<=1_000_000,"Delivery quantities must be between 0 and 1,000,000.");
        check(accepted+rejected>0,"Record at least one accepted or rejected unit.");
        check(accepted+rejected<=p.outstanding(),"Delivery exceeds the outstanding quantity. Rejected units remain outstanding for replacement.");
        check(expiresOn!=null,"Expiry date is required.");
        if(accepted>0) check(expiresOn.isAfter(LocalDate.now()),"Expired or expiring-today supplies cannot enter usable stock.");
        var d=new Delivery(); d.purchaseOrder=p; d.receivedBy=user; d.accepted=accepted; d.rejected=rejected;
        d.batchNumber=normalizedBatch; d.expiresOn=expiresOn;
        d.inspectionNote=normalizedNote; d.submissionKey=key;
        deliveries.saveAndFlush(d);
        if(accepted>0) {
            items.lockById(p.item.id).orElseThrow();
            var batch=new StockBatch(); batch.item=p.item; batch.delivery=d; batch.batchNumber=d.batchNumber;
            batch.expiresOn=expiresOn; batch.initialQuantity=accepted; batch.availableQuantity=accepted;
            batches.save(batch);
        }
        p.acceptedQuantity+=accepted; p.rejectedQuantity+=rejected;
        if(p.outstanding()==0) p.completedOn=LocalDate.now();
        record(user,"DELIVERY_INSPECTED","PO-"+p.id,accepted+" accepted, "+rejected+" rejected, "+p.outstanding()+" outstanding");
        return d;
    }

    public Invoice recordInvoice(Long orderId, String reference, int quantity, BigDecimal price, BigDecimal total) {
        var user=access.require(FINANCE); var p=lockOrder(orderId); positive(quantity,"Billed quantity");
        var i=new Invoice(); i.purchaseOrder=p; i.supplier=p.supplier; i.reference=text(reference,80,"Invoice reference");
        i.quantity=quantity; i.unitPrice=money(price,"Billed unit price"); i.totalAmount=money(total,"Invoice total");
        reconcile(i,p); invoices.saveAndFlush(i);
        record(user,"INVOICE_RECORDED","INV-"+i.id,i.findings);
        return i;
    }

    public void reviewInvoice(Long invoiceId, boolean approve) {
        var user=access.require(FINANCE);
        var i=invoices.findById(invoiceId).orElseThrow(()->new BusinessException("Invoice not found."));
        var p=lockOrder(i.purchaseOrder.id);
        // Another finance transaction may have approved this invoice while waiting for the order lock.
        entityManager.refresh(i);
        check(i.status!=InvoiceStatus.APPROVED,"Invoice is already approved.");
        reconcile(i,p);
        if(approve) {
            check(i.status==InvoiceStatus.READY_FOR_REVIEW,"Resolve invoice discrepancies before approval: "+i.findings);
            i.status=InvoiceStatus.APPROVED; i.approvedBy=user;
        }
        record(user,approve?"INVOICE_APPROVED":"INVOICE_RECHECKED","INV-"+i.id,i.findings);
    }

    private void reconcile(Invoice i, PurchaseOrder p) {
        var findings=new ArrayList<String>();
        long billed=invoices.quantityByStatus(p.id,InvoiceStatus.APPROVED);
        if(i.quantity>p.acceptedQuantity-billed) findings.add("Billed quantity "+i.quantity+" exceeds accepted, unbilled quantity "+(p.acceptedQuantity-billed)+".");
        if(i.unitPrice.compareTo(p.unitPrice)!=0) findings.add("Billed unit price differs from purchase order price "+p.unitPrice+".");
        if(i.totalAmount.compareTo(i.unitPrice.multiply(BigDecimal.valueOf(i.quantity)))!=0) findings.add("Invoice total does not equal quantity multiplied by unit price.");
        i.status=findings.isEmpty()?InvoiceStatus.READY_FOR_REVIEW:InvoiceStatus.FLAGGED;
        i.findings=findings.isEmpty()?"Quantity, unit price and total match the order and accepted deliveries.":String.join(" ",findings);
    }

    public Item addItem(String sku,String name,String unit,int minimumStock) {
        var user=access.require(RECEIVER);
        check(minimumStock>=0 && minimumStock<=1_000_000,"Invalid minimum stock.");
        var i=new Item(); i.sku=text(sku,40,"SKU").toUpperCase(Locale.ROOT); i.name=text(name,120,"Item name");
        i.unit=text(unit,30,"Unit"); i.minimumStock=minimumStock; items.saveAndFlush(i);
        record(user,"ITEM_CREATED","ITEM-"+i.id,i.name); return i;
    }
    public Supplier addSupplier(String name,String contact) {
        var user=access.require(PROCUREMENT); var s=new Supplier(); s.name=text(name,120,"Supplier name");
        s.contact=text(contact,120,"Contact"); suppliers.saveAndFlush(s);
        record(user,"SUPPLIER_CREATED","SUP-"+s.id,s.name); return s;
    }
    public void supplierApproval(Long supplierId,boolean approved) {
        var user=access.require(PROCUREMENT); var s=suppliers.lockById(supplierId).orElseThrow(()->new BusinessException("Supplier not found.")); entityManager.refresh(s); s.approved=approved;
        record(user,"SUPPLIER_APPROVAL_CHANGED","SUP-"+s.id,"Purchasing approved: "+approved);
    }
    public void record(AppUser actor,String action,String target,String detail) {
        var e=new AuditEvent(); e.actor=actor.username; e.action=action; e.target=target; e.detail=detail; audit.save(e);
    }
    public SupplyRequest request(Long id) { return requests.findById(id).orElseThrow(()->new BusinessException("Request not found.")); }
    public PurchaseOrder order(Long id) { return orders.findById(id).orElseThrow(()->new BusinessException("Purchase order not found.")); }
    private SupplyRequest lockRequest(Long id) { var r=requests.lockById(id).orElseThrow(()->new BusinessException("Request not found.")); entityManager.refresh(r); return r; }
    private PurchaseOrder lockOrder(Long id) { var p=orders.lockById(id).orElseThrow(()->new BusinessException("Order not found.")); entityManager.refresh(p); return p; }
    private Item item(Long id) { return items.findById(id).orElseThrow(()->new BusinessException("Item not found.")); }
    private Supplier supplier(Long id) { return suppliers.findById(id).orElseThrow(()->new BusinessException("Supplier not found.")); }
    private void approved(SupplyRequest r) { check(r.status==RequestStatus.APPROVED,"Request must be approved and not already fulfilled."); }
    static void check(boolean condition,String message) { if(!condition) throw new BusinessException(message); }
    static void positive(int value,String label) { check(value>0 && value<=1_000_000,label+" must be between 1 and 1,000,000."); }
    static void futureOrToday(LocalDate date,String label) { check(date!=null && !date.isBefore(LocalDate.now()),label+" cannot be in the past."); }
    static String text(String value,int max,String label) {
        check(value!=null && !value.isBlank() && value.length()<=max,label+" is required and must be at most "+max+" characters.");
        return value.strip();
    }
    static BigDecimal money(BigDecimal amount,String label) {
        check(amount!=null && amount.signum()>0 && amount.compareTo(new BigDecimal("1000000000"))<0,label+" must be positive and below 1 billion.");
        try { return amount.setScale(2,RoundingMode.UNNECESSARY); }
        catch(ArithmeticException e) { throw new BusinessException(label+" supports at most two decimal places."); }
    }
}
