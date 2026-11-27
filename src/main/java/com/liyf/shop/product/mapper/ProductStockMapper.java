package com.liyf.shop.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.liyf.shop.product.entity.ProductStock;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface ProductStockMapper extends BaseMapper<ProductStock> {

    /** 原子锁库存：可售 = stock - frozen_stock >= n 才成功。返回受影响行数（0 = 库存不足）。 */
    @Update("UPDATE product_stock SET frozen_stock = frozen_stock + #{n}, version = version + 1 "
            + "WHERE product_id = #{productId} AND stock - frozen_stock >= #{n}")
    int lockStock(@Param("productId") Long productId, @Param("n") int n);

    /** 实扣（支付成功）：实物与冻结量同减。 */
    @Update("UPDATE product_stock SET stock = stock - #{n}, frozen_stock = frozen_stock - #{n}, version = version + 1 "
            + "WHERE product_id = #{productId} AND frozen_stock >= #{n}")
    int deductStock(@Param("productId") Long productId, @Param("n") int n);

    /** 解锁（取消/超时）：释放冻结量。 */
    @Update("UPDATE product_stock SET frozen_stock = frozen_stock - #{n}, version = version + 1 "
            + "WHERE product_id = #{productId} AND frozen_stock >= #{n}")
    int unlockStock(@Param("productId") Long productId, @Param("n") int n);
}