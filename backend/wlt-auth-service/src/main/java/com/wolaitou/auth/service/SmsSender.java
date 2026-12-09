package com.wolaitou.auth.service;

public interface SmsSender {

    void send(String phone, String code);

    boolean mock();
}
