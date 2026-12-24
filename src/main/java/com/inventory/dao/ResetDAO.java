package com.inventory.dao;

import com.inventory.database.DatabaseConnection;

import java.sql.Connection;
import java.sql.Statement;

public class ResetDAO {

    public void resetAll() {

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            // تعطيل القيود مؤقتًا
            stmt.execute("PRAGMA foreign_keys = OFF");

            // حذف كل البيانات الأساسية
            stmt.execute("DELETE FROM transactions");
            stmt.execute("DELETE FROM books");
            stmt.execute("DELETE FROM schools");
            stmt.execute("DELETE FROM book_grades");
            stmt.execute("DELETE FROM stock_adjustments");

            // حذف سجلات النظام الجديدة (الإلغاءات والعدادات)
            stmt.execute("DELETE FROM canceled_orders");
            stmt.execute("DELETE FROM order_counters");
            try {
                stmt.execute("DELETE FROM furniture_orders");
                stmt.execute("DELETE FROM sqlite_sequence WHERE name='furniture_orders'");
                stmt.execute("DELETE FROM furniture");
                stmt.execute("DELETE FROM sqlite_sequence WHERE name='furniture'");
            } catch (Exception furnitureEx) {
                System.err.println("تحذير: لم يُعثر على جداول الأثاث: "
                        + furnitureEx.getMessage());
            }

            // حذف أذونات وأصناف السجلات
            try {
                stmt.execute("DELETE FROM record_orders");
                stmt.execute("DELETE FROM sqlite_sequence WHERE name='record_orders'");
                stmt.execute("DELETE FROM records");
                stmt.execute("DELETE FROM sqlite_sequence WHERE name='records'");
            } catch (Exception recordEx) {
                System.err.println("تحذير: لم يُعثر على جداول السجلات: "
                        + recordEx.getMessage());
            }

            // إعادة تعيين العدادات (Auto Increment) للجداول
            stmt.execute("DELETE FROM sqlite_sequence WHERE name='transactions'");
            stmt.execute("DELETE FROM sqlite_sequence WHERE name='books'");
            stmt.execute("DELETE FROM sqlite_sequence WHERE name='schools'");

            // إعادة غرس قيم العدادات الافتراضية لأذونات الكتب
            stmt.execute("INSERT INTO order_counters (operation, next_id) VALUES ('distribution', 1)");
            stmt.execute("INSERT INTO order_counters (operation, next_id) VALUES ('receipt', 500001)");

            // إعادة تفعيل القيود
            stmt.execute("PRAGMA foreign_keys = ON");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * إعادة تعيين جزئية — يحذف سجلات الاستلام والتوزيع فقط (كتب وأثاث)،
     * مع الإبقاء على الكتب والمدارس والكميات كما هي.
     *
     * ملاحظة: يحذف أذونات الأثاث (furniture_orders) مع الإبقاء على الأصناف وكمياتها.
     */
    public void resetTransactionsOnly() {

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute("PRAGMA foreign_keys = OFF");

            // حذف سجلات توزيع واستلام الكتب وسجلات التعديل والإلغاء
            stmt.execute("DELETE FROM transactions");
            stmt.execute("DELETE FROM sqlite_sequence WHERE name='transactions'");
            stmt.execute("DELETE FROM canceled_orders");
            stmt.execute("DELETE FROM stock_adjustments");

            // تصفير عدادات الأذونات للبدء من جديد (1 للصرف، 500001 للاستلام)
            stmt.execute("DELETE FROM order_counters");
            stmt.execute("INSERT INTO order_counters (operation, next_id) VALUES ('distribution', 1)");
            stmt.execute("INSERT INTO order_counters (operation, next_id) VALUES ('receipt', 500001)");

            // حذف أذونات صرف الأثاث فقط (مع الإبقاء على الأصناف وكمياتها)
            try {
                stmt.execute("DELETE FROM furniture_orders");
                stmt.execute("DELETE FROM sqlite_sequence WHERE name='furniture_orders'");
            } catch (Exception furnitureEx) {
                System.err.println("تحذير: لم يُعثر على جدول furniture_orders: "
                        + furnitureEx.getMessage());
            }

            // حذف أذونات صرف السجلات فقط (مع الإبقاء على الأصناف وكمياتها)
            try {
                stmt.execute("DELETE FROM record_orders");
                stmt.execute("DELETE FROM sqlite_sequence WHERE name='record_orders'");
            } catch (Exception recordEx) {
                System.err.println("تحذير: لم يُعثر على جدول record_orders: "
                        + recordEx.getMessage());
            }

            stmt.execute("PRAGMA foreign_keys = ON");

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("فشلت إعادة تعيين السجلات: " + e.getMessage(), e);
        }
    }
}