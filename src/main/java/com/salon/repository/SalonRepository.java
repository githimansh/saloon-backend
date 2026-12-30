package com.salon.repository;

import static com.salon.security.Session.salonId;

import com.salon.dto.request.UpdateSettingsRequest;
import com.salon.dto.response.SettingsResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class SalonRepository {

    private final JdbcClient jdbcClient;

    public SettingsResponse getSettings() {
        return jdbcClient
            .sql(
                """
                select name, address, logo, gst, prefix, zone, mobile, gstin, website, instagram, facebook, social, signature, terms
                from salons
                where id=?
                """
            )
            .param(salonId())
            .query(SettingsResponse.class)
            .single();
    }

    public String getTimeZone() {
        return jdbcClient
            .sql("select zone from salons where id=?")
            .param(salonId())
            .query(String.class)
            .single();
    }

    public boolean updateSettings(UpdateSettingsRequest request) {
        return (
            jdbcClient
                .sql(
                    """
                    update salons
                    set name=?, address=?, logo=?, gst=?, prefix=?, zone=?,
                    mobile=coalesce(?,mobile), gstin=coalesce(?,gstin), website=coalesce(?,website), instagram=coalesce(?,instagram), facebook=coalesce(?,facebook), social=coalesce(?,social), signature=coalesce(?,signature), terms=coalesce(?,terms)
                    where id=?
                    """
                )
                .params(
                    request.name(),
                    request.address(),
                    request.logo(),
                    request.gst(),
                    request.prefix(),
                    request.zone(),
                    request.mobile(),
                    request.gstin(),
                    request.website(),
                    request.instagram(),
                    request.facebook(),
                    request.social(),
                    request.signature(),
                    request.terms(),
                    salonId()
                )
                .update() == 1
        );
    }
}
