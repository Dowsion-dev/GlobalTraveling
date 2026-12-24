package com.kankan.globaltraveling;

final class FixedPoint {
    private static final LocationDrift drift = new LocationDrift();

    static double[] position(String[] config, double lat, double lng) {
        if (config.length >= 6 && !"0".equals(config[5])) return new double[]{lat, lng};
        return drift.position(lat, lng, android.os.SystemClock.elapsedRealtime());
    }
}
