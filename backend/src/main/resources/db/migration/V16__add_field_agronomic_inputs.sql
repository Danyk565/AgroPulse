-- V16: вносимые агрономом показатели поля (питание и структура посевов).
ALTER TABLE fields ADD COLUMN npk_available    VARCHAR(100);
ALTER TABLE fields ADD COLUMN planting_density DOUBLE PRECISION;
ALTER TABLE fields ADD COLUMN leaf_area        DOUBLE PRECISION;
