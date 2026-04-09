package com.urbansonic.service;

import com.urbansonic.model.Zone.PollutionLevel;

import javax.sound.sampled.*;
import java.util.function.Consumer;

/**
 * LiveMicMonitor Service
 *
 * Captures audio from the system's default microphone in real time,
 * computes decibel levels per window, and pushes values to a callback
 * consumer (the UI panel) on a background thread.
 *
 * Usage:
 *   LiveMicMonitor monitor = new LiveMicMonitor(db -> updateUI(db));
 *   monitor.start();
 *   ...
 *   monitor.stop();
 */
public class LiveMicMonitor {

    private static final int SAMPLE_RATE  = 44100;
    private static final int SAMPLE_BITS  = 16;
    private static final int CHANNELS     = 1;
    private static final int WINDOW_MS    = 100;   // Refresh every 100 ms
    private static final int BUFFER_BYTES = (SAMPLE_RATE * SAMPLE_BITS / 8 * CHANNELS * WINDOW_MS) / 1000;

    private final Consumer<Double> decibelCallback;
    private TargetDataLine micLine;
    private Thread captureThread;
    private volatile boolean running;

    public LiveMicMonitor(Consumer<Double> decibelCallback) {
        this.decibelCallback = decibelCallback;
    }

    /**
     * Opens the default microphone and begins streaming dB values.
     * Throws LineUnavailableException if no microphone is accessible.
     */
    public void start() throws LineUnavailableException {
        AudioFormat format = new AudioFormat(
            AudioFormat.Encoding.PCM_SIGNED,
            SAMPLE_RATE,
            SAMPLE_BITS,
            CHANNELS,
            CHANNELS * (SAMPLE_BITS / 8),
            SAMPLE_RATE,
            false
        );

        DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
        if (!AudioSystem.isLineSupported(info)) {
            throw new LineUnavailableException("Microphone not supported on this system.");
        }

        micLine = (TargetDataLine) AudioSystem.getLine(info);
        micLine.open(format, BUFFER_BYTES * 4);
        micLine.start();
        running = true;

        captureThread = new Thread(this::captureLoop, "MicCaptureThread");
        captureThread.setDaemon(true);
        captureThread.start();
    }

    /**
     * Stops microphone capture and releases hardware resources.
     */
    public void stop() {
        running = false;
        if (micLine != null) {
            micLine.stop();
            micLine.close();
        }
        if (captureThread != null) {
            captureThread.interrupt();
        }
    }

    /**
     * Main capture loop: reads windows of audio and fires the callback.
     */
    private void captureLoop() {
        byte[] buffer = new byte[BUFFER_BYTES];
        while (running) {
            int bytesRead = micLine.read(buffer, 0, buffer.length);
            if (bytesRead > 0) {
                double rms = computeRMS(buffer, bytesRead);
                double db  = rmsToDecibels(rms);
                decibelCallback.accept(db);
            }
        }
    }

    private double computeRMS(byte[] buffer, int length) {
        int sampleCount = length / 2;
        double sumOfSquares = 0;
        for (int i = 0; i < sampleCount; i++) {
            int sample = (buffer[i * 2 + 1] << 8) | (buffer[i * 2] & 0xFF);
            sumOfSquares += (double) sample * sample;
        }
        return sampleCount > 0 ? Math.sqrt(sumOfSquares / sampleCount) : 0;
    }

    private double rmsToDecibels(double rms) {
        if (rms <= 0) return 0;
        double normalized = rms / 32768.0;
        double dbFS = 20.0 * Math.log10(normalized);
        return Math.max(0, 94.0 + dbFS);
    }

    public boolean isRunning() { return running; }
}
