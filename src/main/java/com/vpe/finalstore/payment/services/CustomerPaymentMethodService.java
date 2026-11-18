package com.vpe.finalstore.payment.services;

import com.vpe.finalstore.customer.repositories.CustomerRepository;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.stripe.exception.StripeException;
import com.stripe.model.Customer;
import com.stripe.model.PaymentMethod;
import com.stripe.model.SetupIntent;
import com.stripe.param.CustomerCreateParams;
import com.stripe.param.SetupIntentCreateParams;
import com.vpe.finalstore.auth.config.AuthService;
import com.vpe.finalstore.payment.dtos.CustomerPaymentMethodDto;
import com.vpe.finalstore.payment.entities.CustomerPaymentMethod;
import com.vpe.finalstore.payment.mappers.CustomerPaymentMethodMapper;
import com.vpe.finalstore.payment.repositories.CustomerPaymentMethodRepository;
import com.vpe.finalstore.payment.repositories.PaymentMethodRepository;
import com.vpe.finalstore.users.entities.User;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@AllArgsConstructor
@Service
public class CustomerPaymentMethodService {
    private final CustomerRepository customerRepository;
    private final CustomerPaymentMethodRepository customerPaymentMethodRepository;
    private final AuthService authService;
    private final CustomerPaymentMethodMapper customerPaymentMethodMapper;

    @Transactional
    public List<CustomerPaymentMethodDto> getPaymentMethods() {
        var user = authService.getCurrentUser();

        if (user == null) {
            return List.of();
        }

        var customerId = user.getCustomer().getCustomerId();
        var paymentMethods = customerPaymentMethodRepository.findByCustomer_CustomerId(customerId);

        return customerPaymentMethodMapper.toDto(paymentMethods);
    }

    public Map<String, String> createSetupIntent() throws StripeException {
        var user = authService.getCurrentUser();

        SetupIntentCreateParams params = SetupIntentCreateParams.builder()
            // .setCustomer(stripeCustomerId)
            .setCustomer(getOrCreateStripeCustomer(user))
            .addPaymentMethodType("card")
            .setUsage(SetupIntentCreateParams.Usage.OFF_SESSION)
            .build();

        SetupIntent setupIntent = SetupIntent.create(params);

        return Map.of("client_secret", setupIntent.getClientSecret());
    }

    public void createPaymentMethod(String setupIntentId) {
        var user = authService.getCurrentUser();

        try {
            SetupIntent setupIntent = SetupIntent.retrieve(setupIntentId);

            if (!"succeeded".equals(setupIntent.getStatus())) {
                throw new IllegalStateException("SetupIntent has not succeeded");
            }

            var stripeCustomerId = getOrCreateStripeCustomer(user);

            if (!stripeCustomerId.equals(setupIntent.getCustomer())) {
                throw new SecurityException("SetupIntent does not belong to this customer");
            }

            var paymentMethodId = setupIntent.getPaymentMethod();
            var paymentMethod = PaymentMethod.retrieve(paymentMethodId);
            var card = paymentMethod.getCard();
            var record = new CustomerPaymentMethod();

            record.setStripeMethodId(paymentMethodId);
            record.setCustomer(user.getCustomer());
            record.setCardBrand(card.getBrand());
            record.setLast4(card.getLast4());
            record.setExpMonth(card.getExpMonth().intValue());
            record.setExpYear(card.getExpYear().intValue());
            record.setIsDefault(false);

            customerPaymentMethodRepository.save(record);

        } catch (StripeException e) {
            log.error("Error creating customer payment method", e);
            throw new RuntimeException("Unable to save payment method", e);
        }
    }

    @Transactional
    public void deletePaymentMethod(Integer methodId) {
        var user = authService.getCurrentUser();

        CustomerPaymentMethod paymentMethod = customerPaymentMethodRepository
            .findByMethodIdAndCustomer_CustomerId(methodId, user.getCustomer().getCustomerId())
            .orElseThrow(() ->
                new EntityNotFoundException("Payment method not found")
            );

        try {
            var stripePaymentMethod = PaymentMethod.retrieve(paymentMethod.getStripeMethodId());

            stripePaymentMethod.detach();

            customerPaymentMethodRepository.delete(paymentMethod);

        } catch (StripeException e) {
            log.error("Failed to detach payment method from Stripe", e);
            throw new RuntimeException("Unable to delete payment method", e);
        }
    }

    private String getOrCreateStripeCustomer(User user) throws StripeException {
        var stripeCustomerId = user.getCustomer().getStripeCustomerId();

        if (stripeCustomerId  != null) {
            return stripeCustomerId ;
        }

        CustomerCreateParams params = CustomerCreateParams.builder()
            .setEmail(user.getEmail())
            .build();

        Customer customer = Customer.create(params);

        user.getCustomer().setStripeCustomerId(customer.getId());
        customerRepository.save(user.getCustomer());

        return customer.getId();
    }
}
