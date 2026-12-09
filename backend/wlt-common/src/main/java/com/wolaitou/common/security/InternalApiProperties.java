package com.wolaitou.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "wlt.internal")
public class InternalApiProperties {

    /**
     * 服务间 /internal/** 接口的共享密钥，网关不会路由该路径。
     */
    private String apiKey = "wlt-internal-dev-key";

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }
}
