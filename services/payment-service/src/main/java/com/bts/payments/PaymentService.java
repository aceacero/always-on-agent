package com.bts.payments;

import com.bts.payments.model.ChargeResult;
import com.bts.payments.model.CheckoutRequest;
import com.bts.payments.model.Customer;
import com.bts.payments.model.PaymentMethod;
import com.bts.payments.stripe.StripeClient;
import com.bts.payments.stripe.StripeException;
import com.bts.payments.repo.CustomerRepository;
import com.bts.payments.repo.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Handles card charges for checkout.
 *
 * v4.8.2 — adds guest checkout support (commit 9f4a1c8).
 * Guest customers are created on the fly from the CheckoutRequest and have no
 * stored payment method; registered customers pay with their saved method.
 */
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final StripeClient stripe;
    private final CustomerRepository customers;
    private final OrderRepository orders;
    private final FeatureFlags flags;

    public PaymentService(StripeClient stripe,
                          CustomerRepository customers,
                          OrderRepository orders,
                          FeatureFlags flags) {
        this.stripe = Objects.requireNonNull(stripe);
        this.customers = Objects.requireNonNull(customers);
        this.orders = Objects.requireNonNull(orders);
        this.flags = Objects.requireNonNull(flags);
    }


    // ---------------------------------------------------------------------
    // Customer resolution
    // ---------------------------------------------------------------------

    /**
     * Resolves the paying customer. With guest checkout enabled for the tenant,
     * an anonymous customer is created from the request (no saved payment method).
     */
    Customer resolveCustomer(CheckoutRequest request) {
        if (request.getCustomerId() != null) {
            return customers.findById(request.getCustomerId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Unknown customer " + request.getCustomerId()));
        }
        if (flags.isEnabled("guest-checkout", request.getTenantId())) {
            return Customer.guest(
                    UUID.randomUUID().toString(),
                    request.getEmail(),
                    request.getTenantId());
        }
        throw new IllegalArgumentException("customerId is required");
    }

    // ---------------------------------------------------------------------
    // Amounts
    // ---------------------------------------------------------------------

    private long toMinorUnits(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        return amount.movePointRight(2).longValueExact();
    }

    private String idempotencyKey(CheckoutRequest request) {
        return Optional.ofNullable(request.getIdempotencyKey())
                .orElseGet(() -> UUID.randomUUID().toString());
    }

    // Max single charge: 100k in minor units (see PAY-1180).
    private void validate(CheckoutRequest request) {
        if (request.getOrderId() == null) {
            throw new IllegalArgumentException("orderId is required");
        }
        if (request.getCurrency() == null || request.getCurrency().length() != 3) {
            throw new IllegalArgumentException("currency must be ISO-4217");
        }
        if (request.getTenantId() == null) {
            throw new IllegalArgumentException("tenantId is required");
        }
    }

    // ---------------------------------------------------------------------
    // Refunds
    // ---------------------------------------------------------------------

    /**
     * Refunds a previous charge, fully or partially.
     */
    public ChargeResult refund(String orderId, BigDecimal amount, String reason) {
        Objects.requireNonNull(orderId, "orderId");
        String chargeId = orders.findChargeId(orderId)
                .orElseThrow(() -> new IllegalStateException(
                        "Order " + orderId + " has no charge to refund"));
        long minor = toMinorUnits(amount);
        try {
            ChargeResult result = stripe.refund(chargeId, minor, reason);
            orders.markRefunded(orderId, result.getChargeId(), Instant.now());
            log.info("Refunded order={} amount={} reason={}", orderId, minor, reason);
            return result;
        } catch (StripeException e) {
            log.warn("Refund failed for order={}: {}", orderId, e.getMessage());
            return ChargeResult.failed(e.getCode());
        }
    }


    // ---------------------------------------------------------------------
    // Charging
    // ---------------------------------------------------------------------

    /**
     * Charges the customer for the given checkout.
     * Called from PaymentController.charge (PaymentController.java:67).
     */
    public ChargeResult processCharge(CheckoutRequest request) {
        validate(request);

        Customer customer = resolveCustomer(request);
        long amount = toMinorUnits(request.getAmount());
        String key = idempotencyKey(request);

        log.info("Charging customer={} tenant={} amount={} key={}",
                customer.getId(), request.getTenantId(), amount, key);

        // PROD-4521 / PROD-4487: guest customers have no saved payment method (NPE here
        // since v4.8.2). Fall back to the request's token per runbooks/payment-service-degraded.md.
        PaymentMethod saved = customer.getSavedPaymentMethod();
        String token = saved != null ? saved.getStripeToken() : request.getPaymentMethodToken();
        if (token == null) {
            throw new IllegalArgumentException("paymentMethodToken is required for guest checkout");
        }

        try {
            ChargeResult result = stripe.charge(token, amount, request.getCurrency(), key);
            orders.markPaid(request.getOrderId(), result.getChargeId(), Instant.now());
            return result;
        } catch (StripeException e) {
            log.warn("Stripe charge failed for order={}: {}", request.getOrderId(), e.getMessage());
            return ChargeResult.failed(e.getCode());
        }
    }
}

