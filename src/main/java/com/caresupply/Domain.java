package com.caresupply;

public final class Domain {
    private Domain() {}
    public enum Role { REQUESTER, APPROVER, PROCUREMENT, RECEIVER, FINANCE, ADMIN }
    public enum RequestStatus { SUBMITTED, APPROVED, REJECTED, FULFILLED }
    public enum Urgency { ROUTINE, URGENT, CRITICAL }
    public enum InvoiceStatus { FLAGGED, READY_FOR_REVIEW, APPROVED }
}
