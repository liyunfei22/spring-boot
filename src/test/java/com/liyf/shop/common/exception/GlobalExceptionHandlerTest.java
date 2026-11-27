package com.liyf.shop.common.exception;

import com.liyf.shop.common.api.R;
import com.liyf.shop.common.context.TraceContext;
import com.liyf.shop.common.web.TraceIdFilter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 用 standaloneSetup + 真实 Validator + TraceIdFilter，走完整 MVC 异常流转，
 * 验证 M1 验收的第一条：三类异常（参数非法/业务异常/未捕获）都返回统一 R 且带 traceId。
 */
class GlobalExceptionHandlerTest {

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mvc = MockMvcBuilders.standaloneSetup(new DemoController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .addFilters(new TraceIdFilter())
                .setValidator(validator)
                .build();
    }

    @Test
    @DisplayName("参数非法 → 400 + R{code=400} + traceId")
    void paramErrorReturnsUnifiedR() throws Exception {
        mvc.perform(post("/api/v1/demo/create")
                        .contentType("application/json")
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(header().exists(TraceContext.HEADER))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("名称不能为空"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    @DisplayName("业务异常 → 200 + R{code=1000} + traceId")
    void bizExceptionReturnsUnifiedR() throws Exception {
        mvc.perform(get("/api/v1/demo/biz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.message").value("库存不足"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    @DisplayName("未捕获异常 → 500 + R{code=500} + traceId")
    void unknownExceptionReturnsUnifiedR() throws Exception {
        mvc.perform(get("/api/v1/demo/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("系统繁忙，请稍后重试"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @RestController
    static class DemoController {

        record CreateReq(@NotBlank(message = "名称不能为空") String name) {
        }

        @PostMapping("/api/v1/demo/create")
        public R<String> create(@Valid @RequestBody CreateReq req) {
            return R.ok(req.name());
        }

        @GetMapping("/api/v1/demo/biz")
        public R<Void> biz() {
            throw new BizException("库存不足");
        }

        @GetMapping("/api/v1/demo/boom")
        public R<Void> boom() {
            throw new IllegalStateException("故意的");
        }
    }
}