package com.example.agropulse.feature.forecasts;

public class ForecastListItem {

    private final String field;
    private final String crop;
    private final String date;
    private final String yield;
    private final String status;

    public ForecastListItem(String field, String crop, String date, String yield, String status) {
        this.field = field;
        this.crop = crop;
        this.date = date;
        this.yield = yield;
        this.status = status;
    }

    public String getField() {
        return field;
    }

    public String getCrop() {
        return crop;
    }

    public String getDate() {
        return date;
    }

    public String getYield() {
        return yield;
    }

    public String getStatus() {
        return status;
    }
}
