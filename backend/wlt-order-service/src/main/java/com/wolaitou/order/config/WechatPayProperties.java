package com.wolaitou.order.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 微信支付 v3 配置。Native 扫码充值与商家转账共用同一套商户参数。
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "wlt.payment.wechat")
public class WechatPayProperties {

    /**
     * 是否启用微信 Native 扫码充值。
     */
    private boolean enabled = false;

    /**
     * 是否启用微信「商家转账」提现。需商户号开通对应产品。
     */
    private boolean transferEnabled = false;

    private String appId;
    private String mchId;
    private String apiV3Key;
    private String merchantSerialNumber;
    private String privateKey;
    private String privateKeyPath;

    private String gatewayUrl = "https://api.mch.weixin.qq.com";
    private String notifyUrl;
    private String transferNotifyUrl;
    private String subjectPrefix = "我来投账户充值";
    private String transferRemark = "我来投余额提现";

    /**
     * 商家转账场景 ID，以微信商户平台报备结果为准。
     */
    private String transferSceneId;

    /**
     * 场景报备信息，例如岗位类型、工作年限等，以商户平台要求为准。
     */
    private List<TransferSceneReportInfo> transferSceneReportInfos = new ArrayList<>();

    private int connectTimeoutMs = 5000;
    private int readTimeoutMs = 10000;

    public boolean isActive() {
        return enabled || transferEnabled;
    }

    public String resolvedPrivateKey() {
        if (StringUtils.hasText(privateKeyPath)) {
            try {
                return Files.readString(Path.of(privateKeyPath)).trim();
            } catch (IOException ex) {
                throw new IllegalStateException("读取微信支付商户私钥失败: " + privateKeyPath, ex);
            }
        }
        if (StringUtils.hasText(privateKey)) {
            return privateKey.replace("\\n", "\n").trim();
        }
        throw new IllegalStateException("未配置微信支付商户私钥，请设置 WECHAT_PAY_PRIVATE_KEY_PATH 或 WECHAT_PAY_PRIVATE_KEY");
    }

    public void validate() {
        if (!isActive()) {
            return;
        }
        require(appId, "WECHAT_PAY_APP_ID / WECHAT_APP_ID");
        require(mchId, "WECHAT_PAY_MCH_ID");
        require(apiV3Key, "WECHAT_PAY_API_V3_KEY");
        if (apiV3Key.length() != 32) {
            throw new IllegalStateException("WECHAT_PAY_API_V3_KEY 必须是 32 位字符串");
        }
        require(merchantSerialNumber, "WECHAT_PAY_MERCHANT_SERIAL_NO");
        resolvedPrivateKey();
        if (enabled && !StringUtils.hasText(notifyUrl)) {
            throw new IllegalStateException("微信支付已启用，但未配置 WECHAT_PAY_NOTIFY_URL");
        }
        if (transferEnabled) {
            require(transferSceneId, "WECHAT_TRANSFER_SCENE_ID");
            if (transferSceneReportInfos == null || transferSceneReportInfos.isEmpty()) {
                throw new IllegalStateException("微信提现已启用，但未配置 WECHAT_TRANSFER_SCENE_REPORT_INFOS");
            }
        }
    }

    private void require(String value, String name) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalStateException("微信支付缺少配置: " + name);
        }
    }

    @Getter
    @Setter
    public static class TransferSceneReportInfo {
        private String infoType;
        private String infoContent;
    }
}
