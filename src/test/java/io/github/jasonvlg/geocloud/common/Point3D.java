package io.github.jasonvlg.geocloud.common;

/** A measurement point as the API returns it, in metres. */
public record Point3D(double x, double y, double z) {

    /** Straight-line (Euclidean) distance in 3D. */
    public double distanceTo(Point3D other) {
        double dx = other.x - x;
        double dy = other.y - y;
        double dz = other.z - z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
