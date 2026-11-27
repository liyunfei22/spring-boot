package com.liyf.shop.user.controller;

import com.liyf.shop.common.api.R;
import com.liyf.shop.common.context.UserContext;
import com.liyf.shop.infra.storage.FileStorage;
import com.liyf.shop.user.service.UserService;
import com.liyf.shop.user.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "11-用户", description = "当前用户信息 / 头像上传")
public class UserController {

    private final UserService userService;
    private final FileStorage fileStorage;

    @GetMapping("/me")
    @Operation(summary = "当前登录用户信息")
    public R<UserVO> me() {
        return R.ok(userService.getCurrentUserVO(UserContext.getId()));
    }

    @PostMapping("/me/avatar")
    @Operation(summary = "上传头像，返回更新后的用户信息")
    public R<UserVO> uploadAvatar(@RequestParam("file") MultipartFile file) {
        String urlPath = fileStorage.store(file);
        userService.updateAvatar(UserContext.getId(), urlPath);
        return R.ok(userService.getCurrentUserVO(UserContext.getId()));
    }
}