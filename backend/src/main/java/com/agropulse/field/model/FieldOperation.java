package com.agropulse.field.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Агротехническое мероприятие (удобрение, орошение, обработка). Таблица {@code field_operations} (V8).
 */
@Entity
@Table(name = "field_operations")
public class FieldOperation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "field_crop_assignment_id", nullable = false)
    private UUID fieldCropAssignmentId;

    @Column(name = "operation_type", nullable = false, length = 100)
    private String operationType;

    @Column(name = "operation_date", nullable = false)
    private LocalDate operationDate;

    @Column(name = "product_name", length = 255)
    private String productName;

    @Column(name = "dose")
    private Double dose;

    @Column(name = "dose_unit", length = 50)
    private String doseUnit;

    @Column(name = "method", length = 255)
    private String method;

    @Column(name = "notes")
    private String notes;

    @Column(name = "created_by_user_id")
    private UUID createdByUserId;

    public UUID getId() {
        return id;
    }

    public UUID getFieldCropAssignmentId() {
        return fieldCropAssignmentId;
    }

    public void setFieldCropAssignmentId(UUID fieldCropAssignmentId) {
        this.fieldCropAssignmentId = fieldCropAssignmentId;
    }

    public String getOperationType() {
        return operationType;
    }

    public void setOperationType(String operationType) {
        this.operationType = operationType;
    }

    public LocalDate getOperationDate() {
        return operationDate;
    }

    public void setOperationDate(LocalDate operationDate) {
        this.operationDate = operationDate;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public Double getDose() {
        return dose;
    }

    public void setDose(Double dose) {
        this.dose = dose;
    }

    public String getDoseUnit() {
        return doseUnit;
    }

    public void setDoseUnit(String doseUnit) {
        this.doseUnit = doseUnit;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public UUID getCreatedByUserId() {
        return createdByUserId;
    }

    public void setCreatedByUserId(UUID createdByUserId) {
        this.createdByUserId = createdByUserId;
    }
}
