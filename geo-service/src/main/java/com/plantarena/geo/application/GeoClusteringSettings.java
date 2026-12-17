package com.plantarena.geo.application;

public record GeoClusteringSettings(int geohashPrecision) {

    public GeoClusteringSettings {
        if (geohashPrecision < 1 || geohashPrecision > 12) {
            throw new IllegalArgumentException(
                "plantarena.geo.geohash-precision вне диапазона 1–12: " + geohashPrecision);
        }
    }
}
