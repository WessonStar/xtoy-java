package dev.xtoy.business.infrastructure.location.model;

import dev.xtoy.common.enums.XIdMember;
import lombok.Getter;

/**
 * 地理坐标使用的坐标系。
 */
public enum CoordinateSystemEnum implements XIdMember {
    WGS84(1, "WGS-84"),
    GCJ02(2, "GCJ-02"),
    BD09(3, "BD-09");

    private final int id;
    @Getter
    private final String label;

    CoordinateSystemEnum(int id, String label) {
        this.id = id;
        this.label = label;
    }

    @Override
    public int getId() {
        return id;
    }
}
