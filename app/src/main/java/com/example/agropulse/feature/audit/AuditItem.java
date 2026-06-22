package com.example.agropulse.feature.audit;

public class AuditItem {
    public final String dateTime;
    public final String user;
    public final String operation;
    public final boolean success;
    public final String ip;
    public final String device;
    public final String result;

    public AuditItem(String dateTime, String user, String operation,
                     boolean success, String ip, String device, String result) {
        this.dateTime = dateTime;
        this.user = user;
        this.operation = operation;
        this.success = success;
        this.ip = ip;
        this.device = device;
        this.result = result;
    }
}
