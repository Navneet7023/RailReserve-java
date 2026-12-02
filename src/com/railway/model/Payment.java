package com.railway.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Payment {
    private final String transactionId;
    private final String method;
    private final double amount;
    private String status;
    private double cancellationFee;
    private double refundAmount;
    private String refundId;
    private String cancellationWindow;
    private final String paidAt;

    public Payment(String transactionId, String method, double amount) {
        this.transactionId = transactionId;
        this.method = (method == null || method.isBlank()) ? "UPI" : method.trim();
        this.amount = Math.round(amount * 100.0) / 100.0;
        this.status = "PAID";
        this.cancellationFee = 0.0;
        this.refundAmount = 0.0;
        this.refundId = "";
        this.cancellationWindow = "";
        this.paidAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    public void processRefund(String refundId, double cancellationFee, double refundAmount, String cancellationWindow) {
        this.refundId = refundId;
        this.cancellationFee = Math.round(cancellationFee * 100.0) / 100.0;
        this.refundAmount = Math.round(refundAmount * 100.0) / 100.0;
        this.cancellationWindow = cancellationWindow == null ? "" : cancellationWindow;
        if (this.refundAmount <= 0.0) {
            this.status = "NO_REFUND";
        } else if (this.refundAmount >= this.amount) {
            this.status = "REFUNDED";
        } else {
            this.status = "PARTIAL_REFUND";
        }
    }

    public String getTransactionId() { return transactionId; }
    public String getMethod() { return method; }
    public double getAmount() { return amount; }
    public String getStatus() { return status; }
    public double getCancellationFee() { return cancellationFee; }
    public double getRefundAmount() { return refundAmount; }
    public String getRefundId() { return refundId; }
    public String getCancellationWindow() { return cancellationWindow; }
    public String getPaidAt() { return paidAt; }
}
