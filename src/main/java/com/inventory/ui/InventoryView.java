package com.inventory.ui;

import com.inventory.dao.BookDAO;
import com.inventory.model.Book;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

import java.util.List;

public class InventoryView {

    public static BorderPane getView() {

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(25));
        root.setStyle("-fx-background-color: #F8F9FA;");
        root.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        // --- البطاقة البيضاء الرئيسية ---
        VBox mainCard = new VBox(20);
        mainCard.setPadding(new Insets(25));
        mainCard.setStyle("-fx-background-color: white; -fx-background-radius: 8;");
        mainCard.setEffect(new DropShadow(5, Color.rgb(0, 0, 0, 0.05)));

        // --- العنوان ---
        Label title = new Label("المخزون الحالي");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #202124;");

        // --- حقل البحث ---
        TextField searchField = new TextField();
        searchField.setPromptText("ابحث بكود الكتاب أو اسمه...");
        searchField.setPrefWidth(350);
        searchField.setStyle(
            "-fx-background-color: #f1f3f4; " +
            "-fx-background-radius: 20; " +
            "-fx-padding: 10 20; " +
            "-fx-border-color: transparent; " +
            "-fx-font-size: 14px;"
        );

        searchField.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal) {
                searchField.setStyle(
                    "-fx-background-color: white; -fx-background-radius: 20;" +
                    " -fx-padding: 10 20; -fx-border-color: #1a73e8;" +
                    " -fx-border-width: 1; -fx-font-size: 14px;");
            } else {
                searchField.setStyle(
                    "-fx-background-color: #f1f3f4; -fx-background-radius: 20;" +
                    " -fx-padding: 10 20; -fx-border-color: transparent; -fx-font-size: 14px;");
            }
        });

        HBox topSection = new HBox();
        topSection.setAlignment(Pos.CENTER_LEFT);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        topSection.getChildren().addAll(title, spacer, new Label("بحث: "), searchField);
        HBox.setMargin(searchField, new Insets(0, 10, 0, 0));

        // --- الجدول ---
        TableView<InventoryRow> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-base: white; -fx-control-inner-background: white; -fx-background-color: white;");

        // عمود كود الكتاب
        TableColumn<InventoryRow, String> codeCol = new TableColumn<>("كود الكتاب");
        codeCol.setCellValueFactory(new PropertyValueFactory<>("code"));

        // عمود اسم الكتاب
        TableColumn<InventoryRow, String> nameCol = new TableColumn<>("اسم الكتاب");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        nameCol.setPrefWidth(200);

        // ✅ عمود الصف الدراسي (جديد — بديل عمود الحالة)
        TableColumn<InventoryRow, String> gradeCol = new TableColumn<>("الصف الدراسي");
        gradeCol.setCellValueFactory(new PropertyValueFactory<>("grade"));

        // عمود الكمية
        TableColumn<InventoryRow, Integer> qtyCol = new TableColumn<>("الكمية");
        qtyCol.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        qtyCol.setStyle("-fx-alignment: CENTER;");
        // تلوين الكمية حسب المستوى
        qtyCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Integer val, boolean empty) {
                super.updateItem(val, empty);
                if (val == null || empty) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(String.valueOf(val));
                    setAlignment(Pos.CENTER);
                    if (val == 0) {
                        setStyle("-fx-text-fill: #d93025; -fx-font-weight: bold;");      // نفذ
                    } else if (val <= 10) {
                        setStyle("-fx-text-fill: #e37400; -fx-font-weight: bold;");      // منخفض
                    } else {
                        setStyle("-fx-text-fill: #137333; -fx-font-weight: bold;");      // متوفر
                    }
                }
            }
        });

        // ✅ تمت إزالة عمود "الحالة" (statusCol) واستبداله بعمود الصف
        table.getColumns().addAll(codeCol, nameCol, gradeCol, qtyCol);

        // --- تحميل البيانات ---
        ObservableList<InventoryRow> data = FXCollections.observableArrayList();
        List<Book> books = new BookDAO().getAllBooks();

        for (Book b : books) {
            data.add(new InventoryRow(
                b.getBookCode(),
                b.getBookName(),
                b.getGradeName(),
                b.getQuantity()
            ));
        }

        // --- منطق البحث (يشمل الكود والاسم) ---
        FilteredList<InventoryRow> filteredData = new FilteredList<>(data, p -> true);

        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            filteredData.setPredicate(row -> {
                if (newValue == null || newValue.isEmpty()) return true;
                String filter = newValue.toLowerCase();
                return row.getCode().toLowerCase().contains(filter)
                    || row.getName().toLowerCase().contains(filter);
            });
        });

        table.setItems(filteredData);

        mainCard.getChildren().addAll(topSection, new Separator(), table);
        VBox.setVgrow(table, Priority.ALWAYS);

        root.setCenter(mainCard);
        return root;
    }

    // =========================================================================
    // كلاس صف الجدول — حذف editionYear
    // =========================================================================
    public static class InventoryRow {
        private final String  code;
        private final String  name;
        private final String  grade;
        private final int     quantity;

        public InventoryRow(String code, String name, String grade, int quantity) {
            this.code     = code;
            this.name     = name;
            this.grade    = grade;
            this.quantity = quantity;
        }

        public String getCode()     { return code; }
        public String getName()     { return name; }
        public String getGrade()    { return grade; }
        public int    getQuantity() { return quantity; }
    }
}