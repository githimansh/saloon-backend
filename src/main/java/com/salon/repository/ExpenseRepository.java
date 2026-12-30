package com.salon.repository;

import static com.salon.security.Session.salonId;

import com.salon.dto.request.ExpenseRequest;
import com.salon.dto.response.ExpenseResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ExpenseRepository {

    private final JdbcClient jdbcClient;

    public List<ExpenseResponse> searchExpenses(String search, int page, int size) {
        String pattern = "%" + search + "%";
        return jdbcClient
            .sql(
                """
                select t.id, t.salon_id, t.name, t.amount, t.created_at
                from expenses t
                where (name ilike ? or id::text ilike ?) and t.salon_id=?
                order by t.id desc limit ? offset ?
                """
            )
            .params(pattern, pattern, salonId(), size, size * page)
            .query(ExpenseResponse.class)
            .list();
    }

    public long createExpense(ExpenseRequest request) {
        return jdbcClient
            .sql(
                """
                insert into expenses(salon_id, name, amount)
                values(?, ?, ?) returning id
                """
            )
            .params(salonId(), request.name(), request.amount())
            .query(Long.class)
            .single();
    }

    public boolean updateExpense(long expenseId, ExpenseRequest request) {
        return (
            jdbcClient
                .sql(
                    """
                    update expenses
                    set name=?, amount=?
                    where salon_id=? and id=?
                    """
                )
                .params(request.name(), request.amount(), salonId(), expenseId)
                .update() == 1
        );
    }
}
