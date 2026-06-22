package com.example.agropulse.feature.observations;

public class ObservationListItem {

    private final String date;
    private final String field;
    private final String summary;

    public ObservationListItem(String date, String field, String summary) {
        this.date = date;
        this.field = field;
        this.summary = summary;
    }

    public String getDate() {
        return date;
    }

    public String getField() {
        return field;
    }

    public String getSummary() {
        return summary;
    }
}
