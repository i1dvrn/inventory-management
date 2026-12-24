package com.inventory.service;

import com.inventory.model.FurnitureTransaction;
import org.apache.poi.xwpf.usermodel.*;
import org.apache.xmlbeans.XmlCursor;

import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRPr;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * خدمة تصدير أذونات صرف الأثاث إلى ملفات Word (.docx)
 *
 * ═══════════════════════════════════════════════════════════════
 *  بنية قالب ff.docx
 * ═══════════════════════════════════════════════════════════════
 *
 * ── الترويسة (header1.xml) ─────────────────────────────────────
 *  جدول 1 (3 أعمدة):
 *    عمود أوسط: اسم المؤسسة (ثابت)
 *               + فقرة تحتوي "رقم إذن الصرف !"  ←  ! يُستبدل برقم الإذن
 *
 *  فقرات بعد الجدول:
 *    فقرة 1: "التاريخ : ## / ** / &&&&"
 *               ##   = اليوم   ←  يُستبدل تلقائياً من LocalDate.now()
 *               **   = الشهر   ←  يُستبدل تلقائياً
 *               &&&& = السنة   ←  يُستبدل تلقائياً
 *               (كل رمز في run منفصل مع lang ar-LY → يُصحَّح إلى en-US)
 *    فقرة 3: "... إلى مدرسة :  SC_NA"  ←  SC_NA يُستبدل باسم المدرسة
 *
 * ── جسم الوثيقة (document.xml) ─────────────────────────────────
 *  جدول بيانات — 5 أعمدة:
 *    0: رقم | 1: اسم الصنف ومواصفاته | 2: الوحدة | 3: العدد المصروف | 4: ملاحظات
 */
public class FurnitureExportService {

    public void exportToWord(
            InputStream templateStream,
            String outputPath,
            String schoolName,
            String orderDate,   // محتفَظ به للتوافق مع الكود القديم، غير مستخدم — يُحسَب تلقائياً
            String orderId,
            List<FurnitureTransaction> items) {

        if (templateStream == null) {
            throw new RuntimeException("لم يتم العثور على قالب ff.docx في الموارد (resources)");
        }

        try (XWPFDocument document = new XWPFDocument(templateStream)) {

            // ── 1. حساب التاريخ تلقائياً (أرقام غربية صريحة) ────────────
            LocalDate today = LocalDate.now();
            String day   = String.format(Locale.US, "%d", today.getDayOfMonth());
            String month = String.format(Locale.US, "%d", today.getMonthValue());
            String year  = String.format(Locale.US, "%d", today.getYear());

            // ── 2. تعبئة الترويسة ────────────────────────────────────────
            for (XWPFHeader header : document.getHeaderList()) {

                // أ) البحث في جداول الترويسة عن "!" لاستبداله برقم الإذن
                for (XWPFTable tbl : header.getTables()) {
                    for (XWPFTableRow row : tbl.getRows()) {
                        for (XWPFTableCell cell : row.getTableCells()) {
                            for (XWPFParagraph p : cell.getParagraphs()) {
                                replaceRunExact(p, "!", orderId);
                            }
                        }
                    }
                }

                // ب) البحث في فقرات الترويسة
                for (XWPFParagraph p : header.getParagraphs()) {
                    String text = getParaText(p);

                    // فقرة التاريخ: تحتوي على ## و ** و &&&&
                    if (text.contains("##") || text.contains("**") || text.contains("&&&&")) {
                        replaceDateRuns(p, day, month, year);
                        continue;
                    }

                    // فقرة اسم المدرسة: تحتوي على SC_NA
                    if (text.contains("SC_NA")) {
                        replaceRunExact(p, "SC_NA", schoolName);
                        // إضافة RTL لمنع قلب الأقواس في أسماء المدارس
                        applyRtlToParagraph(p);
                    }
                }
            }

            // ── 3. تعبئة جدول البيانات (5 أعمدة) ────────────────────────
            if (document.getTables().isEmpty()) {
                throw new RuntimeException("القالب لا يحتوي على جدول بيانات.");
            }

            XWPFTable table = document.getTables().get(0);
            applyTableStyle(table);

            // حذف صفوف البيانات القديمة (الإبقاء على صف الرأس فقط)
            int totalRows = table.getNumberOfRows();
            for (int r = totalRows - 1; r >= 1; r--) {
                table.removeRow(r);
            }

            // إضافة صف لكل صنف
            for (int i = 0; i < items.size(); i++) {
                FurnitureTransaction item = items.get(i);
                XWPFTableRow row = table.createRow();
                ensureCells(row, 5);

                setCell(row, 0, String.valueOf(i + 1),              ParagraphAlignment.CENTER);
                setCell(row, 1, item.getItemName(),                 ParagraphAlignment.RIGHT);
                setCell(row, 2, item.getUnitName(),                 ParagraphAlignment.CENTER);
                setCell(row, 3, String.valueOf(item.getQuantityIssued()), ParagraphAlignment.CENTER);
                setCell(row, 4, "",                                 ParagraphAlignment.RIGHT);
            }

            // ── 4. حفظ الملف ─────────────────────────────────────────────
            try (FileOutputStream fos = new FileOutputStream(outputPath)) {
                document.write(fos);
            }

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("خطأ أثناء توليد ملف الوورد: " + e.getMessage(), e);
        }
    }

