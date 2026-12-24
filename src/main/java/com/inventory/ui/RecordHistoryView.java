package com.inventory.ui;

import com.inventory.dao.RecordDAO;
import com.inventory.model.RecordTransaction;
import com.inventory.service.RecordOrderWordService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;

public class RecordHistoryView extends VBox {

    private final RecordDAO recordDAO = new RecordDAO();
    private final TableView<RecordTransaction> table = new TableView<>();
    private final ObservableList<RecordTransaction> ordersData = FXCollections.observableArrayList();
    private FilteredList<RecordTransaction> filteredData;

    public RecordHistoryView() {
        this.setPadding(new Insets(20));
        this.setSpacing(15);
        this.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        // ── العنوان ──────────────────────────────────────────────
        Label titleLabel = new Label("سجل أذونات صرف السجلات");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        // ── شريط البحث ───────────────────────────────────────────
        HBox searchBar = new HBox(10);
        searchBar.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        TextField searchField = new TextField();
        searchField.setPromptText("🔍  ابحث باسم المدرسة أو رقم الإذن...");
        searchField.setPrefWidth(300);
        HBox.setHgrow(searchField, Priority.ALWAYS);

        Button refreshBtn = new Button("⟳  تحديث");
        refreshBtn.setStyle("-fx-background-color: #7f8c8d; -fx-text-fill: white; -fx-font-size: 13px;");
        refreshBtn.setOnAction(e -> {
            searchField.clear();
            refreshTable();
        });

        searchBar.getChildren().addAll(new Label("بحث:"), searchField, refreshBtn);

        // ── الجدول ───────────────────────────────────────────────
        setupTable();
        table.setStyle("-fx-base: white; -fx-control-inner-background: white; -fx-background-color: white;");

        // ── أزرار العمليات ────────────────────────────────────────
        HBox actionBtns = new HBox(10);
        actionBtns.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        Button printBtn = new Button("🖨    تصدير Word");
        printBtn.setStyle("-fx-background-color: #2980b9; -fx-text-fill: white; -fx-font-size: 13px;");
        printBtn.setOnAction(e -> {
            RecordTransaction selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                exportOrderToWord(selected);
            } else {
                showWarning("لم يتم التحديد", "الرجاء تحديد إذن من الجدول أولاً.");
            }
        });

        Button deleteBtn = new Button("🗑  حذف الإذن");
        deleteBtn.setStyle("-fx-background-color: #c0392b; -fx-text-fill: white; -fx-font-size: 13px;");
        deleteBtn.setOnAction(e -> {
            RecordTransaction selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showWarning("لم يتم التحديد", "الرجاء تحديد إذن من الجدول أولاً.");
                return;
            }
            Optional<ButtonType> result = showConfirm(
                    "تأكيد الحذف",
                    "هل أنت متأكد من حذف إذن رقم " + selected.getOrderId() + " للمدرسة: " + selected.getSchoolName() + "?\n"
                    + "سيتم استرجاع الكميات إلى المخزون."
            );
            if (result.isPresent() && result.get() == ButtonType.OK) {
                recordDAO.deleteRecordOrder(selected.getOrderId());
                refreshTable();
                showInfo("تم الحذف", "تم حذف الإذن واسترجاع الكميات بنجاح.");
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label countLabel = new Label();
        countLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #555;");

        actionBtns.getChildren().addAll(printBtn, deleteBtn, spacer, countLabel);

        // ── ربط البحث بالقائمة المفلترة ──────────────────────────
        filteredData = new FilteredList<>(ordersData, p -> true);
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredData.setPredicate(order -> {
                if (newVal == null || newVal.isBlank()) return true;
                String lower = newVal.toLowerCase();
                return order.getSchoolName().toLowerCase().contains(lower)
                        || String.valueOf(order.getOrderId()).contains(lower);
            });
            countLabel.setText("إجمالي النتائج: " + filteredData.size());
        });

        table.setItems(filteredData);
        refreshTable();

        ordersData.addListener((javafx.collections.ListChangeListener<RecordTransaction>) c ->
                countLabel.setText("إجمالي الأذونات: " + ordersData.size()));

