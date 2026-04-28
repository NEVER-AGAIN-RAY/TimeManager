package com.timeagent.service.learning;

import org.springframework.stereotype.Component;

@Component
public class EfficiencyModel {

    public double durationRatio(int plannedMinutes, int actualMinutes) {
        if (plannedMinutes <= 0 || actualMinutes <= 0) {
            return 1.0;
        }
        return (double) actualMinutes / plannedMinutes;
    }

    public double efficiencyScore(int plannedMinutes, int actualMinutes) {
        double ratio = durationRatio(plannedMinutes, actualMinutes);
        double score = 100.0 / ratio;
        return clamp(score, 20.0, 180.0);
    }

    public int adjustedDuration(
            int currentPlannedMinutes,
            int suggestedMinutes,
            double lowerBoundRatio,
            double upperBoundRatio) {
        int lower = Math.max(5, (int) Math.round(currentPlannedMinutes * lowerBoundRatio));
        int upper = Math.max(lower, (int) Math.round(currentPlannedMinutes * upperBoundRatio));
        return (int) Math.max(lower, Math.min(upper, suggestedMinutes));
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
