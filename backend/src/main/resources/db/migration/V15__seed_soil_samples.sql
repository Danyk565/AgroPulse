-- V15: засев агрохимических проб почвы (pH, гумус, NPK, влажность) для существующих полей.
DO $$
DECLARE
    f   RECORD;
    sid UUID;
    i   INT := 0;
BEGIN
    FOR f IN SELECT id FROM fields WHERE status <> 'DELETED' ORDER BY name LOOP
        sid := gen_random_uuid();
        INSERT INTO soil_samples(id, field_id, sampled_at, depth_from, depth_to, source)
            VALUES (sid, f.id, DATE '2026-04-15', 0, 30, 'Агрохимлаборатория');
        INSERT INTO soil_sample_results(soil_sample_id, indicator_code, value, unit) VALUES
            (sid, 'ph',         5.6 + (i % 4) * 0.2, ''),
            (sid, 'humus',      3.8 + (i % 3) * 0.4, '%'),
            (sid, 'nitrogen',   95  + (i % 5) * 10,  'мг/кг'),
            (sid, 'phosphorus', 130 + (i % 4) * 15,  'мг/кг'),
            (sid, 'potassium',  160 + (i % 5) * 12,  'мг/кг'),
            (sid, 'moisture',   20  + (i % 4) * 2,   '%');
        i := i + 1;
    END LOOP;
END $$;
