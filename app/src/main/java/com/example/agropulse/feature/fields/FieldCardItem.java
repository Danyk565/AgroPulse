package com.example.agropulse.feature.fields;

public class FieldCardItem {

    private final String name;
    private final String crop;
    private final String status;
    private final String moisture;
    private final String risk;

    public FieldCardItem(String name, String crop, String status, String moisture, String risk) {
        this.name = name;
        this.crop = crop;
        this.status = status;
        this.moisture = moisture;
        this.risk = risk;
    }

    public String getName() {
        return name;
    }

    public String getCrop() {
        return crop;
    }

    public String getStatus() {
        return status;
    }

    public String getMoisture() {
        return moisture;
    }

    public String getRisk() {
        return risk;
    }
}
