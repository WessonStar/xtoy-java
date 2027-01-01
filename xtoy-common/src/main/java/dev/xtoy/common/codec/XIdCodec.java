package dev.xtoy.common.codec;

/**
 * 数值 ID 与短码的可逆编解码器。
 * <p>
 * 实现必须确定性、线程安全：同一配置下，相同输入始终得到相同结果。
 * 仅用于展示、URL 等短码混淆，不提供保密性，不可用于鉴权或敏感数据。
 */
public interface XIdCodec {

    /**
     * 编码一个或多个非负 ID。
     *
     * @param ids 非空、元素非负的 ID 数组
     * @return 非空短码
     * @throws XIdCodecException 输入为空或包含负数
     */
    String encode(long... ids);

    /**
     * 解码短码为 ID 数组。只接受规范短码：解码结果重新编码必须还原原短码。
     *
     * @param code 短码
     * @return 非空 ID 数组
     * @throws XIdCodecException 短码为空、非法或非规范
     */
    long[] decode(String code);

    /**
     * 编码单个非负 ID。
     *
     * @param id 非负 ID
     * @return 非空短码
     * @throws XIdCodecException ID 为负数
     */
    default String encode(long id) {
        return encode(new long[]{id});
    }

    /**
     * 解码仅包含单个 ID 的短码。
     *
     * @param code 短码
     * @return 单个 ID
     * @throws XIdCodecException 短码非法、非规范或解码结果不是单值
     */
    default long decodeSingle(String code) {
        long[] ids = decode(code);
        if (ids.length != 1) {
            throw new XIdCodecException("短码不是单值: " + code);
        }
        return ids[0];
    }
}
