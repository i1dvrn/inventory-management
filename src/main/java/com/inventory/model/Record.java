package com.inventory.model;

public class Record {
    private int id;
    private String itemCode;
    private String itemName;
    private int quantity;

    public Record() {}

    public Record(int id, String itemCode, String itemName, int quantity) {
        this.id = id;
        this.itemCode = itemCode;
        this.itemName = itemName;
        this.quantity = quantity;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}
