package com.inventory.model;

import java.time.LocalDate;

public class RecordTransaction {
    private long orderId;
    private String schoolName;
    private String recordCode;
    private String itemName;
    private int quantityIssued;
    private LocalDate date;

    public RecordTransaction() {}

    public RecordTransaction(long orderId, String schoolName, String recordCode, String itemName, int quantityIssued, LocalDate date) {
        this.orderId = orderId;
        this.schoolName = schoolName;
        this.recordCode = recordCode;
        this.itemName = itemName;
        this.quantityIssued = quantityIssued;
        this.date = date;
    }

    public long getOrderId() { return orderId; }
    public void setOrderId(long orderId) { this.orderId = orderId; }

    public String getSchoolName() { return schoolName; }
    public void setSchoolName(String schoolName) { this.schoolName = schoolName; }

    public String getRecordCode() { return recordCode; }
    public void setRecordCode(String recordCode) { this.recordCode = recordCode; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public int getQuantityIssued() { return quantityIssued; }
    public void setQuantityIssued(int quantityIssued) { this.quantityIssued = quantityIssued; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
}