    /** Overload للتوافق مع الكود القديم (بدون orderId). */
    public void exportToWord(
            InputStream templateStream,
            String outputPath,
            String schoolName,
            String orderDate,
            List<FurnitureTransaction> items) {
        exportToWord(templateStream, outputPath, schoolName, orderDate, "", items);
    }

    // =========================================================================
    //  استبدال التاريخ — كل مكوّن في run منفصل مع تصحيح اللغة
    // =========================================================================

    /**
     * التاريخ في القالب موزَّع على runs منفصلة:
     *   Run يحتوي "##"   → يُستبدل باليوم
     *   Run يحتوي "**"   → يُستبدل بالشهر
     *   Run يحتوي "&&&&" → يُستبدل بالسنة
     *
     * كل run له lang bidi="ar-LY" يُسبّب ظهور أرقام عربية-هندية.
     * الحل: استبدال النص + تغيير bidi إلى en-US في نفس الـ run.
     */
    private void replaceDateRuns(XWPFParagraph para, String day, String month, String year) {
        for (XWPFRun run : para.getRuns()) {
            String text = run.getText(0);
            if (text == null) continue;

            String replacement = null;
            if (text.contains("##"))   replacement = text.replace("##",   day);
            if (text.contains("**"))   replacement = text.replace("**",   month);
            if (text.contains("&&&&")) replacement = text.replace("&&&&", year);

            if (replacement != null) {
                run.setText(replacement, 0);
                // تصحيح اللغة لمنع تحويل الأرقام إلى عربية-هندية
                fixLangToEnUS(run);
            }
        }
    }

    /**
     * يُعيِّن bidi language للـ run إلى en-US لإجبار Word
     * على عرض الأرقام بالصيغة الغربية (0-9) بدلاً من العربية-الهندية (٠-٩).
     */
    /**
     * يُعيِّن bidi language للـ run إلى en-US لمنع Word من عرض أرقام عربية-هندية.
     * يستخدم XmlCursor لتعديل الـ attribute في مكانه مباشرةً داخل شجرة الوثيقة،
     * متجنباً XmlValueDisconnectedException الناتجة عن إنشاء كائنات XML خارجية.
     */
    private void fixLangToEnUS(XWPFRun run) {
        try {
            final String W_NS = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";
            final String XPATH =
                "declare namespace w='" + W_NS + "' .//w:lang";

            org.apache.xmlbeans.XmlCursor cursor = run.getCTR().newCursor();
            cursor.selectPath(XPATH);
            while (cursor.toNextSelection()) {
                // تعديل قيمة w:bidi في مكانها دون فصل الكائن عن الشجرة
                cursor.setAttributeText(
                    new javax.xml.namespace.QName(W_NS, "bidi"), "en-US");
            }
            cursor.dispose();
        } catch (Exception ignored) {
            // إذا فشل التعديل، الأرقام الغربية من Locale.US تبقى صحيحة في معظم الحالات
        }
    }

