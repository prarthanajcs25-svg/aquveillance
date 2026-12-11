package com.aquveillance.model;

import com.aquveillance.exceptions.InvalidReadingException;
import com.aquveillance.util.Thresholds;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One set of water-quality measurements taken at a station. */
public class Reading implements Alertable {
    private int id;
    private int stationId;
    private LocalDateTime recordedAt;
    private final double ph;
    private final double dissolvedOxygen;
    private final double bod;
    private final double turbidity;
    private final double tds;
    private double wqi;
    private QualityGrade grade;

    // filled by joined queries (display only)
    private int lakeId;
    private String lakeName;
    private String stationName;

    /** New reading, timestamped now; the WQI is calculated later by the service. */
    public Reading(int stationId, double ph, double dissolvedOxygen, double bod, double turbidity, double tds) {
        this(0, stationId, LocalDateTime.now(), ph, dissolvedOxygen, bod, turbidity, tds, 0, null);
    }

    public Reading(int stationId, LocalDateTime when, double ph, double dissolvedOxygen, double bod,
                   double turbidity, double tds) {
        this(0, stationId, when, ph, dissolvedOxygen, bod, turbidity, tds, 0, null);
    }

    public Reading(int id, int stationId, LocalDateTime recordedAt, double ph, double dissolvedOxygen, double bod,
                   double turbidity, double tds, double wqi, QualityGrade grade) {
        this.id = id;
        this.stationId = stationId;
        this.recordedAt = recordedAt;
        this.ph = ph;
        this.dissolvedOxygen = dissolvedOxygen;
        this.bod = bod;
        this.turbidity = turbidity;
        this.tds = tds;
        this.wqi = wqi;
        this.grade = grade;
    }

    public void validate() throws InvalidReadingException {
        check("pH", ph, Thresholds.PH_RANGE_MIN, Thresholds.PH_RANGE_MAX);
        check("Dissolved oxygen", dissolvedOxygen, 0, Thresholds.DO_RANGE_MAX);
        check("BOD", bod, 0, Thresholds.BOD_RANGE_MAX);
        check("Turbidity", turbidity, 0, Thresholds.TURBIDITY_RANGE_MAX);
        check("TDS", tds, 0, Thresholds.TDS_RANGE_MAX);
    }

    private static void check(String name, double v, double min, double max) throws InvalidReadingException {
        if (Double.isNaN(v) || v < min || v > max) {
            throw new InvalidReadingException(name + " must be between " + min + " and " + max + " (got " + v + ")");
        }
    }

    public List<Parameter> toParameters() {
        List<Parameter> list = new ArrayList<>();
        list.add(new PHParameter(ph));
        list.add(new DissolvedOxygen(dissolvedOxygen));
        list.add(new BOD(bod));
        list.add(new Turbidity(turbidity));
        list.add(new TDS(tds));
        return list;
    }

    /** Values stored as wrapper objects (autoboxing) so they can live in a Map. */
    public Map<String, Double> asMap() {
        Map<String, Double> map = new LinkedHashMap<>();
        map.put("pH", ph);
        map.put("DO", dissolvedOxygen);
        map.put("BOD", bod);
        map.put("Turbidity", turbidity);
        map.put("TDS", tds);
        return map;
    }

    @Override
    public List<String> getAlerts() {
        List<String> alerts = new ArrayList<>();
        for (Parameter p : toParameters()) {
            if (!p.isWithinLimit()) alerts.add(p.getAlertMessage());
        }
        return alerts;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getStationId() { return stationId; }
    public LocalDateTime getRecordedAt() { return recordedAt; }
    public void setRecordedAt(LocalDateTime recordedAt) { this.recordedAt = recordedAt; }
    public double getPh() { return ph; }
    public double getDissolvedOxygen() { return dissolvedOxygen; }
    public double getBod() { return bod; }
    public double getTurbidity() { return turbidity; }
    public double getTds() { return tds; }
    public double getWqi() { return wqi; }
    public void setWqi(double wqi) { this.wqi = wqi; }
    public QualityGrade getGrade() { return grade; }
    public void setGrade(QualityGrade grade) { this.grade = grade; }
    public int getLakeId() { return lakeId; }
    public String getLakeName() { return lakeName; }
    public String getStationName() { return stationName; }
    public void setContext(int lakeId, String lakeName, String stationName) {
        this.lakeId = lakeId; this.lakeName = lakeName; this.stationName = stationName;
    }
}
