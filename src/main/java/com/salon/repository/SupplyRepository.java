package com.salon.repository;

import static com.salon.security.Session.salonId;

import com.salon.dto.request.SupplyRequest;
import com.salon.entity.Supply;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class SupplyRepository {

    private final JdbcClient jdbcClient;

    public List<Supply> searchSupplies(String search, int page, int size) {
        String pattern = "%" + search + "%";
        return jdbcClient
            .sql(
                """
                select t.id, t.salon_id, t.name, t.price, t.stock, t.threshold, t.archived
                from products t
                where not archived and (name ilike ? or id::text ilike ?) and t.salon_id=?
                order by t.id desc limit ? offset ?
                """
            )
            .params(pattern, pattern, salonId(), size, size * page)
            .query(Supply.class)
            .list();
    }

    public long createSupply(SupplyRequest request) {
        return jdbcClient
            .sql(
                """
                insert into products(salon_id, name, price, threshold)
                values(?, ?, 0, ?) returning id
                """
            )
            .params(salonId(), request.name(), request.threshold())
            .query(Long.class)
            .single();
    }

    public boolean updateSupply(long supplyId, SupplyRequest request) {
        return (
            jdbcClient
                .sql(
                    """
                    update products
                    set name=?, threshold=?
                    where salon_id=? and id=?
                    """
                )
                .params(request.name(), request.threshold(), salonId(), supplyId)
                .update() == 1
        );
    }

    public boolean archiveSupply(long supplyId) {
        return (
            jdbcClient
                .sql(
                    """
                    update products
                    set archived=true
                    where salon_id=? and id=? and stock=0
                    """
                )
                .params(salonId(), supplyId)
                .update() == 1
        );
    }
}