        VBox.setVgrow(table, Priority.ALWAYS);
        this.getChildren().addAll(titleLabel, searchBar, table, actionBtns);
    }

    private void setupTable() {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("لا توجد أذونات صرف مسجّلة."));
        table.setStyle("-fx-font-size: 13px;");

        TableColumn<RecordTransaction, Long> idCol = new TableColumn<>("رقم الإذن");
        idCol.setCellValueFactory(new PropertyValueFactory<>("orderId"));
        idCol.setPrefWidth(100);
        idCol.setStyle("-fx-alignment: CENTER;");

        TableColumn<RecordTransaction, String> schoolCol = new TableColumn<>("اسم المدرسة");
        schoolCol.setCellValueFactory(new PropertyValueFactory<>("schoolName"));
        schoolCol.setPrefWidth(260);

        TableColumn<RecordTransaction, String> dateCol = new TableColumn<>("التاريخ");
        dateCol.setCellValueFactory(new PropertyValueFactory<>("date"));
        dateCol.setPrefWidth(140);
        dateCol.setStyle("-fx-alignment: CENTER;");

        TableColumn<RecordTransaction, String> itemCountCol = new TableColumn<>("عدد السجلات المشمولة");
        itemCountCol.setCellValueFactory(cellData -> {
            long orderId = cellData.getValue().getOrderId();
            int count = recordDAO.getOrderDetails(orderId).size();
            return new javafx.beans.property.SimpleStringProperty(String.valueOf(count));
        });
        itemCountCol.setPrefWidth(140);
        itemCountCol.setStyle("-fx-alignment: CENTER;");

        table.getColumns().addAll(idCol, schoolCol, dateCol, itemCountCol);
    }

    private void refreshTable() {
        ordersData.setAll(recordDAO.getUniqueRecordOrders());
    }

    private void exportOrderToWord(RecordTransaction selectedOrder) {
        javafx.stage.FileChooser fileChooser = new javafx.stage.FileChooser();
        fileChooser.setTitle("حفظ إذن صرف السجلات");
        fileChooser.setInitialFileName("إذن_صرف_سجلات_" + selectedOrder.getOrderId() + ".docx");
        fileChooser.getExtensionFilters().add(
                new javafx.stage.FileChooser.ExtensionFilter("Word Document", "*.docx"));

        try {
            Path defaultDir = Paths.get(
                System.getProperty("user.home"),
                "Documents", "سجل الاذونات", "أذونات صرف السجلات"
            );
            if (!Files.exists(defaultDir)) {
                Files.createDirectories(defaultDir);
            }
            fileChooser.setInitialDirectory(defaultDir.toFile());
        } catch (Exception ignored) {}

        java.io.File outputFile = fileChooser.showSaveDialog(this.getScene().getWindow());
        if (outputFile == null) return;

        try {
            List<RecordTransaction> items = recordDAO.getOrderDetails(selectedOrder.getOrderId());
            
            // District (region) can be fetched or left blank, OrderWordService expects it
            // usually it comes from the school. But we don't have it easily here unless we query.
            // Let's query it or just pass empty. Or pass the selectedOrder's school to SchoolDAO.
            com.inventory.dao.SchoolDAO sd = new com.inventory.dao.SchoolDAO();
            com.inventory.model.School school = sd.getAllSchools().stream().filter(s -> s.getSchoolName().equals(selectedOrder.getSchoolName())).findFirst().orElse(null);
            String region = school != null ? school.getRegion() : "—";

            RecordOrderWordService exportService = new RecordOrderWordService();
            exportService.generateOrder(
                    outputFile.getAbsolutePath(),
                    selectedOrder.getSchoolName(),
                    region,
                    selectedOrder.getOrderId(),
                    items
            );
            com.inventory.service.PdfPrintService.convertAndOpenPdf(outputFile.getAbsolutePath());

            showInfo("نجاح العملية", "تم حفظ الملف بنجاح في:\n" + outputFile.getAbsolutePath());

        } catch (Exception ex) {
            ex.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "فشل تصدير الملف: " + ex.getMessage()).show();
        }
    }

    private void showWarning(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK);
        a.setTitle(title);
        a.setHeaderText(null);
        a.show();
    }

    private void showInfo(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.setTitle(title);
        a.setHeaderText(null);
        a.show();
    }

    private Optional<ButtonType> showConfirm(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, msg, ButtonType.OK, ButtonType.CANCEL);
        a.setTitle(title);
        a.setHeaderText(null);
        return a.showAndWait();
    }

    public javafx.scene.Node getView() {
        return this;
    }
}
