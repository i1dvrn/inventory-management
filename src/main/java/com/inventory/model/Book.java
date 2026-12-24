package com.inventory.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * نموذج الكتاب — النسخة المحدَّثة مع دعم الصفوف المتعددة وعرض ذكي للنطاقات.
 *
 * التغيير الجوهري:
 *  - حقل grade (int) → grades (List<Integer>)
 *  - كل كتاب يمكن أن ينتمي لأكثر من صف دراسي واحد في آنٍ واحد.
 *  - الأكواد المدمجة 101-104 أُلغيت تماماً؛ تُدار العلاقة عبر جدول book_grades.
 *  - دالة getGradeName() تعرض النطاقات بشكل مختصر وذكي حسب قواعد محددة.
 */
public class Book {

    private int id;
    private String bookCode;
    private String bookName;
    private int quantity;
    private List<Integer> grades = new ArrayList<>();   // ← متعدد

    // ========== Constructors ==========

    /** كونستركتور كامل مع قائمة صفوف (للجلب من قاعدة البيانات) */
    public Book(int id, String bookCode, String bookName,
                int quantity, List<Integer> grades) {
        this.id          = id;
        this.bookCode    = bookCode;
        this.bookName    = bookName;
        this.setQuantity(quantity);
        this.grades      = (grades != null) ? new ArrayList<>(grades) : new ArrayList<>();
    }

    /** كونستركتور للتوافق مع الكود القديم (يتجاهل edition_year) */
    public Book(int id, String bookCode, String bookName,
                int quantity, List<Integer> grades, String ignoredEditionYear) {
        this(id, bookCode, bookName, quantity, grades);
    }

    /** كونستركتور للإضافة الجديدة (بدون id) */
    public Book(String bookCode, String bookName,
                int quantity, List<Integer> grades) {
        this(0, bookCode, bookName, quantity, grades);
    }

    /** كونستركتور للتوافق مع الكود القديم (يتجاهل edition_year) */
    public Book(String bookCode, String bookName,
                int quantity, List<Integer> grades, String ignoredEditionYear) {
        this(0, bookCode, bookName, quantity, grades);
    }

    /** كونستركتور فارغ */
    public Book() {}

    // ========== Getters and Setters ==========

    public int getId()             { return id; }
    public void setId(int id)      { this.id = id; }

    public String getBookCode()                 { return bookCode; }
    public void   setBookCode(String bookCode)  { this.bookCode = bookCode; }

    public String getBookName()                 { return bookName; }
    public void   setBookName(String bookName)  { this.bookName = bookName; }

    public int  getQuantity() { return quantity; }
    public void setQuantity(int quantity) {
        if (quantity < 0) throw new IllegalArgumentException("الكمية لا يمكن أن تكون سالبة");
        this.quantity = quantity;
    }

    public List<Integer> getGrades()                     { return grades; }
    public void          setGrades(List<Integer> grades) {
        this.grades = (grades != null) ? new ArrayList<>(grades) : new ArrayList<>();
    }

    /** للتوافق مع الكود القديم — يُعيد الصف الأول فقط (أو 0 إن لم توجد صفوف) */
    public int getGrade() {
        return grades.isEmpty() ? 0 : grades.get(0);
    }

    /** إضافة صف واحد إلى قائمة صفوف الكتاب (إن لم يكن موجوداً) */
    public void addGrade(int grade) {
        if (!grades.contains(grade)) grades.add(grade);
    }

    /** للتوافق مع الكود القديم — تُعيد دائماً فارغاً لأن الطبعة أُزيلت */
    public String getEditionYear()                     { return ""; }
    public void   setEditionYear(String editionYear)   { /* تم إيقاف هذا الحقل */ }



    // ========== دالة عرض الصفوف الذكية ==========

