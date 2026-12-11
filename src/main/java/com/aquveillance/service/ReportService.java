package com.aquveillance.service;

import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.LakeStatus;
import com.aquveillance.model.QualityGrade;
import com.aquveillance.model.Reading;
import com.aquveillance.util.TextUtil;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** File handling: CSV export/import with buffered byte streams and a plain-text summary report. */
public class ReportService {
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    public static class ImportResult {
        public final int imported;
        public final List<String> errors;
        public ImportResult(int imported, List<String> errors) { this.imported = imported; this.errors = errors; }
    }

    public void exportLakeRanking(File file, List<LakeStatus> statuses) throws IOException {
        StringBuilder sb = new StringBuilder("rank,lake,zone,type,wqi,grade,last_reading\n");
        int rank = 1;
        for (LakeStatus s : statuses) {
            sb.append(rank++).append(',')
              .append(TextUtil.csvEscape(s.getLake().getName())).append(',')
              .append(TextUtil.csvEscape(s.getLake().getZone())).append(',')
              .append(s.getLake().getBodyType()).append(',')
              .append(s.isMonitored() ? s.getWqi() : "").append(',')
              .append(s.isMonitored() ? s.getGrade().getLabel() : "Not monitored").append(',')
              .append(s.isMonitored() ? s.getLastReading() : "").append('\n');
        }
        write(file, sb.toString());
    }

    public void exportReadings(File file, List<Reading> readings) throws IOException {
        StringBuilder sb = new StringBuilder("station_id,ph,dissolved_oxygen,bod,turbidity,tds,recorded_at,lake,station,wqi,grade\n");
        for (Reading r : readings) {
            sb.append(r.getStationId()).append(',').append(r.getPh()).append(',').append(r.getDissolvedOxygen()).append(',')
              .append(r.getBod()).append(',').append(r.getTurbidity()).append(',').append(r.getTds()).append(',')
              .append(r.getRecordedAt()).append(',').append(TextUtil.csvEscape(r.getLakeName())).append(',')
              .append(TextUtil.csvEscape(r.getStationName())).append(',').append(r.getWqi()).append(',')
              .append(r.getGrade()).append('\n');
        }
        write(file, sb.toString());
    }

    /** Reads lines of "station_id,ph,do,bod,turbidity,tds[,timestamp]" and saves each valid one. */
    public ImportResult importReadings(File file, ReadingService service) throws IOException {
        List<String> errors = new ArrayList<>();
        int imported = 0;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                new BufferedInputStream(new FileInputStream(file)), StandardCharsets.UTF_8))) {
            String line;
            int lineNo = 0;
            while ((line = in.readLine()) != null) {
                lineNo++;
                if (line.trim().isEmpty() || line.toLowerCase().startsWith("station_id")) continue;   // blank / header
                try {
                    service.addReading(line);
                    imported++;
                } catch (AquveillanceException e) {
                    errors.add("Line " + lineNo + ": " + e.getMessage());
                }
            }
        }
        return new ImportResult(imported, errors);
    }

    public String buildTextReport(List<LakeStatus> statuses, Map<QualityGrade, Integer> distribution,
                                  double averageWqi, int openIncidents, int totalReadings) {
        RecommendationEngine engine = new RecommendationEngine();
        StringBuilder sb = new StringBuilder();
        sb.append("AQUVEILLANCE - LAKE WATER QUALITY REPORT\n");
        sb.append("Generated: ").append(LocalDateTime.now().format(STAMP)).append("\n");
        sb.append("=".repeat(60)).append("\n");
        sb.append(String.format("Lakes: %d | Readings stored: %d | Open incidents: %d | Average WQI: %.1f%n",
                statuses.size(), totalReadings, openIncidents, averageWqi));
        sb.append(QualityCalculator.describeScale()).append("\n\n");

        sb.append("Grade distribution\n");
        for (Map.Entry<QualityGrade, Integer> e : distribution.entrySet()) {
            sb.append(String.format("  %-10s %d%n", e.getKey().getLabel(), e.getValue()));
        }

        sb.append("\nLake ranking (worst first)\n");
        int rank = 1;
        for (LakeStatus s : statuses) {
            if (!s.isMonitored()) {
                sb.append(String.format("%2d. %-22s not monitored yet%n", rank++, s.getLake().getName()));
                continue;
            }
            sb.append(String.format("%2d. %-22s WQI %6.1f  %s%n", rank++, s.getLake().getName(), s.getWqi(), s.getGrade()));
            List<String> advice = engine.recommend(s.getLatest());
            sb.append("      -> ").append(advice.get(0)).append("\n");
        }
        return sb.toString();
    }

    public void saveText(File file, String text) throws IOException {
        write(file, text);
    }

    private void write(File file, String content) throws IOException {
        try (OutputStream out = new BufferedOutputStream(new FileOutputStream(file))) {
            out.write(content.getBytes(StandardCharsets.UTF_8));
        }
    }
}
