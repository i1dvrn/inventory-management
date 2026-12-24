////package com.inventory.ui;
////
////import javafx.collections.ObservableList;
////import org.apache.poi.xwpf.usermodel.*;
////import org.apache.poi.util.Units;
////import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblPr;
////import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblWidth;
////import org.openxmlformats.schemas.wordprocessingml.x2006.main.STTblWidth;
////import java.io.FileOutputStream;
////import java.io.IOException;
////import java.math.BigInteger;
////
////public class ReportGenerator {
////
////    /**
////     * إنشاء تقرير Word باستخدام Apache POI
////     * @param filePath مسار حفظ الملف
////     * @param records سجلات الكتب
////     * @param academicYear السنة الدراسية
////     */
////    public static void generateWordReport(String filePath, 
////                                         ObservableList<InventoryReportView.InventoryRecord> records,
////                                         String academicYear) throws IOException {
////        
////        // إنشاء مستند Word
////        XWPFDocument document = new XWPFDocument();
////        
////        try {
////            // إضافة العنوان
////            XWPFParagraph titleParagraph = document.createParagraph();
////            titleParagraph.setAlignment(ParagraphAlignment.CENTER);
////            XWPFRun titleRun = titleParagraph.createRun();
////            titleRun.setText("تقرير الجرد السنوي للكتب.docx");
////            titleRun.setFontSize(28);
////            titleRun.setBold(true);
////            titleRun.setFontFamily("Arial");
////            
////            // إضافة السنة الدراسية
////            XWPFParagraph yearParagraph = document.createParagraph();
////            yearParagraph.setAlignment(ParagraphAlignment.CENTER);
////            XWPFRun yearRun = yearParagraph.createRun();
////            yearRun.setText("السنة الدراسية: " + academicYear);
////            yearRun.setFontSize(14);
////            yearRun.setFontFamily("Arial");
////            
////            // إضافة سطر فارغ
////            document.createParagraph();
////            
////            // إنشاء الجدول
////            XWPFTable table = document.createTable(records.size() + 1, 8);
////            
////            // تعيين عرض الجدول
////            CTTblPr tblPr = table.getCTTbl().getTblPr();
////            CTTblWidth tblWidth = tblPr.addNewTblW();
////            tblWidth.setW(BigInteger.valueOf(9000)); // عرض الجدول
////            tblWidth.setType(STTblWidth.DXA);
////            
////            // إضافة رؤوس الجدول
////            XWPFTableRow headerRow = table.getRow(0);
////            String[] headers = {
////                "ر.م",
////                "رقم الكتاب",
////                "اسم الكتاب",
////                "السنة الدراسية",
////                "المستلم",
////                "الموزع",
////                "الرصيد",
////                "الاحتياج"
////            };
////            
////            for (int i = 0; i < headers.length; i++) {
////                XWPFTableCell cell = headerRow.getCell(i);
////                cell.setText(headers[i]);
////                
////                // تنسيق رأس الجدول
////                XWPFParagraph cellParagraph = cell.getParagraphs().get(0);
////                cellParagraph.setAlignment(ParagraphAlignment.CENTER);
////                
////                XWPFRun cellRun = cellParagraph.getRuns().isEmpty() ? 
////                    cellParagraph.createRun() : 
////                    cellParagraph.getRuns().get(0);
////                cellRun.setBold(true);
////                cellRun.setFontFamily("Arial");
////                cellRun.setFontSize(12);
////                
////                // لون الخلفية (أزرق فاتح)
////                cell.setColor("D5E8F0");
////            }
////            
////            // إضافة بيانات الجدول
////            int rowNum = 1;
////            for (InventoryReportView.InventoryRecord record : records) {
////                XWPFTableRow row = table.getRow(rowNum);
////                
////                Object[] cellValues = {
////                    rowNum,
////                    record.getBookCode(),
////                    record.getBookName(),
////                    record.getAcademicYear(),
////                    record.getTotalReceived(),
////                    record.getTotalDistributed(),
////                    record.getCurrentStock(),
////                };
////                
////                for (int i = 0; i < cellValues.length; i++) {
////                    XWPFTableCell cell = row.getCell(i);
////                    cell.setText(cellValues[i].toString());
////                    
////                    // تنسيق الخلايا
////                    XWPFParagraph cellParagraph = cell.getParagraphs().get(0);
////                    cellParagraph.setAlignment(ParagraphAlignment.CENTER);
////                    
////                    XWPFRun cellRun = cellParagraph.getRuns().isEmpty() ? 
////                        cellParagraph.createRun() : 
////                        cellParagraph.getRuns().get(0);
////                    cellRun.setFontFamily("Arial");
////                    cellRun.setFontSize(11);
////                }
////                
////                rowNum++;
////            }
////            
////            // حفظ المستند
////            try (FileOutputStream out = new FileOutputStream(filePath)) {
////                document.write(out);
////                System.out.println("✅ تم إنشاء التقرير بنجاح!");
////                System.out.println("📄 المسار: " + filePath);
////            }
////            
////        } catch (Exception e) {
////            throw new IOException("❌ خطأ في إنشاء التقرير: " + e.getMessage(), e);
////        } finally {
////            try {
////                document.close();
////            } catch (Exception e) {
////                e.printStackTrace();
////            }
////        }
////    }
////}