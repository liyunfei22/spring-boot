package com.liyf.shop.product.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** ADMIN 库存调整入参：changeNum 正=入库、负=出库。 */
@Data
public class StockAdjustRequest {

    @NotNull(message = "变更数量不能为空")
    private Integer changeNum;

    private String remark;
}