package com.timeagent.service.replan;

import com.timeagent.service.replan.model.ReplanRequest;
import com.timeagent.service.replan.model.ReplanResult;

public interface ReplanStrategy {

    ReplanResult replan(ReplanRequest request);
}
