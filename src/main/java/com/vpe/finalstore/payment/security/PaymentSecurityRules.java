package com.vpe.finalstore.payment.security;

import com.vpe.finalstore.common.SecurityRules;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

@Component
public class PaymentSecurityRules implements SecurityRules {

    @Override
    public void configure(
        AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry registry
    ) {
        registry
            // Webhook endpoint must be publicly accessible for Stripe
            .requestMatchers(HttpMethod.POST, "/api/webhooks/stripe").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/payments/create").permitAll()

            // Payment endpoints
            .requestMatchers(HttpMethod.GET, "/api/payments/*").authenticated()
            .requestMatchers(HttpMethod.GET, "/api/payments/verify/*").authenticated()

            // Customer payment methods
            .requestMatchers(HttpMethod.GET, "/api/customer-payment-methods").authenticated()
            .requestMatchers(HttpMethod.POST, "/api/customer-payment-methods").authenticated()
            .requestMatchers(HttpMethod.POST, "/api/customer-payment-methods/*").authenticated()
            .requestMatchers(HttpMethod.DELETE, "/api/customer-payment-methods/*").authenticated();

    }
}

