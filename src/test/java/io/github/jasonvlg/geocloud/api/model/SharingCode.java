package io.github.jasonvlg.geocloud.api.model;

/** {@code expireAt} stays a String on purpose: the test parses it, so a format change fails with a clear message. */
public record SharingCode(String sharingCodeId, String expireAt) {
}
