package com.inventory.ui;

import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Guards the application with a one-time password on first launch.
 *
 * How it works:
 *  • On the very first run the lock file does NOT exist → show the password
 *    dialog.  If the user enters the correct password the lock file is created
 *    and the app continues normally.  Wrong password → the app exits.
 *  • On every subsequent run the lock file EXISTS → skip the dialog entirely.
 *
 * Lock file location:  <user home>/.inventory_app/.authenticated
 * (hidden folder, works on Windows, macOS and Linux)
 */
public class FirstRunGuard {

    /** The one-time password. */
    private static final String CORRECT_PASSWORD = "Montaser_Ali";

    /** Hidden folder + sentinel file inside the user's home directory. */
    private static final Path LOCK_FILE =
            Paths.get(System.getProperty("user.home"), ".inventory_app", ".authenticated");

    /**
     * Call this method at the very beginning of {@code Application.start()}.
     *
     * @return {@code true}  → authentication passed (or was already done before).
     *         {@code false} → user failed / cancelled; caller should exit.
     */
    public static boolean ensureAuthenticated() {

        // ── Already authenticated on this device ──────────────────────────────
        if (Files.exists(LOCK_FILE)) {
            return true;
        }

        // ── First run: show password dialog ──────────────────────────────────
        boolean passed = showPasswordDialog();

        if (passed) {
            createLockFile();
        }

        return passed;
    }

    // =========================================================================
    //  Private helpers
    // =========================================================================

    /** Creates the lock file (and its parent directory if needed). */
    private static void createLockFile() {
        try {
            Files.createDirectories(LOCK_FILE.getParent());
            Files.createFile(LOCK_FILE);
        } catch (IOException e) {
            // Non-fatal: the dialog will just appear again next time, which is
            // acceptable. Log to stderr so developers can notice it.
            System.err.println("[FirstRunGuard] Could not create lock file: " + e.getMessage());
        }
    }

    /**
     * Builds and shows a blocking password dialog.
     *
     * @return {@code true} if the user entered the correct password.
     */
    private static boolean showPasswordDialog() {

        // ── Stage setup ───────────────────────────────────────────────────────
        Stage dialog = new Stage(StageStyle.UNDECORATED);
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setResizable(false);

        // ── Result holder ─────────────────────────────────────────────────────
        final boolean[] authenticated = {false};

        // ── Root card ─────────────────────────────────────────────────────────
        VBox card = new VBox(18);
        card.setPadding(new Insets(36, 40, 32, 40));
        card.setAlignment(Pos.CENTER);
        card.setStyle(
                "-fx-background-color: #FFFFFF;" +
                "-fx-background-radius: 10;" +
                "-fx-border-radius: 10;");
        card.setEffect(new DropShadow(24, Color.rgb(0, 0, 0, 0.18)));
        card.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        card.setPrefWidth(380);

        // ── Lock icon (unicode) ───────────────────────────────────────────────
        Label lockIcon = new Label("🔒");
        lockIcon.setFont(Font.font("Segoe UI Emoji", 42));

        // ── Title ─────────────────────────────────────────────────────────────
        Text title = new Text("تحقق من الهوية");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        title.setFill(Color.web("#202124"));

        // ── Subtitle ──────────────────────────────────────────────────────────
        Text subtitle = new Text("أدخل كلمة المرور لتفعيل التطبيق على هذا الجهاز");
        subtitle.setFont(Font.font("Segoe UI", 13));
        subtitle.setFill(Color.web("#5f6368"));

        // ── Password field ────────────────────────────────────────────────────
        PasswordField pwField = new PasswordField();
        pwField.setPromptText("كلمة المرور");
        pwField.setStyle(
                "-fx-font-family: 'Segoe UI', sans-serif;" +
                "-fx-font-size: 14px;" +
                "-fx-padding: 10 14;" +
                "-fx-background-radius: 6;" +
                "-fx-border-color: #DADCE0;" +
                "-fx-border-radius: 6;" +
                "-fx-border-width: 1.5;");
        pwField.setPrefWidth(300);

        // ── Error label (hidden until needed) ────────────────────────────────
        Label errorLabel = new Label("كلمة المرور غير صحيحة. حاول مجدداً.");
        errorLabel.setStyle(
                "-fx-text-fill: #D93025;" +
                "-fx-font-family: 'Segoe UI', sans-serif;" +
                "-fx-font-size: 12px;");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false); // don't reserve space when hidden

