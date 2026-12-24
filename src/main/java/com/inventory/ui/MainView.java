package com.inventory.ui;

import com.inventory.dao.BookDAO;
import com.inventory.service.TemplateManager;
import com.inventory.ui.ReceiveHistoryView;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.scene.image.Image;

public class MainView extends Application {

    private static StackPane content;

    @Override
    public void start(Stage stage) {
        
        
    // تحميل الأيقونة من مجلد الموارد (تأكد من كتابة الامتداد الصحيح مثل .png أو .jpg)
stage.getIcons().add(new Image(getClass().getResourceAsStream("/ICON.png")));
 
    // ① One-time password gate (only fires on the very first launch)
    if (!FirstRunGuard.ensureAuthenticated()) {
        javafx.application.Platform.exit();   // wrong password → close app
        return;
    }

    // ② الحفظ التلقائي اليومي (dailysave)
    com.inventory.service.AutoBackupService.runAutoBackup();
 
    // ② Everything that was already here stays exactly as-is ↓
    InventoryReportView.setPrimaryStage(stage);
    new BookDAO().upgradeDatabaseAddCanceledColumn();
    // ... rest of your existing code unchanged ...

 
        
        InventoryReportView.setPrimaryStage(stage);

        // ترقية قاعدة البيانات — تضيف عمود is_canceled لجدول books إن لم يكن موجوداً
        new BookDAO().upgradeDatabaseAddCanceledColumn();

        // إضافة المدارس والكتب لقاعدة البيانات (تشغيل مرة واحدة فقط)
     //    new com.inventory.database.DatabaseSeeder().insertAllSchools();
       //  new com.inventory.database.DatabaseSeeder().insertAllBooks();

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #F8F9FA;");

        // ================= الشريط العلوي (App Bar) =================
        HBox topBar = new HBox(5);
        topBar.setPadding(new Insets(10, 12, 10, 12));
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setStyle("-fx-background-color: #FFFFFF;");
        topBar.setEffect(new DropShadow(10, Color.rgb(0, 0, 0, 0.05)));
        topBar.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        Button dashboardBtn        = createButton("لوحة التحكم");
        Button inventoryBtn        = createButton("المخزون");
        Button booksBtn            = createButton("الكتب");
        Button schoolsBtn          = createButton("المدارس");
        Button distributeBtn       = createButton("إذن صرف");
        Button receiveBtn          = createButton("استلام");
        Button receiveHistoryBtn   = createButton("سجل الاستلام");
        Button inventoryReportBtn  = createButton("الجرد");
        Button orderHistoryBtn     = createButton("سجل الاذونات");
        // زر سجل الملغاة - لون برتقالي مميز يعكس طبيعته
        Button reservedBooksBtn    = createButton("سجل الاحتياط");
        reservedBooksBtn.setStyle(reservedBooksBtn.getStyle() + "-fx-text-fill: #673AB7;");
        Button canceledBooksBtn    = createButton("سجل الملغاة");
           canceledBooksBtn.setStyle(canceledBooksBtn.getStyle() +
            "-fx-text-fill: #E65100;");

        Button recordsBtn    = createButton("السجلات");
        Button recordsHistoryBtn    = createButton("سجل السجلات");
        Button FurnitureBtn    = createButton("الاثاث");
        Button FurnitureHistoryBtn    = createButton("سجل الأثاث");
        
        dashboardBtn.setStyle(dashboardBtn.getStyle() +
            "-fx-text-fill: #1a73e8; -fx-background-color: #e8f0fe;");

        topBar.getChildren().addAll(
            dashboardBtn,
            inventoryBtn,
            booksBtn,
            schoolsBtn,
            distributeBtn,
            receiveBtn,
            inventoryReportBtn,
            orderHistoryBtn,
            receiveHistoryBtn,
            reservedBooksBtn,
            canceledBooksBtn,
            recordsBtn,
            recordsHistoryBtn,
            FurnitureBtn,
            FurnitureHistoryBtn
                
        );

        // ================= منطقة المحتوى =================
        content = new StackPane();
        content.setPadding(new Insets(20));

        switchView(DashboardView.getView());

        // ================= ربط الأزرار =================
        dashboardBtn.setOnAction(e -> {
            resetButtonsStyle(topBar);
            setActiveStyle(dashboardBtn);
            switchView(DashboardView.getView());
        });
        inventoryBtn.setOnAction(e -> {
            resetButtonsStyle(topBar);
            setActiveStyle(inventoryBtn);
            switchView(InventoryView.getView());
        });
        booksBtn.setOnAction(e -> {
            resetButtonsStyle(topBar);
            setActiveStyle(booksBtn);
            switchView(BookView.getView());
        });
        schoolsBtn.setOnAction(e -> {
            resetButtonsStyle(topBar);
            setActiveStyle(schoolsBtn);
            switchView(new SchoolView().getView());
        });
        distributeBtn.setOnAction(e -> {
            resetButtonsStyle(topBar);
            setActiveStyle(distributeBtn);
            switchView(new IssuanceOrderView().getView());
        });
        receiveBtn.setOnAction(e -> {
            resetButtonsStyle(topBar);
            setActiveStyle(receiveBtn);
            switchView(new ReceiveView().getView());
        });
        receiveHistoryBtn.setOnAction(e -> {
            resetButtonsStyle(topBar);
            setActiveStyle(receiveHistoryBtn);
            switchView(new ReceiveHistoryView().getView());
        });
        inventoryReportBtn.setOnAction(e -> {
            resetButtonsStyle(topBar);
            setActiveStyle(inventoryReportBtn);
            switchView(InventoryReportView.getView());
        });
        orderHistoryBtn.setOnAction(e -> {
            resetButtonsStyle(topBar);
            setActiveStyle(orderHistoryBtn);
            switchView(new OrderHistoryView().getView());
        });

        reservedBooksBtn.setOnAction(e -> {
            resetButtonsStyle(topBar);
            setReservedActiveStyle(reservedBooksBtn);
            switchView(new ReserveBooksView().getView());
        });

        // سجل الملغاة - يُطبّق نمط خاص برتقالي بدلاً من الأزرق
        canceledBooksBtn.setOnAction(e -> {
            resetButtonsStyle(topBar);
            setCanceledActiveStyle(canceledBooksBtn);
            switchView(new CanceledBooksView().getView());
        });

        recordsBtn.setOnAction(e -> {
            resetButtonsStyle(topBar);
            setActiveStyle(recordsBtn);
            switchView(new RecordView().getView());
        });
        recordsHistoryBtn.setOnAction(e -> {
            resetButtonsStyle(topBar);
            setActiveStyle(recordsHistoryBtn);
            switchView(new RecordHistoryView().getView());
        });

        //Furniture
        FurnitureBtn.setOnAction(e -> {
            resetButtonsStyle(topBar);
            setActiveStyle(FurnitureBtn);
            switchView(new FurnitureView().getView());
        });
        FurnitureHistoryBtn.setOnAction(e -> {
            resetButtonsStyle(topBar);
            setActiveStyle(FurnitureHistoryBtn);
            switchView(new FurnitureHistoryView().getView());
        });

        // ================= تركيب الواجهة =================
        root.setTop(topBar);
        root.setCenter(content);

        Scene scene = new Scene(root, 1200, 700);
        stage.setTitle("نظام إدارة مخزن الكتب");
        stage.setScene(scene);
        stage.show();
    }

    
    static void switchView(javafx.scene.Node view) {
        content.getChildren().setAll(view);
    }

