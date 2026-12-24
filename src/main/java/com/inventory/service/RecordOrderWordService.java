package com.inventory.service;

import com.inventory.model.RecordTransaction;
import org.apache.poi.xwpf.usermodel.*;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTLang;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STVerticalJc;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

public class RecordOrderWordService {

    private static final String FONT_NAME = "Arial";

    public void generateOrder(String outputPath,
                              String schoolName,
                              String region,
                              long   orderId,
                              List<RecordTransaction> items) throws IOException {

        try (InputStream tpl = TemplateManager.getTemplateStream("OrderRec.docx");
             XWPFDocument document = new XWPFDocument(tpl)) {

            LocalDate today = LocalDate.now();
            int startYear = (today.getMonthValue() >= 8) ? today.getYear() : today.getYear() - 1;
            int endYear   = startYear + 1;

            // --- معالجة الترويسة (إن وجدت) ---
            XWPFHeader header = findDefaultHeader(document);
            if (header != null) {
                fillHeader(header,
                        schoolName, region, orderId,
                        startYear, endYear,
                        today.getDayOfMonth(),
                        today.getMonthValue(),
                        today.getYear());
            }

            // --- جدول البيانات (أول جدول في الجسم) ---
            if (document.getTables().isEmpty()) {
                throw new IOException("القالب لا يحتوي على جدول بيانات في الجسم.");
            }

            XWPFTable dataTable = document.getTables().get(0);

            int seq = 1;
            for (RecordTransaction t : items) {
                XWPFTableRow row = dataTable.createRow();

                // القالب الجديد يحتوي على 4 أعمدة: رقم، اسم السجل، العدد، ملاحظات
                setCellCentered(row, 0, String.valueOf(seq++));
                setCellCentered(row, 1, t.getItemName());
                setCellCentered(row, 2, String.valueOf(t.getQuantityIssued()));
                setCellCentered(row, 3, ""); // ملاحظات (اختياري)
            }

            try (FileOutputStream fos = new FileOutputStream(outputPath)) {
                document.write(fos);
            }
        }
    }

    // ================ الترويسة ================

    private XWPFHeader findDefaultHeader(XWPFDocument document) {
        for (XWPFHeader h : document.getHeaderList()) {
            if (!h.getTables().isEmpty()) return h;
        }
        return document.getHeaderList().isEmpty() ? null : document.getHeaderList().get(0);
    }

    private void fillHeader(XWPFHeader header,
                            String schoolName, String region,
                            long orderId,
                            int startYear, int endYear,
                            int day, int month, int year) {

        // 1) استبدال العلامات النائبة في جداول الترويسة
        List<XWPFTable> tables = header.getTables();
        if (!tables.isEmpty()) {
            XWPFTable tbl0 = tables.get(0);
            XWPFTableRow row0 = tbl0.getRow(0);

            if (row0 != null && row0.getTableCells().size() > 1) {
                replaceAcademicYear(row0.getCell(1), startYear, endYear);
            }
            if (row0 != null && row0.getTableCells().size() > 2) {
                replaceDateInCell(row0.getCell(2), day, month, year);
            }
        }

        if (tables.size() > 1) {
            XWPFTable tbl1 = tables.get(1);
            if (!tbl1.getRows().isEmpty()) {
                replacePlaceholder(tbl1.getRow(0).getCell(0), "&", String.valueOf(orderId));
            }
        }

        // 2) استبدال SK و LOC في فقرات الترويسة (إن وجدت)
        for (XWPFParagraph para : header.getParagraphs()) {
            for (XWPFRun run : para.getRuns()) {
                String text = run.getText(0);
                if (text == null) continue;

                if (text.contains("SK")) {
                    text = text.replace("SK", schoolName);
                    run.setText(text, 0);
                    run.setFontFamily(FONT_NAME);
                }
                if (text.contains("LOC")) {
                    text = text.replace("LOC", region);
                    run.setText(text, 0);
                    run.setFontFamily(FONT_NAME);
                }
            }
        }
    }

    // ================ دوال استبدال المحتوى ================

    private void replaceAcademicYear(XWPFTableCell cell, int startYear, int endYear) {
        String firstValue  = String.valueOf(startYear);
        String secondValue = String.valueOf(endYear);
        int replaced = 0;
        outer:
        for (XWPFParagraph para : cell.getParagraphs()) {
            for (XWPFRun run : para.getRuns()) {
                String text = run.getText(0);
                if (text != null && text.contains("****")) {
                    run.setText(text.replace("****",
                            replaced == 0 ? firstValue : secondValue), 0);
                    run.setFontFamily(FONT_NAME);
                    if (++replaced == 2) break outer;
                }
            }
        }
    }

