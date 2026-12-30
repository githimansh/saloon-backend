package com.salon.dto.request;

import java.time.LocalDate;

public record ReportFilter(LocalDate fromDate, LocalDate toDate, Long staffId, Integer page, Integer size) {}
