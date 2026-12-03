package com.friopar.back.customer;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerRepository customerRepository;

    public CustomerController(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @PutMapping("/{email}")
    public void upsert(@PathVariable String email, @RequestBody CustomerRequest request) {
        String normalizedEmail = email.toLowerCase();
        Customer customer = customerRepository.findById(normalizedEmail).orElse(null);
        if (customer == null) {
            customer = new Customer(normalizedEmail, request.name(), request.phone());
        } else {
            customer.apply(request.name(), request.phone());
        }
        customerRepository.save(customer);
    }
}
