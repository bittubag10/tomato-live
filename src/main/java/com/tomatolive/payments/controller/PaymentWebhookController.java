package com.tomatolive.payments.controller;

import com.tomatolive.payments.dto.response.PaymentWebhookResponse;
import com.tomatolive.payments.service.PaymentWebhookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/payments")
@Tag(name = "Payments", description = "Payment provider webhook ingestion")
public class PaymentWebhookController {

    private final PaymentWebhookService paymentWebhookService;

    public PaymentWebhookController(PaymentWebhookService paymentWebhookService) {
        this.paymentWebhookService = paymentWebhookService;
    }

    @PostMapping("/webhook")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Process signed payment webhook event")
    public PaymentWebhookResponse handleWebhook(
            @RequestHeader(value = "X-Signature", required = false) String signature,
            @RequestBody(required = false) byte[] rawBody
    ) {
        return paymentWebhookService.processWebhook(signature, rawBody);
    }
}
