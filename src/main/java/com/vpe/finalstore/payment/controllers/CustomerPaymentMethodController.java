package com.vpe.finalstore.payment.controllers;

import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentMethod;
import com.stripe.model.SetupIntent;
import com.stripe.param.SetupIntentCreateParams;
import com.vpe.finalstore.auth.config.AuthService;
import com.vpe.finalstore.payment.dtos.CustomerPaymentMethodCreateDto;
import com.vpe.finalstore.payment.dtos.CustomerPaymentMethodDto;
import com.vpe.finalstore.payment.entities.CustomerPaymentMethod;
import com.vpe.finalstore.payment.services.CustomerPaymentMethodService;
import com.vpe.finalstore.users.services.UserService;

import io.swagger.v3.oas.annotations.Operation;
import lombok.AllArgsConstructor;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@AllArgsConstructor
@RestController
@RequestMapping("/api/customer-payment-methods")
public class CustomerPaymentMethodController {
    private final CustomerPaymentMethodService customerPaymentMethodService;

    @Operation(summary = "Get customer payment methods")
    @GetMapping
    public ResponseEntity<List<CustomerPaymentMethodDto>> getPayment() {
        return ResponseEntity.ok(customerPaymentMethodService.getPaymentMethods());
    }

    @Operation(summary = "Create Stripe setup intent")
    @PostMapping("/create-setup-intent")
    public ResponseEntity<Map<String, String>> createSetupIntent() throws StripeException {
        return ResponseEntity.ok(customerPaymentMethodService.createSetupIntent());
    }

    @PostMapping
    public ResponseEntity<Void> savePaymentMethod(@RequestBody CustomerPaymentMethodCreateDto body) {
        customerPaymentMethodService.createPaymentMethod(body.getSetupIntentId());

        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{methodId}")
    public ResponseEntity<Void> deletePaymentMethod(@PathVariable Integer methodId) {
        customerPaymentMethodService.deletePaymentMethod(methodId);
        return ResponseEntity.noContent().build();
    }
}
