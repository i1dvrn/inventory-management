package com.inventory.model;

public class School {

    private int schoolId;
    private String schoolName;
    private String region;        // المنطقة الجديدة
    private String schoolType;    // نوع المدرسة: BASIC, SECONDARY, BOTH

    // كونستركتور عند القراءة من DB (مع جميع الحقول)
    public School(int schoolId, String schoolName, String region, String schoolType) {
        this.schoolId = schoolId;
        this.schoolName = schoolName;
        this.region = region;
        this.schoolType = schoolType;
    }

    // كونستركتور عند إضافة مدرسة جديدة (بدون ID)
    public School(String schoolName, String region, String schoolType) {
        this.schoolName = schoolName;
        this.region = region;
        this.schoolType = schoolType;
    }

    // كونستركتور قديم للتوافق (مع افتراضات)
    public School(int schoolId, String schoolName) {
        this(schoolId, schoolName, "غير محدد", "BOTH");
    }

    public School(String schoolName) {
        this(schoolName, "غير محدد", "BOTH");
    }

    // ========== Getters and Setters ==========
    public int getSchoolId() {
        return schoolId;
    }

    public void setSchoolId(int schoolId) {
        this.schoolId = schoolId;
    }

    public String getSchoolName() {
        return schoolName;
    }

    public void setSchoolName(String schoolName) {
        this.schoolName = schoolName;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getSchoolType() {
        return schoolType;
    }

    public void setSchoolType(String schoolType) {
        this.schoolType = schoolType;
    }

    // ========== دوال مساعدة Helper Methods ==========
    
    /**
     * ترجمة نوع المدرسة إلى نص عربي
     */
    public String getSchoolTypeArabic() {
        switch(schoolType.toUpperCase()) {
            case "BASIC": return "أساسي فقط";
            case "SECONDARY": return "ثانوي فقط";
            case "BOTH": return "أساسي وثانوي";
            default: return schoolType;
        }
    }

    /**
     * هل المدرسة أساسية؟
     */
    public boolean isBasic() {
        return "BASIC".equalsIgnoreCase(schoolType) || "BOTH".equalsIgnoreCase(schoolType);
    }
    
    /**
     * هل المدرسة ثانوية؟
     */
    public boolean isSecondary() {
        return "SECONDARY".equalsIgnoreCase(schoolType) || "BOTH".equalsIgnoreCase(schoolType);
    }

    /**
     * الحصول على أسماء أنواع المدارس للواجهة
     */
    public static String[] getAllSchoolTypes() {
        return new String[] {"أساسي فقط", "ثانوي فقط", "أساسي وثانوي"};
    }

    /**
     * تحويل النوع العربي إلى كود إنجليزي
     */
    public static String parseSchoolType(String arabicType) {
        switch(arabicType) {
            case "أساسي فقط": return "BASIC";
            case "ثانوي فقط": return "SECONDARY";
            case "أساسي وثانوي": return "BOTH";
            default: return "BOTH";
        }
    }

    /**
     * هل النوع صحيح؟
     */
    public static boolean isValidSchoolType(String type) {
        return "BASIC".equalsIgnoreCase(type) || 
               "SECONDARY".equalsIgnoreCase(type) || 
               "BOTH".equalsIgnoreCase(type);
    }

    @Override
    public String toString() {
        return "School{" +
                "id=" + schoolId +
                ", name='" + schoolName + '\'' +
                ", region='" + region + '\'' +
                ", type=" + schoolType + " (" + getSchoolTypeArabic() + ")" +
                '}';
    }
}