    /**
     * يُعيد أسماء جميع الصفوف مفصولةً بشكل ذكي.
     * - إذا كانت القائمة تحتوي على رقم واحد فقط → يعرض الاسم الكامل.
     * - إذا كانت القائمة تحتوي على عدة أرقام متصلة (كل رقم = سابقه +1):
     *   - جميع الأرقام ≤ 9 (أساسي):
     *        * إذا كان العدد = 2: "الأول والثاني من مرحلة التعليم الأساسي"
     *        * إذا كان العدد > 2: "من الأول إلى الرابع من مرحلة التعليم الأساسي"
     *   - جميع الأرقام ≥ 10 (ثانوي):
     *     - تحديد القسم (علمي/أدبي/مشترك) بناءً على الأرقام.
     *     - إذا كان عدد الصفوف = 2:
     *       - إذا كانا يمثلان نفس السنة بقسميها (11 و12) أو (13 و14):
     *         "الثانية من مرحلة التعليم الثانوي (علمي وأدبي)"
     *       - غير ذلك: "الأولى والثانية من مرحلة التعليم الثانوي (علمي)"
     *     - إذا كان عدد الصفوف > 2:
     *       "من الأولى إلى الثالثة من مرحلة التعليم الثانوي (مشترك)"
     * - إذا كانت القائمة غير متصلة → يعرض الأسماء الكاملة مفصولة بـ " | ".
     */
    public String getGradeName() {
        if (grades.isEmpty()) return "غير محدد";

        // نسخة مرتبة
        List<Integer> sorted = new ArrayList<>(grades);
        Collections.sort(sorted);

        // حالة رقم واحد
        if (sorted.size() == 1) {
            return gradeToName(sorted.get(0));
        }

        // فحص التوالى (consecutive)
        boolean consecutive = true;
        for (int i = 1; i < sorted.size(); i++) {
            if (sorted.get(i) != sorted.get(i - 1) + 1) {
                consecutive = false;
                break;
            }
        }

        if (!consecutive) {
            // غير متصلة → عرض كل الأسماء
            return sorted.stream()
                         .map(Book::gradeToName)
                         .collect(Collectors.joining(" | "));
        }

        // ------ هنا الأرقام متصلة ------
        int first = sorted.get(0);
        int last  = sorted.get(sorted.size() - 1);

        // كلها أساسي (1-9)
        if (last <= 9) {
            String firstName = extractBasicShortName(first);
            String lastName  = extractBasicShortName(last);
            // التعديل المطلوب: إذا كان عدد الصفوف = 2 نستخدم "و" بدلاً من "من...إلى"
            if (sorted.size() == 2) {
                return firstName + " و " + lastName + " من مرحلة التعليم الأساسي";
            } else {
                return "من " + firstName + " إلى " + lastName + " من مرحلة التعليم الأساسي";
            }
        }

        // كلها ثانوي (≥10) لأنها متصلة و last>9 يضمن أن first≥10 أيضاً
        // تحديد القسم
        String section = determineSecondarySection(sorted);

        // أسماء مختصرة للثانوي
        String firstShort = extractSecondaryShortName(first);
        String lastShort  = extractSecondaryShortName(last);

        // إذا كان العدد = 2
        if (sorted.size() == 2) {
            // حالات خاصة: (11,12) أو (13,14) → نفس السنة بقسميها
            if (first == 11 && last == 12) {
                return "الثانية من مرحلة التعليم الثانوي (مشترك)";
            }
            if (first == 13 && last == 14) {
                return "الثالثة من مرحلة التعليم الثانوي (مشترك)";
            }
            // غير ذلك: مثلاً (10,11) أو (12,13) → نستخدم "و"
            return firstShort + " و " + lastShort + " من مرحلة التعليم الثانوي" + (section.isEmpty() ? "" : " (" + section + ")");
        }

        // عدد > 2 → نستخدم "من ... إلى"
        return "من " + firstShort + " إلى " + lastShort + " من مرحلة التعليم الثانوي" + (section.isEmpty() ? "" : " (" + section + ")");
    }

    // ========== دوال مساعدة خاصة ==========

    /** استخراج أول كلمة من اسم الصف الأساسي (مثلاً "الأول" من "الأول من التعليم الأساسي") */
    private static String extractBasicShortName(int grade) {
        String full = gradeToName(grade); // مثلاً "الأول من التعليم الأساسي"
        int idx = full.indexOf(' ');
        if (idx > 0) return full.substring(0, idx);
        return full; // احتياطي
    }

    /** استخراج الاسم المختصر للصف الثانوي (الأولى، الثانية، الثالثة) */
    private static String extractSecondaryShortName(int grade) {
        switch (grade) {
            case 10: return "الأولى";
            case 11: case 12: return "الثانية";
            case 13: case 14: return "الثالثة";
            default: return "";
        }
    }

    /** تحديد قسم المرحلة الثانوية (علمي / أدبي / مشترك / "") بناءً على قائمة الأرقام */
    private static String determineSecondarySection(List<Integer> grades) {
        boolean hasScientific = grades.stream().anyMatch(g -> g == 11 || g == 13);
        boolean hasLiterary   = grades.stream().anyMatch(g -> g == 12 || g == 14);
        if (hasScientific && hasLiterary) return "مشترك";
        if (hasScientific) return "علمي";
        if (hasLiterary) return "أدبي";
        return ""; // فقط الصف 10
    }

    // ========== Helper Methods ==========

