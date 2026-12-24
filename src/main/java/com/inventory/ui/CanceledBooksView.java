package com.inventory.ui;

import com.inventory.dao.BookDAO;
import com.inventory.model.Book;
import com.inventory.service.CanceledBooksWordService;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * CanceledBooksView — سجل الكتب الملغاة.
 *
 * يعرض جميع الكتب التي تم نقلها إلى سجل الملغاة من صفحة الكتب.
 * لا تُحذف هذه الكتب من قاعدة البيانات، بل تُخفى فقط من الواجهات النشطة.
 * يمكن استعادة أي كتاب من هنا ليعود للحالة النشطة.
 * يمكن كذلك تصدير القائمة كاملة إلى ملف Word.
 */
public class CanceledBooksView {

    private final TableView<Book>      table   = new TableView<>();
    private final ObservableList<Book> data    = FXCollections.observableArrayList();
    private final BookDAO              bookDAO = new BookDAO();

    private static final String CARD_STYLE =
        "-fx-background-color: #FFFFFF; -fx-background-radius: 8; -fx-padding: 20;" +
        " -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 10, 0, 0, 2);";
    private static final String TITLE_STYLE =
        "-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #202124;";

    private static final String RESTORE_BTN =
        "-fx-background-color: #1E8E3E; -fx-text-fill: white; -fx-font-weight: bold;" +
        " -fx-font-size: 13px; -fx-background-radius: 4; -fx-padding: 8 20; -fx-cursor: hand;";
    private static final String DELETE_BTN =
        "-fx-background-color: #D93025; -fx-text-fill: white; -fx-font-weight: bold;" +
        " -fx-font-size: 13px; -fx-background-radius: 4; -fx-padding: 8 20; -fx-cursor: hand;";
    private static final String EXPORT_BTN =
        "-fx-background-color: #1A73E8; -fx-text-fill: white; -fx-font-weight: bold;" +
        " -fx-font-size: 13px; -fx-background-radius: 4; -fx-padding: 8 20; -fx-cursor: hand;";
    private static final String REFRESH_BTN =
        "-fx-background-color: #F1F3F4; -fx-text-fill: #5F6368; -fx-font-weight: bold;" +
        " -fx-font-size: 13px; -fx-background-radius: 4; -fx-padding: 8 20; -fx-cursor: hand;";

