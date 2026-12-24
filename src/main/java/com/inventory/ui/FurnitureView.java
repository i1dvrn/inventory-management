package com.inventory.ui;

import com.inventory.dao.FurnitureDAO;
import com.inventory.dao.SchoolDAO;
import com.inventory.model.Furniture;
import com.inventory.model.FurnitureTransaction;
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

/**
 * واجهة إدارة ومخزون الأثاث
 * Enhanced: delete item, search filter, low-stock row highlighting,
 *           better input validation, total-stock counter, improved UX.
 */
public class FurnitureView extends VBox {

    private final FurnitureDAO furnitureDAO = new FurnitureDAO();
    private final SchoolDAO schoolDAO = new SchoolDAO();
    private final TableView<Furniture> table = new TableView<>();
    private final ObservableList<Furniture> furnitureData = FXCollections.observableArrayList();
    private FilteredList<Furniture> filteredData;
    private Label totalStockLabel;

    // حد أدنى لتفعيل تحذير المخزون المنخفض
    private static final int LOW_STOCK_THRESHOLD = 5;

    public FurnitureView() {
        this.setPadding(new Insets(20));
        this.setSpacing(15);
        this.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        furnitureDAO.setupFurnitureTables();

        // ── العنوان ──────────────────────────────────────────────
        Label titleLabel = new Label("إدارة ومخزون الأثاث");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        // ── قسم إضافة صنف ────────────────────────────────────────
        TitledPane addPane = buildAddItemPane();
        addPane.setStyle("-fx-base: white; -fx-control-inner-background: white; -fx-background-color: white;");

        // ── شريط البحث ───────────────────────────────────────────
        HBox searchBar = new HBox(10);
        searchBar.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        TextField searchField = new TextField();
        searchField.setPromptText("🔍  ابحث باسم الصنف...");
        searchField.setPrefWidth(280);
        HBox.setHgrow(searchField, Priority.ALWAYS);

        totalStockLabel = new Label();
        totalStockLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #555;");

        searchBar.getChildren().addAll(new Label("بحث:"), searchField, totalStockLabel);

        // ── إعداد الجدول ─────────────────────────────────────────
        setupTable();
        table.setStyle("-fx-base: white; -fx-control-inner-background: white; -fx-background-color: white;");

        filteredData = new FilteredList<>(furnitureData, p -> true);
        searchField.textProperty().addListener((obs, o, newVal) ->
                filteredData.setPredicate(f -> {
                    if (newVal == null || newVal.isBlank()) return true;
                    return f.getItemName().toLowerCase().contains(newVal.toLowerCase());
                }));
        table.setItems(filteredData);

        refreshTable();

        // ── أزرار العمليات ────────────────────────────────────────
        HBox actionBtns = new HBox(10);
        actionBtns.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        Button distributeBtn = new Button("📦  صرف أثاث لمدرسة");
        distributeBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-size: 13px;");
        distributeBtn.setOnAction(e -> openDistributionDialog());

        Button receiveBtn = new Button("➕  استلام أثاث");
        receiveBtn.setStyle("-fx-background-color: #2980b9; -fx-text-fill: white; -fx-font-size: 13px;");
        receiveBtn.setOnAction(e -> openReceiveDialog());

        Button deleteBtn = new Button("🗑  حذف الصنف");
        deleteBtn.setStyle("-fx-background-color: #c0392b; -fx-text-fill: white; -fx-font-size: 13px;");
        deleteBtn.setOnAction(e -> deleteSelectedItem());

        // تلميح المخزون المنخفض
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        actionBtns.getChildren().addAll(distributeBtn, receiveBtn, deleteBtn);

        VBox.setVgrow(table, Priority.ALWAYS);
        this.getChildren().addAll(titleLabel, addPane, searchBar, table, actionBtns);
    }

    // ─── نافذة استلام أثاث جديد ──────────────────────────────────────────────
    private void openReceiveDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("استلام أثاث جديد");
        dialog.setHeaderText("اختر الصنف والكمية المستلمة لتضاف للمخزون");

