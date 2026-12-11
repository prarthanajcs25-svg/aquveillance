package com.aquveillance.service;

import com.aquveillance.dao.LakeDao;
import com.aquveillance.dao.ReadingDao;
import com.aquveillance.exceptions.DataAccessException;
import com.aquveillance.exceptions.LakeNotFoundException;
import com.aquveillance.model.LakeStatus;
import com.aquveillance.model.QualityGrade;
import com.aquveillance.model.Reading;
import com.aquveillance.model.WaterBody;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Combines lakes and their latest readings into rankings, distributions and alert feeds. */
public class LakeAnalytics {
    private final LakeDao lakeDao;
    private final ReadingDao readingDao;

    public LakeAnalytics(LakeDao lakeDao, ReadingDao readingDao) {
        this.lakeDao = lakeDao;
        this.readingDao = readingDao;
    }

    /** Worst lakes first; lakes that were never sampled go to the end. */
    public List<LakeStatus> getLakeStatuses() throws DataAccessException {
        Map<Integer, Reading> latest = readingDao.findLatestPerLake();
        List<LakeStatus> list = new ArrayList<>();
        for (WaterBody lake : lakeDao.findAll()) {
            list.add(new LakeStatus(lake, latest.get(lake.getId())));
        }
        list.sort(Comparator
                .comparing(LakeStatus::isMonitored).reversed()
                .thenComparing(s -> s.getWqi() == null ? 0.0 : s.getWqi(), Comparator.reverseOrder()));
        return list;
    }

    public LakeStatus getStatusFor(int lakeId) throws LakeNotFoundException, DataAccessException {
        WaterBody lake = lakeDao.findById(lakeId).orElseThrow(() -> new LakeNotFoundException(lakeId));
        return new LakeStatus(lake, readingDao.findLatestPerLake().get(lakeId));
    }

    public Map<QualityGrade, Integer> gradeDistribution(List<LakeStatus> statuses) {
        Map<QualityGrade, Integer> counts = new EnumMap<>(QualityGrade.class);
        for (QualityGrade g : QualityGrade.values()) counts.put(g, 0);
        for (LakeStatus s : statuses) {
            if (s.isMonitored()) counts.merge(s.getGrade(), 1, Integer::sum);
        }
        return counts;
    }

    /** Removes unmonitored lakes with an explicit Iterator. */
    public List<LakeStatus> monitoredOnly(List<LakeStatus> statuses) {
        List<LakeStatus> copy = new ArrayList<>(statuses);
        Iterator<LakeStatus> it = copy.iterator();
        while (it.hasNext()) {
            if (!it.next().isMonitored()) it.remove();
        }
        return copy;
    }

    public double averageWqi(List<LakeStatus> statuses) {
        List<LakeStatus> monitored = monitoredOnly(statuses);
        if (monitored.isEmpty()) return 0;
        double sum = 0;
        for (LakeStatus s : monitored) sum += s.getWqi();   // unboxing
        return sum / monitored.size();
    }

    /** Newest/most serious alerts first, at most 'max' entries. */
    public Deque<String> recentAlerts(List<LakeStatus> statuses, int max) {
        Deque<String> alerts = new ArrayDeque<>();
        for (LakeStatus s : monitoredOnly(statuses)) {      // already ordered worst-first
            Reading r = s.getLatest();
            if (r.hasAlerts() && alerts.size() < max) {
                alerts.addLast(s.getLake().getName() + " - " + r.getAlerts().size()
                        + " over limit (" + r.getGrade() + ")");
            }
        }
        return alerts;
    }
}
