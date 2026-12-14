package io.github.jasonvlg.geocloud.common;

import java.time.Instant;
import java.util.List;

/** Single source of truth for expected values, shared by the UI and API tests. */
public final class ExpectedData {

    /** One measurement of the shared asset. Its points are the single source of truth for its distance. */
    public record ExpectedMeasurement(String name, String measurementType, List<Point3D> points) {

        /**
         * Exact 3D distance between the two points. Verified during exploration that the UI shows exactly this
         * distance (8.7098426 → 8.7098 m / 28.5756'; 8.2927934 → 8.2928 m / 27.2073').
         */
        public double distanceMetres() {
            return points.get(0).distanceTo(points.get(1));
        }
    }

    private ExpectedData() {
    }

    /** The two measurements of the shared asset. Order is not significant; point order within one is. */
    public static List<ExpectedMeasurement> measurements() {
        return List.of(
                new ExpectedMeasurement("measurement1", "ORTHOGONAL", List.of(
                        new Point3D(16.25867527790936, -10.579873615667026, 8.377598115243018),
                        new Point3D(24.619057880806338, -8.137530433900253, 8.395526081323624))),
                new ExpectedMeasurement("measurement2", "ORTHOGONAL", List.of(
                        new Point3D(25.066753712012186, -8.081949689609615, 8.352087453007698),
                        new Point3D(32.21741748342676, -3.8821982927314878, 8.374864705838263))));
    }

    /** When the configured sharing code expires ({@code expireAt}), as observed during exploration. */
    public static Instant sharingCodeExpiry() {
        return Instant.parse("2027-03-31T16:04:30.836Z");
    }
}
