package com.inventory.ui;

import com.inventory.dao.TransactionDAO;
import com.inventory.model.Transaction;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;

/**
 * ReceiveHistoryView — سجل الاستلام (النسخة المصحّحة).
 *
 * الأخطاء التي عُولجت في النسخة السابقة:
 *
 *  1) الإلغاء كان في خطوتين منفصلتين:
 *         bookDAO.updateQuantity(bookId, newQty);      // خصم من المخزون
 *         transactionDAO.deleteTransaction(id);        // ثم حذف السجل
 *     لو فشلت الثانية انخفض الرصيد بلا أثر يفسّر الانخفاض.
 *     الآن يمرّ كل شيء عبر cancelReceiptOrder في معاملة واحدة.
 *
 *  2) الإلغاء كان يحذف السجل نهائياً، فيضيع الدليل الذي نحتاجه للمراجعة.
 *     الآن تُعلَّم الحركة is_canceled = 1 وتبقى ظاهرة في تبويب «الملغاة».
 *
 *  3) العرض كان سطراً لكل كتاب بلا تجميع، فلا يظهر للمستخدم أن أصنافاً
 *     كثيرة تنتمي لإذن واحد — وهو ما جعل خطر إلغاء الإذن غير مرئي.
 *     الآن العرض على مستوى الإذن، وتفاصيله تظهر عند اختياره.
 */
public class ReceiveHistoryView {

    private final TransactionDAO transactionDAO = new TransactionDAO();

    private final TableView<OrderRow>  orderTable  = new TableView<>();
    private final TableView<DetailRow> detailTable = new TableView<>();
    private final ObservableList<OrderRow>  orders  = FXCollections.observableArrayList();
    private final ObservableList<DetailRow> details = FXCollections.observableArrayList();
    private Label lblDetailTitle;

    private static final String CARD_STYLE =
        "-fx-background-color: #FFFFFF; -fx-background-radius: 8; -fx-padding: 15;" +
        " -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.1), 10, 0, 0, 0);";
    private static final String TITLE_STYLE =
        "-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #202124;";
    private static final String DANGER_BTN =
        "-fx-background-color: #D93025; -fx-text-fill: white; -fx-font-weight: bold;" +
        " -fx-background-radius: 4; -fx-cursor: hand; -fx-padding: 8 20;";
    private static final String NEUTRAL_BTN =
        "-fx-background-color: #F1F3F4; -fx-text-fill: #5F6368; -fx-font-weight: bold;" +
        " -fx-background-radius: 4; -fx-cursor: hand; -fx-padding: 8 20;";

    public Parent getView() {
        VBox root = new VBox(18);
        root.setPadding(new Insets(25));
        root.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        root.setStyle("-fx-background-color: #F8F9FA;");

        Label lblTitle = new Label("سجل أذونات استلام الكتب");
        lblTitle.setStyle(TITLE_STYLE);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button refreshBtn = new Button("تحديث");
        refreshBtn.setStyle(NEUTRAL_BTN);
        refreshBtn.setOnAction(e -> loadOrders());

        Button cancelBtn = new Button("إلغاء الإذن المختار");
        cancelBtn.setStyle(DANGER_BTN);
        cancelBtn.setOnAction(e -> cancelSelectedOrder());

        HBox header = new HBox(12, lblTitle, spacer, refreshBtn, cancelBtn);
        header.setAlignment(Pos.CENTER_LEFT);

        Label hint = new Label(
            "الإلغاء يخصم كامل كمية الإذن من المخزون ويُعلّم حركاته كملغاة دون حذفها، "
          + "ولا يمسّ أي إذن آخر مهما تشابهت الأرقام.");
        hint.setStyle("-fx-font-size: 12px; -fx-text-fill: #80868B; -fx-wrap-text: true;");

        buildOrderTable();
        buildDetailTable();

        VBox ordersCard = new VBox(10, new Label("الأذونات"), orderTable);
        ordersCard.setStyle(CARD_STYLE);
        VBox.setVgrow(orderTable, Priority.ALWAYS);

        lblDetailTitle = new Label("أصناف الإذن — اختر إذناً من الأعلى");
        lblDetailTitle.setStyle("-fx-font-weight: bold; -fx-text-fill: #3C4043;");
        VBox detailCard = new VBox(10, lblDetailTitle, detailTable);
        detailCard.setStyle(CARD_STYLE);
        VBox.setVgrow(detailTable, Priority.ALWAYS);

        SplitPane split = new SplitPane(ordersCard, detailCard);
        split.setOrientation(javafx.geometry.Orientation.VERTICAL);
        split.setDividerPositions(0.55);
        split.setStyle("-fx-background-color: transparent; -fx-padding: 0;");
        VBox.setVgrow(split, Priority.ALWAYS);

        root.getChildren().addAll(header, hint, split);
        loadOrders();
        return root;
    }

