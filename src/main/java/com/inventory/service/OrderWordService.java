package com.inventory.service;

import com.inventory.dao.BookDAO;
import com.inventory.model.Book;
import com.inventory.model.Transaction;
import org.apache.poi.xwpf.usermodel.*;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTLanguage;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STVerticalJc;

import org.apache.xmlbeans.XmlCursor;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr;
import javax.xml.namespace.QName;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

public class OrderWordService {

    private static final String FONT_NAME = "Arial";

    private final BookDAO bookDAO = new BookDAO();

    // =========================================================================
    //  نقطة الدخول العامة
    // =========================================================================

    public void generateOrder(String outputPath,
                              String schoolName,
                              String region,
                              long   orderId,
                              List<Transaction> items) throws IOException {

try (InputStream tpl = TemplateManager.getTemplateStream("OrderWord.docx");
             XWPFDocument document = new XWPFDocument(tpl)) {

            LocalDate today = LocalDate.now();
            int startYear = (today.getMonthValue() >= 8) ? today.getYear() : today.getYear() - 1;
            int endYear   = startYear + 1;

            XWPFHeader header = findDefaultHeader(document);
            if (header != null) {
                fillHeader(header,
                        schoolName, region, orderId,
                        startYear,  endYear,
                        today.getDayOfMonth(),
                        today.getMonthValue(),
                        today.getYear());
            }

            if (document.getTables().isEmpty()) {
                throw new IOException("القالب لا يحتوي على جدول بيانات في الجسم.");
            }

            XWPFTable dataTable = document.getTables().get(0);

            // جلب بيانات الكتب مسبقاً للفرز ولتحسين الأداء
            java.util.Map<Integer, Book> bookCache = new java.util.HashMap<>();
            for (Transaction t : items) {
                bookCache.putIfAbsent(t.getBookId(), bookDAO.getBookById(t.getBookId()));
            }

            // ترتيب العناصر تصاعديا حسب كود الكتاب
            List<Transaction> sortedItems = new java.util.ArrayList<>(items);
            sortedItems.sort((t1, t2) -> {
                Book b1 = bookCache.get(t1.getBookId());
                Book b2 = bookCache.get(t2.getBookId());
                String c1 = (b1 != null && b1.getBookCode() != null) ? b1.getBookCode().trim() : "";
                String c2 = (b2 != null && b2.getBookCode() != null) ? b2.getBookCode().trim() : "";
                
                try {
                    return Long.compare(Long.parseLong(c1), Long.parseLong(c2));
                } catch (NumberFormatException e) {
                    return c1.compareTo(c2);
                }
            });

            int seq = 1;
            for (Transaction t : sortedItems) {
                Book   book      = bookCache.get(t.getBookId());
                String bookCode  = (book != null) ? book.getBookCode()    : "—";
                String gradeName = (book != null) ? book.getGradeName()   : "—";

                XWPFTableRow row = dataTable.createRow();

                setCellCentered(row, 0, String.valueOf(seq++));
                setCellCentered(row, 1, t.getBookName());
                setCellCentered(row, 2, bookCode);
                setCellCentered(row, 3, gradeName);
                setCellCentered(row, 4, String.valueOf(t.getQuantity()));
                setCellCentered(row, 5, "");
            }

            try (FileOutputStream fos = new FileOutputStream(outputPath)) {
                document.write(fos);
            }
        }
    }

    // =========================================================================
    //  تحديد الترويسة الافتراضية
    // =========================================================================

    private XWPFHeader findDefaultHeader(XWPFDocument document) {
        for (XWPFHeader h : document.getHeaderList()) {
            if (!h.getTables().isEmpty()) return h;
        }
        return document.getHeaderList().isEmpty() ? null : document.getHeaderList().get(0);
    }

    // =========================================================================
    //  ملء الترويسة
    // =========================================================================

    private void fillHeader(XWPFHeader header,
                            String schoolName, String region,
                            long   orderId,
                            int    startYear,  int endYear,
                            int    day,        int month, int year) {

        List<XWPFTable> tables = header.getTables();

        if (!tables.isEmpty()) {
            XWPFTable    tbl0 = tables.get(0);
            XWPFTableRow row0 = tbl0.getRow(0);

            if (row0 != null && row0.getTableCells().size() > 1) {
                replaceAcademicYear(row0.getCell(1),
                        String.valueOf(startYear),
                        String.valueOf(endYear));
            }
            if (row0 != null && row0.getTableCells().size() > 2) {
                replaceDateInCell(row0.getCell(2), day, month, year);
            }
        }

        if (tables.size() > 1) {
            XWPFTable tbl1 = tables.get(1);
            if (!tbl1.getRows().isEmpty()) {
                replacePlaceholder(tbl1.getRow(0).getCell(0),
                        "&",
                        String.valueOf(orderId));
            }
        }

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

    // =========================================================================
    //  دوال استبدال المحتوى
    // =========================================================================

    private void replaceAcademicYear(XWPFTableCell cell,
                                     String firstValue, String secondValue) {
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
                text = text.replace("@@@@", yearStr)  // الأطول أولاً لتجنب التعارض
                           .replace("$$",   monthStr)
                           .replace("##",   dayStr);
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

    private void replacePlaceholder(XWPFTableCell cell,
                                    String placeholder, String value) {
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
        setCellVerticalCenter(cell);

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
        run.setFontSize(10);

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

    private void setCellVerticalCenter(XWPFTableCell cell) {
        CTTcPr tcPr = cell.getCTTc().isSetTcPr()
                ? cell.getCTTc().getTcPr()
                : cell.getCTTc().addNewTcPr();
        tcPr.addNewVAlign().setVal(STVerticalJc.CENTER);
    }
}