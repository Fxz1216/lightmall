package com.lightmall.order.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 收货地址快照 VO
 *
 * <p>下单时将地址信息快照存入 t_order.address_snapshot(JSON 列),
 * 保证订单地址不随后续地址修改而变化。</p>
 */
@Data
public class AddressSnapshotVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 地址 ID */
    private Long addressId;

    /** 收货人 */
    private String receiverName;

    /** 收货人电话 */
    private String receiverPhone;

    /** 省 */
    private String province;

    /** 市 */
    private String city;

    /** 区/县 */
    private String district;

    /** 详细地址 */
    private String detailAddress;

    /** 邮编 */
    private String postalCode;
}
