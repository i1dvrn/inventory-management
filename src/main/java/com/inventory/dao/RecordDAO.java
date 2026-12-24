package com.inventory.dao;

import com.inventory.database.DatabaseConnection;
import com.inventory.model.Record;
import com.inventory.model.RecordTransaction;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class RecordDAO {

    public void setupRecordTables() {
        String recordTable =
                "CREATE TABLE IF NOT EXISTS records (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "item_code TEXT, " +
                "item_name TEXT NOT NULL UNIQUE, " +
                "quantity INTEGER DEFAULT 0)";

        String ordersTable =
                "CREATE TABLE IF NOT EXISTS record_orders (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "order_id LONG NOT NULL, " +
                "school_id INTEGER, " +
                "school_name TEXT, " +
                "record_code TEXT, " +
                "item_name TEXT, " +
                "quantity_issued INTEGER, " +
                "date TEXT)";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(recordTable);
            stmt.execute(ordersTable);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean addRecord(Record r) {
        if (itemExists(r.getItemName())) {
            return false;
        }
        String sql = "INSERT INTO records (item_code, item_name, quantity) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, r.getItemCode());
            pstmt.setString(2, r.getItemName());
            pstmt.setInt(3, r.getQuantity());
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private boolean itemExists(String itemName) {
        String sql = "SELECT COUNT(*) FROM records WHERE item_name = ?";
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

    public void deleteRecord(int id) {
        String sql = "DELETE FROM records WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void deleteRecordOrder(long orderId) {
        List<RecordTransaction> items = getOrderDetails(orderId);

        String restoreStockSql  = "UPDATE records SET quantity = quantity + ? WHERE item_name = ?";
        String deleteOrderSql   = "DELETE FROM record_orders WHERE order_id = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement restoreStmt = conn.prepareStatement(restoreStockSql);
                 PreparedStatement deleteStmt  = conn.prepareStatement(deleteOrderSql)) {

                for (RecordTransaction item : items) {
                    restoreStmt.setInt(1, item.getQuantityIssued());
                    restoreStmt.setString(2, item.getItemName());
                    restoreStmt.addBatch();
                }
                restoreStmt.executeBatch();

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

    public void updateQuantityDirectly(int id, int newQty) {
        String sql = "UPDATE records SET quantity = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, newQty);
            pstmt.setInt(2, id);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean receiveRecord(int id, int addedQty) {
        String sql = "UPDATE records SET quantity = quantity + ? WHERE id = ?";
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

    public List<Record> getAllRecords() {
        List<Record> list = new ArrayList<>();
        String sql = "SELECT * FROM records ORDER BY item_name";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Record(
                        rs.getInt("id"),
                        rs.getString("item_code"),
                        rs.getString("item_name"),
                        rs.getInt("quantity")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public void distributeRecord(long orderId, int schoolId, String schoolName, List<RecordTransaction> items) {
        String insertSql = "INSERT INTO record_orders " +
                "(order_id, school_id, school_name, record_code, item_name, quantity_issued, date) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";
        String updateSql = "UPDATE records SET quantity = quantity - ? WHERE item_name = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement insStmt = conn.prepareStatement(insertSql);
                 PreparedStatement updStmt = conn.prepareStatement(updateSql)) {

                String today = LocalDate.now().toString();
                for (RecordTransaction item : items) {
                    insStmt.setLong(1, orderId);
                    insStmt.setInt(2, schoolId);
                    insStmt.setString(3, schoolName);
                    insStmt.setString(4, item.getRecordCode());
                    insStmt.setString(5, item.getItemName());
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

    public long getNextRecordOrderId() {
        String sql = "SELECT MAX(order_id) FROM record_orders";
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

    public List<RecordTransaction> getOrderDetails(long orderId) {
        List<RecordTransaction> list = new ArrayList<>();
        String sql = "SELECT * FROM record_orders WHERE order_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setLong(1, orderId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new RecordTransaction(
                            rs.getLong("order_id"),
                            rs.getString("school_name"),
                            rs.getString("record_code"),
                            rs.getString("item_name"),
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

    public int getOrderItemCount(long orderId) {
        String sql = "SELECT COUNT(*) FROM record_orders WHERE order_id = ?";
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

    public int getTotalStock() {
        String sql = "SELECT COALESCE(SUM(quantity), 0) FROM records";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public List<RecordTransaction> getUniqueRecordOrders() {
        List<RecordTransaction> list = new ArrayList<>();
        String sql = "SELECT order_id, school_name, date " +
                     "FROM record_orders " +
                     "GROUP BY order_id " +
                     "ORDER BY order_id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                RecordTransaction t = new RecordTransaction();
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
