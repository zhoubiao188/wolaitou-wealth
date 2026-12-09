package com.wolaitou.admin.client;

import com.wolaitou.admin.dto.UserStats;
import com.wolaitou.common.api.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "wlt-user-service", path = "/internal/users")
public interface UserStatsClient {

    @GetMapping("/stats")
    ApiResponse<UserStats> stats();
}
