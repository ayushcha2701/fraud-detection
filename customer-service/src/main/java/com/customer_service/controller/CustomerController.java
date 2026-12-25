package com.customer_service.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.customer_service.dtos.CustomerRequestDto;
import com.customer_service.dtos.CustomerResponseDto;
import com.customer_service.service.CustomerServiceInterface;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/customers")
public class CustomerController {

    private final CustomerServiceInterface customerService;

    CustomerController(CustomerServiceInterface customerService) {
        this.customerService = customerService;
    }

    @PostMapping
    public ResponseEntity<CustomerResponseDto> create(@Valid @RequestBody CustomerRequestDto request) {
        CustomerResponseDto created = customerService.createAccount(request);
        return ResponseEntity.created(URI.create("/customers/" + created.customerId())).body(created);
    }

    @GetMapping("/{customerId}")
    public CustomerResponseDto get(@PathVariable String customerId) {
        return customerService.getByCustomerId(customerId);
    }
}
