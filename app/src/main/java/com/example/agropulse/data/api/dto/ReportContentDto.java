package com.example.agropulse.data.api.dto;

import java.util.List;

/** Структурированное содержимое отчёта: секции с парами «показатель — значение». */
public class ReportContentDto {
    public String fieldName;
    public String cropName;
    public String generatedAt;
    public String riskLevel;
    public List<Section> sections;

    public static class Section {
        public String title;
        public List<Row> rows;
    }

    public static class Row {
        public String label;
        public String value;
    }
}
