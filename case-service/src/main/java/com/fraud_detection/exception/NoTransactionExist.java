package com.fraud_detection.exception;

public class NoTransactionExist extends RuntimeException {
    public NoTransactionExist(String msg) {
        super(msg);
    }
}
