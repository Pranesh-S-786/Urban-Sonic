# UrbanSonic — Urban Noise Pollution Monitoring System
## Java Swing Desktop Application

---

## Project Structure

```
NoisePollutionMonitor/
└── src/main/java/com/urbansonic/
    ├── Main.java                        ← Entry point
    ├── model/
    │   ├── Zone.java                    ← Zone data model (4 city zones)
    │   └── NoiseReport.java             ← City-wide report model
    ├── service/
    │   ├── AudioAnalyzer.java           ← WAV file → dB analysis engine
    │   └── LiveMicMonitor.java          ← Real-time microphone capture
    ├── ui/
    │   ├── MainWindow.java              ← Root JFrame with sidebar nav
    │   ├── AnalysisPage.java            ← Zone upload + analyze page
    │   ├── ZoneAnalysisPanel.java       ← Card UI for each zone
    │   ├── ReportPanel.java             ← Full city report display
    │   ├── LiveMonitorPanel.java        ← Real-time mic monitor page
    │   ├── DecibelMeter.java            ← Animated arc dB gauge widget
    │   └── WaveformPanel.java           ← Scrolling waveform display
    └── util/
        └── ReportExporter.java          ← Export report to .txt file
```

---

## Requirements

- **Java 11 or higher** (standard JDK — no external libraries needed)
- All audio processing uses `javax.sound.sampled` (built into JDK)
- Input audio: **WAV files** (PCM format, any sample rate)

---

## How to Build & Run

### Option 1 — Command Line

```bash
# Step 1: Compile all Java files
mkdir -p out
find src -name "*.java" > sources.txt
javac -d out @sources.txt

# Step 2: Run
java -cp out com.urbansonic.Main
```

### Option 2 — IntelliJ IDEA
1. Open project folder in IntelliJ
2. Mark `src/main/java` as Sources Root
3. Run `com.urbansonic.Main`

### Option 3 — Eclipse
1. File → New Java Project → point to this folder
2. Set source folder to `src/main/java`
3. Run `Main.java`

---

## Features

### Page 1 — Zone Analysis
- 4 city zones: Industrial, Residential, Commercial, Greenway
- Upload a WAV audio file for each zone
- Click **Analyze** — processes audio and shows Avg/Peak dB
- Color-coded pollution level badge per zone (Safe / Moderate / High / Critical)
- Click **Generate City Report** to proceed

### Page 2 — City Report
- City-wide average dB and status
- Most/least affected zone
- Per-zone visual cards with dB progress bars
- Specific actionable recommendations per zone
- **Export Report** saves a formatted .txt report to disk

### Page 3 — Live Monitor
- Click **Start Monitoring** to open microphone
- Animated arc gauge shows live dB SPL
- Scrolling real-time waveform
- Live stats: current, average, peak, minimum dB
- Color-coded level badge updates in real time
- Context-aware recommendations update live

---

## Decibel Scale Reference

| Level    | dB Range   | Color    | Meaning                       |
|----------|------------|----------|-------------------------------|
| SAFE     | < 55 dB    | Green    | Within WHO safe limits        |
| MODERATE | 55–69 dB   | Yellow   | Monitor; some concern         |
| HIGH     | 70–84 dB   | Orange   | Action recommended            |
| CRITICAL | ≥ 85 dB    | Red      | Immediate intervention needed |

---

## Audio File Tips

- Use **WAV** format (PCM signed, 16-bit recommended)
- Any sample rate works (44100 Hz / 48000 Hz common)
- You can convert MP3 → WAV using Audacity (free) or:
  ```bash
  ffmpeg -i input.mp3 output.wav
  ```
- For simulation, record different environments:
  - High traffic road recording → Zone A (Industrial)
  - Quiet neighbourhood → Zone D (Greenway)
  - Market/mall ambience → Zone C (Commercial)
  - Suburb recording → Zone B (Residential)
