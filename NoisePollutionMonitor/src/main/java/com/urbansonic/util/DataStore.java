package com.urbansonic.util;

import com.urbansonic.model.NoiseReport;
import com.urbansonic.model.Zone;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public class DataStore {

    private static DataStore instance;
    private DataStore() {}

    public static DataStore get() {
        if (instance == null) instance = new DataStore();
        return instance;
    }

    // ── Write ──

    public void saveReport(LocalDate date, NoiseReport report) {
        try (Connection conn = DBConnection.get()) {
            // Upsert into noise_reports
            String sql = "INSERT INTO noise_reports (report_date, report_id, city_avg_db, city_status, generated_at) " +
                         "VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE " +
                         "report_id=VALUES(report_id), city_avg_db=VALUES(city_avg_db), " +
                         "city_status=VALUES(city_status), generated_at=VALUES(generated_at)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setDate(1, Date.valueOf(date));
                ps.setString(2, report.getReportId());
                ps.setDouble(3, report.getCityAverageDecibels());
                ps.setString(4, report.getOverallCityStatus());
                ps.setTimestamp(5, Timestamp.valueOf(report.getGeneratedAt()));
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void saveZones(LocalDate date, List<Zone> zones) {
        try (Connection conn = DBConnection.get()) {
            // Delete old zone rows for this date first
            try (PreparedStatement del = conn.prepareStatement(
                    "DELETE FROM zone_reports WHERE report_date = ?")) {
                del.setDate(1, Date.valueOf(date));
                del.executeUpdate();
            }
            String sql = "INSERT INTO zone_reports (report_date, zone_id, zone_name, avg_db, peak_db, min_db, " +
                         "pollution_level, recommendation, peak_time_label) VALUES (?,?,?,?,?,?,?,?,?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (Zone z : zones) {
                    ps.setDate(1, Date.valueOf(date));
                    ps.setString(2, z.getZoneId());
                    ps.setString(3, z.getZoneName());
                    ps.setDouble(4, z.getAverageDecibels());
                    ps.setDouble(5, z.getPeakDecibels());
                    ps.setDouble(6, z.getMinDecibels());
                    ps.setString(7, z.getPollutionLevel() != null ? z.getPollutionLevel().name() : "SAFE");
                    ps.setString(8, z.getRecommendation());
                    ps.setString(9, z.getPeakTimeLabel());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ── Read ──

    public NoiseReport getReport(LocalDate date) {
        List<Zone> zones = getZones(date);
        if (zones.isEmpty()) return null;
        try (Connection conn = DBConnection.get();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT * FROM noise_reports WHERE report_date = ?")) {
            ps.setDate(1, Date.valueOf(date));
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                NoiseReport report = new NoiseReport(zones);
                report.setReportDate(date);
                return report;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<Zone> getZones(LocalDate date) {
        List<Zone> zones = new ArrayList<>();
        try (Connection conn = DBConnection.get();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT * FROM zone_reports WHERE report_date = ? ORDER BY zone_id")) {
            ps.setDate(1, Date.valueOf(date));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Zone z = new Zone(rs.getString("zone_id"), rs.getString("zone_name"));
                z.setAverageDecibels(rs.getDouble("avg_db"));
                z.setPeakDecibels(rs.getDouble("peak_db"));
                z.setMinDecibels(rs.getDouble("min_db"));
                z.setPollutionLevel(Zone.PollutionLevel.valueOf(rs.getString("pollution_level")));
                z.setRecommendation(rs.getString("recommendation"));
                z.setPeakTimeLabel(rs.getString("peak_time_label"));
                z.setAnalyzed(true);
                z.setAnalysisDate(date);
                zones.add(z);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return zones;
    }

    public List<LocalDate> getReportDates() {
        List<LocalDate> dates = new ArrayList<>();
        try (Connection conn = DBConnection.get();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT report_date FROM noise_reports ORDER BY report_date ASC")) {
            while (rs.next()) dates.add(rs.getDate("report_date").toLocalDate());
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return dates;
    }

    public boolean hasAnyReports() {
        try (Connection conn = DBConnection.get();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM noise_reports")) {
            if (rs.next()) return rs.getInt(1) > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<NoiseReport> getReportsInRange(LocalDate from, LocalDate to) {
    List<NoiseReport> result = new ArrayList<>();
    List<LocalDate> dates = new ArrayList<>();

    // First collect all dates into a list
    try (Connection conn = DBConnection.get();
         PreparedStatement ps = conn.prepareStatement(
                 "SELECT report_date FROM noise_reports WHERE report_date BETWEEN ? AND ? ORDER BY report_date")) {
        ps.setDate(1, Date.valueOf(from));
        ps.setDate(2, Date.valueOf(to));
        ResultSet rs = ps.executeQuery();
        while (rs.next()) {
            dates.add(rs.getDate("report_date").toLocalDate());
        }
    } catch (SQLException e) {
        e.printStackTrace();
    }

    // Then fetch each report separately (outside the ResultSet loop)
    for (LocalDate d : dates) {
        NoiseReport r = getReport(d);
        if (r != null) result.add(r);
    }
    return result;
}

    public List<NoiseReport> getWeekReports(LocalDate anyDay) {
        LocalDate monday = anyDay.with(DayOfWeek.MONDAY);
        return getReportsInRange(monday, monday.plusDays(6));
    }

    public List<NoiseReport> getMonthReports(int year, int month) {
        LocalDate first = LocalDate.of(year, month, 1);
        return getReportsInRange(first, first.withDayOfMonth(first.lengthOfMonth()));
    }
}