package com.salon.service;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;

public interface ExcelExportService {
    void write(
        OutputStream output,
        String title,
        String generated,
        ZoneId zone,
        Map<String, List<Map<String, Object>>> sheets
    ) throws IOException;
}
