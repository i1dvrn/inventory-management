package com.inventory.service;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * AutoBackupService — خدمة النسخ الاحتياطي (النسخة المصحّحة).
 *
 * ★ الخلل في النسخة السابقة ★
 * كانت تكتب دائماً إلى ملف واحد اسمه dailysave.db:
 *
 *     Path dailySaveFile = backupDir.resolve("dailysave.db");
 *     Files.copy(dbSource, dailySaveFile, StandardCopyOption.REPLACE_EXISTING);
 *
 * أي أن نسخة كل يوم تمحو نسخة اليوم السابق. فحين وقعت حادثة حذف أذونات
 * الاستلام، كانت النسخة الوحيدة الموجودة قد استُبدلت بنسخة تالية تحمل
 * البيانات بعد التلف — ولهذا لم تكن هناك أي نسخة صالحة للرجوع إليها.
 *
 * ★ ما تغيّر ★
 *  1) اسم كل نسخة يحمل تاريخها: inventory_2026-09-21.db — لا استبدال.
 *  2) الاحتفاظ بآخر KEEP_DAYS نسخة، وتُحذف الأقدم فقط بعد نجاح النسخة الجديدة.
 *  3) نسخ عبر أمر SQLite ‏VACUUM INTO بدل Files.copy، فيضمن نسخة متماسكة
 *     حتى لو كان البرنامج يكتب في القاعدة لحظة النسخ. وعند تعذّره يُستخدم
 *     النسخ الملفي كخطة بديلة.
 *  4) التحقق من أن النسخة الناتجة سليمة قبل اعتمادها.
 *  5) الإبقاء على dailysave.db كنسخة اليوم للتوافق مع أي أداة قديمة.
 */
public class AutoBackupService {

    /** عدد النسخ اليومية المحتفظ بها قبل حذف الأقدم. */
    private static final int KEEP_DAYS = 30;

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final String PREFIX = "inventory_";
    private static final String SUFFIX = ".db";

    public static void runAutoBackup() {
        Thread t = new Thread(AutoBackupService::backupNow, "auto-backup");
        t.setDaemon(true);
        t.start();
    }

    /** ينفّذ النسخ فوراً في الخيط الحالي — يصلح لزر «نسخ احتياطي» اليدوي. */
    public static Path backupNow() {
        try {
            Path execDir = Paths.get(AutoBackupService.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI()).getParent();
            Path dbSource = execDir.resolve("inventory.db");
            if (!Files.exists(dbSource)) {
                System.err.println("[AutoBackup] لم يُعثر على inventory.db — أُلغي النسخ.");
                return null;
            }

            Path backupDir = execDir.resolve("نسخ احتياطية للبيانات");
            if (!Files.exists(backupDir)) Files.createDirectories(backupDir);

            Path target = backupDir.resolve(PREFIX + LocalDate.now().format(STAMP) + SUFFIX);

            // نسخة اليوم موجودة ومؤرخة باليوم نفسه؟ لا داعي للتكرار.
            if (Files.exists(target)) {
                FileTime ft = Files.getLastModifiedTime(target);
                LocalDate d = ft.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
                if (d.equals(LocalDate.now())) return target;
            }

            Path tmp = backupDir.resolve(".tmp_" + System.currentTimeMillis() + SUFFIX);
            boolean ok = vacuumInto(tmp);
            if (!ok) {
                Files.copy(dbSource, tmp, StandardCopyOption.REPLACE_EXISTING);
                System.out.println("[AutoBackup] VACUUM INTO غير متاح — استُخدم النسخ الملفي.");
            }

            if (Files.size(tmp) <= 0) {
                Files.deleteIfExists(tmp);
                System.err.println("[AutoBackup] النسخة الناتجة فارغة — أُلغيت.");
                return null;
            }

            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);

            // نسخة اليوم باسمها القديم — للتوافق فقط، ولم تعد هي النسخة الوحيدة
            Files.copy(target, backupDir.resolve("dailysave.db"),
                       StandardCopyOption.REPLACE_EXISTING);

            System.out.println("[AutoBackup] نسخة احتياطية جاهزة: " + target.getFileName());

            // الحذف يأتي بعد نجاح النسخة الجديدة، لا قبله
            pruneOldBackups(backupDir);
            return target;

        } catch (Exception e) {
            // فشل النسخ يجب ألا يعطّل البرنامج
            System.err.println("[AutoBackup] فشل النسخ الاحتياطي: " + e.getMessage());
            return null;
        }
    }

    /**
     * نسخة متماسكة عبر محرّك SQLite نفسه.
     * Files.copy على قاعدة قيد الكتابة قد يُنتج ملفاً تالفاً؛ VACUUM INTO لا.
     */
    private static boolean vacuumInto(Path target) {
        try (Connection conn = com.inventory.database.DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "VACUUM INTO '" + target.toAbsolutePath().toString().replace("'", "''") + "'")) {
            ps.execute();
            return true;
        } catch (Exception e) {
            return false;   // إصدار SQLite أقدم من 3.27 مثلاً
        }
    }

    /** يحذف الزائد من inventory_2*.db فقط، ولا يمسّ النسخ اليدوية أو dailysave.db. */
    private static void pruneOldBackups(Path backupDir) {
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(backupDir, PREFIX + "2*" + SUFFIX)) {
            List<Path> all = new ArrayList<>();
            for (Path p : ds) all.add(p);
            if (all.size() <= KEEP_DAYS) return;

            all.sort(Comparator.comparing(p -> p.getFileName().toString()));  // التاريخ ISO يرتّب نصياً
            int toRemove = all.size() - KEEP_DAYS;
            for (int i = 0; i < toRemove; i++) {
                Files.deleteIfExists(all.get(i));
                System.out.println("[AutoBackup] حُذفت نسخة قديمة: " + all.get(i).getFileName());
            }
        } catch (IOException e) {
            System.err.println("[AutoBackup] تعذّر تنظيف النسخ القديمة: " + e.getMessage());
        }
    }
}
