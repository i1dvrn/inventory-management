package com.inventory.service;

import java.awt.Desktop;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class PdfPrintService {

    public static void convertAndOpenPdf(String docxFilePath) {
        // Run in a background thread to avoid freezing the JavaFX UI
        new Thread(() -> {
            try {
                File docxFile = new File(docxFilePath);
                if (!docxFile.exists()) {
                    System.err.println("DOCX file does not exist: " + docxFilePath);
                    return;
                }

                // Create temporary PDF file path
                Path tempPdfPath = Files.createTempFile("print_", ".pdf");
                File pdfFile = tempPdfPath.toFile();
                pdfFile.deleteOnExit();
                
                // Delete the file so Word can create it fresh (avoids overwrite prompts/errors)
                if (pdfFile.exists()) {
                    pdfFile.delete();
                }

                // PowerShell script
                String psScript =
                        "$word = New-Object -ComObject Word.Application\n" +
                        "$word.Visible = $false\n" +
                        "try {\n" +
                        "    $doc = $word.Documents.Open('" + docxFile.getAbsolutePath().replace("'", "''") + "')\n" +
                        "    $doc.SaveAs([ref] '" + pdfFile.getAbsolutePath().replace("'", "''") + "', [ref] 17)\n" +
                        "    $doc.Close()\n" +
                        "} catch {\n" +
                        "    Write-Host $_.Exception.Message\n" +
                        "} finally {\n" +
                        "    $word.Quit()\n" +
                        "    [System.Runtime.Interopservices.Marshal]::ReleaseComObject($word) | Out-Null\n" +
                        "}\n";

                Path tempScriptPath = Files.createTempFile("convert_", ".ps1");
                File scriptFile = tempScriptPath.toFile();
                scriptFile.deleteOnExit();

                // Write script with UTF-8 BOM to properly handle Arabic paths
                try (FileOutputStream fos = new FileOutputStream(scriptFile);
                     OutputStreamWriter osw = new OutputStreamWriter(fos, StandardCharsets.UTF_8)) {
                    fos.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF}); // BOM
                    osw.write(psScript);
                }

                // Execute the script
                ProcessBuilder pb = new ProcessBuilder("powershell.exe", "-ExecutionPolicy", "Bypass", "-File", scriptFile.getAbsolutePath());
                Process process = pb.start();
                process.waitFor();

                // Wait a bit to ensure the file is completely written and released by Word
                Thread.sleep(1000);

                // Open the PDF if it was successfully created and is not empty
                if (pdfFile.exists() && pdfFile.length() > 0 && Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(pdfFile);
                } else {
                    System.err.println("Failed to generate PDF file. File might be missing or 0 bytes.");
                    // Fallback: just open the DOCX file if PDF generation failed
                    if (Desktop.isDesktopSupported()) {
                        Desktop.getDesktop().open(docxFile);
                    }
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }
}
