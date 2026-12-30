package com.salon.repository;

import static com.salon.security.Session.salonId;

import com.salon.dto.request.CreateInvoiceRequest;
import com.salon.dto.response.InvoiceItemResponse;
import com.salon.dto.response.InvoiceResponse;
import com.salon.entity.BillingSettings;
import com.salon.entity.CatalogItem;
import com.salon.entity.InvoiceTotals;
import com.salon.entity.PricedInvoiceItem;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class InvoiceRepository {

    private final JdbcClient jdbcClient;
    private final NamedParameterJdbcTemplate namedJdbcTemplate;
    private static final RowMapper<CatalogItem> CATALOG_MAPPER = DataClassRowMapper.newInstance(
        CatalogItem.class
    );
    private final JdbcTemplate jdbcTemplate;

    public BillingSettings lockBillingSettings() {
        return jdbcClient
            .sql("select prefix,gst from salons where id=? for update")
            .param(salonId())
            .query(BillingSettings.class)
            .single();
    }

    public long nextInvoiceSequence() {
        return jdbcTemplate.queryForObject(
            """
            update salons
            set counter=counter+1
            where id=? returning counter
            """,
            Long.class,
            salonId()
        );
    }

    public Optional<Long> findInvoiceIdByRequest(UUID requestId) {
        return jdbcClient
            .sql("select id from invoices where salon_id=? and request_id=?")
            .params(salonId(), requestId)
            .query(Long.class)
            .optional();
    }

    public Optional<String> findCustomerName(long customerId) {
        return jdbcClient
            .sql(
                """
                select name
                from customers
                where salon_id=? and id=? and not archived for share
                """
            )
            .params(salonId(), customerId)
            .query(String.class)
            .optional();
    }

    public enum CatalogSource {
        STAFF(
            """
            select id, full_name as name, 0 as price
            from staff
            where status='ACTIVE'
            """
        ),
        SERVICE("select id,name,price from services where not archived");

        private final String sql;

        private CatalogSource(String sql) {
            this.sql = sql + " and salon_id=:tenant and id in (:ids) order by id ";
        }
    }

    public Map<Long, CatalogItem> loadCatalogItems(CatalogSource source, Set<Long> itemIds) {
        if (itemIds.isEmpty()) {
            return Map.of();
        }
        var result = new HashMap<Long, CatalogItem>();
        String sql = source.sql + "for share";
        var parameters = new MapSqlParameterSource().addValue("tenant", salonId()).addValue("ids", itemIds);
        for (CatalogItem item : namedJdbcTemplate.query(sql, parameters, CATALOG_MAPPER)) {
            result.put(item.id(), item);
        }
        return result;
    }

    public long insertInvoice(
        CreateInvoiceRequest request,
        String number,
        long customerId,
        String customer,
        InvoiceTotals totals
    ) {
        return jdbcTemplate.queryForObject(
            """
            insert into invoices(salon_id, request_id, number, customer_id, customer, discount, net,
                gst, total)
            values(?, ?, ?, ?, ?, ?, ?, ?, ?) returning id
            """,
            Long.class,
            salonId(),
            request.requestId(),
            number,
            customerId,
            customer,
            request.discount(),
            totals.net(),
            totals.gst(),
            totals.total()
        );
    }

    public void insertInvoiceItems(long invoiceId, List<PricedInvoiceItem> lines) {
        jdbcTemplate.batchUpdate(
            """
            insert into invoice_items(salon_id, invoice_id, kind, item_id, name, staff_id,
                staff_name, quantity, price, discount, share, net)
            values(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            lines
                .stream()
                .map(pricedItem -> {
                    var line = pricedItem.line();
                    return new Object[] {
                        salonId(),
                        invoiceId,
                        line.kind().name(),
                        line.itemId(),
                        pricedItem.item().name(),
                        line.staffId(),
                        pricedItem.staffName(),
                        line.quantity(),
                        pricedItem.item().price(),
                        line.discount(),
                        pricedItem.share(),
                        pricedItem.net(),
                    };
                })
                .toList()
        );
    }

    public Optional<InvoiceResponse> findInvoice(long invoiceId, boolean lock) {
        return jdbcClient
            .sql(
                """
                                select id, salon_id, number, request_id, customer_id, customer, status, created_at,
                                    discount, net, gst, total, paid,
                                case when status='COMPLETED' then total-paid else 0 end due,
                (select mobile from customers c where c.salon_id=t.salon_id and c.id=t.customer_id) mobile,
                (select address from customers c where c.salon_id=t.salon_id and c.id=t.customer_id) address,
                (select coalesce(sum(quantity),0) from invoice_items i where i.salon_id=t.salon_id and i.invoice_id=t.id and kind='SERVICE') services
                                from invoices t
                                where salon_id=? and id=?
                                """ + (lock ? " for update" : "")
            )
            .params(salonId(), invoiceId)
            .query(InvoiceResponse.class)
            .optional();
    }

    public List<InvoiceItemResponse> findInvoiceItems(long invoiceId) {
        return jdbcClient
            .sql(
                """
                select id, salon_id, invoice_id, kind, item_id, name, staff_id, staff_name, quantity,
                    price, discount, share, net
                from invoice_items
                where salon_id=? and invoice_id=?
                order by id
                """
            )
            .params(salonId(), invoiceId)
            .query(InvoiceItemResponse.class)
            .list();
    }

    public boolean markCancelled(long invoiceId, String reason) {
        return (
            jdbcTemplate.update(
                """
                update invoices
                set status='CANCELLED', cancel_reason=?, cancelled_at=clock_timestamp()
                where salon_id=? and id=? and status='COMPLETED'
                """,
                reason,
                salonId(),
                invoiceId
            ) == 1
        );
    }

    public List<InvoiceResponse> searchInvoices(String search, int page, int size, boolean active) {
        String pattern = "%" + search + "%";
        return jdbcClient
            .sql(
                """
                                select t.id, t.salon_id, t.number, t.request_id, t.customer_id, t.customer, t.status,
                                    t.created_at, t.discount, t.net, t.gst, t.total, t.paid, case when
                                    status='COMPLETED' then total-paid else 0 end due,
                (select mobile from customers c where c.salon_id=t.salon_id and c.id=t.customer_id) mobile,
                (select address from customers c where c.salon_id=t.salon_id and c.id=t.customer_id) address,
                (select coalesce(sum(quantity),0) from invoice_items i where i.salon_id=t.salon_id and i.invoice_id=t.id and kind='SERVICE') services
                                from invoices t
                                where (number ilike ? or customer ilike ? or exists(select from customers c where c.salon_id=t.salon_id and c.id=t.customer_id and c.mobile like ?)) and t.salon_id=? and (not ? or
                                    (status='COMPLETED' and total>paid))
                                order by t.id desc limit ? offset ?
                                """
            )
            .params(pattern, pattern, pattern, salonId(), active, size, size * page)
            .query(InvoiceResponse.class)
            .list();
    }
}
