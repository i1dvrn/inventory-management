package com.inventory.service;

import com.inventory.model.Book;
import com.inventory.ui.InventoryReportView.InventoryRecord;
import org.apache.poi.xwpf.usermodel.*;
import javafx.collections.ObservableList;

import org.apache.xmlbeans.XmlCursor;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRPr;
import javax.xml.namespace.QName;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;

public class WordReportService {

    public void generateReport(String outputPath,
                               ObservableList<InventoryRecord> records,
                               Map<String, Book> bookMap) throws IOException {

        // دمج السجلات التي تشترك في نفس اسم الكتاب والصف الدراسي
        List<InventoryRecord> merged = mergeRecords(records);
        // ترتيب تصاعدي حسب كود الكتاب
        merged.sort(Comparator.comparing(InventoryRecord::getBookCode));

try (InputStream tpl = TemplateManager.getTemplateStream("inventory_template.docx");
             XWPFDocument document = new XWPFDocument(tpl)) {

            List<XWPFTable> tables = document.getTables();
            if (tables.isEmpty()) throw new IOException("القالب فارغ من الجداول!");
            XWPFTable table = tables.get(0);

            int sequence = 1;
            for (InventoryRecord record : merged) {
                XWPFTableRow row = table.createRow();

                setCellText(row, 0, String.valueOf(sequence++));
                setCellText(row, 1, record.getBookCode());
                setCellText(row, 2, record.getBookName());

                String gradeDisplay = record.getAcademicYear();
                if (bookMap != null) {
                    Book book = bookMap.get(record.getBookCode());
                    if (book != null) gradeDisplay = book.getGradeName();
                }
                setCellText(row, 3, gradeDisplay);

                setCellText(row, 4, String.valueOf(record.getTotalReceived()));
                setCellText(row, 5, String.valueOf(record.getTotalDistributed()));
                setCellText(row, 6, String.valueOf(record.getCurrentStock()));
            }

            if (table.getRows().size() > merged.size() + 1) {
                table.removeRow(1);
            }

            try (FileOutputStream out = new FileOutputStream(outputPath)) {
                document.write(out);
            }
        }
    }

    /**
     * يدمج السجلات التي تشترك في نفس اسم الكتاب والصف الدراسي.
     */
    private List<InventoryRecord> mergeRecords(List<InventoryRecord> records) {
        // المفتاح: اسم الكتاب + الصف الدراسي
        Map<String, InventoryRecord> map = new LinkedHashMap<>();

        for (InventoryRecord rec : records) {
            String key = rec.getBookName().trim() + "||" + rec.getAcademicYear().trim();

            if (!map.containsKey(key)) {
                map.put(key, new InventoryRecord(
                        rec.getBookCode(),
                        rec.getBookName(),
                        rec.getAcademicYear(),
                        rec.getTotalReceived(),
                        rec.getTotalDistributed(),
                        rec.getCurrentStock()
                ));
            } else {
                InventoryRecord existing = map.get(key);

                // تجميع الكميات
                existing.totalReceived.set(existing.getTotalReceived() + rec.getTotalReceived());
                existing.totalDistributed.set(existing.getTotalDistributed() + rec.getTotalDistributed());
                existing.currentStock.set(existing.getCurrentStock() + rec.getCurrentStock());

                // الاحتفاظ بكود الكتاب الأحدث (الأعلى رقماً عند المقارنة)
                if (isNewerCode(rec.getBookCode(), existing.getBookCode())) {
                    existing.bookCode.set(rec.getBookCode());
                }
            }
        }

        return new ArrayList<>(map.values());
    }

    /**
     * يقارن كودَين ويُعيد true إذا كان candidateCode أحدث من currentCode.
     * يحاول المقارنة رقمياً أولاً، ثم نصياً إن فشل التحويل.
     */
    private boolean isNewerCode(String candidateCode, String currentCode) {
        try {
            return Long.parseLong(candidateCode) > Long.parseLong(currentCode);
        } catch (NumberFormatException e) {
            return candidateCode.compareTo(currentCode) > 0;
        }
    }

    private static final String W_NS =
        "http://schemas.openxmlformats.org/wordprocessingml/2006/main";

    /** يُدرج عنصر XML مباشرةً — يتجاوز الـ typed API لضمان التوافق مع جميع إصدارات POI */
    private void insertXmlElement(org.apache.xmlbeans.XmlObject parent, String localName) {
        XmlCursor cursor = parent.newCursor();
        cursor.toEndToken();
        cursor.beginElement(new QName(W_NS, localName));
        cursor.dispose();
    }

    private void setCellText(XWPFTableRow row, int cellIndex, String text) {
        XWPFTableCell cell = row.getCell(cellIndex);
        if (cell == null) cell = row.createCell();
        for (int i = cell.getParagraphs().size() - 1; i >= 0; i--) {
            cell.removeParagraph(i);
        }
        XWPFParagraph p = cell.addParagraph();
        p.setAlignment(ParagraphAlignment.CENTER);

        // ① <w:bidi/> على الفقرة — يُعرِّفها كـ RTL فيمنع قلب الأقواس
        CTPPr ppr = p.getCTP().isSetPPr()
                ? p.getCTP().getPPr()
                : p.getCTP().addNewPPr();
        if (!ppr.isSetBidi()) ppr.addNewBidi();

        XWPFRun r = p.createRun();
        r.setText(text);
        r.setFontFamily("Arial");
        r.setFontSize(12);

        // ② <w:rtl/> على الـ Run — يُعرِّف الحروف كـ RTL
        CTRPr rpr = r.getCTR().isSetRPr()
                ? r.getCTR().getRPr()
                : r.getCTR().addNewRPr();
        insertXmlElement(rpr, "rtl");
    }
}