package com.inventory.ui;

import com.inventory.dao.BookDAO;
import com.inventory.dao.SchoolDAO;
import com.inventory.dao.TransactionDAO;
import com.inventory.database.DatabaseConnection;
import com.inventory.model.Book;
import com.inventory.model.School;
import com.inventory.model.Transaction;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.*;
import javafx.util.Callback;
import javafx.util.StringConverter;
import javafx.util.converter.IntegerStringConverter;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

public class IssuanceOrderView {

    // =====================================================================
    // حقول الحالة (State)
    // =====================================================================
    private final ComboBox<School>            schoolCombo  = new ComboBox<>();
    private final TextField                   regionField  = new TextField();
    private final TableView<PreviewItem>      previewTable = new TableView<>();
    private final ObservableList<PreviewItem> previewData  = FXCollections.observableArrayList();
    private final List<GradeRow>              gradeRows    = new ArrayList<>();

    private final SchoolDAO      schoolDAO      = new SchoolDAO();
    private final BookDAO        bookDAO        = new BookDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();

    // =====================================================================
    // أنماط التصميم
    // =====================================================================
    private static final String CARD_STYLE =
        "-fx-background-color: #FFFFFF; -fx-background-radius: 8; -fx-padding: 24;" +
        " -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 10, 0, 0, 2);";
    private static final String TITLE_STYLE =
        "-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #202124;";
    private static final String LABEL_STYLE =
        "-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #5F6368;";
    private static final String INPUT_STYLE =
        "-fx-background-color: #F1F3F4; -fx-background-radius: 4; -fx-padding: 8 12;" +
        " -fx-font-size: 14px; -fx-border-width: 0;";
    private static final String READONLY_STYLE =
        "-fx-background-color: #E8EAED; -fx-background-radius: 4; -fx-padding: 8 12;" +
        " -fx-font-size: 14px; -fx-text-fill: #5F6368; -fx-border-width: 0;";

    // =====================================================================
    // نقطة الدخول الرئيسية
    // =====================================================================
    public VBox getView() {
        VBox mainContainer = new VBox();
        mainContainer.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        mainContainer.setStyle("-fx-background-color: #F8F9FA;");

        VBox contentBox = new VBox(20);
        contentBox.setPadding(new Insets(30));
        contentBox.setStyle("-fx-background-color: #F8F9FA;");

        contentBox.getChildren().addAll(
            buildSchoolCard(),
            buildGradesCard(),
            buildTableCard()
        );

        ScrollPane scrollPane = new ScrollPane(contentBox);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle(
            "-fx-background-color: transparent; -fx-background: #F8F9FA; -fx-border-color: transparent;");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        mainContainer.getChildren().add(scrollPane);
        return mainContainer;
    }

    // =====================================================================
    // بناء البطاقات
    // =====================================================================

