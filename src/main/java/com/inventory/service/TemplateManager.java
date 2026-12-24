package com.inventory.service;

import java.io.*;
import java.nio.file.*;

public class TemplateManager {

    // مجلد القوالب بجانب الـ JAR
    public static final String TEMPLATES_DIR =
        System.getProperty("user.dir") + File.separator + "templates" + File.separator;

    private static final String[] TEMPLATES = {
        "Canceledbooks.docx",
        "OrderWord.docx",
        "inventory_template.docx",
        "ff.docx"
    };

    /** يُستدعى مرة واحدة عند بدء التطبيق */
    public static void initializeTemplates() {
        File dir = new File(TEMPLATES_DIR);
        if (!dir.exists()) dir.mkdirs();

        for (String name : TEMPLATES) {
            File external = new File(TEMPLATES_DIR + name);
            if (!external.exists()) {   // لا تستبدل تعديلات العميل
                copyFromResources(name, external);
            }
        }
    }

    /** يُعيد InputStream للقالب — من المجلد الخارجي إن وُجد، وإلا من الـ JAR */
    public static InputStream getTemplateStream(String templateName) throws IOException {
        File external = new File(TEMPLATES_DIR + templateName);
        if (external.exists()) {
            return new FileInputStream(external);
        }
        // fallback إلى داخل الـ JAR
        InputStream is = TemplateManager.class.getResourceAsStream("/" + templateName);
        if (is == null) throw new IOException("القالب غير موجود: " + templateName);
        return is;
    }

    private static void copyFromResources(String name, File destination) {
        try (InputStream is = TemplateManager.class.getResourceAsStream("/" + name);
             FileOutputStream fos = new FileOutputStream(destination)) {
            if (is == null) return;
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) != -1) fos.write(buf, 0, n);
        } catch (IOException e) {
            System.err.println("فشل نسخ القالب: " + name + " — " + e.getMessage());
        }
    }
}