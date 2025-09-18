package com.health;

public class ReportEntry {
    private String label; // e.g., "Mon", "Jul 25", "Hour 10"
    private int steps;

    public ReportEntry(String label, int steps) {
        this.label = label;
        this.steps = steps;
    }

    public String getLabel() { return label; }
    public int getSteps() { return steps; }
}