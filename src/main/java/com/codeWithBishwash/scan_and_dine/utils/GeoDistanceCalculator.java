package com.codeWithBishwash.scan_and_dine.utils;

import org.springframework.stereotype.Component;

@Component
public class GeoDistanceCalculator {

    private static final int EARTH_RADIUS_METERS = 6_371_000;

    // Haversine formula — great-circle distance between two lat/lng points, in meters.
    public int distanceInMeters(double lat1, double lon1, double lat2, double lon2) {
        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);

        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return (int) Math.round(EARTH_RADIUS_METERS * c);
    }
}