package com.wolaitou.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "wlt.security")
public class WltSecurityProperties {

    /**
     * 各服务额外开放的匿名访问路径（在默认健康检查、Swagger 路径之外）。
     */
    private List<String> permitAll = new ArrayList<>();

    public List<String> getPermitAll() {
        return permitAll;
    }

    public void setPermitAll(List<String> permitAll) {
        this.permitAll = permitAll;
    }
}
