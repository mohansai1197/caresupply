package com.caresupply;

import org.springframework.boot.CommandLineRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static com.caresupply.Domain.*;

/** Deliberately synthetic, single-hospital portfolio data. Never runs unless explicitly enabled. */
@Component
public class DemoData implements CommandLineRunner {
    private final AppUserRepository users;
    private final PasswordEncoder passwords;
    private final ProcurementService data;
    private final DataStore store;
    private final boolean enabled;
    private final String password;
    public DemoData(AppUserRepository users,PasswordEncoder passwords,ProcurementService data,DataStore store,
            @Value("${app.seed-demo:false}") boolean enabled,@Value("${app.demo-password:}") String password) {
        this.users=users; this.passwords=passwords; this.data=data; this.store=store; this.enabled=enabled; this.password=password;
    }
    @Override @Transactional
    public void run(String... args) {
        if(!enabled || users.count()>0) return;
        if(password.length()<12) throw new IllegalStateException("Set DEMO_PASSWORD to at least 12 characters before seeding.");
        var requester=user("requester","Ananya Rao",Role.REQUESTER,"Emergency");
        var approver=user("approver","Dr. Rohan Mehta",Role.APPROVER,"Emergency");
        var buyer=user("procurement","Maya Iyer",Role.PROCUREMENT,"Procurement");
        var receiver=user("receiver","Arjun Shah",Role.RECEIVER,"Central stores");
        user("finance","Priya Nair",Role.FINANCE,"Finance"); user("admin","Demo administrator",Role.ADMIN,"Operations");
        var masks=item("PPE-MASK","Surgical masks","boxes",100);
        var gloves=item("PPE-GLV","Examination gloves","boxes",150);
        var saline=item("SUP-SAL","Saline solution","units",100);
        item("SUP-SYR","Disposable syringes","boxes",80);
        var a=supplier("Aster Medical Supplies","aster@example.invalid");
        var b=supplier("BridgeCare Distribution","bridgecare@example.invalid");
        var c=supplier("Crest Health Logistics","crest@example.invalid");
        var disabled=supplier("Delta Supply Co.","delta@example.invalid"); disabled.approved=false;
        request(masks,requester,500,RequestStatus.SUBMITTED,"Additional supplies for the emergency department.",LocalDate.now().plusDays(3));
        var compare=request(gloves,requester,500,RequestStatus.APPROVED,"Replenish examination gloves before the next scheduled delivery cycle.",LocalDate.now().plusDays(3)); compare.approver=approver;
        quote(compare,a,"AST-DEMO-001",500,"100.00",5,"Payment within 30 days. Price includes freight and tax.");
        quote(compare,b,"BRG-DEMO-001",500,"108.00",2,"Delivery within two days. Payment within 30 days. All-inclusive unit price.");
        quote(compare,c,"CRS-DEMO-001",500,"95.00",3,"Delivery on the required date. Please confirm unloading arrangements. All-inclusive unit price.");
        quote(compare,disabled,"DLT-DEMO-001",500,"90.00",1,"All-inclusive price; supplier is currently not approved for purchasing.");
        var stockRequest=request(saline,requester,100,RequestStatus.APPROVED,"Allocate available supplies before purchasing the shortage.",LocalDate.now().plusDays(7)); stockRequest.approver=approver;
        batch(saline,"OPEN-SAL-01",40,LocalDate.now().plusDays(30),null);
        batch(saline,"OPEN-SAL-02",40,LocalDate.now().plusDays(90),null);
        batch(saline,"EXPIRED-SAL",15,LocalDate.now().minusDays(2),null);
        var partial=request(masks,requester,500,RequestStatus.APPROVED,"Demo: partial receipt and invoice discrepancy.",LocalDate.now().plusDays(5)); partial.approver=approver;
        var q=quote(partial,a,"AST-PARTIAL-001",500,"100.00",2,"All-inclusive price; replacements required for rejected units.");
        var po=order(partial,q,buyer,500); po.acceptedQuantity=280; po.rejectedQuantity=20;
        var d=delivery(po,receiver,280,20,"MASK-DEMO-01",LocalDate.now().plusDays(300));
        batch(masks,d.batchNumber,280,d.expiresOn,d);
        var invoice=new Invoice(); invoice.purchaseOrder=po; invoice.supplier=a; invoice.reference="AST-INV-DEMO-500";
        invoice.quantity=500; invoice.unitPrice=po.unitPrice; invoice.totalAmount=new BigDecimal("50000.00");
        invoice.status=InvoiceStatus.FLAGGED; invoice.findings="Billed quantity 500 exceeds accepted, unbilled quantity 280."; store.invoices.save(invoice);
        // Small, visible samples. Scores use these actual completed order records, never invented percentages.
        historical(masks,a,requester,approver,buyer,receiver,1,false);
        historical(masks,a,requester,approver,buyer,receiver,2,true);
        historical(masks,b,requester,approver,buyer,receiver,1,true);
        historical(masks,b,requester,approver,buyer,receiver,2,true);
        historical(masks,b,requester,approver,buyer,receiver,3,true);
        historical(masks,c,requester,approver,buyer,receiver,1,false);
        data.record(buyer,"DEMO_SEEDED","SYSTEM","Fictional hospital, suppliers, quotes, stock and purchase history. No real patient or clinical data.");
    }
    private AppUser user(String username,String name,Role role,String dept) {
        var u=new AppUser(); u.username=username; u.displayName=name; u.role=role; u.department=dept;
        u.passwordHash=passwords.encode(password); return users.save(u);
    }
    private Item item(String sku,String name,String unit,int min) { var i=new Item(); i.sku=sku;i.name=name;i.unit=unit;i.minimumStock=min;return store.items.save(i); }
    private Supplier supplier(String name,String contact) { var s=new Supplier();s.name=name;s.contact=contact;return store.suppliers.save(s); }
    private SupplyRequest request(Item item,AppUser user,int quantity,RequestStatus status,String reason,LocalDate date) {
        var r=new SupplyRequest();r.item=item;r.requester=user;r.department=user.department;r.quantity=quantity;
        r.status=status;r.reason=reason;r.urgency=Urgency.URGENT;r.neededBy=date;
        if(status!=RequestStatus.SUBMITTED) r.decisionReason="Approved for the synthetic demonstration.";
        return store.requests.save(r);
    }
    private Quotation quote(SupplyRequest r,Supplier s,String ref,int qty,String price,int days,String terms) {
        var q=new Quotation();q.request=r;q.supplier=s;q.reference=ref;q.quantity=qty;q.unitPrice=new BigDecimal(price);
        q.deliveryDate=LocalDate.now().plusDays(days);q.validUntil=LocalDate.now().plusDays(7);q.terms=terms;return store.quotes.save(q);
    }
    private PurchaseOrder order(SupplyRequest r,Quotation q,AppUser buyer,int qty) {
        var p=new PurchaseOrder();p.request=r;p.quotation=q;p.supplier=q.supplier;p.item=r.item;p.buyer=buyer;
        p.quantity=qty;p.unitPrice=q.unitPrice;p.promisedDate=q.deliveryDate;p.selectionReason="Synthetic demonstration purchase.";return store.orders.save(p);
    }
    private Delivery delivery(PurchaseOrder p,AppUser receiver,int accepted,int rejected,String batch,LocalDate expiry) {
        var d=new Delivery();d.purchaseOrder=p;d.receivedBy=receiver;d.accepted=accepted;d.rejected=rejected;
        d.batchNumber=batch;d.expiresOn=expiry;d.inspectionNote="Synthetic inspection record.";d.submissionKey=UUID.randomUUID().toString();return store.deliveries.save(d);
    }
    private StockBatch batch(Item item,String number,int quantity,LocalDate expiry,Delivery delivery) {
        var b=new StockBatch();b.item=item;b.batchNumber=number;b.initialQuantity=quantity;b.availableQuantity=quantity;b.expiresOn=expiry;b.delivery=delivery;return store.batches.save(b);
    }
    private void historical(Item item,Supplier s,AppUser requester,AppUser approver,AppUser buyer,AppUser receiver,int seq,boolean onTime) {
        var r=request(item,requester,20,RequestStatus.FULFILLED,"Synthetic completed purchase used as supplier-performance evidence.",LocalDate.now().minusDays(10));
        r.approver=approver;r.issuedQuantity=20;r.createdAt=Instant.now().minus(Duration.ofDays(20));
        var q=quote(r,s,"HIST-"+s.id+"-"+seq,20,"100.00",-12,"Historical synthetic quotation.");
        var p=order(r,q,buyer,20);p.acceptedQuantity=20;p.completedOn=LocalDate.now().minusDays(onTime?13:10);p.createdAt=r.createdAt;
        var d=delivery(p,receiver,20,0,"HIST-"+s.id+"-"+seq,LocalDate.now().plusDays(90));d.receivedAt=p.completedOn.atStartOfDay().toInstant(ZoneOffset.UTC);
        var b=batch(item,d.batchNumber,20,d.expiresOn,d);b.availableQuantity=0;
        var issue=new StockIssue();issue.request=r;issue.batch=b;issue.issuedBy=receiver;issue.quantity=20;issue.issuedAt=d.receivedAt;store.issues.save(issue);
    }
}
