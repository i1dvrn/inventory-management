//package com.inventory.test;
//
//import com.inventory.dao.SchoolDAO;
//import com.inventory.model.School;
//import java.util.List;
//
//public class TestSchools {
//    public static void main(String[] args) {
//        System.out.println("=== اختبار نظام المدارس ===");
//        
//        SchoolDAO dao = new SchoolDAO();
//        
//        // 1. ترقية قاعدة البيانات
//        System.out.println("1. ترقية قاعدة البيانات...");
//        dao.upgradeDatabaseAddRegionAndType();
//        
//        // 2. إضافة مدرسة اختبار
//        System.out.println("2. إضافة مدرسة اختبار...");
//        School testSchool = new School("مدرسة الاختبار", "الساحل", "BOTH");
//        dao.addSchool(testSchool);
//        
//        // 3. قراءة المدارس
//        System.out.println("3. قراءة المدارس...");
//        List<School> schools = dao.getAllSchools();
//        
//        if (schools.isEmpty()) {
//            System.out.println("❌ لا توجد مدارس في القاعدة!");
//        } else {
//            System.out.println("✅ عدد المدارس: " + schools.size());
//            for (School s : schools) {
//                System.out.println("   - " + s.getSchoolId() + ": " + s.getSchoolName() + 
//                                 " (" + s.getRegion() + ", " + s.getSchoolTypeArabic() + ")");
//            }
//        }
//        
//        // 4. اختبر التحقق من التكرار
//        System.out.println("4. اختتبار التكرار...");
//        boolean exists = dao.exists("مدرسة الاختبار");
//        System.out.println("   المدرسة موجودة: " + exists);
//        
//        System.out.println("=== انتهى الاختبار ===");
//    }
//}