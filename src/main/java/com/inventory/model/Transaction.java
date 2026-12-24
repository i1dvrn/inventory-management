package com.inventory.model;

import java.time.LocalDate;

public class Transaction {

    private int id;              // 
    private int bookId;         // التغيير الأساسي: الربط عبر المعرف الفريد للكتاب 
    private Integer schoolId;    // معرف المدرسة المرتبطة بالعملية 
    private int quantity;        // كمية الكتب في العملية 
    private String operation;    // نوع العملية: 'distribution' أو 'receipt' 
    private LocalDate date;      // تاريخ العملية 
    private String bookName;     // اسم الكتاب (للعرض والتوثيق) 
    private String schoolName;   // اسم المدرسة (للعرض والتوثيق) 
    private long orderId;        // رقم إذن الصرف أو الاستلام 
    private String bookCode;     // حقل إضافي للعرض في الجداول (يُجلب عبر الربط JOIN)

    // 1. الكونستركتور الكامل (يستخدم عند جلب البيانات من DAO)
    public Transaction(int id, int bookId, String bookName, String bookCode,
                       Integer schoolId, String schoolName,
                       int quantity, String operation, LocalDate date, long orderId) {
        this.id = id;
        this.bookId = bookId;
        this.bookName = bookName;
        this.bookCode = bookCode;
        this.schoolId = schoolId;
        this.schoolName = schoolName;
        this.quantity = quantity;
        this.operation = operation;
        this.date = date;
        this.orderId = orderId;
    }

    // 2. كونستركتور لإنشاء عملية جديدة (بدون ID تلقائي)
    public Transaction(int bookId, Integer schoolId, int quantity, 
                       String operation, LocalDate date, long orderId) {
        this.bookId = bookId;
        this.schoolId = schoolId;
        this.quantity = quantity;
        this.operation = operation;
        this.date = date;
        this.orderId = orderId;
    }

    // ========== Getters and Setters ==========
    public int getId() { return id; } 
    public void setId(int id) { this.id = id; }

    public int getBookId() { return bookId; } 
    public void setBookId(int bookId) { this.bookId = bookId; }

    public String getBookCode() { return bookCode; }
    public void setBookCode(String bookCode) { this.bookCode = bookCode; }

    public String getBookName() { return bookName; } 
    public void setBookName(String bookName) { this.bookName = bookName; }

    public Integer getSchoolId() { return schoolId; } 
    public void setSchoolId(Integer schoolId) { this.schoolId = schoolId; }

    public String getSchoolName() { return schoolName; } 
    public void setSchoolName(String schoolName) { this.schoolName = schoolName; }

    public int getQuantity() { return quantity; } 
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public String getOperation() { return operation; } 
    public void setOperation(String operation) { this.operation = operation; }

    public LocalDate getDate() { return date; } 
    public void setDate(LocalDate date) { this.date = date; }

    public long getOrderId() { return orderId; } 
    public void setOrderId(long orderId) { this.orderId = orderId; }

    @Override
    public String toString() {
        return "Transaction{" +
                "id=" + id +
                ", bookId=" + bookId +
                ", orderId=" + orderId +
                ", quantity=" + quantity +
                ", operation='" + operation + '\'' +
                '}';
    }
}