package com.liyf.shop.cart.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.liyf.shop.cart.dto.CartAddRequest;
import com.liyf.shop.cart.dto.CartUpdateRequest;
import com.liyf.shop.cart.entity.CartItem;
import com.liyf.shop.cart.mapper.CartItemMapper;
import com.liyf.shop.cart.service.CartService;
import com.liyf.shop.cart.vo.CartItemVO;
import com.liyf.shop.common.exception.BizException;
import com.liyf.shop.product.entity.Product;
import com.liyf.shop.product.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartItemMapper cartItemMapper;
    private final ProductMapper productMapper;

    @Override
    public void add(Long userId, CartAddRequest request) {
        Product product = productMapper.selectById(request.getProductId());
        if (product == null || product.getStatus() == null || product.getStatus() != 1) {
            throw new BizException("商品不存在或已下架");
        }

        CartItem existing = cartItemMapper.selectOne(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId)
                .eq(CartItem::getProductId, request.getProductId()));
        if (existing == null) {
            CartItem item = new CartItem();
            item.setUserId(userId);
            item.setProductId(request.getProductId());
            item.setQuantity(request.getQuantity());
            item.setChecked(1);
            cartItemMapper.insert(item);
        } else {
            existing.setQuantity(existing.getQuantity() + request.getQuantity());
            cartItemMapper.updateById(existing);  // uk_user_product 挡并发重复行，这里是“存在则累加”
        }
    }

    @Override
    public List<CartItemVO> list(Long userId) {
        List<CartItem> items = cartItemMapper.selectList(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId)
                .orderByDesc(CartItem::getCreateTime));
        List<CartItemVO> vos = new ArrayList<>(items.size());
        for (CartItem item : items) {
            Product product = productMapper.selectById(item.getProductId());
            vos.add(toVO(item, product));
        }
        return vos;
    }

    @Override
    public void update(Long userId, Long cartItemId, CartUpdateRequest request) {
        CartItem item = ownedItem(userId, cartItemId);
        if (request.getQuantity() != null) {
            item.setQuantity(request.getQuantity());
        }
        if (request.getChecked() != null) {
            item.setChecked(request.getChecked());
        }
        cartItemMapper.updateById(item);
    }

    @Override
    public void delete(Long userId, Long cartItemId) {
        CartItem item = ownedItem(userId, cartItemId);
        cartItemMapper.deleteById(item.getId());
    }

    private CartItem ownedItem(Long userId, Long cartItemId) {
        CartItem item = cartItemMapper.selectById(cartItemId);
        if (item == null || !item.getUserId().equals(userId)) {
            throw new BizException("购物车项不存在");
        }
        return item;
    }

    static CartItemVO toVO(CartItem item, Product product) {
        CartItemVO vo = new CartItemVO();
        vo.setId(item.getId());
        vo.setProductId(item.getProductId());
        vo.setQuantity(item.getQuantity());
        vo.setChecked(item.getChecked());
        if (product != null) {
            vo.setProductName(product.getName());
            vo.setProductImage(product.getMainImage());
            vo.setPrice(product.getPrice());
            BigDecimal sub = product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            vo.setSubTotal(sub);
        }
        return vo;
    }
}