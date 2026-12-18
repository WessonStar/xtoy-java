package dev.xtoy.business.infrastructure.location.model;

import java.util.Objects;

/**
 * 经纬度以十进制度表示，坐标系由供应商适配器指定。
 *
 * @param latitude 纬度，范围为 [-90, 90]
 * @param longitude 经度，范围为 [-180, 180]
 * @param coordinateSystem 适用于该坐标的坐标系
 */
public record Coordinates(double latitude, double longitude, CoordinateSystemEnum coordinateSystem) {
    public Coordinates {
        if (!Double.isFinite(latitude) || latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException("latitude must be between -90 and 90");
        }
        if (!Double.isFinite(longitude) || longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("longitude must be between -180 and 180");
        }
        Objects.requireNonNull(coordinateSystem, "coordinateSystem");
    }
}
