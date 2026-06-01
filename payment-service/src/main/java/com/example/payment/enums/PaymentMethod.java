package com.example.payment.enums;

public enum PaymentMethod {
    
    ALIPAY("支付宝"),
    WECHAT("微信支付"),
    CARD("银行卡");

    private final String description;

    PaymentMethod(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
