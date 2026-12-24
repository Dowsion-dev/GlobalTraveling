package com.kankan.globaltraveling;

// Run with java -ea after compiling together with LocationDrift.java.
public class LocationDriftTest {
    public static void main(String[] args) {
        LocationDrift drift = new LocationDrift();
        for (double lat : new double[]{0, 31.2, -65, 89.99999, -90, 90}) {
            double lon = 179.99999;
            double max = 0;
            double[] previous = null;
            for (long ms = 0; ms < 86_400_000; ms += 1000) {
                double[] p = drift.position(lat, lon, ms);
                assert p == drift.position(lat, lon, ms + 1);
                assert Math.abs(p[0]) <= 90 && Math.abs(p[1]) <= 180;
                double distance = meters(lat, lon, p);
                assert distance <= 50.000001 : distance;
                max = Math.max(max, distance);
                if (previous != null) assert meters(previous[0], previous[1], p) < 1.67;
                previous = p;
            }
            assert max > 45;
        }
        drift.position(0, 0, 100);
        assert meters(30, 120, drift.position(30, 120, 101)) <= 50;
    }

    private static double meters(double lat, double lon, double[] p) {
        double x = Math.sin(Math.toRadians(p[0] - lat) / 2);
        double y = Math.sin(Math.toRadians(p[1] - lon) / 2);
        return 12_800_000 * Math.asin(Math.sqrt(x*x + y*y *
                Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(p[0]))));
    }
}
