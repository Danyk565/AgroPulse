package com.agropulse.field.dto;

import java.util.List;

/** Структурированное содержимое отчёта: секции с парами «показатель — значение». */
public record ReportContentDto(
        String fieldName,
        String cropName,
        String generatedAt,
        String riskLevel,
        List<Section> sections
) {
    public record Section(String title, List<Row> rows) {}

    public record Row(String label, String value) {}
}
