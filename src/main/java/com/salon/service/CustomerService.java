package com.salon.service;

import com.salon.dto.request.CustomerRequest;
import com.salon.dto.response.CustomerResponse;
import com.salon.dto.response.IdResponse;
import com.salon.repository.CustomerRepository;
import java.util.List;

public interface CustomerService {
    List<CustomerResponse> searchCustomers(String search, int page, int size);

    IdResponse createCustomer(CustomerRequest request);

    IdResponse updateCustomer(long customerId, CustomerRequest request);

    IdResponse archiveCustomer(long customerId);
}
