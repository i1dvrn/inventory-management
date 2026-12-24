// ملف: DatabaseUpdater.java
package com.inventory.database;

import java.sql.Connection;
import java.sql.Statement;

public class DatabaseUpdater {
    
    public static void updateToVersion2() {
        String sql = "ALTER TABLE books ADD COLUMN grade INTEGER;";
        
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            
            stmt.execute(sql);
            System.out.println("✅ تم تحديث قاعدة البيانات بنجاح - إضافة حقل grade");
            
        } catch (Exception e) {
            System.err.println("❌ خطأ في تحديث قاعدة البيانات: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    public static void main(String[] args) {
        updateToVersion2();
    }
}