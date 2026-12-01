package com.gymsaas.payment.controller;

import com.gymsaas.common.api.R;
import com.gymsaas.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/pay/notify")
@RequiredArgsConstructor
public class PaymentNotifyController {

    private final PaymentService paymentService;

    @PostMapping("/{channel}/{tenantCode}")
    public R<Map<String, Object>> notify(@PathVariable String channel,
                                         @PathVariable String tenantCode,
                                         @RequestBody(required = false) String body,
                                         @RequestHeader Map<String, String> headers) {
        return R.ok(paymentService.handleNotify(tenantCode, channel.toUpperCase(),
                body == null ? "{}" : body, headers));
    }
}