    private void replaceDateInCell(XWPFTableCell cell, int day, int month, int year) {
        String dayStr   = String.format(Locale.US, "%d", day);
        String monthStr = String.format(Locale.US, "%d", month);
        String yearStr  = String.valueOf(year);

        for (XWPFParagraph para : cell.getParagraphs()) {
            for (XWPFRun run : para.getRuns()) {
                String text = run.getText(0);
                if (text == null) continue;

                if (text.contains("##") || text.contains("$$") || text.contains("@@@@")) {
                    text = text.replace("@@@@", yearStr)
                               .replace("$$",   monthStr)
                               .replace("##",   dayStr);
                    run.setText(text, 0);
                    run.setFontFamily(FONT_NAME);
                    try {
                        // ضبط اللغة إلى الإنجليزية للأرقام (اختياري)
                        org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRPr rpr =
                                run.getCTR().isSetRPr()
                                        ? run.getCTR().getRPr()
                                        : run.getCTR().addNewRPr();
                        if (rpr.getLangArray().length == 0) rpr.addNewLang();
                        for (org.openxmlformats.schemas.wordprocessingml.x2006.main.CTLanguage lang : rpr.getLangArray())
                            lang.setBidi("en-US");
                    } catch (Exception ignored) {}
                }
            }
        }
    }

    private void replacePlaceholder(XWPFTableCell cell, String placeholder, String value) {
        for (XWPFParagraph para : cell.getParagraphs()) {
            for (XWPFRun run : para.getRuns()) {
                String text = run.getText(0);
                if (text != null && text.contains(placeholder)) {
                    run.setText(text.replace(placeholder, value), 0);
                    run.setFontFamily(FONT_NAME);
                    return;
                }
            }
        }
    }

    // ================ تنسيق خلايا الجدول ================

    private void setCellCentered(XWPFTableRow row, int colIndex, String text) {
        XWPFTableCell cell = getOrCreateCell(row, colIndex);
        setCellVerticalCenter(cell);

        XWPFParagraph para = getClearedParagraph(cell);
        para.setAlignment(ParagraphAlignment.CENTER);

        // إضافة <w:bidi/> لدعم النص العربي
        org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr ppr =
                para.getCTP().isSetPPr()
                        ? para.getCTP().getPPr()
                        : para.getCTP().addNewPPr();
        if (!ppr.isSetBidi()) ppr.addNewBidi();

        XWPFRun run = para.createRun();
        run.setText(text != null ? text : "");
        run.setFontFamily(FONT_NAME);
        run.setFontSize(10);

        // إضافة <w:rtl/> على مستوى Run
        org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRPr rpr =
                run.getCTR().isSetRPr()
                        ? run.getCTR().getRPr()
                        : run.getCTR().addNewRPr();
        try {
            // استخدام insertElement بدلاً من addNewRtl (للتوافق)
            org.apache.xmlbeans.XmlCursor cursor = rpr.newCursor();
            cursor.toEndToken();
            cursor.beginElement(new javax.xml.namespace.QName(
                    "http://schemas.openxmlformats.org/wordprocessingml/2006/main", "rtl"));
            cursor.dispose();
        } catch (Exception ignored) {}
    }

    private XWPFTableCell getOrCreateCell(XWPFTableRow row, int index) {
        while (row.getTableCells().size() <= index) {
            row.createCell();
        }
        return row.getCell(index);
    }

    private XWPFParagraph getClearedParagraph(XWPFTableCell cell) {
        if (cell.getParagraphs().isEmpty()) {
            return cell.addParagraph();
        }
        XWPFParagraph para = cell.getParagraphs().get(0);
        for (int i = para.getRuns().size() - 1; i >= 0; i--) {
            para.removeRun(i);
        }
        return para;
    }

    private void setCellVerticalCenter(XWPFTableCell cell) {
        CTTcPr tcPr = cell.getCTTc().isSetTcPr()
                ? cell.getCTTc().getTcPr()
                : cell.getCTTc().addNewTcPr();
        tcPr.addNewVAlign().setVal(STVerticalJc.CENTER);
    }
}