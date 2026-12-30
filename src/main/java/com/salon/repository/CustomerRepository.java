package com.salon.repository;

import static com.salon.security.Session.salonId;

import com.salon.dto.request.CustomerRequest;
import com.salon.dto.response.CustomerResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class CustomerRepository {

    private final JdbcClient jdbcClient;

    public List<CustomerResponse> searchCustomers(String search, int page, int size) {
        String pattern = "%" + search + "%";
        return jdbcClient
            .sql(
                """
                select t.id, t.salon_id, t.name, t.mobile, t.address, t.archived
                from customers t
                where not archived and (name ilike ? or mobile ilike ?) and t.salon_id=?
                order by t.id desc limit ? offset ?
                """
            )
            .params(pattern, pattern, salonId(), size, size * page)
            .query(CustomerResponse.class)
            .list();
    }

    public void lockSalon() {
        jdbcClient.sql("select id from salons where id=? for update").param(salonId()).query(Long.class).single();
    }

    public List<Long> matchMobile(String mobile) {
        return jdbcClient
            .sql("select id from customers where salon_id=? and mobile=? and not archived for update")
            .params(salonId(), mobile)
            .query(Long.class)
            .list();
    }

    public long createCustomer(CustomerRequest request) {
        return jdbcClient
            .sql(
                """
                insert into customers(salon_id, name, mobile, address)
                values(?, ?, ?, ?) returning id
                """
            )
            .params(salonId(), request.name(), request.mobile(), request.address())
            .query(Long.class)
            .single();
    }

    public boolean updateCustomer(long customerId, CustomerRequest request) {
        return (
            jdbcClient
                .sql(
                    """
                    update customers
                    set name=?, mobile=?, address=?
                    where salon_id=? and id=? and not archived
                    """
                )
                .params(request.name(), request.mobile(), request.address(), salonId(), customerId)
                .update() == 1
        );
    }

    public boolean archiveCustomer(long customerId) {
        return (
            jdbcClient
                .sql(
                    """
                    update customers
                    set archived=true
                    where salon_id=? and id=?
                    """
                )
                .params(salonId(), customerId)
                .update() == 1
        );
    }
}
