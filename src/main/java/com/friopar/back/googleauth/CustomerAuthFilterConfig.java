package com.friopar.back.googleauth;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CustomerAuthFilterConfig {

    @Bean
    public FilterRegistrationBean<CustomerAuthFilter> customerAuthFilter(AppAuthProperties authProperties) {
        FilterRegistrationBean<CustomerAuthFilter> registration = new FilterRegistrationBean<>(new CustomerAuthFilter(authProperties));
        registration.addUrlPatterns("/api/orders/*");
        return registration;
    }
}
