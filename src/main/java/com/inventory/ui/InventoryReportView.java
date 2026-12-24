package com.inventory.ui;

import com.inventory.dao.BookDAO;
import com.inventory.dao.TransactionDAO;
import com.inventory.model.Book;
import com.inventory.model.Transaction;
import com.inventory.service.WordReportService;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.converter.IntegerStringConverter;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class InventoryReportView {

    private static TableView<InventoryRecord> table;
    private static ObservableList<InventoryRecord> masterData;
    private static Stage primaryStage;
    private static final WordReportService reportService = new WordReportService();

    // =========================================================================
    // نموذج البيانات — تمت إضافة حقل editionYear
    // =========================================================================
    public static class InventoryRecord {
        public final SimpleStringProperty bookCode;
        public final SimpleStringProperty bookName;
        public final SimpleStringProperty academicYear; // اسم الصف الدراسي
        public final SimpleIntegerProperty totalReceived;
        public final SimpleIntegerProperty totalDistributed;
        public final SimpleIntegerProperty currentStock;

        /**
         * @param code      كود الكتاب
         * @param name      اسم الكتاب
         * @param gradeName اسم الصف الدراسي (الأول الأساسي، ثاني علمي، ...)
         * @param rec       إجمالي المستلم
         * @param dist      إجمالي المصروف
         * @param stock     المخزون الحالي
         */
        public InventoryRecord(String code, String name, String gradeName,
                int rec, int dist, int stock) {
            this.bookCode = new SimpleStringProperty(code);
            this.bookName = new SimpleStringProperty(name);
            this.academicYear = new SimpleStringProperty(gradeName);
            this.totalReceived = new SimpleIntegerProperty(rec);
            this.totalDistributed = new SimpleIntegerProperty(dist);
            this.currentStock = new SimpleIntegerProperty(stock);
        }

        public String getBookCode() {
            return bookCode.get();
        }

        public String getBookName() {
            return bookName.get();
        }

        public String getAcademicYear() {
            return academicYear.get();
        }

        public int getTotalReceived() {
            return totalReceived.get();
        }

        public int getTotalDistributed() {
            return totalDistributed.get();
        }

        public int getCurrentStock() {
            return currentStock.get();
        }
    }

    // =========================================================================
    // بناء الواجهة
    // =========================================================================
    public static Parent getView() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(20));
        root.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        Label title = new Label("تقارير الجرد السنوي والاحتياج");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        MenuButton exportBtn = new MenuButton("تصدير تقرير جرد");
        exportBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white;");

        MenuItem basicItem = new MenuItem("التعليم الأساسي");
        MenuItem secondaryItem = new MenuItem("التعليم الثانوي");

        basicItem.setOnAction(e -> handleExport("basic"));
        secondaryItem.setOnAction(e -> handleExport("secondary"));
        exportBtn.getItems().addAll(basicItem, secondaryItem);

        HBox header = new HBox(20, title, new Region(), exportBtn);
        HBox.setHgrow(header.getChildren().get(1), Priority.ALWAYS);
        header.setPadding(new Insets(0, 0, 15, 0));

        table = new TableView<>();
        masterData = FXCollections.observableArrayList();
        table.setItems(masterData);
        table.setEditable(true);
        table.setStyle("-fx-base: white; -fx-control-inner-background: white; -fx-background-color: white;");

        setupColumns();
        loadData();

        root.setTop(header);
        root.setCenter(table);
        return root;
    }

    // =========================================================================
    // أعمدة الجدول — تمت إضافة عمود سنة الطبعة بين الصف والمستلم
    // =========================================================================
    private static void setupColumns() {

        TableColumn<InventoryRecord, String> c1 = new TableColumn<>("الكود");
        c1.setCellValueFactory(d -> d.getValue().bookCode);

        TableColumn<InventoryRecord, String> c2 = new TableColumn<>("اسم الكتاب");
        c2.setCellValueFactory(d -> d.getValue().bookName);
        c2.setPrefWidth(200);

        TableColumn<InventoryRecord, String> c3 = new TableColumn<>("الصف");
        c3.setCellValueFactory(d -> d.getValue().academicYear);

        TableColumn<InventoryRecord, Integer> c4 = new TableColumn<>("المستلم");
        c4.setCellValueFactory(d -> d.getValue().totalReceived.asObject());
        c4.setStyle("-fx-alignment: CENTER;");

        TableColumn<InventoryRecord, Integer> c5 = new TableColumn<>("المصروف");
        c5.setCellValueFactory(d -> d.getValue().totalDistributed.asObject());
        c5.setStyle("-fx-alignment: CENTER;");

        TableColumn<InventoryRecord, Integer> c6 = new TableColumn<>("المخزون");
        c6.setCellValueFactory(d -> d.getValue().currentStock.asObject());
        c6.setStyle("-fx-alignment: CENTER;");

        table.getColumns().addAll(c1, c2, c3, c4, c5, c6);
    }

    // =========================================================================
    // التصدير
    // =========================================================================
    private static void handleExport(String type) {
        ObservableList<InventoryRecord> filtered = FXCollections.observableArrayList();

        for (InventoryRecord r : masterData) {
            String year = r.getAcademicYear();
            boolean isSec = year.contains("ثانوي") || year.contains("علمي") || year.contains("أدبي");

            if (type.equals("secondary") && isSec)
                filtered.add(r);
            else if (type.equals("basic") && !isSec)
                filtered.add(r);
        }

        if (filtered.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "لا توجد بيانات لهذا النوع!").show();
            return;
        }

        FileChooser fc = new FileChooser();
        fc.setInitialFileName("تقرير_" + (type.equals("basic") ? "أساسي" : "ثانوي") + ".docx");

        // تحديد المسار الافتراضي لحفظ تقارير الجرد
        try {
            Path defaultDir = Paths.get(
                System.getProperty("user.home"),
                "Documents", "سجل الاذونات", "الجرد السنوي"
            );
            if (!Files.exists(defaultDir)) {
                Files.createDirectories(defaultDir);
            }
            fc.setInitialDirectory(defaultDir.toFile());
        } catch (Exception ignored) {
            // إذا تعذّر إنشاء المسار أو الوصول إليه، يُفتح المستعرض في موقعه الافتراضي
        }

        File file = fc.showSaveDialog(primaryStage);

        if (file != null) {
            try {
                // جلب جميع الكتب لإنشاء الخريطة المطلوبة لاستخراج أسماء الصفوف الذكية
                List<Book> allBooks = new BookDAO().getAllBooks();
                Map<String, Book> bookMap = allBooks.stream()
                        .collect(Collectors.toMap(Book::getBookCode, Function.identity(), (existing, replacement) -> existing));

                // تمرير الخريطة إلى خدمة التقرير
                reportService.generateReport(file.getAbsolutePath(), filtered, bookMap);
                com.inventory.service.PdfPrintService.convertAndOpenPdf(file.getAbsolutePath());
                new Alert(Alert.AlertType.INFORMATION, "تم الحفظ بنجاح").show();
            } catch (Exception ex) {
                ex.printStackTrace();
                new Alert(Alert.AlertType.ERROR, "حدث خطأ أثناء إنشاء التقرير: " + ex.getMessage()).show();
            }
        }
    }

    // =========================================================================
    // تحميل البيانات
    // =========================================================================
    private static void loadData() {
        try {
            List<Book> books = new BookDAO().getAllBooks();
            List<Transaction> txs = new TransactionDAO().getAllTransactions();

            // تجميع الحركات بالـ bookId لتفادي خلط الطبعات المختلفة بنفس الكود
            Map<Integer, Integer> recMap = new HashMap<>();
            Map<Integer, Integer> distMap = new HashMap<>();

            for (Transaction t : txs) {
                if ("receipt".equals(t.getOperation())) {
                    recMap.merge(t.getBookId(), t.getQuantity(), Integer::sum);
                } else {
                    distMap.merge(t.getBookId(), t.getQuantity(), Integer::sum);
                }
            }

            masterData.clear();
            for (Book b : books) {
                masterData.add(new InventoryRecord(
                        b.getBookCode(),
                        b.getBookName(),
                        b.getGradeName(), // الصف
                        recMap.getOrDefault(b.getId(), 0),
                        distMap.getOrDefault(b.getId(), 0),
                        b.getQuantity()));
            }
        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "فشل تحميل البيانات: " + e.getMessage()).show();
        }
    }

    public static void setPrimaryStage(Stage s) {
        primaryStage = s;
    }
}