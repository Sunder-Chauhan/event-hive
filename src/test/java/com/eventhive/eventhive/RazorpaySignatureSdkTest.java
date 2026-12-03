package com.eventhive.eventhive;

import com.razorpay.Utils;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RazorpaySignatureSdkTest {

    @Test
    void verifiesValidAndRejectsTamperedRazorpaySignature() throws Exception {
        String orderId = "order_test_123456";
        String paymentId = "pay_test_987654";
        String testSecret = "synthetic_test_secret_key";

        String payload = orderId + "|" + paymentId;
        Mac sha256Hmac = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKey = new SecretKeySpec(testSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        sha256Hmac.init(secretKey);
        byte[] hashBytes = sha256Hmac.doFinal(payload.getBytes(StandardCharsets.UTF_8));

        StringBuilder hex = new StringBuilder();
        for (byte b : hashBytes) {
            hex.append(String.format("%02x", b));
        }

        JSONObject validOptions = new JSONObject();
        validOptions.put("razorpay_order_id", orderId);
        validOptions.put("razorpay_payment_id", paymentId);
        validOptions.put("razorpay_signature", hex.toString());
        assertTrue(Utils.verifyPaymentSignature(validOptions, testSecret));

        JSONObject tamperedOptions = new JSONObject();
        tamperedOptions.put("razorpay_order_id", orderId);
        tamperedOptions.put("razorpay_payment_id", paymentId);
        tamperedOptions.put("razorpay_signature", "tampered_invalid_signature");
        assertFalse(Utils.verifyPaymentSignature(tamperedOptions, testSecret));
    }
}
