package com.agropulse.forecast.model;

import java.nio.file.Path;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@EnableConfigurationProperties(ModelArtifactProperties.class)
public class ModelArtifactLocator {
    private final ModelArtifactProperties properties;

    public ModelArtifactLocator(ModelArtifactProperties properties) {
        this.properties = properties;
    }

    public Path getModelPath() {
        return Path.of(properties.getModelPath());
    }
}
