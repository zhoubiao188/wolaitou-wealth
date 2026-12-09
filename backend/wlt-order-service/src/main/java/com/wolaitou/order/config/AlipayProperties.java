package com.wolaitou.order.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 支付宝沙箱/生产配置。默认关闭，未配置时回退到本地模拟支付。
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "wlt.payment.alipay")
public class AlipayProperties {

    private boolean enabled = false;

    /**
     * 是否启用支付宝提现（单笔转账）。要求同时启用支付宝支付以复用同一个 AlipayClient。
     */
    private boolean transferEnabled = false;

    private String appId;
    private String privateKey;
    private String privateKeyPath;
    private String alipayPublicKey;
    private String alipayPublicKeyPath;

    /**
     * 沙箱网关默认使用支付宝新版沙箱地址，可通过环境变量切换为生产网关。
     */
    private String gatewayUrl = "https://openapi-sandbox.dl.alipaydev.com/gateway.do";

    private String notifyUrl;
    private String signType = "RSA2";
    private String charset = "UTF-8";
    private String subjectPrefix = "我来投理财申购";

    public String resolvedPrivateKey() {
        return resolveKey(privateKey, privateKeyPath, "应用私钥");
    }

    public String resolvedAlipayPublicKey() {
        return resolveKey(alipayPublicKey, alipayPublicKeyPath, "支付宝公钥");
    }

    public void validate() {
        if (transferEnabled && !enabled) {
            throw new IllegalStateException("支付宝提现已启用，但未启用支付宝支付；请同时设置 ALIPAY_ENABLED=true");
        }
        if (!enabled) {
            return;
        }
        if (!StringUtils.hasText(appId)) {
            throw new IllegalStateException("支付宝已启用，但未配置 ALIPAY_APP_ID");
        }
        if (!StringUtils.hasText(gatewayUrl)) {
            throw new IllegalStateException("支付宝已启用，但未配置 ALIPAY_GATEWAY_URL");
        }
        resolvedPrivateKey();
        resolvedAlipayPublicKey();
    }

    private String resolveKey(String inline, String path, String label) {
        String raw;
        if (StringUtils.hasText(path)) {
            try {
                raw = Files.readString(Path.of(path));
            } catch (IOException ex) {
                throw new IllegalStateException("读取支付宝" + label + "文件失败: " + path, ex);
            }
        } else if (StringUtils.hasText(inline)) {
            raw = inline;
        } else {
            throw new IllegalStateException("未配置支付宝" + label
                    + "，请设置环境变量或对应的 key 文件路径");
        }
        // 兼容 PEM 头、换行转义与环境变量中的空白
        return raw.replace("\\n", "\n")
                .replaceAll("-----BEGIN [A-Z ]+-----", "")
                .replaceAll("-----END [A-Z ]+-----", "")
                .replaceAll("\\s+", "");
    }
}
