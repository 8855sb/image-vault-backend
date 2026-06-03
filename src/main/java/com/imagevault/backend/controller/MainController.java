package com.imagevault.backend.controller;


import com.imagevault.backend.common.BaseResponse;
import com.imagevault.backend.common.ResultUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/")
public class MainController {

    /**
     * 健康检查,检查网络项目有没有正常运行
     *
     * @return
     */

    @GetMapping("/health")
    public BaseResponse<Map<String, Object>> health() {
        Map<String, Object> health = new LinkedHashMap<>();
        health.put("status", "ok");
        health.put("service", "image-vault-backend");
        health.put("timestamp", Instant.now().toString());
        return ResultUtils.success(health);
    }

}
