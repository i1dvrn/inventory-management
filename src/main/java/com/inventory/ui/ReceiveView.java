package com.inventory.ui;

import javafx.application.Platform;
import com.inventory.dao.BookDAO;
import com.inventory.dao.TransactionDAO;
import com.inventory.model.Book;
import com.inventory.model.Transaction;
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

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * ReceiveView — شاشة استلام الكتب (النسخة المصحّحة).
 *
 * التغييران الجوهريان:
 *
 *  1) الذرّية. النسخة السابقة كانت تنفّذ:
 *         bookDAO.updateQuantity(bookId, newQty);     // اتصال أول
 *         transactionDAO.addTransaction(t);           // اتصال ثانٍ، خطؤه مبتلَع
 *     فإذا فشل الإدراج ارتفع الرصيد بلا سجل استلام، والواجهة تعرض نجاحاً.
 *     الآن كل شيء يمرّ عبر recordReceiptOrder: إما يُحدَّث المخزون ويُسجَّل
 *     الاستلام معاً، أو لا يتغيّر شيء إطلاقاً.
 *
 *  2) إذن واحد للعملية الواحدة. النسخة السابقة كانت تستدعي getNextOrderId()
 *     لكل كتاب على حدة، وتلك الدالة تقرأ أذونات الصرف فقط، فكانت تُعيد
 *     الرقم نفسه لكل استلامات اليوم — وهذا ما جعل 266 سجلاً يحمل الرقم 1
 *     وتُمحى كلها بضغطة إلغاء واحدة. الآن تُجمع الأصناف في سلة وتُحفظ
 *     بإذن واحد يحجز رقمه من عدّاد مستقل.
 */
public class ReceiveView {

    // =====================================================================
    // حقول النموذج
    // =====================================================================
    private TextField codeField;
    private TextField nameField;
    private TextField gradeField;
    private TextField currentQtyField;
    private TextField receiveQtyField;
    private Label     lblOrderInfo;

    private TableView<BasketRow> basketTable;
    private final ObservableList<BasketRow> basket = FXCollections.observableArrayList();

    private final BookDAO        bookDAO        = new BookDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();

    /** الكتاب المختار حالياً — يُحدَّد عبر bookId لا bookCode */
    private Book currentBook = null;

    // =====================================================================
    // أنماط التصميم
    // =====================================================================
    private static final String CARD_STYLE =
        "-fx-background-color: #FFFFFF; -fx-background-radius: 8; -fx-padding: 30;" +
        " -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.1), 15, 0, 0, 5);";
    private static final String TITLE_STYLE =
        "-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #202124;";
    private static final String LABEL_STYLE =
        "-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #5F6368;";
    private static final String INPUT_STYLE =
        "-fx-background-color: #F1F3F4; -fx-background-radius: 4; -fx-padding: 10 12;" +
        " -fx-font-size: 15px; -fx-border-width: 0;";
    private static final String READONLY_STYLE =
        "-fx-background-color: #E8EAED; -fx-background-radius: 4; -fx-padding: 10 12;" +
        " -fx-font-size: 15px; -fx-text-fill: #70757A; -fx-border-width: 0;";
    private static final String SUCCESS_BTN =
        "-fx-background-color: #1E8E3E; -fx-text-fill: white; -fx-font-weight: bold;" +
        " -fx-font-size: 16px; -fx-background-radius: 24; -fx-padding: 12 40;" +
        " -fx-cursor: hand; -fx-effect: dropshadow(three-pass-box, rgba(30,142,62,0.3), 8, 0, 0, 3);";
    private static final String ADD_BTN =
        "-fx-background-color: #1A73E8; -fx-text-fill: white; -fx-font-weight: bold;" +
        " -fx-font-size: 15px; -fx-background-radius: 24; -fx-padding: 10 30; -fx-cursor: hand;";
    private static final String SEARCH_BTN =
        "-fx-background-color: #1A73E8; -fx-text-fill: white; -fx-font-weight: bold;" +
        " -fx-font-size: 14px; -fx-background-radius: 4; -fx-padding: 10 20; -fx-cursor: hand;";
    private static final String NEUTRAL_BTN =
        "-fx-background-color: #E8EAED; -fx-text-fill: #3C4043;" +
        " -fx-font-size: 14px; -fx-background-radius: 4; -fx-padding: 10 20; -fx-cursor: hand;";
    private static final String DANGER_BTN =
        "-fx-background-color: #D93025; -fx-text-fill: white; -fx-font-weight: bold;" +
        " -fx-font-size: 13px; -fx-background-radius: 4; -fx-padding: 6 16; -fx-cursor: hand;";

