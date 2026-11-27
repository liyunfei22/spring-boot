package com.liyf.shop.cart.service;

import com.liyf.shop.cart.dto.CartAddRequest;
import com.liyf.shop.cart.dto.CartUpdateRequest;
import com.liyf.shop.cart.vo.CartItemVO;

import java.util.List;

public interface CartService {

    void add(Long userId, CartAddRequest request);

    List<CartItemVO> list(Long userId);

    void update(Long userId, Long cartItemId, CartUpdateRequest request);

    void delete(Long userId, Long cartItemId);
}