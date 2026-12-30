package com.salon.repository;

import static com.salon.security.Session.salonId;

import com.salon.dto.request.CreatePaymentRequest;
import com.salon.dto.response.InventoryMovementResponse;
import com.salon.dto.response.PaymentResponse;
import com.salon.enums.MovementType;
import com.salon.security.Session;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LedgerRepository {

    private final JdbcTemplate jdbcTemplate;
    private final JdbcClient jdbcClient;

    public boolean adjustStockBalance(long productId, int change, boolean restore) {
        return (
            jdbcTemplate.update(
                """
                update products
                set stock=stock+?
                where salon_id=? and id=?
                and stock::bigint+? between 0 and 2147483647 and (? or not archived)
                """,
                change,
                salonId(),
                productId,
                change,
                restore
            ) == 1
        );
    }

    public void insertMovement(long productId, int change, String reason, MovementType type, Long invoiceId) {
        jdbcTemplate.update(
            """
            insert into inventory(salon_id, product_id, quantity, reason, movement_type,
                reference_type, reference_id, created_by)
            values(?, ?, ?, ?, ?, ?, ?, ?)
            """,
            salonId(),
            productId,
            change,
            reason,
            type.name(),
            invoiceId == null ? "PRODUCT" : "INVOICE",
            invoiceId == null ? productId : invoiceId,
            Session.account().id()
        );
    }

    public boolean applyPayment(CreatePaymentRequest request) {
        return (
            jdbcTemplate.update(
                """
                update invoices
                set paid=paid+?
                where salon_id=? and id=? and status='COMPLETED' and paid+?<=total
                """,
                request.amount(),
                salonId(),
                request.invoiceId(),
                request.amount()
            ) == 1
        );
    }

    public void insertPayment(CreatePaymentRequest request) {
        jdbcTemplate.update(
            """
            insert into payments(salon_id, invoice_id, method, amount, transaction_type)
            values(?, ?, ?, ?, 'PAYMENT')
            """,
            salonId(),
            request.invoiceId(),
            request.method().name(),
            request.amount()
        );
    }

    public void insertRefunds(long invoiceId) {
        jdbcTemplate.update(
            """
            insert into payments(salon_id, invoice_id, method, amount, transaction_type)
            select salon_id, invoice_id, method, -sum(amount), 'REFUND'
            from payments
            where salon_id=? and invoice_id=?
            group by salon_id, invoice_id, method having sum(amount)>0
            """,
            salonId(),
            invoiceId
        );
    }

    public List<InventoryMovementResponse> searchStockMovements(String search, int page, int size) {
        String pattern = "%" + search + "%";
        return jdbcClient
            .sql(
                """
                select t.id, t.salon_id, t.product_id, t.quantity, t.reason, t.created_at,
                    t.movement_type, t.reference_type, t.reference_id, t.created_by, p.name
                from inventory t
                join products p on (p.salon_id, p.id)=(t.salon_id, t.product_id)
                where (p.name ilike ? or t.reason ilike ?) and t.salon_id=?
                order by t.id desc limit ? offset ?
                """
            )
            .params(pattern, pattern, salonId(), size, size * page)
            .query(InventoryMovementResponse.class)
            .list();
    }

    public List<PaymentResponse> searchPayments(String search, int page, int size) {
        String pattern = "%" + search + "%";
        return jdbcClient
            .sql(
                """
                select t.id, t.salon_id, t.invoice_id, t.method, t.amount, t.created_at,
                    t.transaction_type, i.number
                from payments t
                join invoices i on (i.salon_id, i.id)=(t.salon_id, t.invoice_id)
                where (i.number ilike ? or t.method ilike ?) and t.salon_id=?
                order by t.id desc limit ? offset ?
                """
            )
            .params(pattern, pattern, salonId(), size, size * page)
            .query(PaymentResponse.class)
            .list();
    }
}
