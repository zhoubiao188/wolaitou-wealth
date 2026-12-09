package com.wolaitou.order.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.annotations.SerializedName;
import com.wechat.pay.java.core.http.AbstractHttpClient;
import com.wechat.pay.java.core.http.HttpMethod;
import com.wechat.pay.java.core.http.HttpRequest;
import com.wechat.pay.java.core.http.JsonRequestBody;
import com.wechat.pay.java.core.notification.NotificationParser;
import com.wechat.pay.java.core.notification.RequestParam;
import com.wechat.pay.java.service.payments.model.Transaction;
import com.wechat.pay.java.service.payments.nativepay.NativePayService;
import com.wechat.pay.java.service.payments.nativepay.model.Amount;
import com.wechat.pay.java.service.payments.nativepay.model.PrepayRequest;
import com.wechat.pay.java.service.payments.nativepay.model.PrepayResponse;
import com.wechat.pay.java.service.payments.nativepay.model.QueryOrderByOutTradeNoRequest;
import com.wolaitou.common.exception.BusinessException;
import com.wolaitou.order.config.WechatPayProperties;
import com.wolaitou.order.domain.Withdrawal;
import com.wolaitou.order.dto.TransferResult;
import lombok.Getter;
import lombok.Setter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 微信支付 v3：Native 扫码充值 + 商家转账提现。
 */
@Service
public class WechatPayGateway {

    private static final Logger log = LoggerFactory.getLogger(WechatPayGateway.class);
    private static final String NATIVE_PATH = "/v3/pay/transactions/native";
    private static final String TRANSFER_PATH = "/v3/fund-app/mch-transfer/transfer-bills";
    private static final DateTimeFormatter EXPIRE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");

    private final WechatPayProperties properties;
    private final ObjectProvider<NativePayService> nativePayServiceProvider;
    private final ObjectProvider<AbstractHttpClient> httpClientProvider;
    private final ObjectProvider<NotificationParser> notificationParserProvider;
    private final ObjectMapper objectMapper;

    public WechatPayGateway(WechatPayProperties properties,
                            ObjectProvider<NativePayService> nativePayServiceProvider,
                            ObjectProvider<AbstractHttpClient> httpClientProvider,
                            ObjectProvider<NotificationParser> notificationParserProvider,
                            ObjectMapper objectMapper) {
        this.properties = properties;
        this.nativePayServiceProvider = nativePayServiceProvider;
        this.httpClientProvider = httpClientProvider;
        this.notificationParserProvider = notificationParserProvider;
        this.objectMapper = objectMapper;
    }

    public QrPayResult precreate(String paymentNo, BigDecimal amount, String subject, String attach) {
        NativePayService service = requireNativePayService();
        PrepayRequest request = new PrepayRequest();
        request.setAppid(properties.getAppId());
        request.setMchid(properties.getMchId());
        request.setDescription(truncate(subject, 127));
        request.setOutTradeNo(paymentNo);
        request.setNotifyUrl(properties.getNotifyUrl());
        request.setTimeExpire(ZonedDateTime.now().plusMinutes(15).format(EXPIRE_FORMAT));
        if (StringUtils.hasText(attach)) {
            request.setAttach(truncate(attach, 128));
        }
        Amount money = new Amount();
        money.setTotal(toCents(amount));
        money.setCurrency("CNY");
        request.setAmount(money);

        PrepayResponse response = service.prepay(request);
        if (response == null || !StringUtils.hasText(response.getCodeUrl())) {
            throw new BusinessException(502, "微信支付下单失败：未返回二维码");
        }
        return new QrPayResult(response.getCodeUrl());
    }

