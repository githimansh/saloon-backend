package com.salon.dto.response;

import java.math.BigDecimal;

public record SettingsResponse(
    String name,
    String address,
    String logo,
    BigDecimal gst,
    String prefix,
    String zone,
    String mobile,
    String gstin,
    String website,
    String instagram,
    String facebook,
    String social,
    String signature,
    String terms
) {}
