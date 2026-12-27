package com.fraud_detection.tool;

public record MerchantDetails(
    String merchantName,
    Long totalPayments,
    Long flaggedPayments

) {

}