    public TradeQueryResult query(String paymentNo) {
        NativePayService service = requireNativePayService();
        QueryOrderByOutTradeNoRequest request = new QueryOrderByOutTradeNoRequest();
        request.setMchid(properties.getMchId());
        request.setOutTradeNo(paymentNo);
        try {
            Transaction transaction = service.queryOrderByOutTradeNo(request);
            if (transaction == null) {
                return new TradeQueryResult(false, null, null, "NOT_FOUND");
            }
            Transaction.TradeStateEnum tradeState = transaction.getTradeState();
            boolean paid = tradeState == Transaction.TradeStateEnum.SUCCESS;
            String buyerId = transaction.getPayer() == null ? null : transaction.getPayer().getOpenid();
            return new TradeQueryResult(
                    paid,
                    transaction.getTransactionId(),
                    buyerId,
                    tradeState == null ? null : tradeState.name()
            );
        } catch (Exception ex) {
            log.warn("微信支付查单失败 paymentNo={}: {}", paymentNo, ex.getMessage());
            return new TradeQueryResult(false, null, null, "QUERY_FAILED");
        }
    }

    public TransferResult createTransfer(Withdrawal withdrawal, String openid) {
        if (!StringUtils.hasText(openid)) {
            return TransferResult.failed("微信 openid 为空，无法发起商家转账");
        }
        AbstractHttpClient client = requireHttpClient();
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("appid", properties.getAppId());
            body.put("out_bill_no", withdrawal.getWithdrawalNo());
            body.put("transfer_scene_id", properties.getTransferSceneId());
            body.put("openid", openid);
            body.put("transfer_amount", toCents(withdrawal.getAmount()));
            body.put("transfer_remark", truncate(properties.getTransferRemark(), 32));
            body.put("transfer_scene_report_infos", sceneReportInfos());
            if (StringUtils.hasText(properties.getTransferNotifyUrl())) {
                body.put("notify_url", properties.getTransferNotifyUrl());
            }
            if (StringUtils.hasText(withdrawal.getRealName())) {
                body.put("user_name", withdrawal.getRealName());
            }
            body.put("user_recv_perception", "余额提现");

            HttpRequest request = new HttpRequest.Builder()
                    .httpMethod(HttpMethod.POST)
                    .url(properties.getGatewayUrl() + TRANSFER_PATH)
                    .addHeader("Accept", "application/json")
                    .addHeader("Content-Type", "application/json")
                    .body(new JsonRequestBody.Builder()
                            .body(objectMapper.writeValueAsString(body))
                            .build())
                    .build();

            TransferBillResponse response = client.execute(request, TransferBillResponse.class).getServiceResponse();
            if (response == null) {
                return TransferResult.failed("微信商家转账无响应");
            }
            return new TransferResult(
                    normalizeState(response.getState()),
                    response.getTransferBillNo(),
                    response.getTransferBillNo(),
                    response.getPackageInfo(),
                    response.getFailReason()
            );
        } catch (Exception ex) {
            // 网络超时等异常可能发生在微信已建单之后，不能直接判定失败并解冻，
            // 交给定时查单确认最终状态，避免重复打款。
            log.error("微信商家转账发起异常，转入查单确认 withdrawalNo={}: {}",
                    withdrawal.getWithdrawalNo(), ex.getMessage(), ex);
            return TransferResult.processing(null, null);
        }
    }

    public TransferResult queryTransfer(String outBillNo) {
        AbstractHttpClient client = requireHttpClient();
        try {
            String url = properties.getGatewayUrl()
                    + TRANSFER_PATH
                    + "/out-bill-no/" + URLEncoder.encode(outBillNo, StandardCharsets.UTF_8)
                    + "?mchid=" + URLEncoder.encode(properties.getMchId(), StandardCharsets.UTF_8);
            HttpRequest request = new HttpRequest.Builder()
                    .httpMethod(HttpMethod.GET)
                    .url(url)
                    .addHeader("Accept", "application/json")
                    .build();
            TransferBillResponse response = client.execute(request, TransferBillResponse.class).getServiceResponse();
            if (response == null) {
                return TransferResult.processing(null, null);
            }
            return new TransferResult(
                    normalizeState(response.getState()),
                    response.getTransferBillNo(),
                    response.getTransferBillNo(),
                    response.getPackageInfo(),
                    response.getFailReason()
            );
        } catch (Exception ex) {
            log.warn("微信商家转账查单失败 outBillNo={}: {}", outBillNo, ex.getMessage());
            return TransferResult.processing(null, null);
        }
    }

    public <T> T parseNotification(String body,
                                   String serialNumber,
                                   String nonce,
                                   String signature,
                                   String signType,
                                   String timestamp,
                                   Class<T> type) {
        NotificationParser parser = notificationParserProvider.getIfAvailable();
        if (parser == null) {
            throw new BusinessException(503, "微信支付未启用或配置不完整");
        }
        RequestParam requestParam = new RequestParam.Builder()
                .serialNumber(serialNumber)
                .nonce(nonce)
                .signature(signature)
                .signType(signType)
                .timestamp(timestamp)
                .body(body)
                .build();
        return parser.parse(requestParam, type);
    }

    private NativePayService requireNativePayService() {
        NativePayService service = nativePayServiceProvider.getIfAvailable();
        if (service == null) {
            throw new BusinessException(503, "微信扫码支付未启用或配置不完整");
        }
        return service;
    }

    private AbstractHttpClient requireHttpClient() {
        AbstractHttpClient client = httpClientProvider.getIfAvailable();
        if (client == null) {
            throw new BusinessException(503, "微信提现未启用或配置不完整");
        }
        return client;
    }

    private List<Map<String, String>> sceneReportInfos() {
        List<Map<String, String>> infos = new ArrayList<>();
        if (properties.getTransferSceneReportInfos() != null) {
            for (WechatPayProperties.TransferSceneReportInfo info : properties.getTransferSceneReportInfos()) {
                if (!StringUtils.hasText(info.getInfoType())) {
                    continue;
                }
                Map<String, String> item = new LinkedHashMap<>();
                item.put("info_type", info.getInfoType());
                item.put("info_content", info.getInfoContent() == null ? "" : info.getInfoContent());
                infos.add(item);
            }
        }
        return infos;
    }

    private int toCents(BigDecimal amount) {
        try {
            return amount.movePointRight(2).intValueExact();
        } catch (ArithmeticException ex) {
            throw new BusinessException(400, "金额精度不合法");
        }
    }

    private String normalizeState(String state) {
        return StringUtils.hasText(state) ? state : "PROCESSING";
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }

    public record QrPayResult(String qrCode) {
    }

    public record TradeQueryResult(boolean paid, String tradeNo, String buyerId, String tradeState) {
    }

    @Getter
    @Setter
    public static class TransferBillResponse {
        @SerializedName("out_bill_no")
        private String outBillNo;
        @SerializedName("transfer_bill_no")
        private String transferBillNo;
        @SerializedName("create_time")
        private String createTime;
        @SerializedName("state")
        private String state;
        @SerializedName("package_info")
        private String packageInfo;
        @SerializedName("fail_reason")
        private String failReason;
    }

    @Getter
    @Setter
    public static class TransactionNotify {
        @SerializedName("appid")
        private String appid;
        @SerializedName("mchid")
        private String mchid;
        @SerializedName("out_trade_no")
        private String outTradeNo;
        @SerializedName("transaction_id")
        private String transactionId;
        @SerializedName("trade_state")
        private String tradeState;
        @SerializedName("amount")
        private NotifyAmount amount;
        @SerializedName("payer")
        private NotifyPayer payer;
    }

    @Getter
    @Setter
    public static class NotifyAmount {
        @SerializedName("total")
        private Integer total;
    }

    @Getter
    @Setter
    public static class NotifyPayer {
        @SerializedName("openid")
        private String openid;
    }

    @Getter
    @Setter
    public static class TransferNotify {
        @SerializedName("out_bill_no")
        private String outBillNo;
        @SerializedName("transfer_bill_no")
        private String transferBillNo;
        @SerializedName("state")
        private String state;
        @SerializedName("transfer_amount")
        private Integer transferAmount;
        @SerializedName("fail_reason")
        private String failReason;
    }
}
