package com.wolaitou.order.service;

import com.alipay.api.AlipayClient;
import com.alipay.api.domain.AlipayFundTransCommonQueryModel;
import com.alipay.api.domain.AlipayFundTransUniTransferModel;
import com.alipay.api.domain.Participant;
import com.alipay.api.request.AlipayFundTransCommonQueryRequest;
import com.alipay.api.request.AlipayFundTransUniTransferRequest;
import com.alipay.api.response.AlipayFundTransCommonQueryResponse;
import com.alipay.api.response.AlipayFundTransUniTransferResponse;
import com.wolaitou.order.config.AlipayProperties;
import com.wolaitou.order.domain.Withdrawal;
import com.wolaitou.order.dto.TransferResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.RoundingMode;

/**
 * 支付宝单笔转账到支付宝账户。同步返回 + 定时查单，无异步回调。
 */
@Service
public class AlipayTransferGateway {

    private static final Logger log = LoggerFactory.getLogger(AlipayTransferGateway.class);
    private static final String PRODUCT_CODE = "TRANS_ACCOUNT_NO_PWD";
    private static final String BIZ_SCENE = "DIRECT_TRANSFER";

    private final AlipayProperties properties;
    private final ObjectProvider<AlipayClient> alipayClientProvider;

    public AlipayTransferGateway(AlipayProperties properties,
                                 ObjectProvider<AlipayClient> alipayClientProvider) {
        this.properties = properties;
        this.alipayClientProvider = alipayClientProvider;
    }

    public TransferResult transfer(Withdrawal withdrawal) {
        AlipayClient client = alipayClientProvider.getIfAvailable();
        if (client == null) {
            return TransferResult.failed("支付宝提现未启用或配置不完整");
        }
        try {
            AlipayFundTransUniTransferModel model = new AlipayFundTransUniTransferModel();
            model.setOutBizNo(withdrawal.getWithdrawalNo());
            model.setTransAmount(withdrawal.getAmount().setScale(2, RoundingMode.HALF_UP).toPlainString());
            model.setProductCode(PRODUCT_CODE);
            model.setBizScene(BIZ_SCENE);
            model.setOrderTitle("我来投余额提现");
            model.setRemark("用户余额提现");

            Participant payee = new Participant();
            payee.setIdentity(withdrawal.getAccount());
            payee.setIdentityType("ALIPAY_LOGON_ID");
            if (StringUtils.hasText(withdrawal.getRealName())) {
                payee.setName(withdrawal.getRealName());
            }
            model.setPayeeInfo(payee);

            AlipayFundTransUniTransferRequest request = new AlipayFundTransUniTransferRequest();
            request.setBizModel(model);
            AlipayFundTransUniTransferResponse response = client.execute(request);

            if (response == null) {
                return TransferResult.failed("支付宝转账无响应");
            }
            String status = response.getStatus();
            if ("SUCCESS".equals(status) && response.isSuccess()) {
                return TransferResult.success(response.getOrderId(), response.getPayFundOrderId());
            }
            if ("DEALING".equals(status)) {
                return TransferResult.processing(response.getOrderId(), response.getPayFundOrderId());
            }
            String reason = StringUtils.hasText(response.getSubMsg()) ? response.getSubMsg() : response.getMsg();
            log.warn("支付宝转账失败 withdrawalNo={} code={} status={} reason={}",
                    withdrawal.getWithdrawalNo(), response.getCode(), status, reason);
            return TransferResult.failed(StringUtils.hasText(reason) ? reason : "支付宝转账失败");
        } catch (Exception ex) {
            // 网络超时等异常可能发生在请求已到达支付宝之后，不能直接判定失败并退款，
            // 交给定时查单确认最终状态，避免重复打款。
            log.error("支付宝转账异常，转入查单确认 withdrawalNo={}: {}",
                    withdrawal.getWithdrawalNo(), ex.getMessage(), ex);
            return TransferResult.processing(null, null);
        }
    }

    public TransferResult query(String outBizNo) {
        AlipayClient client = alipayClientProvider.getIfAvailable();
        if (client == null) {
            return TransferResult.processing(null, null);
        }
        try {
            AlipayFundTransCommonQueryModel model = new AlipayFundTransCommonQueryModel();
            model.setOutBizNo(outBizNo);
            model.setProductCode(PRODUCT_CODE);
            AlipayFundTransCommonQueryRequest request = new AlipayFundTransCommonQueryRequest();
            request.setBizModel(model);
            AlipayFundTransCommonQueryResponse response = client.execute(request);
            if (response == null) {
                return TransferResult.processing(null, null);
            }
            String status = response.getStatus();
            if ("SUCCESS".equals(status)) {
                return TransferResult.success(response.getOrderId(), response.getPayFundOrderId());
            }
            if ("FAIL".equals(status)) {
                String reason = StringUtils.hasText(response.getSubMsg()) ? response.getSubMsg() : "支付宝转账失败";
                return TransferResult.failed(reason);
            }
            return TransferResult.processing(response.getOrderId(), response.getPayFundOrderId());
        } catch (Exception ex) {
            log.warn("支付宝转账查单失败 outBizNo={}: {}", outBizNo, ex.getMessage());
            return TransferResult.processing(null, null);
        }
    }
}