    public Parent getView() {
        VBox root = new VBox(20);
        root.setPadding(new Insets(25));
        root.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        root.setStyle("-fx-background-color: #F8F9FA;");

        // ── الترويسة ─────────────────────────────────────────────────────
        Label lblTitle = new Label("سجل الكتب الملغاة");
        lblTitle.setStyle(TITLE_STYLE);

        Label lblSubtitle = new Label(
            "الكتب المعروضة هنا مخفية من جميع الواجهات النشطة (المخزون، التوزيع، الاستلام)." +
            "  يمكنك استعادة أي كتاب ليعود نشطاً، أو حذفه نهائياً إن لم تكن له حركات." +
            "  يمكنك كذلك تصدير قائمة الملغاة إلى ملف Word.");
        lblSubtitle.setStyle("-fx-font-size: 13px; -fx-text-fill: #5F6368; -fx-wrap-text: true;");

        VBox titleBox = new VBox(6, lblTitle, lblSubtitle);

        // ── شريط الأزرار ─────────────────────────────────────────────────
        Button restoreBtn = new Button("استعادة الكتاب المختار");
        restoreBtn.setStyle(RESTORE_BTN);

        Button deleteBtn  = new Button("حذف نهائي");
        deleteBtn.setStyle(DELETE_BTN);

        // زر التصدير إلى Word — يُصدِّر كامل القائمة لا الصف المختار فقط
        Button exportBtn  = new Button("📄  تصدير إلى Word");
        exportBtn.setStyle(EXPORT_BTN);

        Button refreshBtn = new Button("تحديث");
        refreshBtn.setStyle(REFRESH_BTN);
        
        Button deleteAllBtn = new Button("حذف كافة السجل نهائياً");
        deleteAllBtn.setStyle(DELETE_BTN); // نستخدم نفس ستايل الحذف الأحمر

        HBox btnBar = new HBox(12, restoreBtn, deleteBtn, deleteAllBtn, exportBtn, refreshBtn);
        btnBar.setAlignment(Pos.CENTER_LEFT);

        
        // ── بطاقة الجدول ─────────────────────────────────────────────────
        VBox tableCard = new VBox(10);
        tableCard.setStyle(CARD_STYLE);
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        setupTable();
        loadData();
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setMaxHeight(Double.MAX_VALUE);

        // عداد عدد الملغاة
        Label lblCount = new Label();
        lblCount.setStyle("-fx-font-size: 12px; -fx-text-fill: #80868B;");
        data.addListener((javafx.collections.ListChangeListener<Book>) c ->
            lblCount.setText("العدد: " + data.size() + " كتاب ملغى"));
        lblCount.setText("العدد: 0 كتاب ملغى");

        tableCard.getChildren().addAll(lblCount, table);
        root.getChildren().addAll(titleBox, btnBar, tableCard);

        // ── ربط الأحداث ───────────────────────────────────────────────────

        refreshBtn.setOnAction(e -> loadData());

        // استعادة الكتاب المختار
        restoreBtn.setOnAction(e -> {
            Book selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showAlert("تنبيه", "يرجى اختيار كتاب من الجدول أولاً.", Alert.AlertType.WARNING);
                return;
            }

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("تأكيد الاستعادة");
            confirm.setHeaderText("استعادة الكتاب إلى الحالة النشطة");
            confirm.setContentText(
                "سيعود الكتاب التالي إلى قوائم المخزون والتوزيع:\n\n" +
                "العنوان: " + selected.getBookName() + "\n" +
                "الكود: "   + selected.getBookCode() + "\n" +
                "الرصيد: "  + selected.getQuantity() + " نسخة"
            );
            confirm.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

            confirm.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    boolean done = bookDAO.restoreBook(selected.getId());
                    if (done) {
                        loadData();
                        showAlert("تمت الاستعادة",
                            "تمت استعادة الكتاب بنجاح.\nسيظهر الآن في صفحة الكتب والمخزون.",
                            Alert.AlertType.INFORMATION);
                    } else {
                        showAlert("خطأ", "فشلت الاستعادة، يرجى المحاولة مرة أخرى.",
                            Alert.AlertType.ERROR);
                    }
                }
            });
        });

        // حذف نهائي من سجل الملغاة
        deleteBtn.setOnAction(e -> {
            Book selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showAlert("تنبيه", "يرجى اختيار كتاب من الجدول أولاً.", Alert.AlertType.WARNING);
                return;
            }
            
            

     

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("تأكيد الحذف النهائي");
            confirm.setHeaderText("حذف الكتاب بشكل دائم");
            confirm.setContentText(
                "هذه العملية لا يمكن التراجع عنها!\n\n" +
                "سيُحذف الكتاب نهائياً من قاعدة البيانات:\n" +
                "العنوان: " + selected.getBookName() + "\n" +
                "الكود: "   + selected.getBookCode()
            );
            confirm.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

            confirm.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    boolean done = bookDAO.deleteBook(selected.getId());
                    if (done) {
                        loadData();
                        showAlert("تم الحذف", "تم حذف الكتاب نهائياً.", Alert.AlertType.INFORMATION);
                    } else {
                        showAlert("خطأ", "فشل الحذف، يرجى المحاولة مرة أخرى.", Alert.AlertType.ERROR);
                    }
                }
            });
        });

        // تصدير قائمة الملغاة كاملة إلى Word
        exportBtn.setOnAction(e -> {
            if (data.isEmpty()) {
                showAlert("تنبيه", "لا توجد كتب في سجل الملغاة للتصدير.", Alert.AlertType.WARNING);
                return;
            }

            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("حفظ سجل الملغاة");
            fileChooser.setInitialFileName("سجل_الكتب_الملغاة.docx");
            fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("ملف Word (*.docx)", "*.docx"));

            // تحديد المسار الافتراضي لحفظ سجل الملغاة
            try {
                Path defaultDir = Paths.get(
                    System.getProperty("user.home"),
                    "Documents", "سجل الاذونات", "الكتاب الملغي"
                );
                if (!Files.exists(defaultDir)) {
                    Files.createDirectories(defaultDir);
                }
                fileChooser.setInitialDirectory(defaultDir.toFile());
            } catch (Exception ignored) {
                // إذا تعذّر إنشاء المسار أو الوصول إليه، يُفتح المستعرض في موقعه الافتراضي
            }

            File file = fileChooser.showSaveDialog(null);
            if (file == null) return;  // المستخدم أغلق الحوار

            try {
                // تمرير نسخة كـ List<Book> للسيرفس
                List<Book> books = new java.util.ArrayList<>(data);
                new CanceledBooksWordService().generateReport(file.getAbsolutePath(), books);
                com.inventory.service.PdfPrintService.convertAndOpenPdf(file.getAbsolutePath());

                showAlert("تم التصدير بنجاح",
                    "تم حفظ سجل الكتب الملغاة في:\n" + file.getAbsolutePath(),
                    Alert.AlertType.INFORMATION);

            } catch (Exception ex) {
                ex.printStackTrace();
                showAlert("خطأ أثناء التصدير",
                    "فشل توليد الملف:\n" + ex.getMessage(),
                    Alert.AlertType.ERROR);
            }
        });
        
        // حذف كافة السجل نهائياً
