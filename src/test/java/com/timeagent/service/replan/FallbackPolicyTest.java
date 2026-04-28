package com.timeagent.service.replan;

import static org.assertj.core.api.Assertions.assertThat;

import com.timeagent.service.replan.model.ReplanFallbackAction;
import org.junit.jupiter.api.Test;

class FallbackPolicyTest {

    private final FallbackPolicy fallbackPolicy = new FallbackPolicy();

    @Test
    void shouldFallbackToBufferedWhenNotUrgent() {
        assertThat(fallbackPolicy.decide(false, false)).isEqualTo(ReplanFallbackAction.BUFFERED_ONLY);
    }

    @Test
    void shouldFallbackToMovableOnlyWhenUrgentAndConflict() {
        assertThat(fallbackPolicy.decide(true, true)).isEqualTo(ReplanFallbackAction.MOVE_MOVABLE_ONLY);
    }

    @Test
    void shouldKeepNoneWhenUrgentWithoutConflict() {
        assertThat(fallbackPolicy.decide(true, false)).isEqualTo(ReplanFallbackAction.NONE);
    }
}