    // =====================================================================
    // الجداول
    // =====================================================================

    private void buildOrderTable() {
        orderTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        orderTable.setPlaceholder(new Label("لا توجد أذونات استلام مسجَّلة."));
        orderTable.setStyle(
            "-fx-base: white; -fx-control-inner-background: white; -fx-background-color: white;");
        orderTable.setItems(orders);

        TableColumn<OrderRow, Long> cId = new TableColumn<>("رقم الإذن");
        cId.setCellValueFactory(d -> d.getValue().orderIdProperty().asObject());
        cId.setStyle("-fx-alignment: CENTER;");

        TableColumn<OrderRow, String> cDate = new TableColumn<>("تاريخ الاستلام");
        cDate.setCellValueFactory(d -> d.getValue().dateProperty());
        cDate.setStyle("-fx-alignment: CENTER;");

        TableColumn<OrderRow, Integer> cItems = new TableColumn<>("عدد الأصناف");
        cItems.setCellValueFactory(d -> d.getValue().itemsProperty().asObject());
        cItems.setStyle("-fx-alignment: CENTER;");

        TableColumn<OrderRow, Integer> cQty = new TableColumn<>("إجمالي النسخ");
        cQty.setCellValueFactory(d -> d.getValue().totalProperty().asObject());
        cQty.setStyle("-fx-alignment: CENTER; -fx-font-weight: bold;");

        orderTable.getColumns().setAll(List.of(cId, cDate, cItems, cQty));

        orderTable.getSelectionModel().selectedItemProperty().addListener(
            (obs, o, sel) -> loadDetails(sel));
    }

    private void buildDetailTable() {
        detailTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        detailTable.setPlaceholder(new Label("—"));
        detailTable.setStyle(
            "-fx-base: white; -fx-control-inner-background: white; -fx-background-color: white;");
        detailTable.setItems(details);

        TableColumn<DetailRow, String> cCode = new TableColumn<>("كود الكتاب");
        cCode.setCellValueFactory(d -> d.getValue().codeProperty());

        TableColumn<DetailRow, String> cName = new TableColumn<>("اسم الكتاب");
        cName.setCellValueFactory(d -> d.getValue().nameProperty());

        TableColumn<DetailRow, Integer> cQty = new TableColumn<>("الكمية");
        cQty.setCellValueFactory(d -> d.getValue().quantityProperty().asObject());
        cQty.setStyle("-fx-alignment: CENTER;");

        detailTable.getColumns().setAll(List.of(cCode, cName, cQty));
    }

    // =====================================================================
    // تحميل البيانات
    // =====================================================================

    private void loadOrders() {
        orders.clear();
        details.clear();
        for (Transaction head : transactionDAO.getUniqueReceiptOrders()) {
            long oid = head.getOrderId();
            List<Transaction> items =
                transactionDAO.getTransactionsByOrderId(oid, TransactionDAO.OP_RECEIPT);
            int total = items.stream().mapToInt(Transaction::getQuantity).sum();
            orders.add(new OrderRow(oid, head.getDate().toString(), items.size(), total));
        }
    }

    private void loadDetails(OrderRow sel) {
        details.clear();
        if (sel == null) {
            lblDetailTitle.setText("أصناف الإذن — اختر إذناً من الأعلى");
            return;
        }
        lblDetailTitle.setText("أصناف الإذن رقم " + sel.getOrderId());
        for (Transaction t : transactionDAO.getTransactionsByOrderId(
                sel.getOrderId(), TransactionDAO.OP_RECEIPT)) {
            details.add(new DetailRow(
                t.getBookCode() == null ? "—" : t.getBookCode(),
                t.getBookName() == null ? "—" : t.getBookName(),
                t.getQuantity()));
        }
    }

