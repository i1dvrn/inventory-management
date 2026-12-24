package com.inventory.ui;

import com.inventory.dao.BookDAO;
import com.inventory.dao.ResetDAO;
import com.inventory.dao.SchoolDAO;
import com.inventory.dao.TransactionDAO;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class DashboardView {

    // ── Colour palette (mirrors the React design tokens) ───────────────────
    private static final String BG_PAGE       = "#F8FAFC";   // slate-50
    private static final String BG_CARD       = "#FFFFFF";
    private static final String BORDER_CARD   = "#F1F5F9";   // gray-100
    private static final String TEXT_TITLE    = "#1E293B";   // slate-800
    private static final String TEXT_SUBTITLE = "#64748B";   // slate-500
    private static final String TEXT_SECTION  = "#1E293B";

    // Stat-card icon-circle colours  (blue · emerald · purple · amber · indigo)
    private static final String[] CIRCLE_BG  = {
        "#DBEAFE", "#D1FAE5", "#EDE9FE", "#FEF3C7", "#E0E7FF"
    };
    private static final String[] ICON_COLOR = {
        "#2563EB", "#059669", "#7C3AED", "#D97706", "#4338CA"
    };

    // Action-button colours
    private static final String BTN_BG       = "#FFFFFF";
    private static final String BTN_BORDER   = "#E2E8F0";
    private static final String BTN_TXT      = "#334155";
    private static final String BTN_HOV_BG   = "#EFF6FF";   // blue-50
    private static final String BTN_HOV_BOR  = "#BFDBFE";   // blue-200
    private static final String BTN_HOV_TXT  = "#1D4ED8";   // blue-700
    private static final String BTN_ICON_BG  = "#F8FAFC";
    private static final String BTN_ICON_HOV = "#DBEAFE";   // blue-100

    // Danger zone
    private static final String DANGER_BORDER = "#FEE2E2";   // red-100
    private static final String DANGER_TITLE  = "#DC2626";   // red-600
    private static final String ORANGE_BTN    = "#F97316";
    private static final String RED_BTN       = "#DC2626";
    private static final String GREEN_BTN     = "#16A34A";

    // Unicode stand-ins for Lucide icons
    private static final String[] STAT_ICONS   = { "📚", "🗄", "🚚", "🏫", "📥" };
    private static final String[] ACTION_ICONS = { "📤", "📥", "📋", "📜" };
    private static final String   WARN_ICON    = "⚠";

    // ═══════════════════════════════════════════════════════════════════════
    public static Parent getView() {

        // ── Live data ──────────────────────────────────────────────────────
        BookDAO bookDAO               = new BookDAO();
        SchoolDAO schoolDAO           = new SchoolDAO();
        TransactionDAO transactionDAO = new TransactionDAO();

        int totalBookTypes    = bookDAO.countBooks();
        int totalCopies       = bookDAO.sumQuantities();
        int receivedCopies    = transactionDAO.sumReceivedBooks();
        int distributedCopies = transactionDAO.sumDistributedBooks();
        int totalSchools      = schoolDAO.countSchools();

        // ── Scrollable root ────────────────────────────────────────────────
        ScrollPane scroll = new ScrollPane();
        scroll.setFitToWidth(true);
        scroll.setStyle(
            "-fx-background-color:" + BG_PAGE + ";" +
            "-fx-background:" + BG_PAGE + ";" +
            "-fx-border-color:transparent;"
        );

        VBox content = new VBox(28);
        content.setAlignment(Pos.TOP_RIGHT);
        content.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        content.setPadding(new Insets(32, 36, 40, 36));
        content.setStyle("-fx-background-color:" + BG_PAGE + ";");
        scroll.setContent(content);

        // ── Page header ────────────────────────────────────────────────────
        VBox header = new VBox(4);

        Label pageTitle = new Label("لوحة التحكم");
        pageTitle.setStyle(
            "-fx-font-size:28px;-fx-font-weight:900;-fx-text-fill:" + TEXT_TITLE + ";"
        );

        Label pageSubtitle = new Label("نظام إدارة المستودع وتوزيع الكتب");
        pageSubtitle.setStyle(
            "-fx-font-size:14px;-fx-text-fill:" + TEXT_SUBTITLE + ";"
        );
        header.getChildren().addAll(pageTitle, pageSubtitle);

        // ── Stat cards (5 across, each with coloured icon circle) ──────────
        String[] statTitles = {
            "إجمالي أنواع الكتب",
            "إجمالي النسخ في المخزن",
            "عدد الكتب الموزعة",
            "عدد المدارس",
            "إجمالي الكتب المستلمة"
        };
        int[] statValues = {
            totalBookTypes, totalCopies, distributedCopies,
            totalSchools,   receivedCopies
        };

        HBox statRow = new HBox(14);
        statRow.setAlignment(Pos.CENTER_RIGHT);
        statRow.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        for (int i = 0; i < statTitles.length; i++) {
            VBox card = createStatCard(statTitles[i], statValues[i]);
            HBox.setHgrow(card, Priority.ALWAYS);
            statRow.getChildren().add(card);
        }

        // ── Quick-actions section ──────────────────────────────────────────
        String[] actionLabels = {
            "إنشاء إذن صرف",
            "استلام كتب",
            "سجل أذونات الصرف",
            "سجل الاستلام"
        };

        Button[] actionBtns = new Button[4];
        for (int i = 0; i < actionLabels.length; i++) {
            actionBtns[i] = createActionCard(actionLabels[i], ACTION_ICONS[i]);
        }

        // Wire navigation
        actionBtns[0].setOnAction(e -> MainView.switchView(new IssuanceOrderView().getView()));
        actionBtns[1].setOnAction(e -> MainView.switchView(new ReceiveView().getView()));
        actionBtns[2].setOnAction(e -> MainView.switchView(new OrderHistoryView().getView()));
        actionBtns[3].setOnAction(e -> MainView.switchView(new ReceiveHistoryView().getView()));

        HBox actionsGrid = new HBox(14,
            actionBtns[0], actionBtns[1], actionBtns[2], actionBtns[3]
        );
        actionsGrid.setAlignment(Pos.CENTER_RIGHT);
        actionsGrid.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        for (Button b : actionBtns) HBox.setHgrow(b, Priority.ALWAYS);

        VBox actionsSection = buildSectionBox("⚡  إجراءات سريعة", actionsGrid, false);

        // ── Danger zone ────────────────────────────────────────────────────
        Button clearTransBtn = createDangerBtn("مسح سجل الحركات",    WARN_ICON, ORANGE_BTN);
        Button resetAllBtn   = createDangerBtn("إعادة تعيين النظام", WARN_ICON, RED_BTN);

        HBox dangerRow = new HBox(14, clearTransBtn, resetAllBtn);
        dangerRow.setAlignment(Pos.CENTER_RIGHT);
        dangerRow.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        VBox dangerSection = buildSectionBox(
            WARN_ICON + "  إعدادات متقدمة ", dangerRow, true
        );

        // Actions
        clearTransBtn.setOnAction(e -> {
            if (!confirmWithCode(
                    "مسح جميع سجلات الاستلام والتوزيع",
                    "ستبقى بيانات الكتب، الأثاث، السجلات، المدارس والكميات كما هي. هل تريد المتابعة؟"))
                return;
            try {
                new ResetDAO().resetTransactionsOnly();
                showInfo("تمت إزالة جميع سجلات الحركات بنجاح.\nبيانات الأصناف والمدارس والكميات لم تتغيّر.");
            } catch (Exception ex) {
                showError("فشلت العملية: " + ex.getMessage());
            }
            MainView.switchView(DashboardView.getView());
        });

        resetAllBtn.setOnAction(e -> {
            if (!confirmWithCode(
                    "سيتم حذف جميع البيانات نهائيًا!",
                    "هل أنت متأكد أنك تريد إعادة تعيين النظام بالكامل؟"))
                return;
            new ResetDAO().resetAll();
            showInfo("تمت إعادة تعيين النظام بالكامل بنجاح.");
            MainView.switchView(DashboardView.getView());
        });

        // ── Assemble page ──────────────────────────────────────────────────
        // Backup section
        Button backupDbBtn = createDangerBtn("نسخ احتياطي لقاعدة البيانات", "💾", GREEN_BTN);
        HBox backupRow = new HBox(14, backupDbBtn);
        backupRow.setAlignment(Pos.CENTER_RIGHT);
        backupRow.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        VBox backupSection = buildSectionBox("💾  النسخ الاحتياطي", backupRow, false);

        backupDbBtn.setOnAction(e -> {
            try {
                Path execDir = Paths.get(
                    DashboardView.class.getProtectionDomain()
                        .getCodeSource().getLocation().toURI()
                ).getParent();
                Path dbSource = execDir.resolve("inventory.db");
                if (!Files.exists(dbSource)) {
                    showError("لم يتم العثور على ملف inventory.db بجانب الملف التنفيذي.");
                    return;
                }
                Path backupDir = execDir.resolve("نسخ احتياطية للبيانات");
                Files.createDirectories(backupDir);
                String timestamp = LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
                Path dest = backupDir.resolve("inventory_backup_" + timestamp + ".db");
                Files.copy(dbSource, dest, StandardCopyOption.REPLACE_EXISTING);
                showInfo("تم إنشاء النسخة الاحتياطية بنجاح!" + "\n" + "المسار: " + dest.toString());
            } catch (Exception ex) {
                showError("فشل إنشاء النسخة الاحتياطية:" + "\n" + ex.getMessage());
            }
        });

        content.getChildren().addAll(header, statRow, actionsSection, backupSection, dangerSection);

        BorderPane root = new BorderPane(scroll);
        root.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        root.setStyle("-fx-background-color:" + BG_PAGE + ";");
        return root;
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Stat card  ─  icon-free, centred, enlarged text
    //  Layout:  centred bold-number  /  centred subtitle  (no icon)
    // ═══════════════════════════════════════════════════════════════════════
    private static VBox createStatCard(String title, int value) {

        Label valueLbl = new Label(String.format(java.util.Locale.US, "%,d", value));
        valueLbl.setMaxWidth(Double.MAX_VALUE);
        valueLbl.setAlignment(Pos.CENTER);
        valueLbl.setStyle(
            "-fx-font-size:36px;-fx-font-weight:900;-fx-text-fill:" + TEXT_TITLE + ";"
        );

        Label subtitleLbl = new Label(title);
        subtitleLbl.setWrapText(true);
        subtitleLbl.setMaxWidth(Double.MAX_VALUE);
        subtitleLbl.setAlignment(Pos.CENTER);
        subtitleLbl.setStyle(
            "-fx-font-size:13px;-fx-font-weight:600;-fx-text-fill:" + TEXT_SUBTITLE + ";"
        );

        VBox card = new VBox(8, valueLbl, subtitleLbl);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(26, 18, 26, 18));

        DropShadow shadow = makeShadow(8, 2, 0.07);
        card.setEffect(shadow);
        card.setStyle(cardStyle(BORDER_CARD, "14"));

        // Hover: lift + deeper shadow (mirrors hover:-translate-y-1 hover:shadow-md)


        return card;
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Action card button  ─  mirrors React <ActionButton>
    //  Layout:  vertical  ─  icon circle above label text
    // ═══════════════════════════════════════════════════════════════════════
    private static Button createActionCard(String text, String icon) {

        Label iconLbl = new Label(icon);
        iconLbl.setStyle("-fx-font-size:20px;");

        StackPane iconCircle = new StackPane(iconLbl);
        iconCircle.setPrefSize(52, 52);
        iconCircle.setMinSize(52, 52);
        iconCircle.setMaxSize(52, 52);
        iconCircle.setStyle(
            "-fx-background-color:" + BTN_ICON_BG + ";" +
            "-fx-background-radius:50;"
        );

        Label textLbl = new Label(text);
        textLbl.setWrapText(true);
        textLbl.setAlignment(Pos.CENTER);
        textLbl.setStyle(
            "-fx-font-size:13px;-fx-font-weight:700;-fx-text-fill:" + BTN_TXT + ";"
        );

        VBox inner = new VBox(10, iconCircle, textLbl);
        inner.setAlignment(Pos.CENTER);
        inner.setMouseTransparent(true);   // let button handle events

        Button btn = new Button();
        btn.setGraphic(inner);
        btn.setPrefSize(155, 110);
        btn.setMinSize(135, 100);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setEffect(makeShadow(6, 1, 0.05));
        btn.setStyle(actionBtnStyle(BTN_BG, BTN_BORDER));

        // Hover: blue theme
        btn.setOnMouseEntered(e -> {
            btn.setStyle(actionBtnStyle(BTN_HOV_BG, BTN_HOV_BOR));
            iconCircle.setStyle(
                "-fx-background-color:" + BTN_ICON_HOV + ";-fx-background-radius:50;"
            );
            textLbl.setStyle(
                "-fx-font-size:13px;-fx-font-weight:700;-fx-text-fill:" + BTN_HOV_TXT + ";"
            );
        });
        btn.setOnMouseExited(e -> {
            btn.setStyle(actionBtnStyle(BTN_BG, BTN_BORDER));
            iconCircle.setStyle(
                "-fx-background-color:" + BTN_ICON_BG + ";-fx-background-radius:50;"
            );
            textLbl.setStyle(
                "-fx-font-size:13px;-fx-font-weight:700;-fx-text-fill:" + BTN_TXT + ";"
            );
        });

        // Press micro-interaction
 
        return btn;
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Danger button
    // ═══════════════════════════════════════════════════════════════════════
    private static Button createDangerBtn(String text, String icon, String bg) {

        Button btn = new Button(icon + "  " + text);
        btn.setPrefHeight(48);
        btn.setMinWidth(200);
        btn.setStyle(
            "-fx-background-color:" + bg + ";" +
            "-fx-text-fill:white;" +
            "-fx-font-size:14px;" +
            "-fx-font-weight:bold;" +
            "-fx-background-radius:10;" +
            "-fx-padding:0 24 0 24;" +
            "-fx-cursor:hand;"
        );



        return btn;
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Section box  ─  white rounded card wrapping a section
    // ═══════════════════════════════════════════════════════════════════════
    private static VBox buildSectionBox(String headerText, Pane body, boolean danger) {

        Label header = new Label(headerText);
        header.setMaxWidth(Double.MAX_VALUE);
        header.setAlignment(Pos.CENTER_RIGHT);
        header.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
       

        Region divider = new Region();
        divider.setPrefHeight(1);
        divider.setMaxWidth(Double.MAX_VALUE);
        divider.setStyle(
            "-fx-background-color:" + (danger ? DANGER_BORDER : "#F1F5F9") + ";"
        );
        VBox.setMargin(divider, new Insets(8, 0, 12, 0));

        VBox box = new VBox(0, header, divider, body);
        box.setPadding(new Insets(22, 26, 22, 26));
        box.setAlignment(Pos.TOP_RIGHT);
        box.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        box.setEffect(makeShadow(8, 2, 0.06));

        if (danger) {
            box.setStyle(
                "-fx-background-color:" + BG_CARD + ";" +
                "-fx-border-color:" + DANGER_BORDER + ";" +
                "-fx-border-width:2 1 1 1;" +
                "-fx-border-radius:16;" +
                "-fx-background-radius:16;"
            );
        } else {
            box.setStyle(cardStyle(BORDER_CARD, "16"));
        }

        return box;
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Helpers
    // ═══════════════════════════════════════════════════════════════════════
    private static DropShadow makeShadow(double radius, double offsetY, double opacity) {
        DropShadow ds = new DropShadow();
        ds.setRadius(radius);
        ds.setOffsetY(offsetY);
        ds.setColor(Color.rgb(0, 0, 0, opacity));
        return ds;
    }

    private static String cardStyle(String borderColor, String radius) {
        return  "-fx-background-color:" + BG_CARD + ";" +
                "-fx-border-color:" + borderColor + ";" +
                "-fx-border-radius:" + radius + ";" +
                "-fx-background-radius:" + radius + ";";
    }

    private static String actionBtnStyle(String bg, String border) {
        return  "-fx-background-color:" + bg + ";" +
                "-fx-border-color:" + border + ";" +
                "-fx-border-radius:12;" +
                "-fx-background-radius:12;" +
                "-fx-cursor:hand;";
    }

    // ── Dialogs ────────────────────────────────────────────────────────────
    private static boolean confirmWithCode(String header, String content) {
        Alert warning = new Alert(Alert.AlertType.CONFIRMATION);
        warning.setTitle("تحذير");
        warning.setHeaderText(header);
        warning.setContentText(content);
        warning.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        if (warning.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK)
            return false;

        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("تأكيد أمني");
        dialog.setHeaderText("أدخل رمز إعادة التعيين");
        dialog.setContentText("الرمز:");
        dialog.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        String code = dialog.showAndWait().orElse("");
        if (!code.equals("1122")) {
            showError("الرمز غير صحيح — تم إلغاء العملية");
            return false;
        }
        return true;
    }

    private static void showInfo(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle("تم");
        a.setHeaderText(null);
        a.setContentText(msg);
        a.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        a.showAndWait();
    }

    private static void showError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setTitle("خطأ");
        a.setHeaderText(null);
        a.setContentText(msg);
        a.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        a.showAndWait();
    }
}