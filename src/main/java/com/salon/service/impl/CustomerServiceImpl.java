package com.salon.service.impl;

import static com.salon.exception.BusinessException.found;

import com.salon.dto.request.CustomerRequest;
import com.salon.exception.BusinessException;
import com.salon.dto.response.CustomerResponse;
import com.salon.dto.response.IdResponse;
import com.salon.repository.CustomerRepository;
import com.salon.service.CustomerService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;

    private void checkMobile(String mobile, long currentId) {
        // Use the same lock order as billing, even when the mobile has no row yet.
        customerRepository.lockSalon();
        var matches = customerRepository.matchMobile(mobile);
        if (!matches.isEmpty() && !matches.contains(currentId)) {
            throw new BusinessException(409, "DUPLICATE_MOBILE", "An active customer already uses this mobile number");
        }
    }

    @Transactional(readOnly = true)
    public List<CustomerResponse> searchCustomers(String search, int page, int size) {
        return customerRepository.searchCustomers(search, page, size);
    }

    @Transactional
    public IdResponse createCustomer(CustomerRequest request) {
        checkMobile(request.mobile(), 0);
        long customerId = customerRepository.createCustomer(request);
        return new IdResponse(customerId);
    }

    @Transactional
    public IdResponse updateCustomer(long customerId, CustomerRequest request) {
        checkMobile(request.mobile(), customerId);
        found(customerRepository.updateCustomer(customerId, request));
        return new IdResponse(customerId);
    }

    @Transactional
    public IdResponse archiveCustomer(long customerId) {
        found(customerRepository.archiveCustomer(customerId));
        return new IdResponse(customerId);
    }
}
