package com.salon.entity;

import java.time.LocalDate;
import java.time.ZoneId;

public record PeriodFilter(

    LocalDate from,
    LocalDate to,
    ZoneId zone,
    Long staff,
     int size,
     long offset
    ) {}
