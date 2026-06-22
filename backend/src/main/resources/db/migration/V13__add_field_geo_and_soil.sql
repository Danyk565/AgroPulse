-- V13: атрибуты поля из концептуальной модели ВКР — координаты и тип почвы.
ALTER TABLE fields ADD COLUMN latitude  DOUBLE PRECISION;
ALTER TABLE fields ADD COLUMN longitude DOUBLE PRECISION;
ALTER TABLE fields ADD COLUMN soil_type VARCHAR(100);
