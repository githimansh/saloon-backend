package com.salon.entity;

public record Account(long id, Long salonId, long version) {
    public String role() {
        return salonId == null ? "SUPER_ADMIN" : "SALON_OWNER";
    }
}