    // =====================================================================
    // الإلغاء
    // =====================================================================

    private void cancelSelectedOrder() {
        OrderRow sel = orderTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            showAlert("تنبيه", "يرجى اختيار إذن من الجدول أولاً.", Alert.AlertType.WARNING);
            return;
        }

        String extra = sel.getOrderId() >= TransactionDAO.RECOVERY_ORDER_BASE
            ? "\n\n⚠ هذا إذن استعادة أُنشئ أثناء إصلاح البيانات. إلغاؤه يعني "
            + "التراجع عن جزء من الاستعادة — لا تفعل ذلك إلا بقرار واضح."
            : "";

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
            "إلغاء إذن الاستلام رقم " + sel.getOrderId() + "؟\n\n"
          + "عدد الأصناف: " + sel.getItems() + "\n"
          + "إجمالي النسخ: " + sel.getTotal() + "\n\n"
          + "سيُخصم هذا الإجمالي من المخزون، وتبقى حركات الإذن محفوظة "
          + "بحالة «ملغى» للمراجعة." + extra,
            ButtonType.YES, ButtonType.NO);
        confirm.setTitle("تأكيد إلغاء الإذن");
        confirm.setHeaderText(null);
        confirm.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;

        boolean ok = transactionDAO.cancelReceiptOrder(
            sel.getOrderId(), "إلغاء يدوي من شاشة سجل الاستلام");

        if (ok) {
            loadOrders();
            showAlert("تم الإلغاء",
                "أُلغي الإذن رقم " + sel.getOrderId() + " وخُصمت كمياته من المخزون.",
                Alert.AlertType.INFORMATION);
        } else {
            showAlert("تعذّر الإلغاء",
                "لم يُنفَّذ الإلغاء ولم يتغيّر شيء في قاعدة البيانات.\n\n"
              + "السبب الأرجح أن الرصيد الحالي لأحد الأصناف أقل من الكمية "
              + "المراد خصمها — أي أن الكتب صُرفت فعلاً. تحقّق من الأرصدة أولاً، "
              + "أو ألغِ أذونات الصرف المرتبطة قبل هذا الإذن.",
                Alert.AlertType.ERROR);
        }
    }

    private void showAlert(String title, String msg, Alert.AlertType type) {
        Alert a = new Alert(type, msg);
        a.setTitle(title);
        a.setHeaderText(null);
        a.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        a.showAndWait();
    }

    // =====================================================================
    // صفوف الجداول
    // =====================================================================

    public static class OrderRow {
        private final SimpleLongProperty    orderId;
        private final SimpleStringProperty  date;
        private final SimpleIntegerProperty items;
        private final SimpleIntegerProperty total;

        public OrderRow(long orderId, String date, int items, int total) {
            this.orderId = new SimpleLongProperty(orderId);
            this.date    = new SimpleStringProperty(date);
            this.items   = new SimpleIntegerProperty(items);
            this.total   = new SimpleIntegerProperty(total);
        }

        public long getOrderId() { return orderId.get(); }
        public int  getItems()   { return items.get(); }
        public int  getTotal()   { return total.get(); }

        public SimpleLongProperty    orderIdProperty() { return orderId; }
        public SimpleStringProperty  dateProperty()    { return date; }
        public SimpleIntegerProperty itemsProperty()   { return items; }
        public SimpleIntegerProperty totalProperty()   { return total; }
    }

    public static class DetailRow {
        private final SimpleStringProperty  code;
        private final SimpleStringProperty  name;
        private final SimpleIntegerProperty quantity;

        public DetailRow(String code, String name, int quantity) {
            this.code     = new SimpleStringProperty(code);
            this.name     = new SimpleStringProperty(name);
            this.quantity = new SimpleIntegerProperty(quantity);
        }

        public SimpleStringProperty  codeProperty()     { return code; }
        public SimpleStringProperty  nameProperty()     { return name; }
        public SimpleIntegerProperty quantityProperty() { return quantity; }
    }
}
