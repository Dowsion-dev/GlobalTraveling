package com.kankan.globaltraveling;

import java.util.Random;

final class LocationDrift {
    private static final long LEG_MS = 60_000;
    // Upper bound on WGS84 curvature radii, keeping the surface distance within 50 m.
    private static final double EARTH_METERS = 6_400_000;
    private long lastUpdate;
    private double centerLat, centerLon;
    private double[] cached;

    synchronized double[] position(double lat, double lon, long now) {
        // Keep successive latitude and longitude reads on the same sample.
        if (cached != null && lat == centerLat && lon == centerLon
                && now - lastUpdate < 200 && now >= lastUpdate) {
            return cached;
        }

        // The same center and device uptime produce the same path across processes.
        long seed = Double.doubleToLongBits(lat) ^ Long.rotateLeft(Double.doubleToLongBits(lon), 27);
        long leg = now / LEG_MS;
        double[] a = waypoint(seed, leg);
        double[] b = waypoint(seed, leg + 1);
        double t = (now % LEG_MS) / (double) LEG_MS;
        double north = a[0] + (b[0] - a[0]) * t;
        double east = a[1] + (b[1] - a[1]) * t;

        // Rotate the local north/east displacement onto the globe, including at poles.
        double phi = Math.toRadians(lat);
        double angle = Math.hypot(north, east) / EARTH_METERS;
        double bearing = Math.atan2(east, north);
        double n = Math.sin(angle) * Math.cos(bearing);
        double y = Math.sin(angle) * Math.sin(bearing);
        double x = Math.cos(angle) * Math.cos(phi) - n * Math.sin(phi);
        double z = Math.cos(angle) * Math.sin(phi) + n * Math.cos(phi);
        double newLon = lon + Math.toDegrees(Math.atan2(y, x));
        centerLat = lat;
        centerLon = lon;
        lastUpdate = now;
        cached = new double[]{Math.toDegrees(Math.atan2(z, Math.hypot(x, y))),
                (newLon + 540) % 360 - 180};
        return cached;
    }

    private static double[] waypoint(long seed, long index) {
        Random random = new Random(seed + index * 0x9E3779B97F4A7C15L);
        double radius = 50 * Math.sqrt(random.nextDouble());
        double direction = 2 * Math.PI * random.nextDouble();
        return new double[]{radius * Math.cos(direction), radius * Math.sin(direction)};
    }
}
