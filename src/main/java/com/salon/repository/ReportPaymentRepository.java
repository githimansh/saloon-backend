package com.salon.repository;

import com.salon.dto.response.BusinessReport.Group;
import com.salon.entity.ReportPayment;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface ReportPaymentRepository extends Repository<ReportPayment, Long> {
    @Query(
        """
        select new com.salon.dto.response.BusinessReport$Group(case r.method when 'CASH' then 'Cash' when 'UPI' then 'UPI' when 'CARD' then 'Card' when 'BANK_TRANSFER' then 'Bank Transfer' else 'Other' end,count(r),sum(r.amount))
        from ReportPayment r where r.salonId=:tenant and r.createdAt>=:start and r.createdAt<:until
        group by case r.method when 'CASH' then 'Cash' when 'UPI' then 'UPI' when 'CARD' then 'Card' when 'BANK_TRANSFER' then 'Bank Transfer' else 'Other' end order by 1
        """
    )
    List<Group> grouped(long tenant, OffsetDateTime start, OffsetDateTime until);
}
