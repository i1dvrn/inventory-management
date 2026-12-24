package com.inventory.ui;

import com.inventory.dao.SchoolDAO;
import com.inventory.dao.TransactionDAO;
import com.inventory.model.School;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class SchoolView {

    private TableView<School> table;
    private ObservableList<School> data;
    private ComboBox<String> typeComboBox;

    private final SchoolDAO schoolDAO = new SchoolDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();

    // --- أنماط التصميم (Google Material) ---
    private final String cardStyle = "-fx-background-color: #FFFFFF; -fx-background-radius: 8; -fx-padding: 20; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 10, 0, 0, 2);";
    private final String titleStyle = "-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #202124;";
    private final String labelStyle = "-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #5F6368;";
    private final String inputStyle = "-fx-background-color: #F1F3F4; -fx-background-radius: 4; -fx-padding: 8 12; -fx-border-width: 0;";
    
    // أنماط الأزرار (أزرار التحكم الأساسية)
    private final String primaryBtnStyle = "-fx-background-color: #1A73E8; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 4; -fx-cursor: hand; -fx-padding: 10 15;";
    private final String successBtnStyle = "-fx-background-color: #1E8E3E; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 4; -fx-cursor: hand; -fx-padding: 10 15;";
    private final String dangerBtnStyle = "-fx-background-color: #D93025; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 4; -fx-cursor: hand; -fx-padding: 10 15;";
    private final String secondaryBtnStyle = "-fx-background-color: #F1F3F4; -fx-text-fill: #5F6368; -fx-font-weight: bold; -fx-background-radius: 4; -fx-cursor: hand; -fx-padding: 10 15;";

    public Parent getView() {
        VBox mainRoot = new VBox();
        mainRoot.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        mainRoot.setStyle("-fx-background-color: #F8F9FA;");

        VBox contentBox = new VBox(20);
        contentBox.setPadding(new Insets(25));
        contentBox.setStyle("-fx-font-family: 'Segoe UI', sans-serif;");

        // 1. العنوان الرئيسي
        Label mainTitle = new Label("إدارة المدارس");
        mainTitle.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #202124;");

        // 2. تقسيم المحتوى (جدول في اليمين، نموذج في اليسار)
        HBox mainLayout = new HBox(20);
        mainLayout.setAlignment(Pos.TOP_CENTER);

        // --- أ. بطاقة الجدول (تشمل التصفية الآن) ---
        VBox tableCard = new VBox(15);
        tableCard.setStyle(cardStyle);
        HBox.setHgrow(tableCard, Priority.ALWAYS);

        // هيدر الجدول (العنوان + أزرار التصفية الصغيرة)
        HBox tableHeader = new HBox(10);
        tableHeader.setAlignment(Pos.CENTER_LEFT);

        Label tableLabel = new Label("السجلات:");
        tableLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #3C4043;");
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // أزرار تصفية صغيرة جداً (Small Chips style)
        String chipStyle = "-fx-background-color: white; -fx-border-color: #DADCE0; -fx-border-radius: 15; -fx-background-radius: 15; -fx-text-fill: #5F6368; -fx-font-size: 11px; -fx-padding: 4 10; -fx-cursor: hand;";
        String activeChipStyle = "-fx-background-color: #E8F0FE; -fx-border-color: #1A73E8; -fx-border-radius: 15; -fx-background-radius: 15; -fx-text-fill: #1A73E8; -fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 4 10; -fx-cursor: hand;";

        Button showAllBtn = new Button("الكل");
        Button fBasic = new Button("أساسي");
        Button fSecondary = new Button("ثانوي");
        Button fBoth = new Button("مختلط");

        showAllBtn.setStyle(activeChipStyle); // الافتراضي
        fBasic.setStyle(chipStyle);
        fSecondary.setStyle(chipStyle);
        fBoth.setStyle(chipStyle);

        // منطق تبديل ستايل الأزرار عند الضغط
        Button[] filterBtns = {showAllBtn, fBasic, fSecondary, fBoth};
        for(Button b : filterBtns) {
            b.setOnAction(e -> {
                for(Button other : filterBtns) other.setStyle(chipStyle);
                b.setStyle(activeChipStyle);
                if(b == showAllBtn) loadData();
                else if(b == fBasic) filterByType("BASIC");
                else if(b == fSecondary) filterByType("SECONDARY");
                else if(b == fBoth) filterByType("BOTH");
            });
        }

        tableHeader.getChildren().addAll(tableLabel, spacer, showAllBtn, fBasic, fSecondary, fBoth);

        table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPrefHeight(450);
        table.setStyle("-fx-base: white; -fx-control-inner-background: white; -fx-background-color: white;");
        data = FXCollections.observableArrayList();
        table.setItems(data);
        setupTableColumns();
        loadData();

        tableCard.getChildren().addAll(tableHeader, table);

        // --- ب. بطاقة النموذج (Input Form) ---
        VBox formCard = new VBox(15);
        formCard.setStyle(cardStyle);
        formCard.setMinWidth(300);

        Label formTitle = new Label("بيانات المنشأة");
        formTitle.setStyle(titleStyle);

        TextField nameField = new TextField();
        nameField.setPromptText("اسم المدرسة");
        nameField.setStyle(inputStyle);

        TextField regionField = new TextField();
        regionField.setPromptText("المنطقة");
        regionField.setStyle(inputStyle);

        typeComboBox = new ComboBox<>();
        typeComboBox.setPromptText("نوع التعليم...");
        typeComboBox.getItems().addAll(School.getAllSchoolTypes());
        typeComboBox.setStyle(inputStyle);
        typeComboBox.setMaxWidth(Double.MAX_VALUE);

        VBox fields = new VBox(8, 
            new Label("الاسم"), nameField, 
            new Label("المنطقة"), regionField, 
            new Label("النوع"), typeComboBox
        );
        fields.getChildren().filtered(n -> n instanceof Label).forEach(n -> n.setStyle(labelStyle));

        Button addBtn = new Button("إضافة"); addBtn.setStyle(successBtnStyle);
        Button updateBtn = new Button("تعديل"); updateBtn.setStyle(primaryBtnStyle);
        Button deleteBtn = new Button("حذف"); deleteBtn.setStyle(dangerBtnStyle);
        Button clearBtn = new Button("تفريغ"); clearBtn.setStyle(secondaryBtnStyle);

        addBtn.setMaxWidth(Double.MAX_VALUE);
        updateBtn.setMaxWidth(Double.MAX_VALUE);
        deleteBtn.setMaxWidth(Double.MAX_VALUE);
        clearBtn.setMaxWidth(Double.MAX_VALUE);

        formCard.getChildren().addAll(formTitle, fields, addBtn, updateBtn, deleteBtn, new Separator(), clearBtn);

        mainLayout.getChildren().addAll(tableCard, formCard);
        contentBox.getChildren().addAll(mainTitle, mainLayout);

        // التمرير
        ScrollPane scrollPane = new ScrollPane(contentBox);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: #F8F9FA; -fx-border-color: transparent;");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        mainRoot.getChildren().add(scrollPane);

        // =========================================================
        // الأحداث (المنطق لم يتغير)
        // =========================================================
        addBtn.setOnAction(e -> {
            if(validate(nameField, regionField)) {
                if(schoolDAO.exists(nameField.getText().trim())) {
                    showError("خطأ", "المدرسة موجودة بالفعل");
                } else {
                    schoolDAO.addSchool(new School(nameField.getText().trim(), regionField.getText().trim(), School.parseSchoolType(typeComboBox.getValue())));
                    refresh(nameField, regionField);
                }
            }
        });

        updateBtn.setOnAction(e -> {
            School s = table.getSelectionModel().getSelectedItem();
            if(s != null && validate(nameField, regionField)) {
                s.setSchoolName(nameField.getText().trim());
                s.setRegion(regionField.getText().trim());
                s.setSchoolType(School.parseSchoolType(typeComboBox.getValue()));
                if(schoolDAO.updateSchool(s)) refresh(nameField, regionField);
            }
        });

        deleteBtn.setOnAction(e -> {
            School s = table.getSelectionModel().getSelectedItem();
            if(s != null) {
                if(transactionDAO.hasTransactionsForSchool(s.getSchoolId())) {
                    showError("خطأ", "لا يمكن حذف مدرسة مرتبطة بعمليات");
                } else {
                    schoolDAO.deleteSchool(s.getSchoolId());
                    refresh(nameField, regionField);
                }
            }
        });

        clearBtn.setOnAction(e -> refresh(nameField, regionField));
        
        table.setOnMouseClicked(e -> {
            School s = table.getSelectionModel().getSelectedItem();
            if (s != null) {
                nameField.setText(s.getSchoolName());
                regionField.setText(s.getRegion());
                typeComboBox.setValue(s.getSchoolTypeArabic());
            }
        });

        return mainRoot;
    }

    private boolean validate(TextField n, TextField r) {
        if(n.getText().isEmpty() || r.getText().isEmpty() || typeComboBox.getValue() == null) {
            showError("تنبيه", "أكمل البيانات"); return false;
        }
        return true;
    }

    private void refresh(TextField n, TextField r) {
        loadData(); n.clear(); r.clear(); typeComboBox.setValue(null);
        table.getSelectionModel().clearSelection();
    }

    private void setupTableColumns() {
        TableColumn<School, String> colName = new TableColumn<>("اسم المدرسة");
        colName.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getSchoolName()));
        TableColumn<School, String> colRegion = new TableColumn<>("المنطقة");
        colRegion.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getRegion()));
        TableColumn<School, String> colType = new TableColumn<>("النوع");
        colType.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getSchoolTypeArabic()));
        table.getColumns().setAll(colName, colRegion, colType);
    }

    private void loadData() { data.setAll(schoolDAO.getAllSchools()); }
    private void filterByType(String type) { data.setAll(schoolDAO.getSchoolsByType(type)); }
    private void showError(String t, String m) { new Alert(Alert.AlertType.ERROR, m).show(); }

}