package com.plantarena.moderation.application.gateway;


public interface PlantClassifier {

    Classification classify(byte[] imageBytes);

    
    record Classification(boolean plant, float confidence, String modelVersion) {
    }
}
