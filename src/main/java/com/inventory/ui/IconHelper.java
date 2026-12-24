package com.inventory.ui;

import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/**
 * كلاس مساعد لإنشاء أيقونات SVG عصرية للنظام
 * التصميم مستوحى من Heroicons
 */
public class IconHelper {

    // --- الدالة الأساسية لبناء أيقونة ---
    private static StackPane createIcon(String svgPath, String color, double size, double strokeWidth) {
        SVGPath path = new SVGPath();
        path.setContent(svgPath);
        path.setFill(null);
        path.setStroke(Color.web(color));
        path.setStrokeWidth(strokeWidth);
        path.setStrokeLineCap(StrokeLineCap.ROUND);
        path.setStrokeLineJoin(StrokeLineJoin.ROUND);

        // ضبط الحجم عبر الـ Scale لسهولة التحكم
        double scale = size / 24.0; // القياس الافتراضي لـ Heroicons هو 24
        path.setScaleX(scale);
        path.setScaleY(scale);

        StackPane container = new StackPane(path);
        container.setPrefSize(size, size);
        return container;
    }

    // 1. أيقونة لوحة التحكم (Dashboard)
    public static StackPane createDashboardIcon(String color) {
        return createIcon("M4 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2V6zM14 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2V6zM4 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2v-2zM14 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2v-2z", color, 24, 2);
    }

    // 2. أيقونة المخزون (Inventory / Cube)
    public static StackPane createInventoryIcon(String color) {
        return createIcon("M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4", color, 24, 2);
    }

    // 3. أيقونة الكتب (Books)
    public static StackPane createBookIcon(String color) {
        return createIcon("M12 6.253v13m0-13C10.832 5.477 9.246 5 7.5 5S4.168 5.477 3 6.253v13C4.168 18.477 5.754 18 7.5 18s3.332.477 4.5 1.253m0-13C13.168 5.477 14.754 5 16.5 5c1.747 0 3.332.477 4.5 1.253v13C19.832 18.477 18.247 18 16.5 18c-1.746 0-3.332.477-4.5 1.253", color, 24, 2);
    }

    // 4. أيقونة المدارس (School / Building)
    public static StackPane createSchoolIcon(String color) {
        return createIcon("M19 21V5a2 2 0 00-2-2H7a2 2 0 00-2 2v16m14 0h2m-2 0h-5m-9 0H3m2 0h5M9 7h1m-1 4h1m4-4h1m-1 4h1m-5 10v-5a1 1 0 011-1h2a1 1 0 011 1v5m-4 0h4", color, 24, 2);
    }

    // 5. أيقونة التوزيع (Arrow Out / Distribute)
    public static StackPane createDistributeIcon(String color) {
        return createIcon("M12 19l9 2-9-18-9 18 9-2zm0 0v-8", color, 24, 2);
    }

    // 6. أيقونة الاستلام (Arrow In / Receive)
    public static StackPane createReceiveIcon(String color) {
        return createIcon("M7 16l-4-4m0 0l4-4m-4 4h18", color, 24, 2);
    }

    // 7. أيقونة السجل (History / Clock)
    public static StackPane createHistoryIcon(String color) {
        return createIcon("M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z", color, 24, 2);
    }

    // 8. أيقونة التقارير (Reports / Document)
    public static StackPane createReportIcon(String color) {
        return createIcon("M9 17v-2m3 2v-4m3 4v-6m2 10H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z", color, 24, 2);
    }

    // 9. أيقونة البحث (Search / Magnifier)
    public static StackPane createSearchIcon(String color) {
        return createIcon("M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z", color, 24, 2);
    }

    // 10. أيقونة الحذف (Trash)
    public static StackPane createTrashIcon(String color) {
        return createIcon("M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16", color, 20, 2);
    }

    // 11. أيقونة الإضافة (Plus)
    public static StackPane createPlusIcon(String color) {
        return createIcon("M12 4v16m8-8H4", color, 24, 2);
    }

    // 12. شعار التطبيق (Logo - الكتاب الأبيض)
    public static StackPane createLogoIcon() {
        return createIcon("M12 6.253v13m0-13C10.832 5.477 9.246 5 7.5 5S4.168 5.477 3 6.253v13C4.168 18.477 5.754 18 7.5 18s3.332.477 4.5 1.253m0-13C13.168 5.477 14.754 5 16.5 5c1.747 0 3.332.477 4.5 1.253v13C19.832 18.477 18.247 18 16.5 18c-1.746 0-3.332.477-4.5 1.253", "#FFFFFF", 32, 2);
    }
}