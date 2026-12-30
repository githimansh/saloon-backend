package com.salon.service;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.salon.dto.request.ReportFilter;
import com.salon.exception.BusinessException;
import java.io.ByteArrayOutputStream;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

public interface DashboardExportService {
    ResponseEntity<byte[]> pdf(ReportFilter filter, Set<String> sections) throws Exception;
    ResponseEntity<byte[]> exportDashboard(String format, ReportFilter filter) throws Exception;
}