    /** تحويل رقم الصف إلى اسمه المختصر (للعرض الداخلي والجداول) */
    public static String gradeToName(int grade) {
        switch (grade) {
            case 1:  return "الأول من التعليم الأساسي";
            case 2:  return "الثاني من التعليم الأساسي";
            case 3:  return "الثالث من التعليم الأساسي";
            case 4:  return "الرابع من التعليم الأساسي";
            case 5:  return "الخامس من التعليم الأساسي";
            case 6:  return "السادس من التعليم الأساسي";
            case 7:  return "السابع من التعليم الأساسي";
            case 8:  return "الثامن من التعليم الأساسي";
            case 9:  return "التاسع من التعليم الأساسي";
            case 10: return "الأولى بمرحلة التعليم الثانوي";
            case 11: return "الثانية بمرحلة التعليم الثانوي (القسم العلمي)";
            case 12: return "الثانية بمرحلة التعليم الثانوي (القسم الأدبي)";
            case 13: return "الثالثة بمرحلة التعليم الثانوي (القسم العلمي)";
            case 14: return "الثالثة بمرحلة التعليم الثانوي (القسم الأدبي)";
            default: return "غير محدد (" + grade + ")";
        }
    }

    /** هل ينتمي الكتاب لأي صف أساسي؟ */
    public boolean isBasic() {
        return grades.stream().anyMatch(g -> g >= 1 && g <= 9);
    }

    /** هل ينتمي الكتاب لأي صف ثانوي؟ */
    public boolean isSecondary() {
        return grades.stream().anyMatch(g -> g >= 10 && g <= 14);
    }

    public String getStage() {
        boolean b = isBasic(), s = isSecondary();
        if (b && s) return "أساسي وثانوي";
        if (b)      return "أساسي";
        if (s)      return "ثانوي";
        return "غير معروف";
    }

    // ========== Override Methods ==========

    @Override
    public String toString() {
        return "Book{id=" + id +
               ", code='" + bookCode + '\'' +
               ", name='" + bookName + '\'' +
               ", grades=" + grades +
               ", quantity=" + quantity + '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Book book = (Book) o;
        return id == book.id &&
               Objects.equals(bookCode, book.bookCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, bookCode);
    }

    // ========== Static Methods ==========

    /**
     * أسماء الصفوف الـ 14 الفردية فقط (بدون الأكواد المدمجة 101-104 الملغاة).
     * الترتيب مطابق لأرقام الصفوف 1-14 — أي العنصر [i] يقابل الصف رقم (i+1).
     */
    public static String[] getAllGradeNames() {
        return new String[] {
            "الأول من التعليم الأساسي",          // 1
            "الثاني من التعليم الأساسي",          // 2
            "الثالث من التعليم الأساسي",          // 3
            "الرابع من التعليم الأساسي",          // 4
            "الخامس من التعليم الأساسي",          // 5
            "السادس من التعليم الأساسي",          // 6
            "السابع من التعليم الأساسي",          // 7
            "الثامن من التعليم الأساسي",          // 8
            "التاسع من التعليم الأساسي",          // 9
            "الأولى بمرحلة التعليم الثانوي",      // 10
            "الثانية بمرحلة التعليم الثانوي (القسم العلمي)",  // 11
            "الثانية بمرحلة التعليم الثانوي (القسم الأدبي)",  // 12
            "الثالثة بمرحلة التعليم الثانوي (القسم العلمي)",  // 13
            "الثالثة بمرحلة التعليم الثانوي (القسم الأدبي)"   // 14
        };
    }

    /**
     * تحويل الاسم الكامل للصف إلى رقمه.
     * الأكواد 101-104 أُلغيت — لا تُعاد.
     */
    public static int parseGradeFromName(String gradeName) {
        switch (gradeName) {
            case "الأول من التعليم الأساسي":   return 1;
            case "الثاني من التعليم الأساسي":   return 2;
            case "الثالث من التعليم الأساسي":   return 3;
            case "الرابع من التعليم الأساسي":   return 4;
            case "الخامس من التعليم الأساسي":   return 5;
            case "السادس من التعليم الأساسي":   return 6;
            case "السابع من التعليم الأساسي":   return 7;
            case "الثامن من التعليم الأساسي":   return 8;
            case "التاسع من التعليم الأساسي":   return 9;
            case "الأولى بمرحلة التعليم الثانوي":                         return 10;
            case "الثانية بمرحلة التعليم الثانوي (القسم العلمي)":          return 11;
            case "الثانية بمرحلة التعليم الثانوي (القسم الأدبي)":          return 12;
            case "الثالثة بمرحلة التعليم الثانوي (القسم العلمي)":          return 13;
            case "الثالثة بمرحلة التعليم الثانوي (القسم الأدبي)":          return 14;
            default: return 0;
        }
    }
}