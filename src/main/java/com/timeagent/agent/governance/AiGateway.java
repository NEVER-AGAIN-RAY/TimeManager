package com.timeagent.agent.governance;

import java.util.function.Supplier;

public interface AiGateway {

    <T> T execute(AiCallContext context, Supplier<T> invocation, Supplier<T> fallback);
}
