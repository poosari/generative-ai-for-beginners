package com.example.stockpicker.util;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public class OutputWriter {

    public static void writeCsv(String outputDir, LocalDate date, List<String> symbols, double[] weights, Map<String, Map<String, Object>> metrics) throws IOException {
        Files.createDirectories(Path.of(outputDir));
        File file = Path.of(outputDir, "stock_picker_" + date + ".csv").toFile();
        try (FileWriter fw = new FileWriter(file);
             CSVPrinter printer = new CSVPrinter(fw, CSVFormat.DEFAULT.withHeader("Symbol", "Weight", "Momentum6m", "VolAnn", "ADTV", "EarningsGrowth"))) {
            for (int i = 0; i < symbols.size(); i++) {
                String s = symbols.get(i);
                Map<String, Object> m = metrics.getOrDefault(s, Map.of());
                printer.printRecord(s, weights[i], m.getOrDefault("momentum6m", ""), m.getOrDefault("volAnn", ""), m.getOrDefault("adtv", ""), m.getOrDefault("earningsGrowth", ""));
            }
        }
    }

    public static void writeExcel(String outputDir, LocalDate date, List<String> symbols, double[] weights, Map<String, Map<String, Object>> metrics) throws IOException {
        Files.createDirectories(Path.of(outputDir));
        File file = Path.of(outputDir, "stock_picker_" + date + ".xlsx").toFile();
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("Portfolio");
            Row header = sheet.createRow(0);
            String[] cols = {"Symbol", "Weight", "Momentum6m", "VolAnn", "ADTV", "EarningsGrowth"};
            for (int i = 0; i < cols.length; i++) {
                header.createCell(i).setCellValue(cols[i]);
            }
            for (int i = 0; i < symbols.size(); i++) {
                Row row = sheet.createRow(i + 1);
                String s = symbols.get(i);
                Map<String, Object> m = metrics.getOrDefault(s, Map.of());
                row.createCell(0).setCellValue(s);
                row.createCell(1).setCellValue(weights[i]);
                row.createCell(2).setCellValue(asDouble(m.get("momentum6m")));
                row.createCell(3).setCellValue(asDouble(m.get("volAnn")));
                row.createCell(4).setCellValue(asDouble(m.get("adtv")));
                row.createCell(5).setCellValue(asDouble(m.get("earningsGrowth")));
            }
            for (int i = 0; i < cols.length; i++) sheet.autoSizeColumn(i);
            try (FileOutputStream fos = new FileOutputStream(file)) {
                wb.write(fos);
            }
        }
    }

    private static double asDouble(Object o) {
        if (o == null) return 0.0;
        if (o instanceof Number n) return n.doubleValue();
        try { return Double.parseDouble(o.toString()); } catch (Exception e) { return 0.0; }
    }
}