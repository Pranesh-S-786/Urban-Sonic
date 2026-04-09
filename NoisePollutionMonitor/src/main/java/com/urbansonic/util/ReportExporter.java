package com.urbansonic.util;

import com.urbansonic.model.NoiseReport;

import java.io.*;
import java.time.format.DateTimeFormatter;

/**
 * ReportExporter Utility
 * Exports a NoiseReport to a formatted text file on disk.
 */
public class ReportExporter {

    /**
     * Writes the report to the specified file path.
     *
     * @param report   The NoiseReport to export.
     * @param filePath Destination file path (e.g. "C:/reports/report.txt").
     * @throws IOException if writing fails.
     */
    public static void exportToText(NoiseReport report, String filePath) throws IOException {
        File file = new File(filePath);
        file.getParentFile().mkdirs();

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write(report.getFormattedReport());
        }
    }

    /**
     * Returns a suggested default filename for the report.
     */
    public static String suggestedFileName(NoiseReport report) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
        return "NoiseReport_" + report.getGeneratedAt().format(fmt) + ".txt";
    }
}