    // =====================================================================
    // نقطة الدخول
    // =====================================================================
    public Parent getView() {
        VBox mainRoot = new VBox();
        mainRoot.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        mainRoot.setStyle("-fx-background-color: #F8F9FA;");

        VBox contentBox = new VBox(25);
        contentBox.setPadding(new Insets(35));
        contentBox.setAlignment(Pos.TOP_CENTER);

        Label lblHeader = new Label("استلام كتب إلى المخزون");
        lblHeader.setStyle(TITLE_STYLE);

        lblOrderInfo = new Label();
        lblOrderInfo.setStyle("-fx-font-size: 13px; -fx-text-fill: #5F6368;");
        refreshOrderInfo();

        VBox headerBox = new VBox(4, lblHeader, lblOrderInfo);
        headerBox.setAlignment(Pos.CENTER);

        // ================= بطاقة البحث =================
        VBox searchCard = new VBox(15);
        searchCard.setStyle(CARD_STYLE);
        searchCard.setMaxWidth(720);

        Label lblSearchTitle = new Label("البحث عن كتاب");
        lblSearchTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #3C4043;");

        codeField = new TextField();
        codeField.setPromptText("أدخل كود الكتاب (8 أرقام للبحث التلقائي)...");
        codeField.setStyle(INPUT_STYLE);

        Button searchBtn = new Button("🔍  بحث");
        searchBtn.setStyle(SEARCH_BTN);

        HBox searchBox = new HBox(10, codeField, searchBtn);
        HBox.setHgrow(codeField, Priority.ALWAYS);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchCard.getChildren().addAll(lblSearchTitle, searchBox);

        // ================= بطاقة بيانات الصنف =================
        VBox itemCard = new VBox(22);
        itemCard.setStyle(CARD_STYLE);
        itemCard.setMaxWidth(720);

        Label lblItemTitle = new Label("بيانات الصنف");
        lblItemTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #3C4043;");

        GridPane form = new GridPane();
        form.setHgap(20);
        form.setVgap(16);

        nameField       = createReadonlyField("—");
        gradeField      = createReadonlyField("—");
        currentQtyField = createReadonlyField("—");
        receiveQtyField = new TextField();
        receiveQtyField.setPromptText("أدخل الكمية...");
        receiveQtyField.setStyle(INPUT_STYLE);
        receiveQtyField.setDisable(true);
        receiveQtyField.textProperty().addListener((obs, o, n) -> {
            if (!n.matches("\\d*")) receiveQtyField.setText(o);
        });

        addFormRow(form, "اسم الكتاب:",      nameField,       0);
        addFormRow(form, "الصف الدراسي:",    gradeField,      1);
        addFormRow(form, "الرصيد الحالي:",   currentQtyField, 2);
        addFormRow(form, "الكمية المستلمة:", receiveQtyField, 3);

        Button addToBasketBtn = new Button("➕  أضف إلى الإذن");
        addToBasketBtn.setStyle(ADD_BTN);
        addToBasketBtn.setDisable(true);

        Button clearBtn = new Button("مسح الحقول");
        clearBtn.setStyle(NEUTRAL_BTN);

        HBox itemBtnBox = new HBox(15, addToBasketBtn, clearBtn);
        itemBtnBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(addToBasketBtn, Priority.ALWAYS);
        addToBasketBtn.setMaxWidth(Double.MAX_VALUE);

        itemCard.getChildren().addAll(lblItemTitle, form, new Separator(), itemBtnBox);

        // ================= بطاقة السلة (إذن الاستلام) =================
        VBox basketCard = new VBox(15);
        basketCard.setStyle(CARD_STYLE);
        basketCard.setMaxWidth(720);

        Label lblBasketTitle = new Label("أصناف إذن الاستلام");
        lblBasketTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #3C4043;");

        Label lblBasketHint = new Label(
            "كل الأصناف أدناه تُحفظ في إذن استلام واحد برقم واحد. "
          + "هذا ما يجعل إلغاء الإذن لاحقاً يطال أصنافه وحدها.");
        lblBasketHint.setStyle("-fx-font-size: 12px; -fx-text-fill: #80868B; -fx-wrap-text: true;");

        buildBasketTable();

        Label lblTotals = new Label();
        lblTotals.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #1E8E3E;");
        basket.addListener((javafx.collections.ListChangeListener<BasketRow>) ch ->
            lblTotals.setText("عدد الأصناف: " + basket.size()
                + "   |   إجمالي النسخ: "
                + basket.stream().mapToInt(BasketRow::getQuantity).sum()));
        lblTotals.setText("عدد الأصناف: 0   |   إجمالي النسخ: 0");

        Button saveOrderBtn = new Button("✔  حفظ إذن الاستلام");
        saveOrderBtn.setStyle(SUCCESS_BTN);
        saveOrderBtn.setMaxWidth(Double.MAX_VALUE);

        Button clearBasketBtn = new Button("تفريغ الإذن");
        clearBasketBtn.setStyle(NEUTRAL_BTN);

        HBox saveBox = new HBox(15, saveOrderBtn, clearBasketBtn);
        saveBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(saveOrderBtn, Priority.ALWAYS);

        basketCard.getChildren().addAll(lblBasketTitle, lblBasketHint,
                                        basketTable, lblTotals, new Separator(), saveBox);

        // ================= ربط المنطق =================
        Runnable triggerSearch = () -> {
            if (searchBookByCode(codeField.getText().trim())) {
                receiveQtyField.setDisable(false);
                addToBasketBtn.setDisable(false);
                receiveQtyField.requestFocus();
            } else {
                receiveQtyField.setDisable(true);
                addToBasketBtn.setDisable(true);
            }
        };

        searchBtn.setOnAction(e -> triggerSearch.run());
        codeField.setOnAction(e -> triggerSearch.run());
        codeField.textProperty().addListener((obs, o, n) -> {
            if (n != null && n.length() == 8 && n.matches("\\d{8}")) triggerSearch.run();
        });

        receiveQtyField.setOnAction(e -> addToBasket());
        addToBasketBtn.setOnAction(e -> addToBasket());

        clearBtn.setOnAction(e -> {
            clearAll();
            receiveQtyField.setDisable(true);
            addToBasketBtn.setDisable(true);
        });

        clearBasketBtn.setOnAction(e -> {
            if (basket.isEmpty()) return;
            if (confirm("تفريغ الإذن",
                        "سيتم حذف " + basket.size() + " صنف من الإذن الحالي.\n"
                      + "لم يُحفظ شيء في قاعدة البيانات بعد، فلن يتأثر المخزون.")) {
                basket.clear();
            }
        });

        saveOrderBtn.setOnAction(e -> saveReceiptOrder());

        contentBox.getChildren().addAll(headerBox, searchCard, itemCard, basketCard);

        ScrollPane scrollPane = new ScrollPane(contentBox);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle(
            "-fx-background-color: transparent; -fx-background: #F8F9FA; -fx-border-color: transparent;");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);
        mainRoot.getChildren().add(scrollPane);

