-- As primeiras capturas experimentais usavam a posição do YAMNet; o MN04
-- usa a ordem original AudioSet. O MID identifica cada classe sem ambiguidade.
UPDATE sound_events SET class_index = CASE class_mid
    WHEN '/m/01h8n0' THEN 4
    WHEN '/m/07p6fty' THEN 8
    WHEN '/m/03qc9zr' THEN 14
    WHEN '/t/dd00002' THEN 23
    WHEN '/m/03qtwd' THEN 69
    WHEN '/m/07qfr4h' THEN 70
    WHEN '/m/05tny_' THEN 75
    WHEN '/m/04rlf' THEN 137
    WHEN '/m/0btp2' THEN 327
    WHEN '/m/02mk9' THEN 343
    WHEN '/m/02pjr4' THEN 369
    WHEN '/m/03wvsk' THEN 373
    WHEN '/m/01jt3m' THEN 374
    WHEN '/m/0d31p' THEN 377
    WHEN '/m/03kmc9' THEN 396
    WHEN '/m/01y3hg' THEN 399
    WHEN '/m/0c3f7m' THEN 400
    WHEN '/m/03p19w' THEN 420
    WHEN '/m/0_ksk' THEN 424
    WHEN '/m/01d380' THEN 425
    WHEN '/m/02fs_r' THEN 481
    ELSE class_index END
WHERE model_version = 'efficientat-mn04-as-3s-db3ae00d';
