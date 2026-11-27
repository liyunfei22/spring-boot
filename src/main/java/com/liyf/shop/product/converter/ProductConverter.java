package com.liyf.shop.product.converter;

import com.liyf.shop.product.entity.Product;
import com.liyf.shop.product.vo.ProductVO;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.util.List;

/**
 * Product → ProductVO。categoryName / availableStock 由 service 在详情场景单独填充，
 * 故用 ReportingPolicy.IGNORE 忽略未映射的目标字段。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ProductConverter {

    ProductVO toVO(Product product);

    List<ProductVO> toVOList(List<Product> products);
}