        Platform.runLater(() -> codeField.requestFocus());
        return mainRoot;
    }

    // =====================================================================
    // السلة
    // =====================================================================

    private void buildBasketTable() {
        basketTable = new TableView<>();
        basketTable.setItems(basket);
        basketTable.setPrefHeight(220);
        basketTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        basketTable.setPlaceholder(new Label("لم تُضف أصناف بعد."));
        basketTable.setStyle(
            "-fx-base: white; -fx-control-inner-background: white; -fx-background-color: white;");

        TableColumn<BasketRow, String> cCode = new TableColumn<>("الكود");
        cCode.setCellValueFactory(d -> d.getValue().codeProperty());

        TableColumn<BasketRow, String> cName = new TableColumn<>("اسم الكتاب");
        cName.setCellValueFactory(d -> d.getValue().nameProperty());

        TableColumn<BasketRow, String> cGrade = new TableColumn<>("الصف");
        cGrade.setCellValueFactory(d -> d.getValue().gradeProperty());

        TableColumn<BasketRow, Integer> cQty = new TableColumn<>("الكمية");
        cQty.setCellValueFactory(d -> d.getValue().quantityProperty().asObject());
        cQty.setStyle("-fx-alignment: CENTER;");

        TableColumn<BasketRow, Void> cDel = new TableColumn<>("");
        cDel.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button("حذف");
            {
                btn.setStyle(DANGER_BTN);
                btn.setOnAction(e -> basket.remove(getTableView().getItems().get(getIndex())));
            }
            @Override protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                setGraphic(empty ? null : btn);
                setAlignment(Pos.CENTER);
            }
        });

        basketTable.getColumns().setAll(List.of(cCode, cName, cGrade, cQty, cDel));
    }

    private void addToBasket() {
        if (currentBook == null) {
            showError("خطأ", "يرجى البحث عن كتاب أولاً.");
            return;
        }
        int qty;
        try {
            qty = Integer.parseInt(receiveQtyField.getText().trim());
        } catch (NumberFormatException e) {
            showError("خطأ في البيانات", "يرجى إدخال أرقام صحيحة فقط.");
            return;
        }
        if (qty <= 0) {
            showError("خطأ", "يجب أن تكون الكمية المستلمة أكبر من صفر.");
            return;
        }

        // لو كان الصنف مضافاً مسبقاً، نجمع الكمية بدل تكرار السطر
        for (BasketRow r : basket) {
            if (r.getBookId() == currentBook.getId()) {
                r.setQuantity(r.getQuantity() + qty);
                basketTable.refresh();
                afterAdd();
                return;
            }
        }
        basket.add(new BasketRow(currentBook.getId(), currentBook.getBookCode(),
                                 currentBook.getBookName(), currentBook.getGradeName(), qty));
        afterAdd();
    }

    private void afterAdd() {
        // إعادة ضبط الحقول لإدخال الصنف التالي في الإذن نفسه
        basketTable.refresh();
        clearAll();
        receiveQtyField.setDisable(true);
        Platform.runLater(() -> codeField.requestFocus());
    }

    // =====================================================================
    // حفظ الإذن — العملية الذرّية الوحيدة التي تلمس المخزون
    // =====================================================================

    private void saveReceiptOrder() {
        if (basket.isEmpty()) {
            showError("تنبيه", "الإذن فارغ. أضف صنفاً واحداً على الأقل.");
            return;
        }

        int totalQty   = basket.stream().mapToInt(BasketRow::getQuantity).sum();
        long nextOrder = transactionDAO.peekNextOrderId(TransactionDAO.OP_RECEIPT);

        StringBuilder sb = new StringBuilder();
        sb.append("سيُحفظ إذن استلام رقم ").append(nextOrder).append(" يحتوي:\n\n");
        for (BasketRow r : basket) {
            sb.append("• ").append(r.getName()).append("  —  ")
              .append(r.getQuantity()).append(" نسخة\n");
        }
        sb.append("\nالإجمالي: ").append(totalQty).append(" نسخة في ")
          .append(basket.size()).append(" صنف.");

        if (!confirm("تأكيد إذن الاستلام", sb.toString())) return;

        List<Transaction> lines = new ArrayList<>();
        for (BasketRow r : basket) {
            Transaction t = new Transaction(
                r.getBookId(), null, r.getQuantity(),
                TransactionDAO.OP_RECEIPT, LocalDate.now(), 0L);
            t.setBookName(r.getName());
            lines.add(t);
        }

        long orderId = transactionDAO.recordReceiptOrder(lines, LocalDate.now());

        if (orderId < 0) {
            // لم يتغيّر شيء في قاعدة البيانات — لا رصيد ارتفع ولا سجل نُقص
            showError("فشل حفظ الإذن",
                "لم تُسجَّل العملية ولم يتغيّر المخزون إطلاقاً.\n"
              + "راجع سجل الأخطاء ثم أعد المحاولة. الأصناف ما زالت في الإذن.");
            return;
        }

        showInfo("✔  تم حفظ الإذن",
            "إذن الاستلام رقم " + orderId + " حُفظ بنجاح.\n"
          + "عدد الأصناف: " + basket.size() + "\n"
          + "إجمالي النسخ المضافة للمخزون: " + totalQty);

        basket.clear();
        clearAll();
        receiveQtyField.setDisable(true);
        refreshOrderInfo();
        Platform.runLater(() -> codeField.requestFocus());
    }

    private void refreshOrderInfo() {
        if (lblOrderInfo != null) {
            lblOrderInfo.setText("رقم إذن الاستلام القادم: "
                + transactionDAO.peekNextOrderId(TransactionDAO.OP_RECEIPT));
        }
    }

    // =====================================================================
    // البحث
    // =====================================================================

    private boolean searchBookByCode(String code) {
        if (code.isEmpty()) {
            showError("تنبيه", "يرجى إدخال كود الكتاب أولاً.");
            return false;
        }
        List<Book> books = bookDAO.getBooksByCode(code);
        if (books.isEmpty()) {
            showError("تنبيه", "لا يوجد كتاب مسجَّل بهذا الكود: " + code);
            clearBookFields();
            return false;
        }
        setCurrentBook(books.get(0));
        return true;
    }

    private void setCurrentBook(Book book) {
        currentBook = book;
        nameField.setText(book.getBookName());
        gradeField.setText(book.getGradeName());
        currentQtyField.setText(String.valueOf(book.getQuantity()));
        receiveQtyField.clear();
    }

    // =====================================================================
    // دوال مساعدة
    // =====================================================================

    private void addFormRow(GridPane grid, String labelText, TextField field, int row) {
        Label lbl = new Label(labelText);
        lbl.setStyle(LABEL_STYLE);
        grid.add(lbl, 0, row);
        grid.add(field, 1, row);
        GridPane.setHgrow(field, Priority.ALWAYS);
    }

    private TextField createReadonlyField(String placeholder) {
        TextField tf = new TextField(placeholder);
        tf.setEditable(false);
        tf.setStyle(READONLY_STYLE);
        return tf;
    }

    private void clearBookFields() {
        nameField.setText("—");
        gradeField.setText("—");
        currentQtyField.setText("—");
        receiveQtyField.clear();
        currentBook = null;
    }

    private void clearAll() {
        codeField.clear();
        clearBookFields();
    }

    private boolean confirm(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        a.getButtonTypes().setAll(ButtonType.YES, ButtonType.NO);
        return a.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    private void showError(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setTitle(title); a.setHeaderText(null); a.setContentText(msg);
        a.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        a.showAndWait();
    }

    private void showInfo(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle(title); a.setHeaderText(null); a.setContentText(msg);
        a.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        a.showAndWait();
    }

    // =====================================================================
    // صف السلة
    // =====================================================================
    public static class BasketRow {
        private final int bookId;
        private final SimpleStringProperty  code;
        private final SimpleStringProperty  name;
        private final SimpleStringProperty  grade;
        private final SimpleIntegerProperty quantity;

        public BasketRow(int bookId, String code, String name, String grade, int quantity) {
            this.bookId   = bookId;
            this.code     = new SimpleStringProperty(code);
            this.name     = new SimpleStringProperty(name);
            this.grade    = new SimpleStringProperty(grade);
            this.quantity = new SimpleIntegerProperty(quantity);
        }

        public int getBookId()   { return bookId; }
        public String getName()  { return name.get(); }
        public int getQuantity() { return quantity.get(); }
        public void setQuantity(int q) { quantity.set(q); }

        public SimpleStringProperty  codeProperty()     { return code; }
        public SimpleStringProperty  nameProperty()     { return name; }
        public SimpleStringProperty  gradeProperty()    { return grade; }
        public SimpleIntegerProperty quantityProperty() { return quantity; }
    }
}
