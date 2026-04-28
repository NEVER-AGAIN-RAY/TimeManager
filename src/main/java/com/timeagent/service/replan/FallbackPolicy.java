package com.timeagent.service.replan;

import com.timeagent.service.replan.model.ReplanFallbackAction;
import org.springframework.stereotype.Component;

@Component
public class FallbackPolicy {

    public ReplanFallbackAction decide(boolean urgent, boolean hasConflict) {
        if (!urgent) {
            return ReplanFallbackAction.BUFFERED_ONLY;
        }
        if (hasConflict) {
            return ReplanFallbackAction.MOVE_MOVABLE_ONLY;
        }
        return ReplanFallbackAction.NONE;
    }
}
