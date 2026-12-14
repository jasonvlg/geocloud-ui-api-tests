package io.github.jasonvlg.geocloud.api.model;

import java.util.List;

import io.github.jasonvlg.geocloud.common.Point3D;

public record MeasurementData(String measurementType, List<Point3D> points) {
}
