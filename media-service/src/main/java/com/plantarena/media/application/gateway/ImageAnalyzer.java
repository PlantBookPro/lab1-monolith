package com.plantarena.media.application.gateway;


import com.plantarena.media.domain.AnalyzedImage;
public interface ImageAnalyzer {

    
    AnalyzedImage analyze(byte[] content);
}
