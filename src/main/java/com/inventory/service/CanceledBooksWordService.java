package com.inventory.service;

import com.inventory.model.Book;
import org.apache.poi.xwpf.usermodel.*;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTLanguage;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRPr;

import org.apache.xmlbeans.XmlCursor;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr;
import javax.xml.namespace.QName;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

public class CanceledBooksWordService {

    private static final String FONT_NAME = "Arial";

    public void generateReport(String outputPath, List<Book> canceledBooks) throws IOException {

try (InputStream tpl = TemplateManager.getTemplateStream("Canceledbooks.docx");
             XWPFDocument document = new XWPFDocument(tpl)) {

            if (!document.getHeaderList().isEmpty()) {
                LocalDate today = LocalDate.now();
                int startYear = (today.getMonthValue() >= 8)
                        ? today.getYear() : today.getYear() - 1;
                int endYear = startYear + 1;

                fillHeader(document.getHeaderList().get(0),
                        startYear, endYear,
                        today.getDayOfMonth(),
                        today.getMonthValue(),
                        today.getYear());
            }

            if (document.getTables().isEmpty()) {
                throw new IOException("القالب لا يحتوي على جدول. تحقق من Canceledbooks.docx");
            }

            XWPFTable table = document.getTables().get(0);

            int seq = 1;
            for (Book book : canceledBooks) {
                XWPFTableRow row = table.createRow();

                setCellCentered(row, 0, String.valueOf(seq++));
                setCellCentered(row, 1, book.getBookName());
                setCellCentered(row, 2, book.getBookCode());
                setCellCentered(row, 3, book.getGradeName()   != null ? book.getGradeName()   : "—");
                setCellCentered(row, 4, String.valueOf(book.getQuantity()));
                setCellCentered(row, 5, "");
            }

            try (FileOutputStream fos = new FileOutputStream(outputPath)) {
                document.write(fos);
            }

            System.out.println("✅ تم تصدير سجل الملغاة — " + canceledBooks.size()
                    + " كتاب — إلى: " + outputPath);
        }
    }

    // =========================================================================
    //  ملء الترويسة
    // =========================================================================

    private void fillHeader(XWPFHeader header,
                            int startYear, int endYear,
                            int day, int month, int year) {

        List<XWPFTable> tables = header.getTables();
        if (tables.isEmpty()) return;

        XWPFTable    tbl = tables.get(0);
        XWPFTableRow row = tbl.getRow(0);
        if (row == null) return;

        if (row.getTableCells().size() > 1) {
            replaceAcademicYear(row.getCell(1),
                    String.valueOf(startYear),
                    String.valueOf(endYear));
        }

        if (row.getTableCells().size() > 2) {
            replaceDateInCell(row.getCell(2), day, month, year);
        }
    }

private void replaceAcademicYear(XWPFTableCell cell,
                                 String firstValue, String secondValue) {
    for (XWPFParagraph para : cell.getParagraphs()) {
        for (XWPFRun run : para.getRuns()) {
            String text = run.getText(0);
            if (text == null) continue;

            if (text.contains("!!!!") || text.contains("^^^^")) {
                text = text.replace("!!!!", firstValue)
                           .replace("^^^^", secondValue); // ✅ secondValue وليس firstValue
                run.setText(text, 0);
                run.setFontFamily(FONT_NAME);
            }
        }
    }
}

    private void replaceDateInCell(XWPFTableCell cell, int day, int month, int year) {
        String dayStr   = String.format(Locale.US, "%d", day);
        String monthStr = String.format(Locale.US, "%02d", month);
        String yearStr  = String.valueOf(year);

        for (XWPFParagraph para : cell.getParagraphs()) {
            for (XWPFRun run : para.getRuns()) {
                String text = run.getText(0);
                if (text == null) continue;

                if (text.contains("##") || text.contains("**") || text.contains("$$$$")) {
                    text = text.replace("##",   dayStr)
                               .replace("**",   monthStr)
                               .replace("$$$$", yearStr);
                    run.setText(text, 0);
                    run.setFontFamily(FONT_NAME);
                    try {
                        CTRPr rpr = run.getCTR().isSetRPr()
                                ? run.getCTR().getRPr()
                                : run.getCTR().addNewRPr();
                        if (rpr.getLangArray().length == 0) rpr.addNewLang();
                        for (CTLanguage lang : rpr.getLangArray()) lang.setBidi("en-US");
                    } catch (Exception ignored) {}
                }
            }
        }
    }

    // =========================================================================
    //  دوال مساعدة لخلايا الجدول
    // =========================================================================

    private static final String W_NS =
        "http://schemas.openxmlformats.org/wordprocessingml/2006/main";

    private void insertXmlElement(org.apache.xmlbeans.XmlObject parent, String localName) {
        XmlCursor cursor = parent.newCursor();
        cursor.toEndToken();
        cursor.beginElement(new QName(W_NS, localName));
        cursor.dispose();
    }

    private void setCellCentered(XWPFTableRow row, int index, String text) {
        XWPFTableCell cell = getOrCreateCell(row, index);
        XWPFParagraph para = getClearedParagraph(cell);
        para.setAlignment(ParagraphAlignment.CENTER);
        // ① <w:bidi/> على الفقرة — يمنع قلب الأقواس
        CTPPr ppr = para.getCTP().isSetPPr()
                ? para.getCTP().getPPr()
                : para.getCTP().addNewPPr();
        if (!ppr.isSetBidi()) ppr.addNewBidi();

        XWPFRun run = para.createRun();
        run.setText(text);
        run.setFontFamily(FONT_NAME);

        // ② <w:rtl/> على الـ Run — يُعرِّف الحروف كـ RTL
        CTRPr rpr = run.getCTR().isSetRPr()
                ? run.getCTR().getRPr()
                : run.getCTR().addNewRPr();
        insertXmlElement(rpr, "rtl");
    }

    private XWPFTableCell getOrCreateCell(XWPFTableRow row, int index) {
        while (row.getTableCells().size() <= index) row.createCell();
        return row.getCell(index);
    }

    private XWPFParagraph getClearedParagraph(XWPFTableCell cell) {
        if (cell.getParagraphs().isEmpty()) return cell.addParagraph();
        XWPFParagraph para = cell.getParagraphs().get(0);
        for (int i = para.getRuns().size() - 1; i >= 0; i--) para.removeRun(i);
        return para;
    }
}