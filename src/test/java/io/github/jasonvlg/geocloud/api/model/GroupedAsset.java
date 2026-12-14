package io.github.jasonvlg.geocloud.api.model;

import java.util.List;

/** {@code GroupedAssetOutput}. Each query fills only the list it selects; the other stays null. */
public record GroupedAsset(
        String id,
        List<MeasurementAnnotation> measurementAnnotations,
        List<SharingCode> sharingCodes) {
}
