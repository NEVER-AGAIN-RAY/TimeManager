-- Flyway 迁移 V9：修正 memory_feedback.efficiency_score 列类型
-- 原类型 NUMERIC(5,2) 与 Java entity Double（映射 FLOAT/DOUBLE PRECISION）不一致
-- 将其改为 DOUBLE PRECISION 以消除 Hibernate schema-validation 报错
ALTER TABLE memory_feedback
    ALTER COLUMN efficiency_score TYPE DOUBLE PRECISION
        USING efficiency_score::DOUBLE PRECISION;
