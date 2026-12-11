package com.aquveillance.service;

import com.aquveillance.dao.IncidentDao;
import com.aquveillance.dao.ReadingDao;
import com.aquveillance.dao.StationDao;
import com.aquveillance.exceptions.DataAccessException;
import com.aquveillance.exceptions.InvalidReadingException;
import com.aquveillance.model.Incident;
import com.aquveillance.model.IncidentType;
import com.aquveillance.model.QualityGrade;
import com.aquveillance.model.Reading;
import com.aquveillance.model.Severity;
import com.aquveillance.model.Station;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

/** Validates a reading, calculates its WQI and grade, and stores it through JDBC. */
public class ReadingService {
    private static final Object INCIDENT_LOCK = new Object();
    private static int processed = 0;        // shared by every simulator thread
    private static int autoIncidents = 0;    // incidents raised automatically for Critical readings

    private final ReadingDao readingDao;
    private final QualityCalculator calculator;
    private final StationDao stationDao;     // may be null (tests): auto-incidents are then skipped
    private final IncidentDao incidentDao;

    public ReadingService(ReadingDao readingDao, QualityCalculator calculator, StationDao stationDao,
                          IncidentDao incidentDao) {
        this.readingDao = readingDao;
        this.calculator = calculator;
        this.stationDao = stationDao;
        this.incidentDao = incidentDao;
    }

    /** Manual entry from the form. */
    public Reading addReading(int stationId, double ph, double dissolvedOxygen, double bod,
                              double turbidity, double tds) throws InvalidReadingException, DataAccessException {
        return addReading(new Reading(stationId, ph, dissolvedOxygen, bod, turbidity, tds));
    }

    /** Core method used by every other overload. */
    public Reading addReading(Reading reading) throws InvalidReadingException, DataAccessException {
        reading.validate();
        double wqi = calculator.calculateWqi(reading.toParameters());
        reading.setWqi(wqi);
        reading.setGrade(calculator.gradeFor(wqi));
        readingDao.add(reading);
        incrementProcessed();
        raiseIncidentIfCritical(reading);
        return reading;
    }

    /**
     * A Critical reading automatically opens a "Poor Water Quality" incident for that lake, unless one is
     * already open. The check-and-insert is synchronized so two sensor threads cannot create duplicates.
     */
    private void raiseIncidentIfCritical(Reading reading) {
        if (reading.getGrade() != QualityGrade.CRITICAL || stationDao == null || incidentDao == null) return;
        try {
            Station station = stationDao.findById(reading.getStationId()).orElse(null);
            if (station == null) return;
            synchronized (INCIDENT_LOCK) {
                if (!incidentDao.existsOpen(station.getLakeId(), IncidentType.POOR_WATER_QUALITY)) {
                    incidentDao.add(new Incident(station.getLakeId(), IncidentType.POOR_WATER_QUALITY, Severity.HIGH,
                            String.format("Auto-raised: WQI %.1f (Critical) at station '%s'.",
                                    reading.getWqi(), station.getName())));
                    autoIncidents++;
                }
            }
        } catch (DataAccessException e) {
            // the reading itself is already saved; failing to raise the incident must not undo that
            System.err.println("Could not auto-raise incident: " + e.getMessage());
        }
    }

    /** CSV line: station_id,ph,dissolved_oxygen,bod,turbidity,tds[,yyyy-MM-ddTHH:mm:ss] */
    public Reading addReading(String csvLine) throws InvalidReadingException, DataAccessException {
        if (csvLine == null || csvLine.trim().isEmpty()) {
            throw new InvalidReadingException("Empty line");
        }
        String[] f = csvLine.split(",");
        if (f.length < 6) {
            throw new InvalidReadingException("Expected 6 values (station_id,ph,do,bod,turbidity,tds) but found " + f.length);
        }
        try {
            int stationId = Integer.parseInt(f[0].trim());
            double ph = Double.parseDouble(f[1].trim());
            double dO = Double.parseDouble(f[2].trim());
            double bod = Double.parseDouble(f[3].trim());
            double turb = Double.parseDouble(f[4].trim());
            double tds = Double.parseDouble(f[5].trim());
            LocalDateTime when = f.length > 6 ? LocalDateTime.parse(f[6].trim()) : LocalDateTime.now();
            return addReading(new Reading(stationId, when, ph, dO, bod, turb, tds));
        } catch (NumberFormatException | DateTimeParseException e) {
            throw new InvalidReadingException("Could not read numbers/date in: " + csvLine, e);
        }
    }

    private static synchronized void incrementProcessed() { processed++; }
    public static synchronized int getProcessedCount() { return processed; }
    public static int getAutoIncidentCount() { synchronized (INCIDENT_LOCK) { return autoIncidents; } }
}
