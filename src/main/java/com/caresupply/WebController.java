package com.caresupply;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import static com.caresupply.Domain.*;
import static com.caresupply.Domain.Role.*;

@Controller
public class WebController {
    private final ProcurementService service;
    private final DataStore store;
    private final SupplierComparisonService comparison;
    private final Access access;
    private final ComparisonRunRepository comparisons;
    public WebController(ProcurementService service,SupplierComparisonService comparison,Access access,ComparisonRunRepository comparisons,DataStore store) {
        this.service=service;this.comparison=comparison;this.access=access;this.comparisons=comparisons;this.store=store;
    }
    @ModelAttribute
    void common(Model model,org.springframework.security.core.Authentication auth) {
        if(auth==null || !auth.isAuthenticated() || auth.getName().equals("anonymousUser")) return;
        var u=access.current(); model.addAttribute("me",u);model.addAttribute("today",LocalDate.now());
        model.addAttribute("canRequest",access.can(REQUESTER));
        model.addAttribute("canApprove",access.can(APPROVER));
        model.addAttribute("canBuy",access.can(PROCUREMENT));
        model.addAttribute("canReceive",access.can(RECEIVER));
        model.addAttribute("canFinance",access.can(FINANCE));
        model.addAttribute("canCompare",access.can(PROCUREMENT,APPROVER));
        model.addAttribute("staff",u.role!=REQUESTER);
    }
    @GetMapping("/login") String login() { return "login"; }
    @GetMapping("/") String dashboard(Model model) {
        var requests=visibleRequests();
        model.addAttribute("requests",requests.stream().filter(r->r.status!=RequestStatus.FULFILLED).limit(6).toList());
        model.addAttribute("pending",requests.stream().filter(r->r.status==RequestStatus.SUBMITTED).count());
        model.addAttribute("active",requests.stream().filter(r->r.status==RequestStatus.APPROVED).count());
        model.addAttribute("lowStock",store.items.findAll().stream().filter(i->store.batches.usableQuantity(i.id,LocalDate.now())<i.minimumStock).count());
        model.addAttribute("discrepancies",access.can(FINANCE)?store.invoices.findAll().stream().filter(i->i.status==InvoiceStatus.FLAGGED).count():null);
        model.addAttribute("orders",access.current().role==REQUESTER?List.of():store.orders.findAllByOrderByIdDesc().stream().filter(p->p.outstanding()>0).limit(4).toList());
        return "dashboard";
    }
    @GetMapping("/requests") String requests(Model model) {
        model.addAttribute("requests",visibleRequests()); model.addAttribute("items",store.items.findAll()); return "requests";
    }
    @GetMapping("/requests/{id}") String request(@PathVariable Long id,Model model) {
        var r=service.request(id);access.view(r);
        model.addAttribute("request",r);model.addAttribute("stock",store.batches.usableQuantity(r.item.id,LocalDate.now()));
        model.addAttribute("issues",store.issues.findByRequestIdOrderByIdDesc(id));
        model.addAttribute("hasOrder",store.orders.existsByRequestId(id));
        model.addAttribute("suppliers",access.can(PROCUREMENT)?store.suppliers.findAll():List.of());
        if(access.can(PROCUREMENT,APPROVER)) {
            model.addAttribute("comparison",comparison.compare(id));
            model.addAttribute("latestRun",comparisons.findFirstByRequestIdOrderByIdDesc(id).orElse(null));
        }
        return "request-detail";
    }
    @PostMapping("/requests") String createRequest(@RequestParam Long itemId,@RequestParam int quantity,
            @RequestParam LocalDate neededBy,@RequestParam Urgency urgency,@RequestParam String reason,RedirectAttributes flash) {
        var r=service.createRequest(itemId,quantity,neededBy,urgency,reason); success(flash,"Request submitted for approval.");return "redirect:/requests/"+r.id;
    }
    @PostMapping("/requests/{id}/decision") String decide(@PathVariable Long id,@RequestParam boolean approve,@RequestParam String reason,RedirectAttributes flash) {
        service.decide(id,approve,reason);success(flash,approve?"Request approved.":"Request rejected.");return "redirect:/requests/"+id;
    }
    @PostMapping("/requests/{id}/issue") String issue(@PathVariable Long id,RedirectAttributes flash) {
        int qty=service.issueStock(id);success(flash,qty+" units issued using earliest expiry first.");return "redirect:/requests/"+id;
    }
    @PostMapping("/requests/{id}/quotes") String addQuote(@PathVariable Long id,@RequestParam Long supplierId,
            @RequestParam String reference,@RequestParam int quantity,@RequestParam BigDecimal unitPrice,
            @RequestParam LocalDate deliveryDate,@RequestParam LocalDate validUntil,@RequestParam String terms,RedirectAttributes flash) {
        service.addQuote(id,supplierId,reference,quantity,unitPrice,deliveryDate,validUntil,terms);success(flash,"Quotation saved.");return "redirect:/requests/"+id;
    }
    @PostMapping("/requests/{id}/explain") String explain(@PathVariable Long id,RedirectAttributes flash) {
        flash.addFlashAttribute("aiResult",comparison.explain(id));return "redirect:/requests/"+id;
    }
    @PostMapping("/orders") String order(@RequestParam Long quoteId,@RequestParam String reason,RedirectAttributes flash) {
        var p=service.placeOrder(quoteId,reason);success(flash,"Purchase order created. Supplier selection has been recorded.");return "redirect:/orders/"+p.id;
    }
    @GetMapping("/orders") String orders(Model model) {
        access.require(PROCUREMENT,RECEIVER,FINANCE,APPROVER);
        model.addAttribute("orders",store.orders.findAllByOrderByIdDesc());return "orders";
    }
    @GetMapping("/orders/{id}") String order(@PathVariable Long id,Model model) {
        access.require(PROCUREMENT,RECEIVER,FINANCE,APPROVER);
        model.addAttribute("order",service.order(id));model.addAttribute("deliveries",store.deliveries.findByPurchaseOrderIdOrderByIdDesc(id));
        model.addAttribute("submissionKey",UUID.randomUUID().toString());return "order-detail";
    }
    @PostMapping("/orders/{id}/deliveries") String receive(@PathVariable Long id,@RequestParam int accepted,@RequestParam int rejected,
            @RequestParam String batchNumber,@RequestParam LocalDate expiresOn,@RequestParam String note,@RequestParam String submissionKey,RedirectAttributes flash) {
        service.receive(id,accepted,rejected,batchNumber,expiresOn,note,submissionKey);success(flash,"Inspection saved. Accepted quantities entered stock.");return "redirect:/orders/"+id;
    }
    @GetMapping("/inventory") String inventory(Model model) {
        access.require(RECEIVER,PROCUREMENT,APPROVER,FINANCE);
        model.addAttribute("batches",store.batches.findAllByOrderByExpiresOnAsc());
        var rows=store.items.findAll().stream().map(i->new InventoryRow(i,store.batches.usableQuantity(i.id,LocalDate.now()))).toList();
        model.addAttribute("items",rows);return "inventory";
    }
    public record InventoryRow(Item item,long usable) {}
    @PostMapping("/items") String item(@RequestParam String sku,@RequestParam String name,@RequestParam String unit,@RequestParam int minimumStock,RedirectAttributes flash) {
        service.addItem(sku,name,unit,minimumStock);success(flash,"Item added to the catalogue.");return "redirect:/inventory";
    }
    @GetMapping("/suppliers") String suppliers(Model model) {
        access.require(PROCUREMENT,APPROVER);model.addAttribute("suppliers",store.suppliers.findAll());return "suppliers";
    }
    @PostMapping("/suppliers") String supplier(@RequestParam String name,@RequestParam String contact,RedirectAttributes flash) {
        service.addSupplier(name,contact);success(flash,"Supplier added.");return "redirect:/suppliers";
    }
    @PostMapping("/suppliers/{id}/approval") String supplierApproval(@PathVariable Long id,@RequestParam boolean approved,RedirectAttributes flash) {
        service.supplierApproval(id,approved);success(flash,"Supplier purchasing eligibility updated.");return "redirect:/suppliers";
    }
    @GetMapping("/invoices") String invoices(Model model) {
        access.require(FINANCE);model.addAttribute("invoices",store.invoices.findAllByOrderByIdDesc());
        model.addAttribute("orders",store.orders.findAllByOrderByIdDesc());return "invoices";
    }
    @PostMapping("/invoices") String invoice(@RequestParam Long orderId,@RequestParam String reference,@RequestParam int quantity,
            @RequestParam BigDecimal unitPrice,@RequestParam BigDecimal totalAmount,RedirectAttributes flash) {
        var i=service.recordInvoice(orderId,reference,quantity,unitPrice,totalAmount);success(flash,"Invoice recorded: "+i.findings);return "redirect:/invoices";
    }
    @PostMapping("/invoices/{id}/review") String reviewInvoice(@PathVariable Long id,@RequestParam boolean approve,RedirectAttributes flash) {
        service.reviewInvoice(id,approve);success(flash,approve?"Invoice approved for payment. No payment was sent.":"Invoice matching rechecked.");return "redirect:/invoices";
    }
    @GetMapping("/audit") String audit(Model model) {
        access.require(PROCUREMENT,APPROVER,RECEIVER,FINANCE);model.addAttribute("events",store.audit.findTop100ByOrderByIdDesc());return "audit";
    }
    private List<SupplyRequest> visibleRequests() {
        var u=access.current();
        return store.requests.findAllByOrderByIdDesc().stream()
            .filter(r->u.role!=REQUESTER || r.requester.id.equals(u.id))
            .filter(r->u.role!=APPROVER || r.department.equals(u.department)).toList();
    }
    private void success(RedirectAttributes flash,String message) { flash.addFlashAttribute("message",message); }
}
