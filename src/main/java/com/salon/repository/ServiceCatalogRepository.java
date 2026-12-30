package com.salon.repository;

import static com.salon.security.Session.salonId;

import com.salon.dto.request.ServiceRequest;
import com.salon.dto.response.ServiceResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ServiceCatalogRepository {

    private final JdbcClient jdbcClient;

    public List<ServiceResponse> searchServices(String search, int page, int size) {
        String pattern = "%" + search + "%";
        return jdbcClient
            .sql(
                """
                               select t.id, t.salon_id, t.name, t.price, t.archived,
                (select string_agg(c.service_id::text,',' order by c.service_id) from service_components c where c.salon_id=t.salon_id and c.combo_id=t.id) components,
                (select string_agg(s.name,', ' order by s.id) from service_components c join services s on s.salon_id=c.salon_id and s.id=c.service_id where c.salon_id=t.salon_id and c.combo_id=t.id) included
                               from services t
                               where not archived and (name ilike ? or id::text ilike ?) and t.salon_id=?
                               order by t.id desc limit ? offset ?
                               """
            )
            .params(pattern, pattern, salonId(), size, size * page)
            .query(ServiceResponse.class)
            .list();
    }

    public long createService(ServiceRequest request) {
        return jdbcClient
            .sql(
                """
                insert into services(salon_id, name, price)
                values(?, ?, ?) returning id
                """
            )
            .params(salonId(), request.name(), request.price())
            .query(Long.class)
            .single();
    }

    public boolean updateService(long serviceId, ServiceRequest request) {
        return (
            jdbcClient
                .sql(
                    """
                    update services
                    set name=?, price=?
                    where salon_id=? and id=?
                    """
                )
                .params(request.name(), request.price(), salonId(), serviceId)
                .update() == 1
        );
    }

    public boolean archiveService(long serviceId) {
        return (
            jdbcClient
                .sql(
                    """
                    update services
                    set archived=true
                    where salon_id=? and id=?
                    """
                )
                .params(salonId(), serviceId)
                .update() == 1
        );
    }

    public void lockCatalog() {
        jdbcClient
            .sql("select id from salons where id=? for update")
            .param(salonId())
            .query(Long.class)
            .single();
    }

    public boolean inCombo(long id) {
        return jdbcClient
            .sql("select exists(select from service_components where salon_id=? and service_id=?)")
            .params(salonId(), id)
            .query(Boolean.class)
            .single();
    }

    public void clearComponents(long id) {
        jdbcClient
            .sql("delete from service_components where salon_id=? and combo_id=?")
            .params(salonId(), id)
            .update();
    }

    public boolean addComponent(long id, long member) {
        return (
            jdbcClient
                .sql(
                    """
                    insert into service_components(salon_id,combo_id,service_id)
                    select salon_id,?,id from services s where salon_id=? and id=? and not archived
                    and not exists(select from service_components where salon_id=s.salon_id and combo_id=s.id)
                    """
                )
                .params(id, salonId(), member)
                .update() == 1
        );
    }
}
