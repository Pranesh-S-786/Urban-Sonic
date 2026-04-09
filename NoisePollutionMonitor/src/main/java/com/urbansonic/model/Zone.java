package com.urbansonic.model;

import java.time.LocalDate;

public class Zone {

    public enum PollutionLevel {
        SAFE("Safe", "#00c853"),
        MODERATE("Moderate", "#ffd600"),
        HIGH("High", "#ff6d00"),
        CRITICAL("Critical", "#d50000");

        private final String label, color;
        PollutionLevel(String l, String c) { label = l; color = c; }
        public String getLabel() { return label; }
        public String getColor() { return color; }
    }

    private final String zoneId, zoneName;
    private String  audioFilePath;
    private double  averageDecibels, peakDecibels, minDecibels;
    private double[] decibelHistory;
    private PollutionLevel pollutionLevel;
    private String  recommendation;
    private String  peakTimeLabel;    // e.g. "0:12 into recording"
    private int     peakWindowIndex;  // window index where peak occurred
    private boolean analyzed;
    private LocalDate analysisDate;

    public Zone(String zoneId, String zoneName) {
        this.zoneId = zoneId; this.zoneName = zoneName; this.analyzed = false;
    }

    public String    getZoneId()          { return zoneId; }
    public String    getZoneName()        { return zoneName; }
    public String    getAudioFilePath()   { return audioFilePath; }
    public void      setAudioFilePath(String p) { audioFilePath = p; }
    public double    getAverageDecibels() { return averageDecibels; }
    public void      setAverageDecibels(double v) { averageDecibels = v; }
    public double    getPeakDecibels()    { return peakDecibels; }
    public void      setPeakDecibels(double v) { peakDecibels = v; }
    public double    getMinDecibels()     { return minDecibels; }
    public void      setMinDecibels(double v) { minDecibels = v; }
    public double[]  getDecibelHistory()  { return decibelHistory; }
    public void      setDecibelHistory(double[] h) { decibelHistory = h; }
    public PollutionLevel getPollutionLevel() { return pollutionLevel; }
    public void      setPollutionLevel(PollutionLevel l) { pollutionLevel = l; }
    public String    getRecommendation()  { return recommendation; }
    public void      setRecommendation(String r) { recommendation = r; }
    public String    getPeakTimeLabel()   { return peakTimeLabel; }
    public void      setPeakTimeLabel(String t) { peakTimeLabel = t; }
    public int       getPeakWindowIndex() { return peakWindowIndex; }
    public void      setPeakWindowIndex(int i) { peakWindowIndex = i; }
    public boolean   isAnalyzed()         { return analyzed; }
    public void      setAnalyzed(boolean v) { analyzed = v; }
    public LocalDate getAnalysisDate()    { return analysisDate; }
    public void      setAnalysisDate(LocalDate d) { analysisDate = d; }

    @Override public String toString() { return zoneName; }
}
