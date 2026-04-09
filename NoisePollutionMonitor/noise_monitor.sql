CREATE DATABASE IF NOT EXISTS noise_monitor;
USE noise_monitor;

CREATE TABLE IF NOT EXISTS noise_reports (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    report_date   DATE NOT NULL,
    report_id     VARCHAR(50),
    city_avg_db   DOUBLE,
    city_status   VARCHAR(100),
    generated_at  DATETIME,
    UNIQUE KEY uq_date (report_date)
);

CREATE TABLE IF NOT EXISTS zone_reports (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    report_date     DATE NOT NULL,
    zone_id         VARCHAR(10),
    zone_name       VARCHAR(100),
    avg_db          DOUBLE,
    peak_db         DOUBLE,
    min_db          DOUBLE,
    pollution_level VARCHAR(20),
    recommendation  TEXT,
    peak_time_label VARCHAR(50)
);