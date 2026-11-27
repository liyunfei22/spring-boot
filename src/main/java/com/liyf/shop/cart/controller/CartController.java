package com.liyf.shop.cart.controller;

import com.liyf.shop.cart.dto.CartAddRequest;
import com.liyf.shop.cart.dto.CartUpdateRequest;
import com.liyf.shop.cart.service.CartService;
import com.liyf.shop.cart.vo.CartItemVO;
import com.liyf.shop.common.api.R;
import com.liyf.shop.common.context.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/carts")
@RequiredArgsConstructor
@Tag(name = "30-购物车")
public class CartController {

    private final CartService cartService;

    @PostMapping
    @Operation(summary = "加入购物车（存在则累加）")
    public R<Void> add(@Valid @RequestBody CartAddRequest request) {
        cartService.add(UserContext.getId(), request);
        return R.ok();
    }

    @GetMapping
    @Operation(summary = "我的购物车")
    public R<List<CartItemVO>> list() {
        return R.ok(cartService.list(UserContext.getId()));
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新数量 / 勾选状态")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody CartUpdateRequest request) {
        cartService.update(UserContext.getId(), id, request);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除购物车项")
    public R<Void> delete(@PathVariable Long id) {
        cartService.delete(UserContext.getId(), id);
        return R.ok();
    }
}