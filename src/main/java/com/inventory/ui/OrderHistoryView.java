package com.inventory.ui;

import com.inventory.dao.SchoolDAO;
import com.inventory.dao.TransactionDAO;
import com.inventory.model.School;
import com.inventory.model.Transaction;
import com.inventory.service.OrderWordService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;

public class OrderHistoryView {

    private TableView<Transaction> orderTable = new TableView<>();
    private TransactionDAO transactionDAO = new TransactionDAO();
    private SchoolDAO schoolDAO = new SchoolDAO();
    private ObservableList<Transaction> ordersData = FXCollections.observableArrayList();

    // --- أنماط التصميم المتناسقة مع باقي البرنامج ---
    private final String cardStyle = "-fx-background-color: #FFFFFF; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.1), 10, 0, 0, 0);";
    private final String titleStyle = "-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;";
    private final String primaryBtnStyle = "-fx-background-color: #34495e; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;";
    private final String dangerBtnStyle = "-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;";

    public Parent getView() {
        VBox root = new VBox(20);
        root.setPadding(new Insets(25));
        root.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        root.setStyle("-fx-background-color: #F8F9FA;"); // خلفية التطبيق الرمادية الخفيفة

        // 1. الترويسة
        Label title = new Label("سجل أذونات الصرف الصادرة");
        title.setStyle(titleStyle);

        // 2. أزرار التحكم
        Button btnRefresh = new Button("تحديث البيانات");
        btnRefresh.setStyle("-fx-cursor: hand;");
        btnRefresh.setOnAction(e -> refreshData());

        Button btnPrint = new Button("تصدير الإذن المختار (Word)");
        btnPrint.setStyle(primaryBtnStyle);
        btnPrint.setOnAction(e -> handlePrintAction());

        Button btnDeleteOrder = new Button("إلغاء الإذن بالكامل");
        btnDeleteOrder.setStyle(dangerBtnStyle);
        btnDeleteOrder.setOnAction(e -> deleteSelectedOrder());

        HBox controls = new HBox(15, btnRefresh, btnPrint, btnDeleteOrder);
        controls.setAlignment(Pos.CENTER_LEFT);

        // 3. حاوية الجدول (البطاقة البيضاء)
        VBox tableCard = new VBox(10);
        tableCard.setStyle(cardStyle);
        VBox.setVgrow(tableCard, Priority.ALWAYS); // تمديد البطاقة

        setupTable();
        VBox.setVgrow(orderTable, Priority.ALWAYS); // تمديد الجدول داخل البطاقة
        orderTable.setMaxHeight(Double.MAX_VALUE);

        tableCard.getChildren().add(orderTable);

        root.getChildren().addAll(title, controls, tableCard);
        
        refreshData(); 
        return root;
    }

    private void setupTable() {
        // إضافة التنسيق الذي طلبته هنا
        orderTable.setStyle("-fx-base: white; -fx-control-inner-background: white; -fx-background-color: white;");
        orderTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        orderTable.setPlaceholder(new Label("لا توجد أذونات صرف مسجلة."));

        TableColumn<Transaction, Long> idCol = new TableColumn<>("رقم الإذن");
        idCol.setCellValueFactory(new PropertyValueFactory<>("orderId"));

        TableColumn<Transaction, String> schoolCol = new TableColumn<>("المدرسة المستلمة");
        schoolCol.setCellValueFactory(new PropertyValueFactory<>("schoolName"));

        TableColumn<Transaction, String> dateCol = new TableColumn<>("تاريخ الصرف");
        dateCol.setCellValueFactory(new PropertyValueFactory<>("date"));

        orderTable.getColumns().setAll(idCol, schoolCol, dateCol);
        orderTable.setItems(ordersData);
    }

    private void refreshData() {
        ordersData.setAll(transactionDAO.getUniqueOrders());
    }

    private void handlePrintAction() {
        Transaction selected = orderTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("تنبيه", "يرجى اختيار إذن من الجدول أولاً للطباعة.");
            return;
        }

        // الإصلاح: تمرير نوع العملية صراحةً، وإلا خُلطت حركات إذن صرف مع إذن
        // استلام يحمل الرقم نفسه — وهو أصل الحادثة.
        List<Transaction> details = transactionDAO.getTransactionsByOrderId(
                selected.getOrderId(), TransactionDAO.OP_DISTRIBUTION);
        String regionName = "غير محدد";
        if (selected.getSchoolId() != null) {
            School school = schoolDAO.getSchoolById(selected.getSchoolId());
            if (school != null && school.getRegion() != null) {
                regionName = school.getRegion();
            }
        }
        
        FileChooser fileChooser = new FileChooser();
        fileChooser.setInitialFileName(selected.getSchoolName() + " " + selected.getOrderId() + ".docx");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Word Files", "*.docx"));

        // تحديد المسار الافتراضي لحفظ الأذونات
        try {
            Path defaultDir = Paths.get(
                System.getProperty("user.home"),
                "Documents", "سجل الاذونات", "أذونات صرف الكتب"
            );
            if (!Files.exists(defaultDir)) {
                Files.createDirectories(defaultDir);
            }
            fileChooser.setInitialDirectory(defaultDir.toFile());
        } catch (Exception ignored) {
            // إذا تعذّر إنشاء المسار أو الوصول إليه، يُفتح المستعرض في موقعه الافتراضي
        }

        File file = fileChooser.showSaveDialog(null);

        if (file != null) {
            try {
                OrderWordService wordService = new OrderWordService();
                wordService.generateOrder(
                    file.getAbsolutePath(),
                    selected.getSchoolName(),
                    regionName,
                    selected.getOrderId(),
                    details
                );
                com.inventory.service.PdfPrintService.convertAndOpenPdf(file.getAbsolutePath());
                showAlert("تم بنجاح", "تم توليد ملف Word بنجاح في المسار المختار.");
            } catch (Exception ex) {
                ex.printStackTrace();
                showAlert("خطأ", "فشل أثناء محاولة توليد الملف: " + ex.getMessage());
            }
        }
    }

    private void deleteSelectedOrder() {
        Transaction selected = orderTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("تنبيه", "يرجى اختيار إذن لإلغائه.");
            return;
        }

        int total = transactionDAO.sumOrderQuantity(
                selected.getOrderId(), TransactionDAO.OP_DISTRIBUTION);

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("تأكيد إلغاء الإذن");
        confirm.setHeaderText("إلغاء إذن الصرف رقم: " + selected.getOrderId());
        confirm.setContentText(
            "المدرسة: " + selected.getSchoolName() + "\n" +
            "إجمالي النسخ التي ستعود للمخزن: " + total + "\n\n" 
          );
        confirm.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            // الإصلاح الجوهري: cancelDistributionOrder مقيَّدة بنوع العملية،
            // وتعكس القيد بدل حذفه، وترفض الإلغاء المزدوج.
            boolean ok = transactionDAO.cancelDistributionOrder(
                    selected.getOrderId(), "إلغاء يدوي من شاشة سجل الأذونات");
            refreshData();
            if (ok) {
                showAlert("تم بنجاح", "أُلغي الإذن رقم " + selected.getOrderId() +
                        " وعادت كتبه إلى المخزون.");
            } else {
                showAlert("تعذّر الإلغاء",
                    "لم يُنفَّذ الإلغاء ولم يتغيّر شيء في قاعدة البيانات.\n" +
                    "السبب الأرجح أن الإذن ملغى مسبقاً أو لم تعد له حركات نشطة.");
            }
        }
    }

    private void showAlert(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.show();
    }
}