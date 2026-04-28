package com.timeagent.service.learning;

import java.util.List;

public interface EmbeddingService {

    List<Double> embed(String text);
}
