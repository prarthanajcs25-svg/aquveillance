package com.aquveillance.service;

import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.Reading;
import com.aquveillance.model.Station;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;

/**
 * Simulates one sensor thread per station. Demonstrates the Java thread model: thread creation,
 * priorities, isAlive(), join() and synchronized access to shared counters.
 */
public class SensorSimulator {

    /** Shared by all sensor threads, so every method is synchronized (prevents lost updates). */
    public static class Stats {
        private int readings;
        private int alerts;
        private int failures;

        public synchronized void record(boolean hadAlert) { readings++; if (hadAlert) alerts++; }
        public synchronized void recordFailure() { failures++; }
        public synchronized void reset() { readings = 0; alerts = 0; failures = 0; }
        public synchronized String summary() {
            return readings + " readings saved, " + alerts + " with alerts, " + failures + " failed";
        }
    }

    private final ReadingService service;
    private final List<StationSensor> sensors = new ArrayList<>();
    private final Stats stats = new Stats();
    private Thread coordinator;
    private volatile boolean stopRequested;

    public SensorSimulator(ReadingService service) { this.service = service; }

    public synchronized boolean isRunning() {
        return coordinator != null && coordinator.isAlive();
    }

    public int activeSensorCount() {
        int n = 0;
        synchronized (this) {
            for (StationSensor s : sensors) if (s.isAlive()) n++;
        }
        return n;
    }

    public synchronized void start(Map<Station, Double> stationFactors, int rounds, long intervalMs,
                                   Consumer<String> log, Runnable onFinish) {
        if (isRunning()) throw new IllegalStateException("A simulation is already running");
        stopRequested = false;
        stats.reset();
        sensors.clear();

        int index = 0;
        for (Map.Entry<Station, Double> e : stationFactors.entrySet()) {
            StationSensor sensor = new StationSensor(e.getKey(), e.getValue(), rounds, intervalMs, log);
            // thread priorities: alternate sensors run at normal and slightly lower priority
            sensor.setPriority(index++ % 2 == 0 ? Thread.NORM_PRIORITY : Thread.NORM_PRIORITY - 1);
            sensors.add(sensor);
        }
        log.accept("Starting " + sensors.size() + " sensor threads (" + rounds + " readings each)...");
        for (StationSensor s : sensors) s.start();

        List<StationSensor> started = new ArrayList<>(sensors);
        coordinator = new Thread(() -> {
            for (StationSensor s : started) {
                try {
                    s.join();                       // wait for every sensor thread to end
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }
            }
            log.accept("Simulation finished: " + stats.summary());
            if (onFinish != null) onFinish.run();
        }, "simulation-coordinator");
        coordinator.start();
    }

    public void stop() { stopRequested = true; }

    public Stats getStats() { return stats; }

    private class StationSensor extends Thread {
        private final Station station;
        private final double factor;
        private final int rounds;
        private final long intervalMs;
        private final Consumer<String> log;
        private final Random random = new Random();

        StationSensor(Station station, double factor, int rounds, long intervalMs, Consumer<String> log) {
            super("sensor-" + station.getId());
            this.station = station;
            this.factor = factor;
            this.rounds = rounds;
            this.intervalMs = intervalMs;
            this.log = log;
        }

        @Override
        public void run() {
            for (int i = 0; i < rounds && !stopRequested; i++) {
                Reading reading = ReadingGenerator.generate(station.getId(), factor, random, LocalDateTime.now());
                try {
                    service.addReading(reading);
                    stats.record(reading.hasAlerts());
                    log.accept(String.format("[%s] WQI %.1f (%s)", station, reading.getWqi(), reading.getGrade()));
                } catch (AquveillanceException e) {
                    stats.recordFailure();
                    log.accept("[" + station + "] failed: " + e.getMessage());
                }
                try {
                    Thread.sleep(intervalMs);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }
    }
}
