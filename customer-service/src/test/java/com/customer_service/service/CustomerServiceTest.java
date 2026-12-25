package com.customer_service.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.customer_service.dtos.CustomerRequestDto;
import com.customer_service.dtos.CustomerResponseDto;
import com.customer_service.entity.Customer;
import com.customer_service.exception.CustomerNotFound;
import com.customer_service.exception.EmailIdAlreadyExists;
import com.customer_service.repository.CustomerRepository;

class CustomerServiceTest {

    private final CustomerRepository repository = mock(CustomerRepository.class);
    private final CustomerService service = new CustomerService(repository);

    @Test
    void createsCustomerWithSixteenDigitIdAndLowercaseEmail() {
        CustomerResponseDto response = service.createAccount(
                new CustomerRequestDto("Asha", "Rao", "Asha@Example.com"));

        assertTrue(response.customerId().matches("\\d{16}"));
        assertEquals("asha@example.com", response.email());
    }

    @Test
    void rejectsAnEmailThatIsAlreadyRegistered() {
        when(repository.findByEmail("asha@example.com")).thenReturn(Optional.of(new Customer()));

        assertThrows(EmailIdAlreadyExists.class, () -> service.createAccount(
                new CustomerRequestDto("Asha", "Rao", "asha@example.com")));
        verify(repository, never()).save(any());
    }

    @Test
    void unknownCustomerIsNotFound() {
        assertThrows(CustomerNotFound.class, () -> service.getByCustomerId("1234567890123456"));
    }
}
