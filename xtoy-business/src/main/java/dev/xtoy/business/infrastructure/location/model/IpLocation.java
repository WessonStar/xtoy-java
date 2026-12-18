package dev.xtoy.business.infrastructure.location.model;

import lombok.Builder;
import lombok.Data;

/**
 * IP 地址的大致地理位置。未知或未提供的字段为 {@code null}，空白文本应归一为 {@code null}。
 */
@Data
@Builder
public class IpLocation {
    /** ISO 3166-1 alpha-2 国家或地区代码，使用大写字母。 */
    String countryCode;

    /** 国家或地区名称。 */
    String country;

    /** 一级行政区名称，例如省或州。 */
    String region;

    /** 城市名称。 */
    String city;

    /** 区或县名称。 */
    String district;

    /** 供应商给出的近似坐标，例如行政区政府所在地。 */
    Coordinates coordinates;
}
