package com.inventory.ui;

import javafx.beans.property.*;

public class ReceiveHistoryRow {

    private final IntegerProperty id;
    private final StringProperty date;
    private final StringProperty bookCode;
    private final StringProperty bookName;
    private final IntegerProperty quantity;

    public ReceiveHistoryRow(int id, String date,
                          String bookCode, String bookName,
                          int quantity) {

        this.id = new SimpleIntegerProperty(id);
        this.date = new SimpleStringProperty(date);
        this.bookCode = new SimpleStringProperty(bookCode);
        this.bookName = new SimpleStringProperty(bookName);
        this.quantity = new SimpleIntegerProperty(quantity);
    }

    public IntegerProperty idProperty() { return id; }
    public StringProperty dateProperty() { return date; }
    public StringProperty bookCodeProperty() { return bookCode; }
    public StringProperty bookNameProperty() { return bookName; }
    public IntegerProperty quantityProperty() { return quantity; }
}