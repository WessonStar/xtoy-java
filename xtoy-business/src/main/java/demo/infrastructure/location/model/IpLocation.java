package demo.infrastructure.location.model;

/**
 * IP 地址的大致地理位置。未知或未提供的字段为 {@code null}，空白文本应归一为 {@code null}。
 *
 * @param countryCode ISO 3166-1 alpha-2 国家或地区代码，使用大写字母
 * @param country 国家或地区名称
 * @param region 一级行政区名称，例如省或州
 * @param city 城市名称
 * @param district 区或县名称
 * @param coordinates 供应商给出的近似坐标，例如行政区政府所在地
 */
public record IpLocation(
        String countryCode,
        String country,
        String region,
        String city,
        String district,
        Coordinates coordinates
) {
}
