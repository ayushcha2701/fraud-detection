package com.customer_service.service;

import java.security.SecureRandom;
import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.customer_service.dtos.CustomerRequestDto;
import com.customer_service.dtos.CustomerResponseDto;
import com.customer_service.entity.Customer;
import com.customer_service.exception.CustomerNotFound;
import com.customer_service.exception.EmailIdAlreadyExists;
import com.customer_service.repository.CustomerRepository;

@Service
public class CustomerService implements CustomerServiceInterface {

    private final CustomerRepository customerRepository;
    private final SecureRandom random = new SecureRandom();

    CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Override
    public CustomerResponseDto createAccount(CustomerRequestDto requestDto) {
        // Store emails in one form, so A@x.com and a@x.com count as the same person.
        String email = requestDto.email().toLowerCase(Locale.ROOT);

        if (customerRepository.findByEmail(email).isPresent()) {
            throw new EmailIdAlreadyExists("Email already registered");
        }

        Customer customer = new Customer();
        customer.setCustomerId(newCustomerId());
        customer.setFirstName(requestDto.firstName());
        customer.setLastName(requestDto.lastName());
        customer.setEmail(email);

        try {
            customerRepository.save(customer);
        } catch (DataIntegrityViolationException ex) {
            // Two requests with the same email can both pass the check above.
            if (customerRepository.findByEmail(email).isPresent()) {
                throw new EmailIdAlreadyExists("Email already registered");
            }
            throw ex;
        }

        return toResponse(customer);
    }

    @Override
    public CustomerResponseDto getByCustomerId(String customerId) {
        return customerRepository.findByCustomerId(customerId)
                .map(this::toResponse)
                .orElseThrow(() -> new CustomerNotFound("Customer not found"));
    }

    private CustomerResponseDto toResponse(Customer customer) {
        return new CustomerResponseDto(customer.getCustomerId(), customer.getFirstName(),
                customer.getLastName(), customer.getEmail(), customer.getCreatedAt());
    }

    // A random 16-digit number that no other customer has.
    private String newCustomerId() {
        String id;
        do {
            id = String.valueOf(random.nextLong(1_000_000_000_000_000L, 10_000_000_000_000_000L));
        } while (customerRepository.findByCustomerId(id).isPresent());
        return id;
    }
}
