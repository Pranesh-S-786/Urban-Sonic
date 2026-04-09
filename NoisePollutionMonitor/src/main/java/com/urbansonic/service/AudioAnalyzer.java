package com.urbansonic.service;

import com.urbansonic.model.Zone;
import com.urbansonic.model.Zone.PollutionLevel;

import javax.sound.sampled.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class AudioAnalyzer {

    public static final double SAFE_THRESHOLD     = 55.0;
    public static final double MODERATE_THRESHOLD = 70.0;
    public static final double HIGH_THRESHOLD     = 85.0;

    private static final int WINDOW_SAMPLES = 4096;

    public void analyze(Zone zone) throws Exception {
        File audioFile = new File(zone.getAudioFilePath());

        AudioInputStream ais = AudioSystem.getAudioInputStream(audioFile);
        AudioFormat format = ais.getFormat();

        AudioFormat targetFormat = new AudioFormat(
            AudioFormat.Encoding.PCM_SIGNED,
            format.getSampleRate(),
            16,
            format.getChannels(),
            format.getChannels() * 2,
            format.getSampleRate(),
            false
        );

        if (!format.matches(targetFormat)) {
            ais = AudioSystem.getAudioInputStream(targetFormat, ais);
            format = targetFormat;
        }

        int channels      = format.getChannels();
        int bytesPerSample = format.getSampleSizeInBits() / 8;
        int frameSize     = format.getFrameSize();
        int windowBytes   = WINDOW_SAMPLES * frameSize;

        byte[] buffer = new byte[windowBytes];
        List<Double> dbValues = new ArrayList<>();

        int bytesRead;
        while ((bytesRead = ais.read(buffer)) > 0) {
            double rms = computeRMS(buffer, bytesRead, bytesPerSample, channels);
            double db  = rmsToDecibels(rms);
            if (db > 0) dbValues.add(db);
        }
        ais.close();

        if (dbValues.isEmpty())
            throw new IllegalArgumentException("Audio file contains no usable audio data.");

        double[] history = dbValues.stream().mapToDouble(Double::doubleValue).toArray();
        double avg  = dbValues.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double peak = 0;
        int    peakIdx = 0;
        for (int i = 0; i < history.length; i++) {
            if (history[i] > peak) { peak = history[i]; peakIdx = i; }
        }
        double min = dbValues.stream().mapToDouble(Double::doubleValue).min().orElse(0);

        zone.setDecibelHistory(history);
        zone.setAverageDecibels(avg);
        zone.setPeakDecibels(peak);
        zone.setMinDecibels(min);
        zone.setPeakWindowIndex(peakIdx);
        // Convert window index to human-readable time label
        double secs = peakIdx * (WINDOW_SAMPLES / (double) format.getSampleRate());
        int mins = (int)(secs / 60), s = (int)(secs % 60);
        zone.setPeakTimeLabel(String.format("%d:%02d into recording", mins, s));
        zone.setPollutionLevel(classifyLevel(avg));
        zone.setRecommendation(buildRecommendation(zone));
        zone.setAnalyzed(true);
    }

    /** Returns duration of audio file in seconds using window count. */
    public static double windowsToDuration(int windowCount, float sampleRate) {
        return windowCount * WINDOW_SAMPLES / (double) sampleRate;
    }

    private double computeRMS(byte[] buffer, int length, int bytesPerSample, int channels) {
        int sampleCount = length / (bytesPerSample * channels);
        double sumOfSquares = 0;
        for (int i = 0; i < sampleCount; i++) {
            double sampleSum = 0;
            for (int ch = 0; ch < channels; ch++) {
                int byteIndex = (i * channels + ch) * bytesPerSample;
                int sample = (buffer[byteIndex + 1] << 8) | (buffer[byteIndex] & 0xFF);
                sampleSum += sample;
            }
            double avg = sampleSum / channels;
            sumOfSquares += avg * avg;
        }
        return sampleCount > 0 ? Math.sqrt(sumOfSquares / sampleCount) : 0;
    }

    private double rmsToDecibels(double rms) {
        if (rms <= 0) return 0;
        double normalized = rms / 32768.0;
        double dbFS = 20.0 * Math.log10(normalized);
        return 94.0 + dbFS;
    }

    public static PollutionLevel classifyLevel(double averageDb) {
        if (averageDb < SAFE_THRESHOLD)     return PollutionLevel.SAFE;
        if (averageDb < MODERATE_THRESHOLD) return PollutionLevel.MODERATE;
        if (averageDb < HIGH_THRESHOLD)     return PollutionLevel.HIGH;
        return PollutionLevel.CRITICAL;
    }

    private String buildRecommendation(Zone zone) {
        switch (zone.getPollutionLevel()) {
            case SAFE:     return "Noise levels are within WHO safe limits. Maintain green spaces and enforce existing regulations.";
            case MODERATE: return "Noise approaching concern levels. Introduce traffic calming, plant sound-buffering vegetation, and schedule regular monitoring.";
            case HIGH:     return "High noise pollution detected. Enforce strict vehicle horn bans, install acoustic barriers near schools/hospitals, and conduct community awareness.";
            case CRITICAL: return "CRITICAL: Immediate intervention required. Restrict heavy vehicle movement, mandate earplugs for outdoor workers, and initiate emergency noise barrier installation.";
            default:       return "Insufficient data to provide recommendation.";
        }
    }
}