    // =========================================================================
    //  استبدال نص محدد في run واحد — للـ placeholders البسيطة
    // =========================================================================

    /**
     * يبحث عن أول run يحتوي على placeholder تماماً ثم يستبدله.
     * مناسب لـ: SC_NA (اسم المدرسة) و ! (رقم الإذن).
     *
     * يدعم أيضاً الـ placeholders الموزَّعة على runs متعددة
     * عبر دمج النص ثم الكتابة في الـ run الأول.
     */
    private void replaceRunExact(XWPFParagraph para, String placeholder, String replacement) {
        // أولاً: فحص سريع بالبحث run بrun
        for (XWPFRun run : para.getRuns()) {
            String text = run.getText(0);
            if (text != null && text.contains(placeholder)) {
                run.setText(text.replace(placeholder, replacement != null ? replacement : ""), 0);
                return;
            }
        }

        // ثانياً: إذا كان الـ placeholder موزَّعاً على runs متعددة
        StringBuilder full = new StringBuilder();
        for (XWPFRun run : para.getRuns()) {
            String t = run.getText(0);
            full.append(t != null ? t : "");
        }
        if (!full.toString().contains(placeholder)) return;

        String updated = full.toString().replace(placeholder, replacement != null ? replacement : "");
        List<XWPFRun> runs = para.getRuns();
        for (int i = 0; i < runs.size(); i++) {
            runs.get(i).setText(i == 0 ? updated : "", 0);
        }
    }

    // =========================================================================
    //  دوال مساعدة
    // =========================================================================

    /**
     * يُضيف <w:bidi/> على الفقرة و<w:rtl/> على كل run فيها
     * لضمان عرض الأقواس بالاتجاه الصحيح في النصوص العربية المختلطة.
     */
    private void applyRtlToParagraph(XWPFParagraph para) {
        final String W_NS = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";

        // <w:bidi/> على الفقرة
        CTPPr ppr = para.getCTP().isSetPPr()
                ? para.getCTP().getPPr()
                : para.getCTP().addNewPPr();
        if (!ppr.isSetBidi()) ppr.addNewBidi();

        // <w:rtl/> على كل run عبر XmlCursor
        for (XWPFRun run : para.getRuns()) {
            CTRPr rpr = run.getCTR().isSetRPr()
                    ? run.getCTR().getRPr()
                    : run.getCTR().addNewRPr();
            XmlCursor cursor = rpr.newCursor();
            cursor.toEndToken();
            cursor.beginElement(new javax.xml.namespace.QName(W_NS, "rtl"));
            cursor.dispose();
        }
    }

    /** تجميع النص الكامل لفقرة من جميع الـ runs. */
    private String getParaText(XWPFParagraph para) {
        StringBuilder sb = new StringBuilder();
        for (XWPFRun run : para.getRuns()) {
            String t = run.getText(0);
            if (t != null) sb.append(t);
        }
        return sb.toString();
    }

