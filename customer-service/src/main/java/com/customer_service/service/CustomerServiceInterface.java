package com.customer_service.service;

import com.customer_service.dtos.CustomerRequestDto;
import com.customer_service.dtos.CustomerResponseDto;

public interface CustomerServiceInterface {

    CustomerResponseDto createAccount(CustomerRequestDto requestDto);

    CustomerResponseDto getByCustomerId(String customerId);
}
