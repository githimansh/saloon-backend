package com.salon.service;

import com.salon.dto.response.BusinessReport;
import java.util.Set;

public interface PdfExportService {
    byte[] write(BusinessReport report, Set<String> sections) throws Exception;
}