        ButtonType confirmButtonType = new ButtonType("تأكيد الاستلام", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(confirmButtonType, ButtonType.CANCEL);
        dialog.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        ComboBox<Furniture> furnitureCombo = new ComboBox<>(furnitureData);
        furnitureCombo.setPromptText("اختر الصنف...");
        furnitureCombo.setPrefWidth(200);
        furnitureCombo.setCellFactory(lv -> new ListCell<Furniture>() {
            @Override protected void updateItem(Furniture item, boolean empty) {
                super.updateItem(item, empty);
                setText((empty || item == null) ? null : item.getItemName());
            }
        });
        furnitureCombo.setButtonCell(new ListCell<Furniture>() {
            @Override protected void updateItem(Furniture item, boolean empty) {
                super.updateItem(item, empty);
                setText((empty || item == null) ? null : item.getItemName());
            }
        });

        TextField qtyField = new TextField();
        qtyField.setPromptText("الكمية المستلمة");
        qtyField.textProperty().addListener((obs, o, n) -> {
            if (!n.matches("\\d*")) qtyField.setText(n.replaceAll("[^\\d]", ""));
        });

        grid.add(new Label("الصنف:"), 0, 0);
        grid.add(furnitureCombo, 1, 0);
        grid.add(new Label("الكمية:"), 0, 1);
        grid.add(qtyField, 1, 1);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == confirmButtonType) {
            Furniture selected = furnitureCombo.getValue();
            String qtyStr = qtyField.getText().trim();

            if (selected == null || qtyStr.isEmpty()) {
                showWarning("بيانات ناقصة", "يرجى اختيار الصنف وإدخال الكمية.");
                return;
            }

            int qty = Integer.parseInt(qtyStr);
            if (qty <= 0) {
                showWarning("قيمة غير مقبولة", "يجب أن تكون الكمية أكبر من صفر.");
                return;
            }

            boolean ok = furnitureDAO.receiveFurniture(selected.getId(), qty);
            if (ok) {
                showInfo("تم الاستلام", "تمت إضافة " + qty + " قطعة إلى صنف «" + selected.getItemName() + "» بنجاح.");
                refreshTable();
            } else {
                showWarning("خطأ", "فشلت عملية الترقية في قاعدة البيانات.");
            }
        }
    }

    // ─── قسم إضافة صنف جديد (داخل TitledPane) ───────────────────────────────
    private TitledPane buildAddItemPane() {
        HBox inputPane = new HBox(10);
        inputPane.setPadding(new Insets(10));
        inputPane.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        TextField nameField = new TextField();
        nameField.setPromptText("اسم الصنف (مثلاً: طاولة)");
        nameField.setPrefWidth(180);

        TextField unitField = new TextField();
        unitField.setPromptText("الوحدة (مثلاً: قطعة)");
        unitField.setPrefWidth(130);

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
            String name = nameField.getText().trim();
            String unit = unitField.getText().trim();
            String qtyText = qtyField.getText().trim();

            if (name.isEmpty()) {
                showWarning("حقل مطلوب", "يرجى إدخال اسم الصنف.");
                return;
            }
            if (qtyText.isEmpty()) {
                showWarning("حقل مطلوب", "يرجى إدخال الكمية الابتدائية.");
                return;
            }
            int qty = Integer.parseInt(qtyText);
            furnitureDAO.addFurniture(new Furniture(0, name, unit.isEmpty() ? "قطعة" : unit, qty));
            refreshTable();
            nameField.clear();
            unitField.clear();
            qtyField.clear();
            nameField.requestFocus();
        });

        inputPane.getChildren().addAll(
                new Label("الاسم:"), nameField,
                new Label("الوحدة:"), unitField,
                new Label("الكمية:"), qtyField,
                addBtn);

        TitledPane tp = new TitledPane("➕  إضافة صنف جديد", inputPane);
        tp.setExpanded(false);
        return tp;
    }

    // ─── إعداد أعمدة الجدول ──────────────────────────────────────────────────
    private void setupTable() {
        table.setEditable(true);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("لا توجد أصناف في المخزون."));
        table.setStyle("-fx-font-size: 13px;");

        TableColumn<Furniture, String> nameCol = new TableColumn<>("اسم الصنف");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("itemName"));
        nameCol.setPrefWidth(200);

        TableColumn<Furniture, String> unitCol = new TableColumn<>("الوحدة");
        unitCol.setCellValueFactory(new PropertyValueFactory<>("unitName"));
        unitCol.setPrefWidth(100);
        unitCol.setStyle("-fx-alignment: CENTER;");

        TableColumn<Furniture, Integer> qtyCol = new TableColumn<>("العدد المتوفر  (اضغط مرتين للتعديل)");
        qtyCol.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        qtyCol.setCellFactory(TextFieldTableCell.forTableColumn(new IntegerStringConverter()));
        qtyCol.setOnEditCommit(event -> {
            Furniture f = event.getRowValue();
            int newQty = event.getNewValue();
            if (newQty < 0) {
                showWarning("قيمة غير صالحة", "لا يمكن أن تكون الكمية سالبة.");
                table.refresh();
                return;
            }
            furnitureDAO.updateQuantityDirectly(f.getId(), newQty);
            f.setQuantity(newQty);
            table.refresh();
            updateTotalStockLabel();
        });
        qtyCol.setPrefWidth(220);
        qtyCol.setStyle("-fx-alignment: CENTER;");

        table.getColumns().addAll(nameCol, unitCol, qtyCol);

        // تلوين صفوف المخزون المنخفض فقط (بدون تلوين تناوبي)
        table.setRowFactory(tv -> new TableRow<Furniture>() {
            @Override
            protected void updateItem(Furniture item, boolean empty) {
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
        furnitureData.setAll(furnitureDAO.getAllFurniture());
        updateTotalStockLabel();
    }

    private void updateTotalStockLabel() {
        int total = furnitureData.stream().mapToInt(Furniture::getQuantity).sum();
        long lowCount = furnitureData.stream().filter(f -> f.getQuantity() < LOW_STOCK_THRESHOLD).count();
        String text = "إجمالي المخزون: " + total + " قطعة";
        if (lowCount > 0) text += "  |  ⚠ " + lowCount + " صنف بمخزون منخفض";
        totalStockLabel.setText(text);
    }

    // ─── حذف صنف محدد ────────────────────────────────────────────────────────
    private void deleteSelectedItem() {
        Furniture selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showWarning("لم يتم التحديد", "الرجاء تحديد صنف من الجدول أولاً.");
            return;
        }
        Optional<ButtonType> result = showConfirm(
                "تأكيد الحذف",
                "هل تريد حذف الصنف: «" + selected.getItemName() + "»?\nلا يمكن التراجع عن هذه العملية."
        );
        if (result.isPresent() && result.get() == ButtonType.OK) {
            furnitureDAO.deleteFurniture(selected.getId());
            refreshTable();
        }
    }

    // ─── نافذة صرف الأثاث ────────────────────────────────────────────────────
    private void openDistributionDialog() {
        Stage stage = new Stage();
        stage.setTitle("إذن صرف أثاث جديد");

        VBox layout = new VBox(15);
        layout.setPadding(new Insets(20));
        layout.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        // ── 1. اختيار المدرسة ──────────────────────────────────────────────
        //  ComboBox يعرض اسم المدرسة فقط (بدون toString الافتراضي للكائن)
        ComboBox<School> schoolCombo = new ComboBox<>();
        schoolCombo.setItems(FXCollections.observableArrayList(schoolDAO.getAllSchools()));
        schoolCombo.setPromptText("اختر المدرسة...");
        schoolCombo.setPrefWidth(320);

        // الخلية داخل القائمة المنسدلة
        schoolCombo.setCellFactory(lv -> new ListCell<School>() {
            @Override
            protected void updateItem(School school, boolean empty) {
                super.updateItem(school, empty);
                setText((empty || school == null) ? null : school.getSchoolName());
            }
        });
        // الزر المرئي عندما يكون شيء محدداً
        schoolCombo.setButtonCell(new ListCell<School>() {
            @Override
            protected void updateItem(School school, boolean empty) {
                super.updateItem(school, empty);
                setText((empty || school == null) ? null : school.getSchoolName());
            }
        });

        // حقل المنطقة (غير قابل للتعديل — يتعبّأ تلقائياً بعد اختيار المدرسة)
        TextField districtField = new TextField();
        districtField.setPromptText("المنطقة / المديرية");
        districtField.setEditable(false);
        districtField.setStyle("-fx-background-color: #f0f0f0; -fx-text-fill: #333;");
        districtField.setPrefWidth(220);

        schoolCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                // استدعِ الدالة المناسبة في موديل School لديك
                // مثال: getDistrictName() أو getGovernorate() أو getRegion()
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
        ObservableList<FurnitureTransaction> issueList = FXCollections.observableArrayList();
        for (Furniture f : furnitureData) {
            if (f.getQuantity() > 0) {
                issueList.add(new FurnitureTransaction(0, "", f.getItemName(), f.getUnitName(), 0, LocalDate.now()));
            }
        }

        TableView<FurnitureTransaction> issueTable = new TableView<>(issueList);
        issueTable.setEditable(true);
        issueTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        issueTable.setPlaceholder(new Label("لا توجد أصناف متاحة في المخزون."));

        // عمود اسم الصنف
        TableColumn<FurnitureTransaction, String> itemCol = new TableColumn<>("اسم الصنف");
        itemCol.setCellValueFactory(new PropertyValueFactory<>("itemName"));

        // عمود المتوفر
        TableColumn<FurnitureTransaction, String> availableCol = new TableColumn<>("المتوفر");
        availableCol.setCellValueFactory(cell -> {
            String name = cell.getValue().getItemName();
            int avail = furnitureData.stream()
                    .filter(f -> f.getItemName().equals(name))
                    .mapToInt(Furniture::getQuantity).findFirst().orElse(0);
            return new javafx.beans.property.SimpleStringProperty(String.valueOf(avail));
        });
        availableCol.setStyle("-fx-alignment: CENTER;");

        // عمود الكمية المطلوبة (قابل للتعديل)
        TableColumn<FurnitureTransaction, Integer> amountCol = new TableColumn<>("الكمية المطلوبة");
        amountCol.setCellValueFactory(new PropertyValueFactory<>("quantityIssued"));
        amountCol.setCellFactory(TextFieldTableCell.forTableColumn(new IntegerStringConverter()));
        amountCol.setOnEditCommit(event -> {
            FurnitureTransaction row = event.getRowValue();
            int requested = event.getNewValue();
            int available = furnitureData.stream()
                    .filter(f -> f.getItemName().equals(row.getItemName()))
                    .mapToInt(Furniture::getQuantity).findFirst().orElse(0);
            if (requested > available) {
                showWarning("كمية غير كافية",
                        "الصنف «" + row.getItemName() + "» لديه فقط " + available + " قطعة في المخزون.");
                row.setQuantityIssued(0);
            } else {
                row.setQuantityIssued(Math.max(0, requested));
            }
            issueTable.refresh();
        });
        amountCol.setStyle("-fx-alignment: CENTER;");

        // عمود حذف الصنف من القائمة
        TableColumn<FurnitureTransaction, Void> deleteCol = new TableColumn<>("حذف");
        deleteCol.setStyle("-fx-alignment: CENTER;");
        deleteCol.setSortable(false);
        deleteCol.setCellFactory(col -> new TableCell<FurnitureTransaction, Void>() {
            private final Button removeBtn = new Button("✕");
            {
                removeBtn.setStyle(
                    "-fx-background-color: #e74c3c; -fx-text-fill: white; " +
                    "-fx-font-size: 11px; -fx-padding: 2 8 2 8; -fx-cursor: hand;");
                removeBtn.setOnAction(e -> {
                    FurnitureTransaction item = getTableView().getItems().get(getIndex());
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

        Label hint = new Label("💡  اضغط مرتين على 'الكمية المطلوبة' للتعديل  •  اضغط ✕ لإزالة صنف من القائمة");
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
            List<FurnitureTransaction> finalItems = new ArrayList<>();
            for (FurnitureTransaction t : issueList) {
                if (t.getQuantityIssued() > 0) finalItems.add(t);
            }
            if (finalItems.isEmpty()) {
                showWarning("لا توجد كميات", "يرجى إدخال كمية مطلوبة لصنف واحد على الأقل.");
                return;
            }
            long orderId = furnitureDAO.getNextFurnitureOrderId();
            furnitureDAO.distributeFurniture(
                    orderId, selectedSchool.getSchoolId(), selectedSchool.getSchoolName(), finalItems);
            showInfo("تم التسجيل",
                    "تم تسجيل عملية التوزيع بنجاح.\nرقم الإذن: " + orderId
                    + "\nيمكنك طباعته من 'سجل أذونات صرف الأثاث'.");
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