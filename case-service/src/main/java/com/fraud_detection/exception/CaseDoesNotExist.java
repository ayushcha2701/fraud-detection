package com.fraud_detection.exception;

public class CaseDoesNotExist extends RuntimeException {
           public CaseDoesNotExist(String msg) {
              super(msg);
           }
}
