package com.agropulse.field.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/**
 * Логотип культуры. Таблица {@code crop_logos} (миграция V11). Изображение хранится как bytea.
 */
@Entity
@Table(name = "crop_logos")
public class CropLogo {

    @Id
    private UUID id;

    @Column(name = "crop_code", nullable = false, unique = true, length = 50)
    private String cropCode;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "image", nullable = false)
    private byte[] image;

    public UUID getId() {
        return id;
    }

    public String getCropCode() {
        return cropCode;
    }

    public String getContentType() {
        return contentType;
    }

    public byte[] getImage() {
        return image;
    }
}
