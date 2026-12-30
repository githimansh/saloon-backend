package com.salon.repository;

import static com.salon.security.Session.salonId;

import com.salon.dto.request.StaffRequest;
import com.salon.dto.request.UpdateStaffStatusRequest;
import com.salon.entity.Staff;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class StaffRepository {

    private final JdbcClient jdbcClient;

    public List<Staff> searchStaff(String search, int page, int size, boolean active) {
        String pattern = "%" + search + "%";
        return jdbcClient
            .sql(
                """
                select t.id, t.salon_id, t.full_name, t.mobile_number, t.address, t.specialization,
                    t.joining_date, t.status, t.created_at, t.updated_at
                from staff t
                where (full_name ilike ? or mobile_number ilike ?) and t.salon_id=? and (not ? or
                    status='ACTIVE')
                order by t.id desc limit ? offset ?
                """
            )
            .params(pattern, pattern, salonId(), active, size, size * page)
            .query(Staff.class)
            .list();
    }

    public long createStaff(StaffRequest request) {
        return jdbcClient
            .sql(
                """
                insert into staff(salon_id, full_name, mobile_number, address, specialization,
                    joining_date)
                values(?, ?, ?, ?, ?, ?) returning id
                """
            )
            .params(
                salonId(),
                request.fullName(),
                request.mobileNumber(),
                request.address(),
                request.specialization(),
                request.joiningDate()
            )
            .query(Long.class)
            .single();
    }

    public boolean updateStaff(long staffId, StaffRequest request) {
        return (
            jdbcClient
                .sql(
                    """
                    update staff
                    set full_name=?, mobile_number=?, address=?, specialization=?, joining_date=?,
                        updated_at=now()
                    where salon_id=? and id=?
                    """
                )
                .params(
                    request.fullName(),
                    request.mobileNumber(),
                    request.address(),
                    request.specialization(),
                    request.joiningDate(),
                    salonId(),
                    staffId
                )
                .update() == 1
        );
    }

    public Optional<Staff> findStaffById(long staffId) {
        return jdbcClient
            .sql(
                """
                select id, salon_id, full_name, mobile_number, address, specialization, joining_date,
                    status, created_at, updated_at
                from staff
                where salon_id=? and id=?
                """
            )
            .params(salonId(), staffId)
            .query(Staff.class)
            .optional();
    }

    public boolean updateStaffStatus(long staffId, UpdateStaffStatusRequest request) {
        return (
            jdbcClient
                .sql(
                    """
                    update staff
                    set status=?, updated_at=now()
                    where salon_id=? and id=?
                    """
                )
                .params(request.status().name(), salonId(), staffId)
                .update() == 1
        );
    }
}
