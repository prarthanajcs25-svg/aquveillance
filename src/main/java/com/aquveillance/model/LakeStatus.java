package com.aquveillance.model;

import java.time.LocalDateTime;

/** A lake together with its most recent reading (latest is null if it was never sampled). */
public class LakeStatus {
    private final WaterBody lake;
    private final Reading latest;

    public LakeStatus(WaterBody lake, Reading latest) {
        this.lake = lake;
        this.latest = latest;
    }
    public WaterBody getLake() { return lake; }
    public Reading getLatest() { return latest; }
    public boolean isMonitored() { return latest != null; }
    public Double getWqi() { return latest == null ? null : latest.getWqi(); }
    public QualityGrade getGrade() { return latest == null ? null : latest.getGrade(); }
    public LocalDateTime getLastReading() { return latest == null ? null : latest.getRecordedAt(); }
}
