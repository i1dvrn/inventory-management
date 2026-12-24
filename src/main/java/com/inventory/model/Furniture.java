package com.inventory.model;

public class Furniture {
    private int id;
    private String itemName;
    private String unitName; // مثل: قطعة، زوج، طقم
    private int quantity;

    public Furniture() {}

    public Furniture(int id, String itemName, String unitName, int quantity) {
        this.id = id;
        this.itemName = itemName;
        this.unitName = unitName;
        this.quantity = quantity;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getUnitName() { return unitName; }
    public void setUnitName(String unitName) { this.unitName = unitName; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}