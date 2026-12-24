package com.inventory.dao;

import com.inventory.database.DatabaseConnection;
import com.inventory.model.Furniture;
import com.inventory.model.FurnitureTransaction;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Enhanced FurnitureDAO:
 * - deleteFurniture(id)              → حذف صنف من المخزون
 * - deleteFurnitureOrder(orderId)    → حذف إذن كامل + استرجاع كمياته للمخزون (transaction)
 * - addFurniture                     → يتحقق من التكرار قبل الإضافة
 * - getOrderItemCount(orderId)       → عدد أصناف إذن معين (لعمود السجل)
 * - getTotalStock()                  → مجموع كل المخزون
 * - إصلاح تسرب ResultSet في getOrderDetails
 */
public class FurnitureDAO {

    // =========================================================================
    // إنشاء الجداول
    // =========================================================================
    public void setupFurnitureTables() {
        String furnitureTable =
                "CREATE TABLE IF NOT EXISTS furniture (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "item_name TEXT NOT NULL UNIQUE, " +
                "unit_name TEXT, " +
                "quantity INTEGER DEFAULT 0)";

        String ordersTable =
                "CREATE TABLE IF NOT EXISTS furniture_orders (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "order_id LONG NOT NULL, " +
                "school_id INTEGER, " +
                "school_name TEXT, " +
                "item_name TEXT, " +
                "unit_name TEXT, " +
                "quantity_issued INTEGER, " +
                "date TEXT)";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(furnitureTable);
            stmt.execute(ordersTable);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // =========================================================================
    // إضافة صنف (مع التحقق من التكرار)
    // =========================================================================
    public boolean addFurniture(Furniture f) {
        // فحص التكرار أولاً
        if (itemExists(f.getItemName())) {
            return false; // الصنف موجود مسبقاً
        }
        String sql = "INSERT INTO furniture (item_name, unit_name, quantity) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, f.getItemName());
            pstmt.setString(2, f.getUnitName());
            pstmt.setInt(3, f.getQuantity());
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private boolean itemExists(String itemName) {
        String sql = "SELECT COUNT(*) FROM furniture WHERE item_name = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, itemName);
            ResultSet rs = pstmt.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // =========================================================================
    // حذف صنف من المخزون
    // =========================================================================
    public void deleteFurniture(int id) {
        String sql = "DELETE FROM furniture WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // =========================================================================
    // حذف إذن صرف كامل + استرجاع الكميات للمخزون (في معاملة واحدة)
    // =========================================================================
    public void deleteFurnitureOrder(long orderId) {
        // جلب تفاصيل الإذن قبل الحذف لاسترجاع الكميات
        List<FurnitureTransaction> items = getOrderDetails(orderId);

        String restoreStockSql  = "UPDATE furniture SET quantity = quantity + ? WHERE item_name = ?";
        String deleteOrderSql   = "DELETE FROM furniture_orders WHERE order_id = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement restoreStmt = conn.prepareStatement(restoreStockSql);
                 PreparedStatement deleteStmt  = conn.prepareStatement(deleteOrderSql)) {

                // 1. استرجاع كل كمية كانت مصروفة
                for (FurnitureTransaction item : items) {
                    restoreStmt.setInt(1, item.getQuantityIssued());
                    restoreStmt.setString(2, item.getItemName());
                    restoreStmt.addBatch();
                }
                restoreStmt.executeBatch();

                // 2. حذف سطور الإذن
                deleteStmt.setLong(1, orderId);
                deleteStmt.executeUpdate();

                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // =========================================================================
    // تحديث الكمية مباشرة
    // =========================================================================
    public void updateQuantityDirectly(int id, int newQty) {
        String sql = "UPDATE furniture SET quantity = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, newQty);
            pstmt.setInt(2, id);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean receiveFurniture(int id, int addedQty) {
        String sql = "UPDATE furniture SET quantity = quantity + ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, addedQty);
            pstmt.setInt(2, id);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // =========================================================================
    // جلب كل الأصناف
    // =========================================================================
    public List<Furniture> getAllFurniture() {
        List<Furniture> list = new ArrayList<>();
        String sql = "SELECT * FROM furniture ORDER BY item_name";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Furniture(
                        rs.getInt("id"),
                        rs.getString("item_name"),
                        rs.getString("unit_name"),
                        rs.getInt("quantity")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    // =========================================================================
    // تنفيذ عملية الصرف (توزيع)
    // =========================================================================
    public void distributeFurniture(long orderId, int schoolId, String schoolName, List<FurnitureTransaction> items) {
        String insertSql = "INSERT INTO furniture_orders " +
                "(order_id, school_id, school_name, item_name, unit_name, quantity_issued, date) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";
        String updateSql = "UPDATE furniture SET quantity = quantity - ? WHERE item_name = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement insStmt = conn.prepareStatement(insertSql);
                 PreparedStatement updStmt = conn.prepareStatement(updateSql)) {

                String today = LocalDate.now().toString();
                for (FurnitureTransaction item : items) {
                    insStmt.setLong(1, orderId);
                    insStmt.setInt(2, schoolId);
                    insStmt.setString(3, schoolName);
                    insStmt.setString(4, item.getItemName());
                    insStmt.setString(5, item.getUnitName());
                    insStmt.setInt(6, item.getQuantityIssued());
                    insStmt.setString(7, today);
                    insStmt.addBatch();

                    updStmt.setInt(1, item.getQuantityIssued());
                    updStmt.setString(2, item.getItemName());
                    updStmt.addBatch();
                }
                insStmt.executeBatch();
                updStmt.executeBatch();
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // =========================================================================
    // رقم الإذن التالي
    // =========================================================================
    public long getNextFurnitureOrderId() {
        String sql = "SELECT MAX(order_id) FROM furniture_orders";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                long max = rs.getLong(1);
                return rs.wasNull() ? 1 : max + 1;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 1;
    }

    // =========================================================================
    // تفاصيل إذن معين (للطباعة)
    // =========================================================================
    public List<FurnitureTransaction> getOrderDetails(long orderId) {
        List<FurnitureTransaction> list = new ArrayList<>();
        String sql = "SELECT * FROM furniture_orders WHERE order_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setLong(1, orderId);
            try (ResultSet rs = pstmt.executeQuery()) {          // ← إغلاق صحيح
                while (rs.next()) {
                    list.add(new FurnitureTransaction(
                            rs.getLong("order_id"),
                            rs.getString("school_name"),
                            rs.getString("item_name"),
                            rs.getString("unit_name"),
                            rs.getInt("quantity_issued"),
                            LocalDate.parse(rs.getString("date"))
                    ));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    // =========================================================================
    // عدد أصناف إذن معين (لعمود "عدد الأصناف" في السجل)
    // =========================================================================
    public int getOrderItemCount(long orderId) {
        String sql = "SELECT COUNT(*) FROM furniture_orders WHERE order_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setLong(1, orderId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    // =========================================================================
    // مجموع كل المخزون (للعداد في FurnitureView)
    // =========================================================================
    public int getTotalStock() {
        String sql = "SELECT COALESCE(SUM(quantity), 0) FROM furniture";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    // =========================================================================
    // سجل الأذونات المجمعة (لعرضها في FurnitureHistoryView)
    // =========================================================================
    public List<FurnitureTransaction> getUniqueFurnitureOrders() {
        List<FurnitureTransaction> list = new ArrayList<>();
        String sql = "SELECT order_id, school_name, date " +
                     "FROM furniture_orders " +
                     "GROUP BY order_id " +
                     "ORDER BY order_id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                FurnitureTransaction t = new FurnitureTransaction();
                t.setOrderId(rs.getLong("order_id"));
                t.setSchoolName(rs.getString("school_name"));
                t.setDate(LocalDate.parse(rs.getString("date")));
                list.add(t);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
}