package com.aquveillance.model;

import java.time.LocalDateTime;

/** One restoration action for one failing parameter of one lake. */
public class Recommendation {
    private final String lakeName;
    private final String problem;
    private final String parameter;
    private final String action;
    private final Severity priority;
    private final LocalDateTime generatedFrom;

    public Recommendation(String lakeName, String problem, String parameter, String action,
                          Severity priority, LocalDateTime generatedFrom) {
        this.lakeName = lakeName; this.problem = problem; this.parameter = parameter; this.action = action;
        this.priority = priority; this.generatedFrom = generatedFrom;
    }
    public String getLakeName() { return lakeName; }
    public String getProblem() { return problem; }
    public String getParameter() { return parameter; }
    public String getAction() { return action; }
    public Severity getPriority() { return priority; }
    public LocalDateTime getGeneratedFrom() { return generatedFrom; }
}
