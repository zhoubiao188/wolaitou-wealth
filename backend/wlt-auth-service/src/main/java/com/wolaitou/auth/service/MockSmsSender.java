package com.wolaitou.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 未配置阿里云短信时使用：验证码输出到日志，并可通过接口响应回显。
 */
public class MockSmsSender implements SmsSender {

    private static final Logger log = LoggerFactory.getLogger(MockSmsSender.class);

    @Override
    public void send(String phone, String code) {
        log.info("[Mock SMS] phone={} code={}", phone, code);
    }

    @Override
    public boolean mock() {
        return true;
    }
}
