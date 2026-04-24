package com.example.tenant.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.ServerTimestamp;

public class Booking {
    private String bookingId;
    private String unitId;
    private String ownerId;
    private String tenantId;
    private String tenantName;
    private Timestamp startDate;
    private Timestamp endDate;
    private String status; // REQUESTED, PENDING_PAYMENT, CONFIRMED, COMPLETED, CANCELLED
    private double totalPrice;
    private int occupants;
    private String note;
    
    // Guest Details
    private int maleGuests;
    private int femaleGuests;
    private int foreignerGuests;
    private String foreignerCountry;
    
    // Category Details
    private String bookedCategory;
    
    // Partial Payment Fields
    private String paymentType; // FULL, PARTIAL
    private double amountPaid;
    private double balance;
    
    // Payment and Details Fields
    private String paymentMethod; 
    private String paymentStatus; // UNPAID, PAID, PENDING_VERIFICATION
    private String transactionId;
    private String paymentProof; // URL to Cloudinary image
    private String cancellationReason;
    private Timestamp paidAt;

    @ServerTimestamp
    private Timestamp createdAt;
    @ServerTimestamp
    private Timestamp updatedAt;

    public Booking() {}

    // Getters and Setters
    public String getBookingId() { return bookingId; }
    public void setBookingId(String bookingId) { this.bookingId = bookingId; }
    public String getUnitId() { return unitId; }
    public void setUnitId(String unitId) { this.unitId = unitId; }
    public String getOwnerId() { return ownerId; }
    public void setOwnerId(String ownerId) { this.ownerId = ownerId; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getTenantName() { return tenantName; }
    public void setTenantName(String tenantName) { this.tenantName = tenantName; }
    public Timestamp getStartDate() { return startDate; }
    public void setStartDate(Timestamp startDate) { this.startDate = startDate; }
    public Timestamp getEndDate() { return endDate; }
    public void setEndDate(Timestamp endDate) { this.endDate = endDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public double getTotalPrice() { return totalPrice; }
    public void setTotalPrice(double totalPrice) { this.totalPrice = totalPrice; }
    public int getOccupants() { return occupants; }
    public void setOccupants(int occupants) { this.occupants = occupants; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    
    public int getMaleGuests() { return maleGuests; }
    public void setMaleGuests(int maleGuests) { this.maleGuests = maleGuests; }
    public int getFemaleGuests() { return femaleGuests; }
    public void setFemaleGuests(int femaleGuests) { this.femaleGuests = femaleGuests; }
    public int getForeignerGuests() { return foreignerGuests; }
    public void setForeignerGuests(int foreignerGuests) { this.foreignerGuests = foreignerGuests; }
    public String getForeignerCountry() { return foreignerCountry; }
    public void setForeignerCountry(String foreignerCountry) { this.foreignerCountry = foreignerCountry; }

    public String getBookedCategory() { return bookedCategory; }
    public void setBookedCategory(String bookedCategory) { this.bookedCategory = bookedCategory; }

    public String getPaymentType() { return paymentType; }
    public void setPaymentType(String paymentType) { this.paymentType = paymentType; }
    public double getAmountPaid() { return amountPaid; }
    public void setAmountPaid(double amountPaid) { this.amountPaid = amountPaid; }
    public double getBalance() { return balance; }
    public void setBalance(double balance) { this.balance = balance; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
    public String getPaymentProof() { return paymentProof; }
    public void setPaymentProof(String paymentProof) { this.paymentProof = paymentProof; }
    public String getCancellationReason() { return cancellationReason; }
    public void setCancellationReason(String cancellationReason) { this.cancellationReason = cancellationReason; }
    public Timestamp getPaidAt() { return paidAt; }
    public void setPaidAt(Timestamp paidAt) { this.paidAt = paidAt; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }
}
