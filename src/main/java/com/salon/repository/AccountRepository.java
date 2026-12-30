package com.salon.repository;

import com.salon.dto.request.SalonOwnerRequest;
import com.salon.dto.response.SalonOwnerResponse;
import com.salon.entity.Account;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class AccountRepository {

    private final JdbcClient jdbcClient;

    public record Credentials(long id, Long salonId, long version, String hash) {
        public Account principal() {
            return new Account(id, salonId, version);
        }
    }

    private static final String ACTIVE_ACCOUNT_CLAUSE = """
     from accounts a
     left join salons s on s.id = a.salon_id
     where (a.salon_id is null or s.active) and
    """;

    public Optional<Credentials> findByMobile(String mobile) {
        return jdbcClient
            .sql("select a.id, a.salon_id, a.version, a.hash " + ACTIVE_ACCOUNT_CLAUSE + "a.mobile=?")
            .param(mobile)
            .query(Credentials.class)
            .optional();
    }

    public Optional<Account> findById(long accountId) {
        return jdbcClient
            .sql("select a.id, a.salon_id, a.version " + ACTIVE_ACCOUNT_CLAUSE + "a.id=?")
            .param(accountId)
            .query(Account.class)
            .optional();
    }

    public boolean hasAdmin() {
        return jdbcClient
            .sql("select exists(select 1 from accounts where salon_id is null)")
            .query(Boolean.class)
            .single();
    }

    public void insertAccount(Long salonId, String mobile, String hash) {
        jdbcClient
            .sql("insert into accounts(salon_id,mobile,hash) values(?,?,?)")
            .params(salonId, mobile, hash)
            .update();
    }

    public int revokeSessions(long accountId) {
        return jdbcClient.sql("update accounts set version=version+1 where id=?").param(accountId).update();
    }

    public List<SalonOwnerResponse> listSalons() {
        return jdbcClient
            .sql(
                """
                select s.id, s.name, s.active, a.mobile, coalesce(b.bills, 0) bills
                from salons s
                join accounts a on a.salon_id=s.id
                left join (select salon_id, count(*) bills
                from invoices
                where status='COMPLETED'
                group by salon_id) b on b.salon_id=s.id
                order by s.id desc
                """
            )
            .query(SalonOwnerResponse.class)
            .list();
    }

    public long createSalon(SalonOwnerRequest request) {
        return jdbcClient
            .sql("insert into salons(name,active) values(?,?) returning id")
            .params(request.name(), request.active())
            .query(Long.class)
            .single();
    }

    public boolean updateSalonOwner(long salonId, SalonOwnerRequest request, String hash) {
        return (
            jdbcClient
                .sql("update salons set name=?,active=? where id=?")
                .params(request.name(), request.active(), salonId)
                .update() == 1 &&
            jdbcClient
                .sql(
                    """
                    update accounts
                    set mobile=?, hash=coalesce(?, hash), version=version+1
                    where salon_id=?
                    """
                )
                .params(request.mobile(), hash, salonId)
                .update() == 1
        );
    }
}