    private Button createButton(String text) {
        Button btn = new Button(text);
        String defaultStyle =
            "-fx-background-color: transparent;" +
            "-fx-text-fill: #5f6368;" +
            "-fx-font-family: 'Segoe UI', sans-serif;" +
            "-fx-font-weight: bold;" +
            "-fx-font-size: 12px;" +
            "-fx-padding: 8 10;" +
            "-fx-background-radius: 4;" +
            "-fx-cursor: hand;";
        btn.setStyle(defaultStyle);
        btn.setOnMouseEntered(e -> {
            if (!btn.getStyle().contains("-fx-text-fill: #1a73e8") &&
                !btn.getStyle().contains("-fx-text-fill: #E65100") &&
                !btn.getStyle().contains("-fx-text-fill: #673AB7")) {
                btn.setStyle(defaultStyle + "-fx-background-color: #f1f3f4; -fx-text-fill: #202124;");
            }
        });
        btn.setOnMouseExited(e -> {
            if (!btn.getStyle().contains("-fx-text-fill: #1a73e8") &&
                !btn.getStyle().contains("-fx-text-fill: #E65100") &&
                !btn.getStyle().contains("-fx-text-fill: #673AB7")) {
                btn.setStyle(defaultStyle);
            }
        });
        return btn;
    }

    private void setActiveStyle(Button btn) {
        btn.setStyle(
            "-fx-background-color: #e8f0fe;" +
            "-fx-text-fill: #1a73e8;" +
            "-fx-font-family: 'Segoe UI', sans-serif;" +
            "-fx-font-weight: bold;" +
            "-fx-font-size: 12px;" +
            "-fx-padding: 8 10;" +
            "-fx-background-radius: 4;" +
            "-fx-cursor: hand;");
    }


    private void setReservedActiveStyle(Button btn) {
        btn.setStyle(
            "-fx-background-color: #EDE7F6;" +
            "-fx-text-fill: #673AB7;" +
            "-fx-font-family: 'Segoe UI', sans-serif;" +
            "-fx-font-weight: bold;" +
            "-fx-font-size: 12px;" +
            "-fx-padding: 8 10;" +
            "-fx-background-radius: 4;" +
            "-fx-cursor: hand;");
    }

    // نمط نشط خاص بزر سجل الملغاة (برتقالي)
    private void setCanceledActiveStyle(Button btn) {
        btn.setStyle(
            "-fx-background-color: #FBE9E7;" +
            "-fx-text-fill: #E65100;" +
            "-fx-font-family: 'Segoe UI', sans-serif;" +
            "-fx-font-weight: bold;" +
            "-fx-font-size: 12px;" +
            "-fx-padding: 8 10;" +
            "-fx-background-radius: 4;" +
            "-fx-cursor: hand;");
    }

    private void resetButtonsStyle(HBox container) {
        String defaultStyle =
            "-fx-background-color: transparent;" +
            "-fx-text-fill: #5f6368;" +
            "-fx-font-family: 'Segoe UI', sans-serif;" +
            "-fx-font-weight: bold;" +
            "-fx-font-size: 12px;" +
            "-fx-padding: 8 10;" +
            "-fx-background-radius: 4;" +
            "-fx-cursor: hand;";
        container.getChildren().forEach(node -> {
            if (node instanceof Button) {
                ((Button) node).setStyle(defaultStyle);
            }
        });
    }

    public static void main(String[] args) {
            TemplateManager.initializeTemplates(); // ← أضف هذا السطر فقط
        launch(args);
    }
}