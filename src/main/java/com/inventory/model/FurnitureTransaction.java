package com.inventory.model;

import java.time.LocalDate;

public class FurnitureTransaction {
    private int id;
    private long orderId;      // رقم الإذن
    private int schoolId;
    private String schoolName;
    private String itemName;
    private String unitName;
    private int quantityIssued; // العدد المصروف
    private LocalDate date;

    public FurnitureTransaction() {}

    public FurnitureTransaction(long orderId, String schoolName, String itemName, String unitName, int quantityIssued, LocalDate date) {
        this.orderId = orderId;
        this.schoolName = schoolName;
        this.itemName = itemName;
        this.unitName = unitName;
        this.quantityIssued = quantityIssued;
        this.date = date;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public long getOrderId() { return orderId; }
    public void setOrderId(long orderId) { this.orderId = orderId; }

    public int getSchoolId() { return schoolId; }
    public void setSchoolId(int schoolId) { this.schoolId = schoolId; }

    public String getSchoolName() { return schoolName; }
    public void setSchoolName(String schoolName) { this.schoolName = schoolName; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getUnitName() { return unitName; }
    public void setUnitName(String unitName) { this.unitName = unitName; }

    public int getQuantityIssued() { return quantityIssued; }
    public void setQuantityIssued(int quantityIssued) { this.quantityIssued = quantityIssued; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
}