        // ── Confirm button ────────────────────────────────────────────────────
        Button confirmBtn = new Button("تأكيد");
        confirmBtn.setPrefWidth(300);
        confirmBtn.setStyle(
                "-fx-background-color: #1a73e8;" +
                "-fx-text-fill: white;" +
                "-fx-font-family: 'Segoe UI', sans-serif;" +
                "-fx-font-weight: bold;" +
                "-fx-font-size: 14px;" +
                "-fx-padding: 11 0;" +
                "-fx-background-radius: 6;" +
                "-fx-cursor: hand;");

        // Hover effect
        confirmBtn.setOnMouseEntered(e ->
                confirmBtn.setStyle(confirmBtn.getStyle()
                        .replace("#1a73e8", "#1765CC")));
        confirmBtn.setOnMouseExited(e ->
                confirmBtn.setStyle(confirmBtn.getStyle()
                        .replace("#1765CC", "#1a73e8")));

        // ── Logic: validate password ──────────────────────────────────────────
        Runnable validate = () -> {
            if (CORRECT_PASSWORD.equals(pwField.getText())) {
                authenticated[0] = true;

                // Brief green flash before closing
                confirmBtn.setStyle(confirmBtn.getStyle()
                        .replace("#1a73e8", "#188038")
                        .replace("#1765CC", "#188038"));
                confirmBtn.setText("✔ تم التحقق");
                confirmBtn.setDisable(true);

                // Small delay so the user sees the success state
                new Thread(() -> {
                    try { Thread.sleep(400); } catch (InterruptedException ignored) {}
                    javafx.application.Platform.runLater(dialog::close);
                }).start();

            } else {
                // Shake animation via style toggle
                errorLabel.setVisible(true);
                errorLabel.setManaged(true);
                pwField.setStyle(pwField.getStyle()
                        .replace("#DADCE0", "#D93025"));
                pwField.clear();
                pwField.requestFocus();

                // Reset red border after 2 s
                new Thread(() -> {
                    try { Thread.sleep(2000); } catch (InterruptedException ignored) {}
                    javafx.application.Platform.runLater(() ->
                            pwField.setStyle(pwField.getStyle()
                                    .replace("#D93025", "#DADCE0")));
                }).start();
            }
        };

        confirmBtn.setOnAction(e -> validate.run());
        pwField.setOnAction(e  -> validate.run()); // Enter key triggers confirm

        // ── Assemble card ─────────────────────────────────────────────────────
        card.getChildren().addAll(
                lockIcon,
                title,
                subtitle,
                pwField,
                errorLabel,
                confirmBtn
        );

        // ── Outer wrapper (grey backdrop) ─────────────────────────────────────
        StackPane backdrop = new StackPane(card);
        backdrop.setStyle("-fx-background-color: rgba(0,0,0,0.35);");

        Scene scene = new Scene(backdrop, 500, 380);
        scene.setFill(Color.TRANSPARENT);

        // Make the backdrop draggable (for UNDECORATED stage)
        final double[] drag = new double[2];
        backdrop.setOnMousePressed(e  -> { drag[0] = e.getSceneX(); drag[1] = e.getSceneY(); });
        backdrop.setOnMouseDragged(e  -> {
            dialog.setX(e.getScreenX() - drag[0]);
            dialog.setY(e.getScreenY() - drag[1]);
        });

        dialog.setScene(scene);

        // Block until the dialog is dismissed
        dialog.showAndWait();

        return authenticated[0];
    }
}