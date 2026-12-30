package com.salon.security;

import com.salon.entity.Account;
import com.salon.exception.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class Session {

    private Session() {}

    public static Account account() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (
            authentication == null ||
            !authentication.isAuthenticated() ||
            !(authentication.getPrincipal() instanceof Account account)
        ) {
            throw new BusinessException(401, "UNAUTHORIZED", "Sign in again");
        }
        return account;
    }

    public static long salonId() {
        Long salonId = account().salonId();
        if (salonId == null) {
            throw new BusinessException(403, "FORBIDDEN", "Salon access required");
        }
        return salonId;
    }
}