// حذف كافة السجل نهائياً
deleteAllBtn.setOnAction(e -> {
    if (data.isEmpty()) {
        showAlert("تنبيه", "لا توجد كتب في سجل الملغاة لحذفها.", Alert.AlertType.WARNING);
        return;
    }

    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
    confirm.setTitle("تأكيد الحذف النهائي الشامل");
    confirm.setHeaderText("تحذير: سيتم مسح " + data.size() + " كتاب من النظام!");
    confirm.setContentText("هل أنت متأكد من رغبتك في حذف جميع الكتب في سجل الملغاة؟\nلا يمكن استرجاع هذه البيانات بعد الحذف.");
    confirm.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

    confirm.showAndWait().ifPresent(response -> {
        if (response == ButtonType.OK) {
            boolean success = bookDAO.deleteAllCanceledBooks();
            if (success) {
                loadData(); // تحديث الجدول
                showAlert("تم الحذف", "تم تفريغ سجل الملغاة بنجاح.", Alert.AlertType.INFORMATION);
            } else {
                showAlert("خطأ", "حدث خطأ أثناء محاولة الحذف من قاعدة البيانات.", Alert.AlertType.ERROR);
            }
        }
    });
});

        return root;
    }
    
    

    // ── بناء أعمدة الجدول ────────────────────────────────────────────────
    private void setupTable() {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-base: white; -fx-control-inner-background: white; -fx-background-color: white;");
        table.setPlaceholder(new Label("لا توجد كتب في سجل الملغاة."));

        TableColumn<Book, String> colCode = new TableColumn<>("كود الكتاب");
        colCode.setCellValueFactory(c ->
            new SimpleStringProperty(c.getValue().getBookCode()));

        TableColumn<Book, String> colName = new TableColumn<>("اسم الكتاب");
        colName.setCellValueFactory(c ->
            new SimpleStringProperty(c.getValue().getBookName()));
        colName.setPrefWidth(220);

        TableColumn<Book, String> colGrade = new TableColumn<>("الصف الدراسي");
        colGrade.setCellValueFactory(c ->
            new SimpleStringProperty(c.getValue().getGradeName()));

        TableColumn<Book, Integer> colQty = new TableColumn<>("الرصيد");
        colQty.setCellValueFactory(c ->
            new SimpleIntegerProperty(c.getValue().getQuantity()).asObject());
        colQty.setStyle("-fx-alignment: CENTER; -fx-font-weight: bold;");
        colQty.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Integer val, boolean empty) {
                super.updateItem(val, empty);
                if (val == null || empty) { setText(null); setStyle(""); return; }
                setText(String.valueOf(val));
                setAlignment(javafx.geometry.Pos.CENTER);
                setStyle(val > 0
                    ? "-fx-text-fill: #E65100; -fx-font-weight: bold;"
                    : "-fx-text-fill: #5F6368;");
            }
        });

        table.getColumns().setAll(colCode, colName, colGrade, colQty);
        table.setItems(data);
    }

    private void loadData() {
        data.setAll(bookDAO.getCanceledBooks());
    }

    private void showAlert(String title, String msg, Alert.AlertType type) {
        Alert a = new Alert(type, msg);
        a.setTitle(title);
        a.setHeaderText(null);
        a.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        a.showAndWait();
    }
}