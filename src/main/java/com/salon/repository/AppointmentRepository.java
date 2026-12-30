package com.salon.repository;

import static com.salon.security.Session.salonId;

import com.salon.dto.request.AppointmentRequest;
import com.salon.dto.response.AppointmentResponse;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class AppointmentRepository {

    private final JdbcClient jdbcClient;

    public List<AppointmentResponse> searchAppointments(String search, int page, int size) {
        String pattern = "%" + search + "%";
        return jdbcClient
            .sql(
                """
                select t.id, t.salon_id, t.customer_id, t.service_id, t.staff_id, t.starts, t.status,
                    c.name customer, s.name service, f.full_name staff
                from appointments t
                join customers c on (c.salon_id, c.id)=(t.salon_id, t.customer_id)
                join services s on (s.salon_id, s.id)=(t.salon_id, t.service_id)
                join staff f on (f.salon_id, f.id)=(t.salon_id, t.staff_id)
                where (c.name ilike ? or f.full_name ilike ?) and t.salon_id=?
                order by t.starts desc, t.id desc limit ? offset ?
                """
            )
            .params(pattern, pattern, salonId(), size, size * page)
            .query(AppointmentResponse.class)
            .list();
    }

    public long createAppointment(AppointmentRequest request, OffsetDateTime starts) {
        return jdbcClient
            .sql(
                """
                insert into appointments(salon_id, customer_id, service_id, staff_id, starts, status)
                values(?, ?, ?, ?, ?, ?) returning id
                """
            )
            .params(
                salonId(),
                request.customerId(),
                request.serviceId(),
                request.staffId(),
                starts,
                request.status().name()
            )
            .query(Long.class)
            .single();
    }

    public boolean updateAppointment(long appointmentId, AppointmentRequest request, OffsetDateTime starts) {
        return (
            jdbcClient
                .sql(
                    """
                    update appointments
                    set customer_id=?, service_id=?, staff_id=?, starts=?, status=?
                    where salon_id=? and id=?
                    """
                )
                .params(
                    request.customerId(),
                    request.serviceId(),
                    request.staffId(),
                    starts,
                    request.status().name(),
                    salonId(),
                    appointmentId
                )
                .update() == 1
        );
    }

    public boolean hasSameParticipants(long appointmentId, AppointmentRequest request) {
        return jdbcClient
            .sql(
                """
                select id
                from appointments
                where salon_id=? and id=? and staff_id=? and customer_id=? and service_id=? for update
                """
            )
            .params(salonId(), appointmentId, request.staffId(), request.customerId(), request.serviceId())
            .query(Long.class)
            .optional()
            .isPresent();
    }

    public boolean hasAvailableParticipants(AppointmentRequest request) {
        return jdbcClient
            .sql(
                """
                select f.id
                from staff f
                join customers c on c.salon_id=f.salon_id
                join services s on s.salon_id=f.salon_id
                where f.salon_id=? and f.id=? and f.status='ACTIVE' and c.id=? and not c.archived
                and s.id=? and not s.archived for share
                """
            )
            .params(salonId(), request.staffId(), request.customerId(), request.serviceId())
            .query(Long.class)
            .optional()
            .isPresent();
    }
}
