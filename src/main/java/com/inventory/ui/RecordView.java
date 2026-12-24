package com.inventory.ui;

import com.inventory.dao.RecordDAO;
import com.inventory.dao.SchoolDAO;
import com.inventory.model.Record;
import com.inventory.model.RecordTransaction;
import com.inventory.model.School;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.converter.IntegerStringConverter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RecordView extends VBox {

    private final RecordDAO recordDAO = new RecordDAO();
    private final SchoolDAO schoolDAO = new SchoolDAO();
    private final TableView<Record> table = new TableView<>();
    private final ObservableList<Record> recordsData = FXCollections.observableArrayList();
    private FilteredList<Record> filteredData;
    private Label totalStockLabel;

    private static final int LOW_STOCK_THRESHOLD = 5;

    public RecordView() {
        this.setPadding(new Insets(20));
        this.setSpacing(15);
        this.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        recordDAO.setupRecordTables();

        // ── العنوان ──────────────────────────────────────────────
        Label titleLabel = new Label("إدارة ومخزون السجلات");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        // ── قسم إضافة سجل ────────────────────────────────────────
        TitledPane addPane = buildAddItemPane();
        addPane.setStyle("-fx-base: white; -fx-control-inner-background: white; -fx-background-color: white;");

        // ── شريط البحث ───────────────────────────────────────────
        HBox searchBar = new HBox(10);
        searchBar.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        TextField searchField = new TextField();
        searchField.setPromptText("🔍  ابحث باسم السجل أو الكود...");
        searchField.setPrefWidth(280);
        HBox.setHgrow(searchField, Priority.ALWAYS);

        totalStockLabel = new Label();
        totalStockLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #555;");

        searchBar.getChildren().addAll(new Label("بحث:"), searchField, totalStockLabel);

        // ── إعداد الجدول ─────────────────────────────────────────
        setupTable();
        table.setStyle("-fx-base: white; -fx-control-inner-background: white; -fx-background-color: white;");

        filteredData = new FilteredList<>(recordsData, p -> true);
        searchField.textProperty().addListener((obs, o, newVal) ->
                filteredData.setPredicate(r -> {
                    if (newVal == null || newVal.isBlank()) return true;
                    String lower = newVal.toLowerCase();
                    boolean matchName = r.getItemName().toLowerCase().contains(lower);
                    boolean matchCode = r.getItemCode() != null && r.getItemCode().toLowerCase().contains(lower);
                    return matchName || matchCode;
                }));
        table.setItems(filteredData);

        refreshTable();

        // ── أزرار العمليات ────────────────────────────────────────
        HBox actionBtns = new HBox(10);
        actionBtns.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        Button distributeBtn = new Button("📦  إذن صرف سجلات");
        distributeBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-size: 13px;");
        distributeBtn.setOnAction(e -> openDistributionDialog());

        Button receiveBtn = new Button("➕  استلام سجلات");
        receiveBtn.setStyle("-fx-background-color: #2980b9; -fx-text-fill: white; -fx-font-size: 13px;");
        receiveBtn.setOnAction(e -> openReceiveDialog());

        Button deleteBtn = new Button("🗑  حذف السجل");
        deleteBtn.setStyle("-fx-background-color: #c0392b; -fx-text-fill: white; -fx-font-size: 13px;");
        deleteBtn.setOnAction(e -> deleteSelectedItem());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        actionBtns.getChildren().addAll(distributeBtn, receiveBtn, deleteBtn);

        VBox.setVgrow(table, Priority.ALWAYS);
        this.getChildren().addAll(titleLabel, addPane, searchBar, table, actionBtns);
    }

    // ─── قسم إضافة صنف جديد (داخل TitledPane) ───────────────────────────────
    private TitledPane buildAddItemPane() {
        HBox inputPane = new HBox(10);
        inputPane.setPadding(new Insets(10));
        inputPane.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        TextField codeField = new TextField();
        codeField.setPromptText("الكود (اختياري)");
        codeField.setPrefWidth(120);

        TextField nameField = new TextField();
        nameField.setPromptText("اسم السجل (مثلاً: سجل الحضور)");
        nameField.setPrefWidth(220);

        TextField qtyField = new TextField();
        qtyField.setPromptText("الكمية");
        qtyField.setPrefWidth(90);
        // قبول أرقام فقط
        qtyField.textProperty().addListener((obs, o, n) -> {
            if (!n.matches("\\d*")) qtyField.setText(n.replaceAll("[^\\d]", ""));
        });

        Button addBtn = new Button("➕  إضافة");
        addBtn.setStyle("-fx-background-color: #2c3e50; -fx-text-fill: white;");
        addBtn.setOnAction(e -> {
            String code = codeField.getText().trim();
            String name = nameField.getText().trim();
            String qtyText = qtyField.getText().trim();

            if (name.isEmpty()) {
                showWarning("حقل مطلوب", "يرجى إدخال اسم السجل.");
                return;
            }
            if (qtyText.isEmpty()) {
                showWarning("حقل مطلوب", "يرجى إدخال الكمية الابتدائية.");
                return;
            }
            int qty = Integer.parseInt(qtyText);
            boolean added = recordDAO.addRecord(new Record(0, code, name, qty));
            if (!added) {
                showWarning("متكرر", "يوجد سجل مسجل مسبقاً بنفس الاسم.");
                return;
            }
            refreshTable();
            codeField.clear();
            nameField.clear();
            qtyField.clear();
            nameField.requestFocus();
        });

        inputPane.getChildren().addAll(
                new Label("الكود:"), codeField,
                new Label("الاسم:"), nameField,
                new Label("الكمية:"), qtyField,
                addBtn);

        TitledPane tp = new TitledPane("➕  إضافة سجل جديد", inputPane);
        tp.setExpanded(false);
        return tp;
    }

    // ─── إعداد أعمدة الجدول ──────────────────────────────────────────────────
    private void setupTable() {
        table.setEditable(true);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("لا توجد سجلات في المخزون."));
        table.setStyle("-fx-font-size: 13px;");

        TableColumn<Record, String> codeCol = new TableColumn<>("الكود");
        codeCol.setCellValueFactory(new PropertyValueFactory<>("itemCode"));
        codeCol.setPrefWidth(100);
        codeCol.setStyle("-fx-alignment: CENTER;");

        TableColumn<Record, String> nameCol = new TableColumn<>("اسم السجل");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("itemName"));
        nameCol.setPrefWidth(220);

        TableColumn<Record, Integer> qtyCol = new TableColumn<>("العدد المتوفر  (اضغط مرتين للتعديل)");
        qtyCol.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        qtyCol.setCellFactory(TextFieldTableCell.forTableColumn(new IntegerStringConverter()));
        qtyCol.setOnEditCommit(event -> {
            Record r = event.getRowValue();
            int newQty = event.getNewValue();
            if (newQty < 0) {
                showWarning("قيمة غير صالحة", "لا يمكن أن تكون الكمية سالبة.");
                table.refresh();
                return;
            }
            recordDAO.updateQuantityDirectly(r.getId(), newQty);
            r.setQuantity(newQty);
            table.refresh();
            updateTotalStockLabel();
        });
        qtyCol.setPrefWidth(200);
        qtyCol.setStyle("-fx-alignment: CENTER;");

        table.getColumns().addAll(codeCol, nameCol, qtyCol);

        table.setRowFactory(tv -> new TableRow<Record>() {
            @Override
            protected void updateItem(Record item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setStyle("");
                } else if (item.getQuantity() < LOW_STOCK_THRESHOLD) {
                    setStyle("-fx-background-color: #fdecea;");
                } else {
                    setStyle("");
                }
            }
        });
    }

    // ─── تحديث الجدول والعداد ────────────────────────────────────────────────
    private void refreshTable() {
        recordsData.setAll(recordDAO.getAllRecords());
        updateTotalStockLabel();
    }

    private void updateTotalStockLabel() {
        int total = recordsData.stream().mapToInt(Record::getQuantity).sum();
        long lowCount = recordsData.stream().filter(r -> r.getQuantity() < LOW_STOCK_THRESHOLD).count();
        String text = "إجمالي المخزون: " + total + " سجل";
        if (lowCount > 0) text += "  |  ⚠ " + lowCount + " سجل بمخزون منخفض";
        totalStockLabel.setText(text);
    }

    // ─── حذف سجل محدد ────────────────────────────────────────────────────────
    private void deleteSelectedItem() {
        Record selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showWarning("لم يتم التحديد", "الرجاء تحديد سجل من الجدول أولاً.");
            return;
        }
        Optional<ButtonType> result = showConfirm(
                "تأكيد الحذف",
                "هل تريد حذف السجل: «" + selected.getItemName() + "»?\nلا يمكن التراجع عن هذه العملية."
        );
        if (result.isPresent() && result.get() == ButtonType.OK) {
            recordDAO.deleteRecord(selected.getId());
            refreshTable();
        }
    }

    // ─── نافذة استلام سجل ──────────────────────────────────────────────
    private void openReceiveDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("استلام سجلات جديدة");
        dialog.setHeaderText("اختر السجل والكمية المستلمة لتضاف للمخزون");

        ButtonType confirmButtonType = new ButtonType("تأكيد الاستلام", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(confirmButtonType, ButtonType.CANCEL);
        dialog.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        ComboBox<Record> recordCombo = new ComboBox<>(recordsData);
        recordCombo.setPromptText("اختر السجل...");
        recordCombo.setPrefWidth(200);
        recordCombo.setCellFactory(lv -> new ListCell<Record>() {
            @Override protected void updateItem(Record item, boolean empty) {
                super.updateItem(item, empty);
                setText((empty || item == null) ? null : item.getItemName());
            }
        });
        recordCombo.setButtonCell(new ListCell<Record>() {
            @Override protected void updateItem(Record item, boolean empty) {
                super.updateItem(item, empty);
                setText((empty || item == null) ? null : item.getItemName());
            }
        });

        TextField qtyField = new TextField();
        qtyField.setPromptText("الكمية المستلمة");
        qtyField.textProperty().addListener((obs, o, n) -> {
            if (!n.matches("\\d*")) qtyField.setText(n.replaceAll("[^\\d]", ""));
        });

        grid.add(new Label("السجل:"), 0, 0);
        grid.add(recordCombo, 1, 0);
        grid.add(new Label("الكمية:"), 0, 1);
        grid.add(qtyField, 1, 1);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == confirmButtonType) {
            Record selected = recordCombo.getValue();
            String qtyStr = qtyField.getText().trim();

            if (selected == null || qtyStr.isEmpty()) {
                showWarning("بيانات ناقصة", "يرجى اختيار السجل وإدخال الكمية.");
                return;
            }

            int qty = Integer.parseInt(qtyStr);
            if (qty <= 0) {
                showWarning("قيمة غير مقبولة", "يجب أن تكون الكمية أكبر من صفر.");
                return;
            }

            boolean ok = recordDAO.receiveRecord(selected.getId(), qty);
            if (ok) {
                showInfo("تم الاستلام", "تمت إضافة " + qty + " وحدة إلى سجل «" + selected.getItemName() + "» بنجاح.");
                refreshTable();
            } else {
                showWarning("خطأ", "فشلت عملية الترقية في قاعدة البيانات.");
            }
        }
    }

    // ─── نافذة صرف السجلات ────────────────────────────────────────────────────
    private void openDistributionDialog() {
        Stage stage = new Stage();
        stage.setTitle("إذن صرف سجلات جديد");

        VBox layout = new VBox(15);
        layout.setPadding(new Insets(20));
        layout.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        // ── 1. اختيار المدرسة ──────────────────────────────────────────────
        ComboBox<School> schoolCombo = new ComboBox<>();
        schoolCombo.setItems(FXCollections.observableArrayList(schoolDAO.getAllSchools()));
        schoolCombo.setPromptText("اختر المدرسة...");
        schoolCombo.setPrefWidth(320);

        schoolCombo.setCellFactory(lv -> new ListCell<School>() {
            @Override
            protected void updateItem(School school, boolean empty) {
                super.updateItem(school, empty);
                setText((empty || school == null) ? null : school.getSchoolName());
            }
        });
        schoolCombo.setButtonCell(new ListCell<School>() {
            @Override
            protected void updateItem(School school, boolean empty) {
                super.updateItem(school, empty);
                setText((empty || school == null) ? null : school.getSchoolName());
            }
        });

        TextField districtField = new TextField();
        districtField.setPromptText("المنطقة / المديرية");
        districtField.setEditable(false);
        districtField.setStyle("-fx-background-color: #f0f0f0; -fx-text-fill: #333;");
        districtField.setPrefWidth(220);

        schoolCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                districtField.setText(newVal.getRegion());
            } else {
                districtField.clear();
            }
        });

        HBox schoolRow = new HBox(10);
        schoolRow.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        schoolRow.getChildren().addAll(
                new Label("المدرسة:"), schoolCombo,
                new Label("المنطقة:"), districtField);

        // ── 2. جدول الأصناف المراد صرفها ──────────────────────────────────
        ObservableList<RecordTransaction> issueList = FXCollections.observableArrayList();
        for (Record r : recordsData) {
            if (r.getQuantity() > 0) {
                issueList.add(new RecordTransaction(0, "", r.getItemCode(), r.getItemName(), 0, LocalDate.now()));
            }
        }

        TableView<RecordTransaction> issueTable = new TableView<>(issueList);
        issueTable.setEditable(true);
        issueTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        issueTable.setPlaceholder(new Label("لا توجد سجلات متاحة في المخزون."));

        // عمود اسم السجل
        TableColumn<RecordTransaction, String> itemCol = new TableColumn<>("اسم السجل");
        itemCol.setCellValueFactory(new PropertyValueFactory<>("itemName"));

        // عمود المتوفر
        TableColumn<RecordTransaction, String> availableCol = new TableColumn<>("المتوفر");
        availableCol.setCellValueFactory(cell -> {
            String name = cell.getValue().getItemName();
            int avail = recordsData.stream()
                    .filter(r -> r.getItemName().equals(name))
                    .mapToInt(Record::getQuantity).findFirst().orElse(0);
            return new javafx.beans.property.SimpleStringProperty(String.valueOf(avail));
        });
        availableCol.setStyle("-fx-alignment: CENTER;");

        // عمود الكمية المطلوبة (قابل للتعديل)
        TableColumn<RecordTransaction, Integer> amountCol = new TableColumn<>("الكمية المطلوبة");
        amountCol.setCellValueFactory(new PropertyValueFactory<>("quantityIssued"));
        amountCol.setCellFactory(TextFieldTableCell.forTableColumn(new IntegerStringConverter()));
        amountCol.setOnEditCommit(event -> {
            RecordTransaction row = event.getRowValue();
            int requested = event.getNewValue();
            int available = recordsData.stream()
                    .filter(r -> r.getItemName().equals(row.getItemName()))
                    .mapToInt(Record::getQuantity).findFirst().orElse(0);
            if (requested > available) {
                showWarning("كمية غير كافية",
                        "السجل «" + row.getItemName() + "» لديه فقط " + available + " في المخزون.");
                row.setQuantityIssued(0);
            } else {
                row.setQuantityIssued(Math.max(0, requested));
            }
            issueTable.refresh();
        });
        amountCol.setStyle("-fx-alignment: CENTER;");

        // عمود حذف الصنف من القائمة
        TableColumn<RecordTransaction, Void> deleteCol = new TableColumn<>("حذف");
        deleteCol.setStyle("-fx-alignment: CENTER;");
        deleteCol.setSortable(false);
        deleteCol.setCellFactory(col -> new TableCell<RecordTransaction, Void>() {
            private final Button removeBtn = new Button("✕");
            {
                removeBtn.setStyle(
                    "-fx-background-color: #e74c3c; -fx-text-fill: white; " +
                    "-fx-font-size: 11px; -fx-padding: 2 8 2 8; -fx-cursor: hand;");
                removeBtn.setOnAction(e -> {
                    RecordTransaction item = getTableView().getItems().get(getIndex());
                    issueList.remove(item);
                });
            }
            @Override
            protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                setGraphic(empty ? null : removeBtn);
            }
        });

        issueTable.getColumns().addAll(itemCol, availableCol, amountCol, deleteCol);

        Label hint = new Label("💡  اضغط مرتين على 'الكمية المطلوبة' للتعديل  •  اضغط ✕ لإزالة سجل من القائمة");
        hint.setStyle("-fx-font-size: 11px; -fx-text-fill: #777;");

        // ── أزرار التأكيد / الإلغاء ────────────────────────────────────────
        Button confirmBtn = new Button("✅  تأكيد الصرف وحفظ في السجل");
        confirmBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-size: 13px;");
        confirmBtn.setDefaultButton(true);
        confirmBtn.setOnAction(e -> {
            School selectedSchool = schoolCombo.getValue();
            if (selectedSchool == null) {
                showWarning("حقل مطلوب", "يرجى اختيار المدرسة أولاً.");
                return;
            }
            List<RecordTransaction> finalItems = new ArrayList<>();
            for (RecordTransaction t : issueList) {
                if (t.getQuantityIssued() > 0) finalItems.add(t);
            }
            if (finalItems.isEmpty()) {
                showWarning("لا توجد كميات", "يرجى إدخال كمية مطلوبة لسجل واحد على الأقل.");
                return;
            }
            long orderId = recordDAO.getNextRecordOrderId();
            recordDAO.distributeRecord(
                    orderId, selectedSchool.getSchoolId(), selectedSchool.getSchoolName(), finalItems);
            showInfo("تم التسجيل",
                    "تم تسجيل إذن صرف السجلات بنجاح.\nرقم الإذن: " + orderId
                    + "\nيمكنك طباعته من 'سجل السجلات'.");
            stage.close();
            refreshTable();
        });

        Button cancelBtn = new Button("إلغاء");
        cancelBtn.setOnAction(e -> stage.close());

        HBox btnBox = new HBox(10, confirmBtn, cancelBtn);
        btnBox.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        layout.getChildren().addAll(
                new Label("1. اختر المدرسة:"), schoolRow,
                new Label("2. حدد الكميات المراد صرفها:"), hint, issueTable,
                btnBox);

        VBox.setVgrow(issueTable, Priority.ALWAYS);
        stage.setScene(new Scene(layout, 580, 640));
        stage.show();
    }

    // ─── مساعدات UI ──────────────────────────────────────────────────────────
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