    /** البطاقة 1 — بيانات المدرسة المستلِمة */
    private VBox buildSchoolCard() {
        VBox card = new VBox(15);
        card.setStyle(CARD_STYLE);

        Label title = new Label("بيانات الجهة المستلمة");
        title.setStyle(TITLE_STYLE);

        List<School> allSchools = schoolDAO.getAllSchools();
        allSchools.sort(Comparator.comparing(School::getSchoolName));
        schoolCombo.setItems(FXCollections.observableArrayList(allSchools));
        schoolCombo.setPrefWidth(300);
        schoolCombo.setPromptText("اختر المدرسة...");
        schoolCombo.setStyle(INPUT_STYLE);
        schoolCombo.setConverter(new StringConverter<>() {
            @Override public String toString(School s)   { return s == null ? "" : s.getSchoolName(); }
            @Override public School fromString(String s) { return null; }
        });

        regionField.setEditable(false);
        regionField.setPromptText("المنطقة...");
        regionField.setStyle(READONLY_STYLE);
        regionField.setPrefWidth(200);

        schoolCombo.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            regionField.setText(newVal != null ? newVal.getRegion() : "");
            updateGradeAvailability(newVal);
            previewData.clear();
        });

        Label lblSchool = new Label("المدرسة:"); lblSchool.setStyle(LABEL_STYLE);
        Label lblRegion = new Label("المنطقة:"); lblRegion.setStyle(LABEL_STYLE);

        HBox schoolBox = new HBox(20, lblSchool, schoolCombo, lblRegion, regionField);
        schoolBox.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(title, schoolBox);
        return card;
    }

    /**
     * البطاقة 2 — اختيار الصفوف وعدد الطلاب.
     *
     * ملاحظة: الأكواد المدمجة 101-104 أُزيلت — getAllGradeNames() يُعيد 14 صفاً فردياً.
     * gradeRows[i].gradeId = i+1 أي الصف الحقيقي مباشرةً.
     */
    private VBox buildGradesCard() {
        VBox card = new VBox(20);
        card.setStyle(CARD_STYLE);

        Label title = new Label("تحديد الصفوف وعدد الطلاب");
        title.setStyle(TITLE_STYLE);

        GridPane gradesGrid = new GridPane();
        gradesGrid.setHgap(30);
        gradesGrid.setVgap(15);

        String[] gradeNames = Book.getAllGradeNames(); // 14 صفاً فردياً فقط
        for (int i = 0; i < gradeNames.length; i++) {
            CheckBox cb = new CheckBox(gradeNames[i]);
            cb.setStyle("-fx-font-size: 14px; -fx-text-fill: #202124;");

            TextField countField = new TextField("0");
            countField.setPrefWidth(70);
            countField.setStyle(INPUT_STYLE + " -fx-alignment: center;");
            countField.setDisable(true);

            countField.textProperty().addListener((obs, oldVal, newVal) -> {
                if (!newVal.matches("\\d*")) countField.setText(oldVal);
            });

            cb.setOnAction(e -> {
                countField.setDisable(!cb.isSelected());
                if (cb.isSelected()) countField.requestFocus();
                else countField.setText("0");
            });

            // gradeId = i+1 (1-14) يطابق أرقام الصفوف الفردية مباشرةً
            GradeRow row = new GradeRow(cb, countField, i + 1);
            gradeRows.add(row);

            Label lblStudent = new Label("طلاب:");
            lblStudent.setStyle("-fx-text-fill: #80868B; -fx-font-size: 12px;");

            HBox itemBox = new HBox(10, cb, lblStudent, countField);
            itemBox.setAlignment(Pos.CENTER_LEFT);

            gradesGrid.add(itemBox, i / 5, i % 5); // 3 أعمدة × 5 صفوف
        }

        Button btnSelectAll   = createMiniButton("تحديد الكل",  "#E8F0FE", "#1A73E8");
        Button btnDeselectAll = createMiniButton("إلغاء الكل",  "#FCE8E6", "#D93025");
        Button btnLoad        = createPrimaryButton("⟳  توليد قائمة الكتب");

        btnSelectAll.setOnAction(e -> gradeRows.forEach(r -> {
            if (!r.checkBox.isDisabled()) {
                r.checkBox.setSelected(true);
                r.countField.setDisable(false);
            }
        }));

        btnDeselectAll.setOnAction(e -> gradeRows.forEach(r -> {
            r.checkBox.setSelected(false);
            r.countField.setDisable(true);
            r.countField.setText("0");
        }));

        btnLoad.setOnAction(e -> loadPreviewData());

        HBox actionsBox = new HBox(12, btnLoad, btnSelectAll, btnDeselectAll);
        actionsBox.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(title, gradesGrid, actionsBox);
        return card;
    }

    /** البطاقة 3 — مراجعة القائمة وحفظ الإذن */
    private VBox buildTableCard() {
        VBox card = new VBox(15);
        card.setStyle(CARD_STYLE);

        Label title = new Label("مراجعة القائمة واعتمادها");
        title.setStyle(TITLE_STYLE);

        setupTable();
        previewTable.setPrefHeight(400);
        previewTable.setStyle(
            "-fx-background-color: white; -fx-border-color: #DADCE0; " +
            "-fx-border-radius: 4; -fx-background-radius: 4;");

        Label lblCount = new Label();
        lblCount.setStyle("-fx-font-size: 13px; -fx-text-fill: #5F6368;");
        previewData.addListener((javafx.collections.ListChangeListener<PreviewItem>) c ->
            lblCount.setText("إجمالي: " + previewData.size() + " كتاب"));

        Button btnSave = new Button("✔  تأكيد وحفظ إذن الصرف");
        btnSave.setStyle(
            "-fx-background-color: #1E8E3E; -fx-text-fill: white; -fx-font-weight: bold;" +
            " -fx-font-size: 15px; -fx-background-radius: 24; -fx-padding: 12 32;" +
            " -fx-cursor: hand; -fx-effect: dropshadow(three-pass-box, rgba(30,142,62,0.3), 8, 0, 0, 3);");
        btnSave.setOnAction(e -> processSave());

        HBox saveBox = new HBox(20, btnSave, lblCount);
        saveBox.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(title, previewTable, saveBox);
        return card;
    }

    // =====================================================================
    // منطق الأعمال
    // =====================================================================

    /** تقييد الصفوف المتاحة بناءً على نوع المدرسة */
    private void updateGradeAvailability(School school) {
        for (GradeRow row : gradeRows) {
            boolean allowed;
            if (school == null) {
                allowed = true;
            } else if (school.isBasic() && school.isSecondary()) {
                allowed = true;
            } else if (school.isBasic()) {
                allowed = row.gradeId <= 9;
            } else {
                allowed = row.gradeId >= 10;
            }

            row.checkBox.setDisable(!allowed);
            if (!allowed) {
                row.checkBox.setSelected(false);
                row.countField.setDisable(true);
                row.countField.setText("0");
            }
            row.checkBox.setStyle("-fx-font-size: 14px; -fx-text-fill: " +
                (allowed ? "#202124" : "#BDBDBD") + ";");
        }
    }

    /**
     * ★ توليد قائمة المعاينة — المنطق المحدَّث ★
     *
     * الفرق الجوهري عن النسخة القديمة:
     *  - القديم: يُكرِّر لكل صف استعلاماً منفصلاً → كتاب متعدد الصفوف يظهر مرات.
     *  - الجديد: يجمع كل الصفوف المختارة في قائمة واحدة ويستدعي getBooksByGrades()
     *            التي تُعيد كتباً فريدة (DISTINCT) بغض النظر عن عدد الصفوف المتطابقة.
     *
     * حساب الكمية المبدئية:
     *  - إذا تطابق الكتاب مع صف واحد فقط من المختارة → يُملأ تلقائياً بعدد طلاب ذلك الصف.
     *  - إذا تطابق مع أكثر من صف → يُترك 0 ويحتاج المستخدم لتعبئته يدوياً (الكتاب مشترك).
     */
    private void loadPreviewData() {
        School school = schoolCombo.getValue();
        if (school == null) {
            showError("تنبيه", "يرجى اختيار مدرسة أولاً قبل توليد القائمة.");
            return;
        }

        boolean anySelected = gradeRows.stream().anyMatch(r -> r.checkBox.isSelected());
        if (!anySelected) {
            showError("تنبيه", "يرجى تحديد صف دراسي واحد على الأقل.");
            return;
        }

        // جمع الصفوف المختارة مع عدد طلابها في Map<gradeId, studentCount>
        Map<Integer, Integer> gradeStudentMap = new LinkedHashMap<>();
        for (GradeRow row : gradeRows) {
            if (!row.checkBox.isSelected()) continue;
            int studentCount;
            try {
                studentCount = Integer.parseInt(row.countField.getText().trim());
            } catch (NumberFormatException ex) {
                showError("خطأ", "عدد الطلاب غير صحيح للصف: " + row.checkBox.getText());
                return;
            }
            gradeStudentMap.put(row.gradeId, studentCount);
        }

        List<Integer> selectedGradeIds = new ArrayList<>(gradeStudentMap.keySet());

        // ★ استعلام واحد يُعيد كتباً فريدة بدون تكرار (مع استثناء الكتب التي نفد مخزونها)
        List<Book> books = bookDAO.getBooksByGrades(selectedGradeIds).stream()
                .filter(b -> b.getQuantity() > 0)
                .collect(Collectors.toList());

        previewData.clear();

        for (Book b : books) {
            // أي صفوف من المختارة يغطيها هذا الكتاب؟
            List<Integer> matchingGrades = b.getGrades().stream()
                    .filter(selectedGradeIds::contains)
                    .collect(Collectors.toList());

            int requestedQty;
            String gradeDisplay;

            if (matchingGrades.size() == 1) {
                // كتاب لصف واحد محدد → الكمية = عدد طلاب ذلك الصف تلقائياً
                requestedQty = gradeStudentMap.getOrDefault(matchingGrades.get(0), 0);
                gradeDisplay = b.getGradeName();
            } else {
                // ★ كتاب مشترك بين عدة صفوف محددة → الكمية تُحدَّد يدوياً
                requestedQty = 0;
                gradeDisplay = b.getGradeName() + " ★";  // علامة تنبيه للمستخدم
            }

            // إذا كان عنوان الكتاب يحتوي على "معلم" أو "teacher" → تُعيَّن الكمية تلقائياً إلى 1
            if (b.getBookName().contains("معلم") || b.getBookName().toLowerCase().contains("teacher")) {
                requestedQty = 1;
            }

            previewData.add(new PreviewItem(
                b.getId(),
                b.getBookCode(),
                b.getBookName(),
                gradeDisplay,
                b.getQuantity(),
                requestedQty
            ));
        }

        if (previewData.isEmpty()) {
            showInfo("معلومة", "لا توجد كتب مسجَّلة للصفوف المختارة.");
            return;
        }

        // تنبيه إذا كانت هناك كتب مشتركة تحتاج تعبئة يدوية
        long multiGradeCount = previewData.stream()
            .filter(item -> item.getGradeName().endsWith("★"))
            .count();
        if (multiGradeCount > 0) {
            showInfo("تنبيه — كتب مشتركة بين صفوف",
                "يوجد " + multiGradeCount + " كتاب مشترك بين أكثر من صف محدد (مُعلَّم بـ ★).\n" +
                "يُرجى تعبئة الكمية المطلوبة لكل منها يدوياً قبل الحفظ.");
        }
    }

    /** إعداد أعمدة الجدول */
    private void setupTable() {
        previewTable.setEditable(true);
        previewTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<PreviewItem, String> colName = new TableColumn<>("اسم الكتاب");
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBookName()));
        colName.setPrefWidth(200);

        TableColumn<PreviewItem, String> colGrade = new TableColumn<>("الصف / الصفوف");
        colGrade.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getGradeName()));
        colGrade.setPrefWidth(150);

        TableColumn<PreviewItem, Integer> colStock = new TableColumn<>("المخزون");
        colStock.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getCurrentStock()).asObject());
        colStock.setPrefWidth(80);
        colStock.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Integer val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) { setText(null); setStyle(""); return; }
                setText(String.valueOf(val));
                setAlignment(Pos.CENTER);
                setStyle(val <= 10
                    ? "-fx-text-fill: #D93025; -fx-font-weight: bold;"
                    : "-fx-text-fill: #1E8E3E; -fx-font-weight: bold;");
            }
        });

        TableColumn<PreviewItem, Integer> colQty = new TableColumn<>("العدد المطلوب");
        colQty.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getRequestedQty()).asObject());
        colQty.setCellFactory(TextFieldTableCell.forTableColumn(new IntegerStringConverter()));
        colQty.setOnEditCommit(event -> {
            int newVal = event.getNewValue() == null ? 0 : event.getNewValue();
            if (newVal < 0) { showError("خطأ", "الكمية لا يمكن أن تكون سالبة."); return; }
            event.getRowValue().setRequestedQty(newVal);
        });
        colQty.setPrefWidth(100);

        TableColumn<PreviewItem, Void> colAction = new TableColumn<>("إجراء");
        colAction.setPrefWidth(80);
        colAction.setCellFactory(buildRemoveButtonCellFactory());

        previewTable.getColumns().setAll(colName, colGrade, colStock, colQty, colAction);
        previewTable.setItems(previewData);
        previewTable.setPlaceholder(new Label("اختر صفوفاً واضغط «توليد قائمة الكتب»"));
    }

    /** factory لزر الإزالة في كل صف */
    private Callback<TableColumn<PreviewItem, Void>, TableCell<PreviewItem, Void>> buildRemoveButtonCellFactory() {
        return param -> new TableCell<>() {
            private final Button btn = new Button("إزالة");
            {
                btn.setStyle("-fx-background-color: #FCE8E6; -fx-text-fill: #D93025;" +
                             " -fx-font-weight: bold; -fx-background-radius: 4;" +
                             " -fx-padding: 4 12; -fx-cursor: hand;");
                btn.setOnAction(event -> {
                    PreviewItem item = getTableView().getItems().get(getIndex());
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("تأكيد الإزالة");
                    confirm.setHeaderText(null);
                    confirm.setContentText("إزالة «" + item.getBookName() + "» من القائمة؟");
                    Optional<ButtonType> res = confirm.showAndWait();
                    if (res.isPresent() && res.get() == ButtonType.OK)
                        previewData.remove(item);
                });
            }
            @Override public void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) { setGraphic(null); } else { setGraphic(btn); setAlignment(Pos.CENTER); }
            }
        };
    }

    /**
     * حفظ إذن الصرف بشكل ذري (Atomic Transaction).
     * إما تنجح جميع العمليات أو تُلغى كلها.
     */
    private void processSave() {
        School school = schoolCombo.getValue();
        if (school == null) { showError("تنبيه", "يرجى اختيار مدرسة أولاً."); return; }
        if (previewData.isEmpty()) { showError("تنبيه", "القائمة فارغة. يرجى توليد البيانات أولاً."); return; }

        StringBuilder errors = new StringBuilder();
        int itemsWithQty = 0;
        for (PreviewItem item : previewData) {
            if (item.getRequestedQty() < 0) {
                errors.append("- ").append(item.getBookName()).append(": الكمية سالبة\n");
            } else if (item.getRequestedQty() > item.getCurrentStock()) {
                errors.append("- ").append(item.getBookName())
                      .append(" (المطلوب: ").append(item.getRequestedQty())
                      .append("، المتوفر: ").append(item.getCurrentStock()).append(")\n");
            }
            if (item.getRequestedQty() > 0) itemsWithQty++;
        }

        if (errors.length() > 0) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("فشل العملية");
            alert.setHeaderText("توجد مشكلات في الكميات:");
            alert.setContentText(errors.toString());
            alert.showAndWait();
            return;
        }
        if (itemsWithQty == 0) {
            showError("تنبيه", "جميع الكميات المطلوبة صفر. يرجى تعديل الكميات قبل الحفظ.");
            return;
        }

        // ── الإصلاح ───────────────────────────────────────────────────────
        // كانت هذه الكتلة تعاني مشكلتين رغم استخدامها معاملة واحدة:
        //  (أ) getNextOrderId() كانت تُستدعى خارج المعاملة وتقرأ MAX+1، فتعيد
        //      استخدام رقم إذن أُلغي وتمنح الاستلام والصرف أرقاماً متصادمة.
        //  (ب) "UPDATE books SET quantity = ?" كانت تكتب قيمة محسوبة من رصيد
        //      قديم مقروء وقت المعاينة — فأي تغيير بين المعاينة والحفظ يضيع.
        // الحل: recordDistributionOrder يحجز الرقم داخل المعاملة نفسها،
        // ويستخدم "quantity = quantity - ?" مع شرط يمنع الرصيد السالب.
        java.util.List<Transaction> lines = new java.util.ArrayList<>();
        for (PreviewItem item : previewData) {
            if (item.getRequestedQty() <= 0) continue;
            Transaction t = new Transaction(
                item.getBookId(),
                school.getSchoolId(),
                item.getRequestedQty(),
                "distribution",
                LocalDate.now(),
                0L                       // الرقم يُحجز داخل المعاملة
            );
            t.setBookName(item.getBookName());
            t.setSchoolName(school.getSchoolName());
            lines.add(t);
        }

        long orderId = transactionDAO.recordDistributionOrder(lines, LocalDate.now());

        if (orderId < 0) {
            showError("فشل حفظ الإذن",
                "لم يُسجَّل الإذن ولم يتغيّر المخزون إطلاقاً.\n" +
                "السبب الأرجح أن رصيد أحد الأصناف تغيّر بعد توليد المعاينة " +
                "ولم يعد كافياً. أعد توليد المعاينة ثم حاول مجدداً.");
            return;
        }

        showInfo("تم بنجاح ✔", "تم حفظ إذن الصرف رقم " + orderId + " بنجاح.");
        resetForm();
    }

    /** إعادة تعيين جميع عناصر النموذج */
    private void resetForm() {
        previewData.clear();
        schoolCombo.getSelectionModel().clearSelection();
        regionField.clear();
        gradeRows.forEach(r -> {
            r.checkBox.setSelected(false);
            r.countField.setDisable(true);
            r.countField.setText("0");
            r.checkBox.setDisable(false);
            r.checkBox.setStyle("-fx-font-size: 14px; -fx-text-fill: #202124;");
        });
    }

    // =====================================================================
    // دوال مساعدة للتصميم
    // =====================================================================

    private Button createPrimaryButton(String text) {
        Button btn = new Button(text);
        btn.setStyle("-fx-background-color: #1A73E8; -fx-text-fill: white; -fx-font-weight: bold;" +
                     " -fx-font-size: 14px; -fx-background-radius: 4; -fx-padding: 10 24; -fx-cursor: hand;");
        return btn;
    }

    private Button createMiniButton(String text, String bg, String fg) {
        Button btn = new Button(text);
        btn.setStyle("-fx-background-color: " + bg + "; -fx-text-fill: " + fg + ";" +
                     " -fx-font-size: 13px; -fx-background-radius: 4; -fx-padding: 7 16; -fx-cursor: hand;");
        return btn;
    }

    private void showError(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setTitle(title); a.setHeaderText(null); a.setContentText(msg);
        a.showAndWait();
    }

    private void showInfo(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle(title); a.setHeaderText(null); a.setContentText(msg);
        a.showAndWait();
    }

    // =====================================================================
    // الكلاسات الداخلية
    // =====================================================================

    private static class GradeRow {
        final CheckBox checkBox;
        final TextField countField;
        final int gradeId;
        GradeRow(CheckBox cb, TextField tf, int id) {
            this.checkBox = cb; this.countField = tf; this.gradeId = id;
        }
    }

    public static class PreviewItem {
        private final int    bookId;
        private final String bookCode;
        private final String bookName;
        private final String gradeName;
        private final int    currentStock;
        private int          requestedQty;

        public PreviewItem(int bookId, String bookCode, String bookName,
                           String gradeName,
                           int currentStock, int requestedQty) {
            this.bookId       = bookId;
            this.bookCode     = bookCode;
            this.bookName     = bookName;
            this.gradeName    = gradeName;
            this.currentStock = currentStock;
            this.requestedQty = requestedQty;
        }

        public int    getBookId()       { return bookId; }
        public String getBookCode()     { return bookCode; }
        public String getBookName()     { return bookName; }
        public String getGradeName()    { return gradeName; }
        public int    getCurrentStock() { return currentStock; }
        public int    getRequestedQty() { return requestedQty; }
        public void   setRequestedQty(int qty) { this.requestedQty = qty; }
    }
}