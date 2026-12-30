package com.salon.repository;

import static com.salon.security.Session.salonId;

import com.salon.dto.response.BusinessReport;
import com.salon.dto.response.DashboardSummaryResponse;
import com.salon.dto.response.ExpenseReportResponse;
import com.salon.dto.response.LowStockResponse;
import com.salon.dto.response.PaymentReportResponse;
import com.salon.dto.response.SalesReportResponse;
import com.salon.dto.response.ServedCustomerResponse;
import com.salon.dto.response.ServiceDetailResponse;
import com.salon.dto.response.StaffPerformanceResponse;
import com.salon.entity.PeriodFilter;
import com.salon.entity.ReportSalon;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ReportRepository {

    private final JdbcClient jdbcClient;

    public ReportSalon getReportSalon(boolean includeLogo) {
        return jdbcClient
            .sql(
                """
                select s.name, s.address, s.mobile, s.gstin, s.zone, case when ? then s.logo else '' end logo
                from salons s
                where s.id=?
                """
            )
            .params(includeLogo, salonId())
            .query(ReportSalon.class)
            .single();
    }

    public boolean hasStaff(long staffId) {
        return jdbcClient
            .sql("select id from staff where salon_id=? and id=?")
            .params(salonId(), staffId)
            .query(Long.class)
            .optional()
            .isPresent();
    }

    // Allocate GST over all invoice lines before filtering by item type or staff.
    private static final String SERVICE_LINES_CTE = """
    with lines as (
        select i.created_at, i.number, i.customer_id, i.customer,
               l.staff_id, l.staff_name, l.name, l.quantity, l.price,
               l.discount, l.share, l.net, l.id, l.kind,
               i.net as invoice_net, i.gst as tax,
               sum(l.net) over (partition by i.id order by l.id) as running
        from invoices i
        join invoice_items l on (i.salon_id, i.id) = (l.salon_id, l.invoice_id)
        where i.salon_id = :tenant and i.status = 'COMPLETED'
          and i.created_at >= :start and i.created_at < :endDate
    ), work as (
        select created_at, number, customer_id, customer, staff_id, staff_name,
               name, quantity, price, discount, share, net, id,
               case when invoice_net = 0 then 0
                    else round(running * tax / invoice_net, 2)
                       - round((running - net) * tax / invoice_net, 2)
               end as service_gst
        from lines
        where kind = 'SERVICE' and (cast(:staff as bigint) is null or staff_id = :staff)
    )
    """;

    private JdbcClient.StatementSpec query(PeriodFilter period, String sql) {
        return jdbcClient
            .sql(sql)
            .param("tenant", salonId())
            .param("staff", period.staff())
            .param("start", period.from().atStartOfDay(period.zone()).toOffsetDateTime())
            .param("endDate", period.to().plusDays(1).atStartOfDay(period.zone()).toOffsetDateTime());
    }

    private <T> List<T> page(PeriodFilter period, Class<T> type, String sql) {
        return query(period, sql + " limit :size offset :offset")
            .param("size", period.size())
            .param("offset", period.offset())
            .query(type)
            .list();
    }

    public DashboardSummaryResponse getSummary(PeriodFilter period) {
        return query(
            period,
            SERVICE_LINES_CTE +
                """
                , financial as (
                select coalesce(sum(net), 0) sales, coalesce(sum(gst), 0) gst, coalesce(sum(total), 0)
                    billed, coalesce(sum(total-paid), 0) due
                from invoices
                where salon_id=:tenant and created_at>=:start and created_at<:endDate and
                    status='COMPLETED')
                select w.customers, w.services, w.revenue, w.gross, w.item_discounts,
                    w.invoice_discounts, w.service_gst,
                financial.sales, financial.gst, financial.billed,
                (select coalesce(sum(amount), 0)
                from payments
                where salon_id=:tenant and created_at>=:start and created_at<:endDate) collected,
                (select coalesce(sum(amount), 0)
                from expenses
                where salon_id=:tenant and created_at>=:start and created_at<:endDate) expenses,
                    financial.due
                from (select count(distinct customer_id) customers, coalesce(sum(quantity), 0) services,
                coalesce(sum(net), 0) revenue, coalesce(sum(price*quantity), 0) gross,
                coalesce(sum(discount), 0) item_discounts, coalesce(sum(share), 0) invoice_discounts,
                    coalesce(sum(service_gst), 0) service_gst
                from work) w cross
                join financial
                """
        )
            .query(DashboardSummaryResponse.class)
            .single();
    }

    public List<ServiceDetailResponse> getStaffServices(PeriodFilter period) {
        return page(
            period,
            ServiceDetailResponse.class,
            SERVICE_LINES_CTE +
                """
                select created_at, number, customer_id, customer, staff_id, staff_name, name, quantity,
                    price, discount, share, net, service_gst
                from work
                order by created_at desc, id
                """
        );
    }

    public List<ServedCustomerResponse> getStaffCustomers(PeriodFilter period) {
        return page(
            period,
            ServedCustomerResponse.class,
            SERVICE_LINES_CTE +
                """
                select distinct on (customer_id) customer_id as id, customer as name
                from work
                where customer_id is not null
                order by customer_id, created_at desc, id
                """
        );
    }

    // The payment ledger is aggregated separately from items to avoid multiplying split payments.
    public List<BusinessReport.Invoice> getReportInvoices(PeriodFilter period) {
        return page(
            period,
            BusinessReport.Invoice.class,
            """
            with bills as (
             select * from invoices where salon_id=:tenant and created_at>=:start and created_at<:endDate
            ), units as (
             select l.invoice_id, sum(l.quantity) filter(where l.kind='SERVICE') as services,
                sum(l.net) as item_net, sum(l.net) filter(where l.kind='PRODUCT') as product_net
               from invoice_items l join bills b on b.id=l.invoice_id
             where l.salon_id=:tenant group by l.invoice_id
            ), receipts as (
             select p.invoice_id,sum(p.amount) as paid from payments p join bills b on b.id=p.invoice_id
             where p.salon_id=:tenant group by p.invoice_id
            )
            select b.number,b.created_at,b.customer,c.mobile,coalesce(u.services,0) services,
              coalesce(u.item_net,0) item_net,coalesce(u.product_net,0) product_net,b.net,b.gst,b.total,
            coalesce(p.paid,0) paid,case when b.status='CANCELLED' then 0 else b.total-b.paid end due,
            case when b.status='CANCELLED' then 'Cancelled' when b.total>b.paid then 'Pending' else 'Completed' end status
            from bills b left join customers c on c.salon_id=b.salon_id and c.id=b.customer_id
            left join units u on u.invoice_id=b.id left join receipts p on p.invoice_id=b.id
            order by b.created_at,b.id
            """
        );
    }

    public List<SalesReportResponse> getSales(PeriodFilter period) {
        return page(
            period,
            SalesReportResponse.class,
            """
            select created_at, number, customer, net, gst, total, paid, total-paid due
            from invoices
            where status='COMPLETED' and salon_id=:tenant and created_at>=:start and
                created_at<:endDate
            order by created_at desc, id
            """
        );
    }

    public List<ExpenseReportResponse> getExpenses(PeriodFilter period) {
        return page(
            period,
            ExpenseReportResponse.class,
            """
            select created_at, name, amount
            from expenses
            where salon_id=:tenant and created_at>=:start and created_at<:endDate
            order by created_at desc, id
            """
        );
    }

    public List<PaymentReportResponse> getPayments(PeriodFilter period) {
        return page(
            period,
            PaymentReportResponse.class,
            """
            select created_at, invoice_id, method, amount
            from payments
            where salon_id=:tenant and created_at>=:start and created_at<:endDate
            order by created_at desc, id
            """
        );
    }

    public List<LowStockResponse> getLowStock(PeriodFilter period) {
        return page(
            period,
            LowStockResponse.class,
            """
            select name, stock, threshold
            from products
            where salon_id=:tenant and not archived and stock<=threshold
            order by stock, id
            """
        );
    }

    public List<StaffPerformanceResponse> getStaffPerformance(PeriodFilter period) {
        return page(
            period,
            StaffPerformanceResponse.class,
            SERVICE_LINES_CTE +
                """
                , totals as (
                    select coalesce(staff_id, -1) as staff_key,
                           count(distinct customer_id) as customers,
                           sum(quantity) as services, sum(net) as revenue,
                           sum(price * quantity) as gross, sum(discount) as item_discounts,
                           sum(share) as invoice_discounts, sum(service_gst) as service_gst
                    from work
                    group by coalesce(staff_id, -1)
                ), people as (
                    select id, full_name, status
                    from staff
                    where salon_id = :tenant and (cast(:staff as bigint) is null or id = :staff)
                    union all
                    select -1, 'Unassigned (legacy)', 'INACTIVE'
                    where exists(select 1 from totals where staff_key = -1)
                )
                select p.id, p.full_name, p.status,
                       coalesce(t.customers, 0) as customers,
                       coalesce(t.services, 0) as services,
                       coalesce(t.revenue, 0) as revenue,
                       coalesce(t.gross, 0) as gross,
                       coalesce(t.item_discounts, 0) as item_discounts,
                       coalesce(t.invoice_discounts, 0) as invoice_discounts,
                       coalesce(t.service_gst, 0) as service_gst
                from people p
                left join totals t on t.staff_key = p.id
                order by full_name, id
                """
        );
    }
}
