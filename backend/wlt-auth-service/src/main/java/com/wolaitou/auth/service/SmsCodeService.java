package com.wolaitou.auth.service;

import com.wolaitou.common.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SmsCodeService {

    private static final Duration TTL = Duration.ofMinutes(5);
    private static final Duration RESEND_INTERVAL = Duration.ofSeconds(60);

    private final Map<String, CodeEntry> codes = new ConcurrentHashMap<>();
    private final Map<String, Instant> lastSentAt = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final SmsSender smsSender;

    @Value("${wlt.sms.expose-code:true}")
    private boolean exposeCode;

    public SmsCodeService(SmsSender smsSender) {
        this.smsSender = smsSender;
    }

    public SmsCodeIssue issue(String phone) {
        Instant now = Instant.now();
        Instant last = lastSentAt.get(phone);
        if (last != null && last.plus(RESEND_INTERVAL).isAfter(now)) {
            throw new BusinessException(429, "验证码发送过于频繁，请稍后再试");
        }

        String code = String.format("%06d", random.nextInt(1_000_000));
        codes.put(phone, new CodeEntry(code, now.plus(TTL)));
        try {
            smsSender.send(phone, code);
        } catch (RuntimeException ex) {
            codes.remove(phone);
            throw ex;
        }
        lastSentAt.put(phone, now);

        if (codes.size() > 5000) {
            codes.entrySet().removeIf(entry -> entry.getValue().expiresAt().isBefore(now));
            lastSentAt.entrySet().removeIf(entry -> entry.getValue().plus(TTL).isBefore(now));
        }
        return new SmsCodeIssue(code, (int) TTL.toSeconds());
    }

    public boolean verify(String phone, String code) {
        CodeEntry entry = codes.get(phone);
        if (entry == null) {
            return false;
        }
        if (entry.expiresAt().isBefore(Instant.now())) {
            codes.remove(phone);
            return false;
        }
        if (!entry.code().equals(code)) {
            return false;
        }
        codes.remove(phone);
        return true;
    }

    public boolean isExposeCode() {
        return exposeCode && smsSender.mock();
    }

    public String provider() {
        return smsSender.mock() ? "MOCK" : "ALIYUN";
    }

    private record CodeEntry(String code, Instant expiresAt) {
    }

    public record SmsCodeIssue(String code, int expiresIn) {
    }
}
