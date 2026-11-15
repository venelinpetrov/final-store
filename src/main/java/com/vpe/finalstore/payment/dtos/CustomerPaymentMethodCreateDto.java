package com.vpe.finalstore.payment.dtos;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CustomerPaymentMethodCreateDto {
    private String setupIntentId;
}
