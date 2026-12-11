package com.aquveillance.model;

import java.util.List;

/** Anything that can raise water-quality alerts. */
public interface Alertable {
    List<String> getAlerts();

    default boolean hasAlerts() { return !getAlerts().isEmpty(); }

    static String summarise(List<String> alerts) {
        return alerts.isEmpty() ? "No alerts" : alerts.size() + " parameter(s) outside limits";
    }
}
