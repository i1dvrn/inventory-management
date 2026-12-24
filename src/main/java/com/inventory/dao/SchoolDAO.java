package com.inventory.dao;

import com.inventory.database.DatabaseConnection;
import com.inventory.model.School;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SchoolDAO {

    // ========== 1. إضافة مدرسة جديدة (مع المنطقة والنوع) ==========
    public void addSchool(School school) {
        String sql = "INSERT INTO schools (school_name, region, school_type) VALUES (?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, school.getSchoolName());
            ps.setString(2, school.getRegion());
            ps.setString(3, school.getSchoolType());

            ps.executeUpdate();
            System.out.println("🏫 School added successfully! Region: " + school.getRegion() + 
                             ", Type: " + school.getSchoolTypeArabic());

        } catch (SQLException e) {
            System.out.println("❌ Error adding school");
            e.printStackTrace();
        }
    }

    // ========== 2. قراءة كل المدارس ==========
    public List<School> getAllSchools() {
        List<School> schools = new ArrayList<>();
        String sql = "SELECT * FROM schools ORDER BY region, school_name";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                int id = rs.getInt("school_id");
                String name = rs.getString("school_name");
                String region = rs.getString("region");
                String type = rs.getString("school_type");

                schools.add(new School(id, name, region, type));
            }

        } catch (SQLException e) {
            System.out.println("❌ Error reading schools");
            e.printStackTrace();
        }

        return schools;
    }

    // ========== 3. البحث عن مدرسة بالرقم ==========
    public School getSchoolById(int id) {
        String sql = "SELECT * FROM schools WHERE school_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return new School(
                    rs.getInt("school_id"),
                    rs.getString("school_name"),
                    rs.getString("region"),
                    rs.getString("school_type")
                );
            }

        } catch (Exception e) {
            System.out.println("❌ Error finding school by ID");
            e.printStackTrace();
        }

        return null;
    }

    // ========== 4. البحث عن مدرسة بالاسم ==========
    public School getSchoolByName(String name) {
        String sql = "SELECT * FROM schools WHERE school_name = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, name);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                return new School(
                    rs.getInt("school_id"),
                    rs.getString("school_name"),
                    rs.getString("region"),
                    rs.getString("school_type")
                );
            }

        } catch (SQLException e) {
            System.out.println("❌ Error finding school by name");
            e.printStackTrace();
        }

        return null;
    }

    // ========== 5. تحديث معلومات المدرسة ==========
    public boolean updateSchool(School school) {
        String sql = "UPDATE schools SET school_name = ?, region = ?, school_type = ? WHERE school_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, school.getSchoolName());
            ps.setString(2, school.getRegion());
            ps.setString(3, school.getSchoolType());
            ps.setInt(4, school.getSchoolId());

            int rows = ps.executeUpdate();
            boolean success = rows > 0;

            if (success) {
                System.out.println("✅ School updated: " + school.getSchoolName());
            }

            return success;

        } catch (SQLException e) {
            System.out.println("❌ Error updating school");
            e.printStackTrace();
            return false;
        }
    }

    // ========== 6. البحث عن مدارس حسب المنطقة ==========
    public List<School> getSchoolsByRegion(String region) {
        List<School> schools = new ArrayList<>();
        String sql = "SELECT * FROM schools WHERE region = ? ORDER BY school_name";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, region);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                schools.add(new School(
                    rs.getInt("school_id"),
                    rs.getString("school_name"),
                    rs.getString("region"),
                    rs.getString("school_type")
                ));
            }

        } catch (SQLException e) {
            System.out.println("❌ Error getting schools by region");
            e.printStackTrace();
        }

        return schools;
    }

    // ========== 7. البحث عن مدارس حسب النوع ==========
    public List<School> getSchoolsByType(String schoolType) {
        List<School> schools = new ArrayList<>();
        String sql = "SELECT * FROM schools WHERE school_type = ? ORDER BY region, school_name";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, schoolType);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                schools.add(new School(
                    rs.getInt("school_id"),
                    rs.getString("school_name"),
                    rs.getString("region"),
                    rs.getString("school_type")
                ));
            }

        } catch (SQLException e) {
            System.out.println("❌ Error getting schools by type");
            e.printStackTrace();
        }

        return schools;
    }

    // ========== 8. البحث عن مدارس حسب المنطقة والنوع ==========
    public List<School> getSchoolsByRegionAndType(String region, String schoolType) {
        List<School> schools = new ArrayList<>();
        String sql = "SELECT * FROM schools WHERE region = ? AND school_type = ? ORDER BY school_name";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, region);
            ps.setString(2, schoolType);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                schools.add(new School(
                    rs.getInt("school_id"),
                    rs.getString("school_name"),
                    rs.getString("region"),
                    rs.getString("school_type")
                ));
            }

        } catch (SQLException e) {
            System.out.println("❌ Error getting schools by region and type");
            e.printStackTrace();
        }

        return schools;
    }

    // ========== 9. الحصول على جميع المناطق المميزة ==========
    public List<String> getAllRegions() {
        List<String> regions = new ArrayList<>();
        String sql = "SELECT DISTINCT region FROM schools ORDER BY region";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                regions.add(rs.getString("region"));
            }

        } catch (SQLException e) {
            System.out.println("❌ Error getting all regions");
            e.printStackTrace();
        }

        return regions;
    }

    // ========== 10. عدد المدارس ==========
    public int countSchools() {
        String sql = "SELECT COUNT(*) FROM schools";
        try (var conn = DatabaseConnection.getConnection();
             var stmt = conn.createStatement();
             var rs = stmt.executeQuery(sql)) {

            if (rs.next()) return rs.getInt(1);

        } catch (Exception e) {
            e.printStackTrace();
        }
        return 0;
    }

    // ========== 11. التحقق من وجود مدرسة ==========
    public boolean exists(String name) {
        String sql = "SELECT 1 FROM schools WHERE school_name = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, name);
            ResultSet rs = pstmt.executeQuery();

            return rs.next();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return false;
    }

    // ========== 12. حذف مدرسة ==========
    public void deleteSchool(int id) {
        String sql = "DELETE FROM schools WHERE school_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            stmt.executeUpdate();
            System.out.println("🗑️ School deleted: ID=" + id);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ========== 13. ترقية قاعدة البيانات ==========
    public void upgradeDatabaseAddRegionAndType() {
        String checkSql = "PRAGMA table_info(schools)";
        String alterRegionSql = "ALTER TABLE schools ADD COLUMN region TEXT NOT NULL DEFAULT 'غير محدد'";
        String alterTypeSql = "ALTER TABLE schools ADD COLUMN school_type TEXT NOT NULL DEFAULT 'BOTH'";
        
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            
            // التحقق من وجود الأعمدة
            boolean regionExists = false;
            boolean typeExists = false;
            ResultSet rs = stmt.executeQuery(checkSql);
            
            while (rs.next()) {
                String columnName = rs.getString("name");
                if (columnName.equalsIgnoreCase("region")) {
                    regionExists = true;
                }
                if (columnName.equalsIgnoreCase("school_type")) {
                    typeExists = true;
                }
            }
            
            // إضافة الأعمدة إذا لم تكن موجودة
            if (!regionExists) {
                stmt.execute(alterRegionSql);
                System.out.println("✅ Added 'region' column to schools table");
            }
            
            if (!typeExists) {
                stmt.execute(alterTypeSql);
                System.out.println("✅ Added 'school_type' column to schools table");
            }
            
            if (regionExists && typeExists) {
                System.out.println("ℹ️ Both columns already exist in schools table");
            }
            
        } catch (SQLException e) {
            System.out.println("❌ Error upgrading schools database");
            e.printStackTrace();
        }
    }
}