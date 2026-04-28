package com.timeagent.service.learning;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class EfficiencyModelTest {

    private final EfficiencyModel model = new EfficiencyModel();

    @Test
    void shouldCalculateDurationRatio() {
        assertThat(model.durationRatio(30, 45)).isEqualTo(1.5);
    }

    @Test
    void shouldCalculateEfficiencyScoreWithClamp() {
        assertThat(model.efficiencyScore(30, 30)).isEqualTo(100.0);
        assertThat(model.efficiencyScore(30, 1)).isEqualTo(180.0);
    }

    @Test
    void shouldAdjustDurationWithBounds() {
        assertThat(model.adjustedDuration(60, 100, 0.8, 1.2)).isEqualTo(72);
        assertThat(model.adjustedDuration(60, 20, 0.8, 1.2)).isEqualTo(48);
    }
}
