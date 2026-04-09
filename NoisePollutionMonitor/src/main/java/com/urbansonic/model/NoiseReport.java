package com.urbansonic.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Holds the complete noise pollution report for the city.
 * Now includes reportDate for day-wise grouping.
 */
public class NoiseReport {

    private final String reportId;
    private final LocalDateTime generatedAt;
    private final List<Zone> zones;
    private double cityAverageDecibels;
    private Zone worstZone;
    private Zone bestZone;
    private String overallCityStatus;
    private final List<String> recommendations;
    private LocalDate reportDate;   // NEW

    public NoiseReport(List<Zone> zones) {
        this.reportId       = "RPT-" + System.currentTimeMillis();
        this.generatedAt    = LocalDateTime.now();
        this.reportDate     = LocalDate.now();
        this.zones          = new ArrayList<>(zones);
        this.recommendations = new ArrayList<>();
        computeCityStats();
    }

    private void computeCityStats() {
        if (zones.isEmpty()) return;
        double totalDb = 0;
        double worstDb = Double.MIN_VALUE;
        double bestDb  = Double.MAX_VALUE;

        for (Zone z : zones) {
            if (!z.isAnalyzed()) continue;
            totalDb += z.getAverageDecibels();
            if (z.getAverageDecibels() > worstDb) { worstDb = z.getAverageDecibels(); worstZone = z; }
            if (z.getAverageDecibels() < bestDb)  { bestDb  = z.getAverageDecibels(); bestZone  = z; }
        }

        long cnt = zones.stream().filter(Zone::isAnalyzed).count();
        if (cnt > 0) cityAverageDecibels = totalDb / cnt;

        if      (cityAverageDecibels < 55) overallCityStatus = "ACCEPTABLE";
        else if (cityAverageDecibels < 70) overallCityStatus = "MODERATE CONCERN";
        else if (cityAverageDecibels < 85) overallCityStatus = "HIGH CONCERN";
        else                               overallCityStatus = "CRITICAL - IMMEDIATE ACTION REQUIRED";

        buildRecommendations();
    }

    private void buildRecommendations() {
        recommendations.clear();
        for (Zone z : zones) {
            if (!z.isAnalyzed()) continue;
            switch (z.getPollutionLevel()) {
                case CRITICAL: recommendations.add("[!!] " + z.getZoneName() + ": Deploy emergency noise barriers and restrict heavy vehicles."); break;
                case HIGH:     recommendations.add("[^^] " + z.getZoneName() + ": Install sound-absorbing panels; enforce nighttime noise limits."); break;
                case MODERATE: recommendations.add("[--] " + z.getZoneName() + ": Monitor regularly; consider green buffer zones."); break;
                case SAFE:     recommendations.add("[OK] " + z.getZoneName() + ": Noise levels within safe limits. Maintain current conditions."); break;
            }
        }
    }

    public String getFormattedReport() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM yyyy  HH:mm:ss");
        DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("dd MMM yyyy");
        StringBuilder sb = new StringBuilder();
        sb.append("==========================================================\n");
        sb.append("        URBAN NOISE POLLUTION MONITORING REPORT\n");
        sb.append("==========================================================\n");
        sb.append("  Report ID   : ").append(reportId).append("\n");
        sb.append("  Generated   : ").append(generatedAt.format(fmt)).append("\n");
        sb.append("  Report Date : ").append(reportDate != null ? reportDate.format(dateFmt) : "—").append("\n");
        sb.append("  City Average: ").append(String.format("%.1f dB", cityAverageDecibels)).append("\n");
        sb.append("  City Status : ").append(overallCityStatus).append("\n");
        sb.append("----------------------------------------------------------\n");
        sb.append("  ZONE-BY-ZONE ANALYSIS\n");
        sb.append("----------------------------------------------------------\n");
        for (Zone z : zones) {
            if (!z.isAnalyzed()) continue;
            sb.append(String.format("  %-20s | Avg: %5.1f dB | Peak: %5.1f dB | %s\n",
                z.getZoneName(), z.getAverageDecibels(), z.getPeakDecibels(), z.getPollutionLevel().getLabel()));
        }
        sb.append("----------------------------------------------------------\n");
        if (worstZone != null) sb.append("  Most Affected : ").append(worstZone.getZoneName()).append("\n");
        if (bestZone  != null) sb.append("  Least Affected: ").append(bestZone.getZoneName()).append("\n");
        sb.append("----------------------------------------------------------\n");
        sb.append("  RECOMMENDATIONS\n");
        sb.append("----------------------------------------------------------\n");
        for (String rec : recommendations) sb.append("  ").append(rec).append("\n");
        sb.append("==========================================================\n");
        return sb.toString();
    }

    // Getters
    public String        getReportId()              { return reportId; }
    public LocalDateTime getGeneratedAt()           { return generatedAt; }
    public List<Zone>    getZones()                 { return zones; }
    public double        getCityAverageDecibels()   { return cityAverageDecibels; }
    public Zone          getWorstZone()             { return worstZone; }
    public Zone          getBestZone()              { return bestZone; }
    public String        getOverallCityStatus()     { return overallCityStatus; }
    public List<String>  getRecommendations()       { return recommendations; }
    public LocalDate     getReportDate()            { return reportDate; }
    public void          setReportDate(LocalDate d) { this.reportDate = d; }
}