    /** تطبيق تنسيق عام على جدول البيانات (تغميق صف الرأس). */
    private void applyTableStyle(XWPFTable table) {
        if (table.getNumberOfRows() > 0) {
            XWPFTableRow headerRow = table.getRow(0);
            for (XWPFTableCell cell : headerRow.getTableCells()) {
                for (XWPFParagraph p : cell.getParagraphs()) {
                    p.setAlignment(ParagraphAlignment.CENTER);
                    for (XWPFRun run : p.getRuns()) {
                        run.setBold(true);
                        run.setFontSize(12);
                    }
                    if (p.getRuns().isEmpty()) {
                        p.createRun().setBold(true);
                    }
                }
                setCellBackground(cell, "4472C4");
                for (XWPFParagraph p : cell.getParagraphs()) {
                    for (XWPFRun run : p.getRuns()) {
                        run.setColor("FFFFFF");
                    }
                }
            }
        }
    }

    private void setCellBackground(XWPFTableCell cell, String color) {
        try {
            final String W_NS = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";

            org.apache.xmlbeans.XmlCursor cursor = cell.getCTTc().newCursor();

            // ابحث عن w:tcPr، أو أنشئها إذا لم تكن موجودة
            cursor.toFirstChild(); // الانتقال إلى أول عنصر فرعي
            boolean foundTcPr = false;
            do {
                if ("tcPr".equals(cursor.getName() != null ? cursor.getName().getLocalPart() : "")) {
                    foundTcPr = true;
                    break;
                }
            } while (cursor.toNextSibling());

            if (!foundTcPr) {
                // أعد المؤشر إلى بداية الخلية وأضف w:tcPr
                cursor.toStartDoc();
                cursor.toFirstChild();
                cursor.toFirstChild();
                cursor.insertElement(new javax.xml.namespace.QName(W_NS, "tcPr"));
                cursor.toPrevSibling();
            }

            // أضف w:shd داخل w:tcPr
            cursor.toFirstChild();
            cursor.insertElement(new javax.xml.namespace.QName(W_NS, "shd"));
            cursor.toPrevSibling();
            cursor.setAttributeText(new javax.xml.namespace.QName(W_NS, "val"),   "clear");
            cursor.setAttributeText(new javax.xml.namespace.QName(W_NS, "color"), "auto");
            cursor.setAttributeText(new javax.xml.namespace.QName(W_NS, "fill"),  color);

            cursor.dispose();
        } catch (Exception ignored) {
            // التلوين اختياري — إذا فشل يُكمِل بدون لون خلفية
        }
    }

    private void ensureCells(XWPFTableRow row, int count) {
        while (row.getTableCells().size() < count) {
            row.addNewTableCell();
        }
    }

private void setCell(XWPFTableRow row, int index, String text, ParagraphAlignment align) {
    XWPFTableCell cell = row.getCell(index);
    if (cell == null) return;

    // توسيط عمودي
    cell.setVerticalAlignment(XWPFTableCell.XWPFVertAlign.CENTER);

    // مسح كل الفقرات القديمة نهائياً
    int pCount = cell.getParagraphs().size();
    for (int i = pCount - 1; i >= 0; i--) {
        cell.removeParagraph(i);
    }

    XWPFParagraph p = cell.addParagraph();

    // فرض التوسيط أفقياً
    p.setAlignment(align);

    // إلغاء أي محاذاة موروثة
    p.getCTP().getPPr().unsetJc();

    // ① <w:bidi/> على الفقرة — يمنع قلب الأقواس
    CTPPr ppr = p.getCTP().isSetPPr()
            ? p.getCTP().getPPr()
            : p.getCTP().addNewPPr();
    if (!ppr.isSetBidi()) ppr.addNewBidi();

    XWPFRun run = p.createRun();
    run.setText(text);
    run.setFontSize(12);

    // ② <w:rtl/> على الـ Run عبر XmlCursor
    CTRPr rpr = run.getCTR().isSetRPr()
            ? run.getCTR().getRPr()
            : run.getCTR().addNewRPr();
    XmlCursor cursor = rpr.newCursor();
    cursor.toEndToken();
    cursor.beginElement(new javax.xml.namespace.QName(
        "http://schemas.openxmlformats.org/wordprocessingml/2006/main", "rtl"));
    cursor.dispose();
}
}