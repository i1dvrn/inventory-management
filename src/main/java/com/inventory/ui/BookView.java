package com.inventory.ui;

import com.inventory.dao.BookDAO;
import com.inventory.model.Book;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.control.ButtonBar;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class BookView {

    private static TableView<Book> table;
    private static ObservableList<Book> data = FXCollections.observableArrayList();
    private static ObservableList<Book> allBooks = FXCollections.observableArrayList(); // قائمة بجميع الكتب

    // ★ قائمة CheckBox لكل صف دراسي
    private static final List<CheckBox> gradeCheckBoxes = new ArrayList<>();

    private static int currentSelectedId = -1;

    private static TextField codeField;
    private static TextField nameField;
    private static TextField quantityField;
    private static TextField searchField;               // حقل البحث الجديد
    private static ComboBox<String> gradeFilter;        // فلتر الصف في الترويسة
    private static Button showAllBtn;                   // زر عرض الكل
    private static Label gradesSummaryLabel;

    private static String currentStageFilter = null;    // null = الكل, "basic", "secondary"

    public static Parent getView() {

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(25));
        root.setStyle("-fx-background-color: #F8F9FA;");
        root.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        // ================= القسم الجانبي (نموذج الادخال) =================
        VBox sidebar = new VBox(12);
        sidebar.setPadding(new Insets(20));
        sidebar.setPrefWidth(340);
        sidebar.setStyle("-fx-background-color: white; -fx-background-radius: 8;");
        sidebar.setEffect(new DropShadow(5, Color.rgb(0, 0, 0, 0.05)));

        Label formTitle = new Label("بيانات الكتاب");
        formTitle.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #202124;");

        codeField        = createStyledTextField("مثال: AR01");
        nameField        = createStyledTextField("اسم الكتاب كاملاً");
        nameField.setPrefHeight(42);
        quantityField    = createStyledTextField("0");



        // ======= اختيار الصفوف عبر نافذة منبثقة =======
        Label gradesLabel = new Label("الصفوف الدراسية:");
        gradesLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #5F6368;");

        // تهيئة قائمة الصفوف
        buildGradeCheckBoxPanel();

        gradesSummaryLabel = new Label("لم يتم اختيار أي صف");
        gradesSummaryLabel.setStyle(
            "-fx-font-size: 12px; -fx-text-fill: #5F6368; -fx-padding: 4 0 0 0;");

        Button gradePickerBtn = new Button("اختر الصفوف الدراسية ▾");
        gradePickerBtn.setMaxWidth(Double.MAX_VALUE);
        gradePickerBtn.setStyle(
            "-fx-background-color: white; -fx-border-color: #dadce0; -fx-border-radius: 4;" +
            "-fx-font-size: 13px; -fx-padding: 8; -fx-cursor: hand; -fx-text-fill: #202124;");
        gradePickerBtn.setOnAction(e -> showGradesDialog());

        // ======= أزرار العمليات =======
        Button addBtn        = createStyledButton("إضافة",              "primary");
        Button updateBtn     = createStyledButton("تعديل",              "warning");
        Button deleteBtn     = createStyledButton("حذف",                "danger");
        Button clearBtn      = createStyledButton("مسح الحقول",         "neutral");
        Button cancelBookBtn = createStyledButton("نقل إلى سجل الملغاة","cancel");
        Button reserveBookBtn = createStyledButton("نقل للاحتياط","reserve");

        GridPane btnGrid = new GridPane();
        btnGrid.setHgap(10);
        btnGrid.setVgap(10);
        btnGrid.add(addBtn,    0, 0);
        btnGrid.add(updateBtn, 1, 0);
        btnGrid.add(deleteBtn, 0, 1);
        btnGrid.add(clearBtn,  1, 1);

        addBtn.setMaxWidth(Double.MAX_VALUE);
        updateBtn.setMaxWidth(Double.MAX_VALUE);
        deleteBtn.setMaxWidth(Double.MAX_VALUE);
        clearBtn.setMaxWidth(Double.MAX_VALUE);
        cancelBookBtn.setMaxWidth(Double.MAX_VALUE);
        reserveBookBtn.setMaxWidth(Double.MAX_VALUE);
        GridPane.setHgrow(addBtn,    Priority.ALWAYS);
        GridPane.setHgrow(updateBtn, Priority.ALWAYS);

        sidebar.getChildren().addAll(
                formTitle,
                new Separator(),
                new Label("كود الكتاب:"),   codeField,
                new Label("اسم الكتاب:"),   nameField,
                new Label("الكمية:"),        quantityField,
                gradesLabel,
                gradePickerBtn,
                gradesSummaryLabel,
                new Region(),
                btnGrid,
                new Separator(),
                cancelBookBtn,
                reserveBookBtn
        );

        // ================= القسم الرئيسي (الجدول والفلترة) =================
        VBox mainContent = new VBox(15);
        mainContent.setPadding(new Insets(20));
        mainContent.setStyle("-fx-background-color: white; -fx-background-radius: 8;");
        mainContent.setEffect(new DropShadow(5, Color.rgb(0, 0, 0, 0.05)));
        HBox.setHgrow(mainContent, Priority.ALWAYS);

        HBox headerBox = new HBox(15);
        headerBox.setAlignment(Pos.CENTER_LEFT);

        Label tableTitle = new Label("قائمة الكتب");
        tableTitle.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #202124;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // حقل البحث الجديد
        searchField = createStyledTextField("بحث بالكود أو الاسم");
        searchField.setPrefWidth(180);

        // فلتر الصف الدراسي
        ObservableList<String> gradeOptions = FXCollections.observableArrayList("كل الصفوف");
        gradeOptions.addAll(Book.getAllGradeNames());
        gradeFilter = new ComboBox<>(gradeOptions);
        gradeFilter.setValue("كل الصفوف");
        gradeFilter.setPrefWidth(180);
        gradeFilter.setStyle("-fx-background-radius: 20; -fx-background-color: #f1f3f4; -fx-border-color: #dadce0; -fx-border-radius: 20;");

        showAllBtn = createFilterButton("عرض الكل");

        // ترتيب العناصر في headerBox
        headerBox.getChildren().addAll(tableTitle, spacer, searchField, gradeFilter, showAllBtn);

        // ================= الجدول =================
        table = new TableView<>();
        table.setItems(data);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-base: white; -fx-control-inner-background: white; -fx-background-color: white;");

        TableColumn<Book, String> colCode = new TableColumn<>("كود الكتاب");
        colCode.setCellValueFactory(c ->
            new javafx.beans.property.SimpleStringProperty(c.getValue().getBookCode()));

        TableColumn<Book, String> colName = new TableColumn<>("اسم الكتاب");
        colName.setCellValueFactory(c ->
            new javafx.beans.property.SimpleStringProperty(c.getValue().getBookName()));

        // عمود الصفوف — يعرض كل الصفوف مفصولةً بـ " | "
        TableColumn<Book, String> colGrade = new TableColumn<>("الصفوف الدراسية");
        colGrade.setCellValueFactory(c ->
            new javafx.beans.property.SimpleStringProperty(c.getValue().getGradeName()));

        TableColumn<Book, String> colQty = new TableColumn<>("الكمية");
        colQty.setCellValueFactory(c ->
            new javafx.beans.property.SimpleStringProperty(String.valueOf(c.getValue().getQuantity())));
        colQty.setStyle("-fx-alignment: CENTER; -fx-font-weight: bold;");

        table.getColumns().addAll(colCode, colName, colGrade, colQty);

        loadData(); // تحميل البيانات لأول مرة

        mainContent.getChildren().addAll(headerBox, table);
        VBox.setVgrow(table, Priority.ALWAYS);

        ScrollPane sidebarScroll = new ScrollPane(sidebar);
        sidebarScroll.setFitToWidth(true);
        sidebarScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sidebarScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        sidebarScroll.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");
        sidebarScroll.setPrefWidth(340);

        root.setRight(sidebarScroll);
        root.setCenter(mainContent);
        BorderPane.setMargin(mainContent, new Insets(0, 20, 0, 0));

        // ================= منطق الأحداث =================

        // أحداث الفلاتر
        gradeFilter.setOnAction(e -> applyFilter());
        showAllBtn.setOnAction(e -> {
            currentStageFilter = null;
            searchField.clear();
            gradeFilter.setValue("كل الصفوف");
            applyFilter();
        });

        // حدث البحث المباشر
        searchField.textProperty().addListener((obs, old, newVal) -> applyFilter());

        // -------- إضافة --------
        addBtn.setOnAction(e -> {
            try {
                String code    = codeField.getText().trim();
                String name    = nameField.getText().trim();
                List<Integer> selectedGrades = getSelectedGrades();

                if (code.isEmpty() || name.isEmpty()) {
                    showAlert("خطأ", "يرجى إدخال الكود والاسم");
                    return;
                }
                if (selectedGrades.isEmpty()) {
                    showAlert("خطأ", "يرجى اختيار صف دراسي واحد على الأقل");
                    return;
                }
                String qtyText = quantityField.getText().trim();
                int qty;
                try { qty = qtyText.isEmpty() ? 0 : Integer.parseInt(qtyText);
                      if (qty < 0) throw new NumberFormatException(); }
                catch (NumberFormatException ex) { showAlert("خطأ", "الكمية يجب أن تكون رقماً صحيحاً غير سالب"); return; }



                BookDAO dao = new BookDAO();
                if (dao.exists(code)) {
                    showAlert("تحذير", "يوجد كتاب بنفس الكود");
                    return;
                }

                Book book = new Book(code, name, qty, selectedGrades);
                boolean added = dao.addBook(book);
                if (added) {
                    loadData();
                    clearFields();
                    showInfo("تم", "تمت إضافة الكتاب بنجاح");
                } else {
                    showAlert("خطأ", "فشلت الإضافة");
                }

            } catch (Exception ex) {
                showAlert("خطأ", ex.getMessage());
            }
        });

        // -------- تعديل --------
        updateBtn.setOnAction(e -> {
            if (currentSelectedId == -1) {
                showAlert("خطأ", "اختر كتاباً من الجدول أولاً");
                return;
            }
            try {
                String code    = codeField.getText().trim();
                String name    = nameField.getText().trim();
                List<Integer> selectedGrades = getSelectedGrades();

                if (code.isEmpty() || name.isEmpty()) {
                    showAlert("خطأ", "يرجى إدخال الكود والاسم");
                    return;
                }
                if (selectedGrades.isEmpty()) {
                    showAlert("خطأ", "يرجى اختيار صف دراسي واحد على الأقل");
                    return;
                }
                String qtyText = quantityField.getText().trim();
                int qty;
                try { qty = qtyText.isEmpty() ? 0 : Integer.parseInt(qtyText);
                      if (qty < 0) throw new NumberFormatException(); }
                catch (NumberFormatException ex) { showAlert("خطأ", "الكمية يجب أن تكون رقماً صحيحاً غير سالب"); return; }



                BookDAO dao = new BookDAO();
                Book selectedBook = table.getSelectionModel().getSelectedItem();
                boolean codeChanged = selectedBook == null
                        || !selectedBook.getBookCode().equals(code);
                if (codeChanged && dao.existsExcluding(code, currentSelectedId)) {
                    showAlert("تحذير", "يوجد كتاب آخر بنفس الكود");
                    return;
                }

                Book book = new Book(currentSelectedId, code, name, qty, selectedGrades);
                boolean updated = dao.updateBook(book);
                if (updated) {
                    loadData();
                    clearFields();
                    showInfo("تم", "تم تعديل الكتاب بنجاح");
                } else {
                    showAlert("خطأ", "فشل التعديل");
                }

            } catch (Exception ex) {
                showAlert("خطأ", ex.getMessage());
            }
        });

        // -------- حذف --------
        deleteBtn.setOnAction(e -> {
            if (currentSelectedId == -1) {
                showAlert("خطأ", "اختر كتاباً من الجدول أولاً");
                return;
            }
            try {
                BookDAO dao = new BookDAO();

                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                confirm.setTitle("تأكيد الحذف النهائي");
                confirm.setHeaderText(null);
                confirm.setContentText("هل أنت متأكد من حذف هذا الكتاب نهائياً؟\nلا يمكن التراجع عن هذه العملية.");
                confirm.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
                confirm.showAndWait().ifPresent(response -> {
                    if (response == ButtonType.OK) {
                        dao.deleteBook(currentSelectedId);
                        loadData();
                        clearFields();
                        showInfo("تم", "تم حذف الكتاب بنجاح");
                    }
                });
            } catch (Exception ex) { showAlert("خطأ", ex.getMessage()); }
        });

        // -------- إلغاء الكتاب (نقل لسجل الملغاة) --------
        cancelBookBtn.setOnAction(e -> {
            if (currentSelectedId == -1) { showAlert("خطأ", "اختر كتاباً من الجدول أولاً"); return; }
            Book selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) return;

            String warningExtra = selected.getQuantity() > 0
                ? "\n\nتنبيه: الكتاب لديه رصيد (" + selected.getQuantity() + " نسخة) في المخزون.\n" +
                  "هذا الرصيد لن يظهر في المخزون النشط بعد الإلغاء."
                : "";

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("تأكيد نقل الكتاب");
            confirm.setHeaderText("نقل إلى سجل الملغاة");
            confirm.setContentText(
                "سيتم نقل الكتاب التالي إلى سجل الملغاة:\n" +
                "العنوان: " + selected.getBookName() + "\n" +
                "الكود: "   + selected.getBookCode() +
                warningExtra + "\n\nيمكن استعادة الكتاب لاحقاً من سجل الملغاة."
            );
            confirm.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
            confirm.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    boolean done = new BookDAO().cancelBook(currentSelectedId);
                    if (done) {
                        loadData(); clearFields();
                        showInfo("تم النقل", "تم نقل الكتاب إلى سجل الملغاة بنجاح.\nيمكنك الاطلاع عليه من صفحة «سجل الملغاة».");
                    } else {
                        showAlert("خطأ", "فشلت عملية النقل، يرجى المحاولة مجدداً.");
                    }
                }
            });
        });

        
        // -------- الإرسال للاحتياط --------
        reserveBookBtn.setOnAction(e -> {
            if (currentSelectedId == -1) { showAlert("خطأ", "اختر كتاباً من الجدول أولاً"); return; }
            Book selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) return;

            String warningExtra = selected.getQuantity() > 0
                ? "\n\nتنبيه: الكتاب لديه رصيد (" + selected.getQuantity() + " نسخة) في المخزون.\n" +
                  "هذا الرصيد لن يظهر في المخزون النشط بعد الإرسال للاحتياط."
                : "";

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("تأكيد نقل الكتاب");
            confirm.setHeaderText("نقل إلى سجل الاحتياط");
            confirm.setContentText(
                "سيتم نقل الكتاب التالي إلى سجل الاحتياط:\n" +
                "العنوان: " + selected.getBookName() + "\n" +
                "الكود: "   + selected.getBookCode() +
                warningExtra + "\n\nيمكن إرجاع الكتاب لاحقاً من سجل الاحتياط."
            );
            confirm.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
            confirm.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    boolean done = new BookDAO().reserveBook(currentSelectedId);
                    if (done) {
                        loadData(); clearFields();
                        showInfo("تم النقل", "تم نقل الكتاب إلى سجل الاحتياط بنجاح.\nيمكنك الاطلاع عليه من صفحة «سجل الاحتياط».");
                    } else {
                        showAlert("خطأ", "فشلت عملية النقل، يرجى المحاولة مجدداً.");
                    }
                }
            });
        });

        // -------- اختيار صف من الجدول — يُعيد ضبط checkboxes ==========
        table.setOnMouseClicked(e -> {
            Book b = table.getSelectionModel().getSelectedItem();
            if (b != null) {
                currentSelectedId = b.getId();
                codeField.setText(b.getBookCode());
                nameField.setText(b.getBookName());
                quantityField.setText(String.valueOf(b.getQuantity()));



                // ضبط checkboxes حسب صفوف الكتاب المختار
                setSelectedGrades(b.getGrades());
            }
        });

        // -------- مسح الحقول --------
        clearBtn.setOnAction(e -> {
            clearFields();
            table.getSelectionModel().clearSelection();
        });

        return root;
    }

    // ================= دوال الفلترة والبحث =================

    /** تطبيق الفلترة بناءً على نص البحث والمرحلة المحددة */
    private static void applyFilter() {
        String searchText = searchField.getText().toLowerCase().trim();
        String gradeChoice = gradeFilter.getValue();

        List<Book> filtered = allBooks.stream()
            .filter(book -> {

                // فلترة حسب الصف الدراسي
                if (gradeChoice != null && !gradeChoice.equals("كل الصفوف")) {
                    // الصفوف مخزنة كـ List<Integer>، نتحقق إذا كان الصف المختار موجوداً فيها
                    int targetGrade = -1;
                    String[] gradeNames = Book.getAllGradeNames();
                    for (int i = 0; i < gradeNames.length; i++) {
                        if (gradeNames[i].equals(gradeChoice)) {
                            targetGrade = i + 1;
                            break;
                        }
                    }
                    if (targetGrade != -1 && !book.getGrades().contains(targetGrade)) return false;
                }

                // فلترة حسب المرحلة (إذا كانت فعالة من مصدر آخر، رغم أننا استبدلناها بفلتر الصفوف)
                if (currentStageFilter != null) {
                    if (currentStageFilter.equals("basic") && !book.isBasic()) return false;
                    if (currentStageFilter.equals("secondary") && !book.isSecondary()) return false;
                }
                // فلترة حسب نص البحث (الكود أو الاسم)
                if (!searchText.isEmpty()) {
                    return book.getBookCode().toLowerCase().contains(searchText) ||
                           book.getBookName().toLowerCase().contains(searchText);
                }
                return true;
            })
            .collect(Collectors.toList());

        data.setAll(filtered);
    }

    /** تحميل جميع الكتب من قاعدة البيانات وتحديث allBooks ثم تطبيق الفلترة */
    private static void loadData() {
        allBooks.setAll(new BookDAO().getAllBooks());
        applyFilter();
    }

    // ================= بناء لوحة الصفوف =================

    private static void buildGradeCheckBoxPanel() {
        gradeCheckBoxes.clear();
        String[] names = Book.getAllGradeNames();
        for (String name : names) {
            CheckBox cb = new CheckBox(name);
            cb.setStyle("-fx-font-size: 13px; -fx-text-fill: #202124;");
            gradeCheckBoxes.add(cb);
        }
    }

    private static void showGradesDialog() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("اختيار الصفوف الدراسية");
        dialog.setHeaderText(null);
        dialog.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        VBox cbBox = new VBox(8);
        cbBox.setPadding(new Insets(4));
        cbBox.getChildren().addAll(gradeCheckBoxes);

        ScrollPane scroll = new ScrollPane(cbBox);
        scroll.setFitToWidth(true);
        scroll.setPrefHeight(320);
        scroll.setStyle("-fx-background-color: white; -fx-border-color: #dadce0;");

        VBox content = new VBox(8, scroll);
        content.setPadding(new Insets(10));
        dialog.getDialogPane().setContent(content);

        ButtonType confirmType = new ButtonType("تأكيد", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().add(confirmType);

        dialog.setResultConverter(bt -> null);
        dialog.showAndWait();

        updateGradesSummary();
    }

    private static void updateGradesSummary() {
        if (gradesSummaryLabel == null) return;
        List<String> chosen = new ArrayList<>();
        for (CheckBox cb : gradeCheckBoxes) {
            if (cb.isSelected()) chosen.add(cb.getText());
        }
        if (chosen.isEmpty()) {
            gradesSummaryLabel.setText("لم يتم اختيار أي صف");
            gradesSummaryLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #9E9E9E; -fx-padding: 4 0 0 0;");
        } else {
            gradesSummaryLabel.setText(String.join(" ، ", chosen));
            gradesSummaryLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #1A73E8; -fx-padding: 4 0 0 0;");
            gradesSummaryLabel.setWrapText(true);
        }
    }

    private static List<Integer> getSelectedGrades() {
        List<Integer> result = new ArrayList<>();
        for (int i = 0; i < gradeCheckBoxes.size(); i++) {
            if (gradeCheckBoxes.get(i).isSelected()) result.add(i + 1);
        }
        return result;
    }

    private static void setSelectedGrades(List<Integer> grades) {
        for (int i = 0; i < gradeCheckBoxes.size(); i++) {
            gradeCheckBoxes.get(i).setSelected(grades.contains(i + 1));
        }
        updateGradesSummary();
    }

    // ================= دوال التصميم المساعدة =================

    private static TextField createStyledTextField(String prompt) {
        TextField tf = new TextField();
        tf.setPromptText(prompt);
        String normal  = "-fx-background-color: white; -fx-border-color: #dadce0; -fx-border-radius: 4; -fx-padding: 8; -fx-font-size: 14px;";
        String focused = "-fx-background-color: white; -fx-border-color: #1a73e8; -fx-border-radius: 4; -fx-padding: 8; -fx-font-size: 14px;";
        tf.setStyle(normal);
        tf.focusedProperty().addListener((obs, o, n) -> tf.setStyle(n ? focused : normal));
        return tf;
    }

    private static Button createStyledButton(String text, String type) {
        Button btn = new Button(text);
        String base = "-fx-font-size: 13px; -fx-font-weight: bold; -fx-background-radius: 4; -fx-cursor: hand; -fx-padding: 8 14;";
        switch (type) {
            case "primary": btn.setStyle(base + "-fx-background-color: #1a73e8; -fx-text-fill: white;"); break;
            case "danger":  btn.setStyle(base + "-fx-background-color: white; -fx-text-fill: #d93025; -fx-border-color: #d93025; -fx-border-radius: 4;"); break;
            case "warning": btn.setStyle(base + "-fx-background-color: #fbbc04; -fx-text-fill: #202124;"); break;
            case "cancel":  btn.setStyle(base + "-fx-background-color: #E65100; -fx-text-fill: white;"); break;
            case "reserve": btn.setStyle(base + "-fx-background-color: #673AB7; -fx-text-fill: white;"); break;
            default:        btn.setStyle(base + "-fx-background-color: white; -fx-text-fill: #5f6368; -fx-border-color: #dadce0; -fx-border-radius: 4;");
        }
        return btn;
    }

    private static Button createFilterButton(String text) {
        String def   = "-fx-background-color: transparent; -fx-text-fill: #5f6368; -fx-border-color: #dadce0; -fx-border-radius: 20; -fx-cursor: hand; -fx-padding: 5 15;";
        String hover = "-fx-background-color: #f1f3f4; -fx-text-fill: #202124; -fx-border-color: #dadce0; -fx-border-radius: 20; -fx-cursor: hand; -fx-padding: 5 15;";
        Button btn = new Button(text);
        btn.setStyle(def);
        btn.setOnMouseEntered(e -> btn.setStyle(hover));
        btn.setOnMouseExited(e  -> btn.setStyle(def));
        return btn;
    }

    // ================= دوال مساعدة =================

    private static void clearFields() {
        codeField.clear();
        nameField.clear();
        quantityField.setText("0");

        gradeCheckBoxes.forEach(cb -> cb.setSelected(false));
        updateGradesSummary();
        currentSelectedId = -1;
    }

    private static void showAlert(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        alert.showAndWait();
    }

    private static void showInfo(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        alert.showAndWait();
    }
}