package com.chengtai.fashionmgmt.module.fin.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** 财务收付款规则配置。 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.fin")
public class FinPaymentProperties {
    /**
     * 付款/费用支出是否强制校验公共账户余额。
     * 默认开启；历史数据未平或需要先付款后补流水时，可用环境变量 PAYMENT_BALANCE_CHECK=false 临时关闭。
     */
    private boolean paymentBalanceCheck = true;
}
