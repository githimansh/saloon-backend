package com.salon.repository;

import com.salon.dto.response.BusinessReport.Group;
import com.salon.entity.ReportExpense;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface ReportExpenseRepository extends Repository<ReportExpense, Long> {
    @Query(
        """
        select new com.salon.dto.response.BusinessReport$Group(trim(r.name),count(r),sum(r.amount))
        from ReportExpense r where r.salonId=:tenant and r.createdAt>=:start and r.createdAt<:until
        group by trim(r.name) order by 1
        """
    )
    List<Group> grouped(long tenant, OffsetDateTime start, OffsetDateTime until);
}
