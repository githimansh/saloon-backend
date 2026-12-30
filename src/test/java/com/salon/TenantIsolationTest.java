package com.salon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(
    properties = {
        "spring.sql.init.mode=always",
        "spring.sql.init.schema-locations=classpath:db/schema.sql,classpath:db/indexes.sql",
        "spring.datasource.url=${TEST_DB_URL}",
    }
)
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "TEST_DB_URL", matches = ".+")
@Transactional
public class TenantIsolationTest {

    private final MockMvc mockMvc;
    private final ObjectMapper objectMapper;
    private final JdbcTemplate jdbcTemplate;
    private final String password = UUID.randomUUID().toString();
    private String token = "";

    @Autowired
    public TenantIsolationTest(MockMvc mockMvc, ObjectMapper objectMapper, JdbcTemplate jdbcTemplate) {
        this.mockMvc = mockMvc;
        this.objectMapper = objectMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    private MockHttpServletRequestBuilder buildRequest(
        String method,
        String path,
        Object data
    ) throws Exception {
        var requestBuilder = request(HttpMethod.valueOf(method), path)
            .contentType("application/json")
            .content(objectMapper.writeValueAsBytes(data));
        if (!token.isEmpty()) {
            requestBuilder.header("Authorization", "Bearer " + token);
        }
        return requestBuilder;
    }

    private JsonNode call(int code, String method, String path, Object data) throws Exception {
        var response = mockMvc
            .perform(buildRequest(method, path, data))
            .andReturn()
            .getResponse();
        assertEquals(code, response.getStatus(), response.getContentAsString());
        return objectMapper.readTree(response.getContentAsByteArray());
    }

    private JsonNode post(String path, Object data) throws Exception {
        return call(200, "POST", path, data);
    }

    private JsonNode get(String path) throws Exception {
        return call(200, "GET", path, null);
    }

    private void login(String mobile) throws Exception {
        token = "";
        token = post("/auth/login", Map.of("mobile", mobile, "password", password))
            .get("token")
            .asText();
    }

    private long createStaff(String name) throws Exception {
        return post(
            "/salon/staff",
            Map.of("full_name", name, "mobile_number", "0000000000", "joining_date", "2026-01-01")
        )
            .get("id")
            .asLong();
    }

    @Test
    public void masterDataEditsAndArchivesPreserveExistingContracts() throws Exception {
        long salonId = jdbcTemplate.queryForObject(
            "insert into salons(name) values('Master data fixture') returning id",
            Long.class
        );
        String mobile = "0000000008";
        jdbcTemplate.update(
            "insert into accounts(salon_id,mobile,hash) values(?,?,?)",
            salonId,
            mobile,
            new BCryptPasswordEncoder().encode(password)
        );
        login(mobile);

        long staffId = createStaff("Initial name");
        JsonNode staff = call(
            200,
            "PUT",
            "/salon/staff/" + staffId,
            Map.of("full_name", "Updated name", "mobile_number", "0000000009", "joining_date", "2026-02-01")
        );
        assertEquals("Updated name", staff.get("full_name").asText());
        assertEquals("2026-02-01", staff.get("joining_date").asText());
        assertEquals("ACTIVE", staff.get("status").asText());

        long customerId = createAndEdit("/salon/customers", Map.of("mobile", mobile));
        long serviceId = createAndEdit("/salon/services", Map.of("price", 50));
        long productId = createAndEdit("/salon/inventory/supplies", Map.of("threshold", 1));
        createAndEdit("/salon/expenses", Map.of("amount", 15));

        var booking = new HashMap<String, Object>();
        booking.put("customer_id", customerId);
        booking.put("service_id", serviceId);
        booking.put("staff_id", staffId);
        booking.put("starts", "2027-04-12T10:30");
        booking.put("status", "BOOKED");
        long appointmentId = post("/salon/appointments", booking).get("id").asLong();
        booking.put("status", "COMPLETED");
        call(200, "PUT", "/salon/appointments/" + appointmentId, booking);
        assertEquals("COMPLETED", get("/salon/appointments").at("/0/status").asText());

        archiveAndVerify("/salon/customers", customerId);
        archiveAndVerify("/salon/services", serviceId);
        archiveAndVerify("/salon/inventory/supplies", productId);
        assertEquals("Updated name", get("/salon/appointments").at("/0/staff").asText());
        assertEquals(15, get("/salon/dashboard").at("/summary/expenses").asInt());
    }

    private long createAndEdit(String path, Map<String, Object> details) throws Exception {
        var requestBody = new HashMap<>(details);
        requestBody.put("name", "Initial");
        long recordId = post(path, requestBody).get("id").asLong();
        requestBody.put("name", "Updated");
        assertEquals(
            recordId,
            call(200, "PUT", path + "/" + recordId, requestBody)
                .get("id")
                .asLong()
        );
        assertEquals(
            "Updated",
            get(path + "?search=Updated")
                .at("/0/name")
                .asText()
        );
        return recordId;
    }

    private void archiveAndVerify(String path, long recordId) throws Exception {
        call(200, "DELETE", path + "/" + recordId, null);
        assertEquals(0, get(path).size());
    }

    private Map<String, Object> line(long item, long staffId) {
        var lineData = new HashMap<String, Object>();
        lineData.put("kind", "SERVICE");
        lineData.put("quantity", 1);
        lineData.put("item_id", item);
        lineData.put("discount", 0);
        if (staffId > 0) {
            lineData.put("staff_id", staffId);
        }
        return lineData;
    }

    @Test
    public void reconcilesPeriodReceiptsAndPaginatesBusinessReport() throws Exception {
        long tenant = jdbcTemplate.queryForObject(
            "insert into salons(name,mobile,gstin) values('Report Studio','1234567890','09ABCDE1234F1Z5') returning id",
            Long.class
        );
        jdbcTemplate.update(
            "insert into accounts(salon_id,mobile,hash) values(?,?,?)",
            tenant,
            "1111100000",
            new BCryptPasswordEncoder().encode(password)
        );
        login("1111100000");
        String range = "?startDate=2026-05-01&endDate=2026-05-01";
        String url = "/salon/dashboard/report" + range,
            pdf = "/salon/dashboard/export/pdf" + range;
        assertEquals(0, get(url).get("invoices").size());
        var empty = mockMvc
            .perform(buildRequest("GET", pdf + "&sections=summary", null))
            .andReturn()
            .getResponse();
        var single = new PdfReader(empty.getContentAsByteArray());
        assertEquals(1, single.getNumberOfPages());
        assertTrue(!new PdfTextExtractor(single).getTextFromPage(1).contains("Staff Performance"));
        single.close();
        long stylist = createStaff("Stylist");
        jdbcTemplate.update(
            """
            insert into invoices(salon_id,number,request_id,customer,created_at,discount,net,gst,total,paid,status)
            select ?, 'B-'||n,gen_random_uuid(),repeat('Customer ',10)||'EndName',
            case when n=0 then '2026-04-29 10:00+00'::timestamptz else '2026-05-01 10:00+00'::timestamptz end,
            5,85,15.30,100.30,case when n<=2 then 60 else 0 end,
            case when n=122 then 'CANCELLED' else 'COMPLETED' end
            from generate_series(0,122) n
            """,
            tenant
        );
        jdbcTemplate.update(
            """
            insert into invoice_items(salon_id,invoice_id,kind,item_id,name,staff_id,quantity,price,discount,share,net)
            select salon_id,id,'SERVICE',1,'Wash',?,2,50,10,5,85 from invoices where salon_id=?
            """,
            stylist,
            tenant
        );
        jdbcTemplate.update(
            """
            insert into payments(salon_id,invoice_id,method,amount,transaction_type,created_at)
            select salon_id,id,method,value,'PAYMENT','2026-05-01 10:00+00' from invoices
            cross join (values ('CASH',40),('UPI',20)) methods(method,value)
            where salon_id=? and number in ('B-0','B-1','B-2')
            """,
            tenant
        );
        jdbcTemplate.update(
            """
            insert into expenses(salon_id,name,amount,created_at) values
            (?,'Rent',60,'2026-05-01 10:00+00'),(?,'Rent',40,'2026-05-01 11:00+00')
            """,
            tenant,
            tenant
        );
        var report = get(url);
        assertEquals(122, report.get("invoices").size());
        assertEquals(0, report.get("productRevenue").asInt());
        assertEquals(40.30, report.at("/invoices/0/due").asDouble(), 0.001);
        assertEquals("Pending", report.at("/invoices/0/status").asText());
        assertEquals("Cancelled", report.at("/invoices/121/status").asText());
        assertEquals(0, report.at("/invoices/121/due").asInt());
        assertEquals(242, report.at("/summary/services").asInt());
        assertEquals(12100, report.at("/summary/gross").asInt());
        assertEquals(1210, report.at("/summary/item_discounts").asInt());
        assertEquals(605, report.at("/summary/invoice_discounts").asInt());
        assertEquals(10285, report.at("/staff/0/revenue").asInt());
        assertEquals(10185, report.get("income").asInt());
        assertEquals(180, report.at("/summary/collected").asInt());
        assertEquals(120, report.get("applied").asInt());
        assertEquals(12016.30, report.at("/summary/due").asDouble(), 0.001);
        assertEquals(1851.30, report.at("/summary/gst").asDouble(), 0.001);
        assertEquals(2, report.get("payments").size());
        assertEquals(3, report.at("/payments/0/transactions").asInt());
        assertEquals(1, report.get("expenses").size());
        var response = mockMvc
            .perform(buildRequest("GET", pdf, null))
            .andReturn()
            .getResponse();
        assertEquals(200, response.getStatus());
        var reader = new PdfReader(response.getContentAsByteArray());
        assertTrue(reader.getNumberOfPages() > 2);
        var extractor = new PdfTextExtractor(reader);
        StringBuilder text = new StringBuilder();
        for (int i = 1; i <= reader.getNumberOfPages(); i++) {
            var page = extractor.getTextFromPage(i);
            assertTrue(page.contains("Confidential business report"));
            assertTrue(page.contains("Page " + i));
            if (page.contains("EndName")) assertTrue(page.contains("Customer") && page.contains("Mobile"));
            text.append(page);
        }
        assertTrue(text.toString().contains("Business Profit Summary"));
        assertEquals(122, text.toString().split("EndName", -1).length - 1);
        reader.close();
        call(400, "GET", "/salon/dashboard/report?startDate=2026-05-02&endDate=2026-05-01", null);
    }

    @Test
    public void preservesTenantIsolationBillingAndReports() throws Exception {
        call(401, "GET", "/salon/staff", null);
        jdbcTemplate.update(
            "insert into accounts(mobile,hash) values(?,?)",
            "0000000001",
            new BCryptPasswordEncoder().encode(password)
        );
        login("0000000001");
        call(403, "GET", "/salon/staff", null);
        for (String mobileNumber : List.of("0000000002", "0000000003")) {
            var created = post(
                "/admin/salons",
                Map.of("name", mobileNumber, "password", password, "mobile", mobileNumber, "active", true)
            );
            String path = "/admin/salons/" + created.get("id").asLong();
            var edit = Map.of("name", "Updated salon", "mobile", mobileNumber, "active", true);
            call(405, "PUT", "/admin/salons", edit);
            call(405, "POST", path, edit);
            call(200, "PUT", path, edit);
        }
        login("0000000003");
        long foreign = createStaff("Other");
        String other = token;
        login("0000000002");
        String own = token;
        call(403, "GET", "/admin/salons", null);
        long firstStaffId = createStaff("Alpha"),
            secondStaffId = createStaff("Beta");
        assertEquals(1, get("/salon/staff?search=alp").size());
        call(404, "GET", "/salon/staff/" + foreign, null);
        call(400, "GET", "/salon/staff/0", null);
        call(400, "PATCH", "/salon/staff/" + firstStaffId + "/status", Map.of("status", "UNKNOWN"));
        call(400, "PATCH", "/salon/staff/" + firstStaffId + "/status", Map.of("status", 0));
        assertEquals(
            "Alpha",
            get("/salon/staff/" + firstStaffId)
                .get("full_name")
                .asText()
        );
        var settings = (ObjectNode) get("/salon/settings");
        settings.put("gst", 18);
        call(200, "PUT", "/salon/settings", settings);
        long customer = post("/salon/customers", Map.of("name", "Client", "mobile", "0000000000"))
            .get("id")
            .asLong();
        call(409, "POST", "/salon/customers", Map.of("name", "Retry", "mobile", "0000000000"));
        long service = post("/salon/services", Map.of("name", "Cut", "price", 100))
            .get("id")
            .asLong();
        long product = post("/salon/inventory/supplies", Map.of("name", "Gel", "threshold", 1))
            .get("id")
            .asLong();
        post("/salon/inventory", Map.of("product_id", product, "quantity", 1, "reason", "Opening"));
        var productLine = line(product, 0);
        productLine.put("kind", "PRODUCT");
        var bill = new HashMap<String, Object>();
        bill.put("request_id", UUID.randomUUID());
        bill.put("customer_id", customer);
        bill.put("paid", 0);
        bill.put("method", "UPI");
        bill.put("discount", 30);
        String bills = "/salon/invoices",
            report = "/salon/reports/staff-performance";

        bill.put(
            "items",
            List.of(line(service, firstStaffId), line(service, firstStaffId), line(service, secondStaffId))
        );
        var invalid = new HashMap<>(bill);
        invalid.put("items", List.of(productLine));
        call(400, "POST", bills, invalid);
        var saved = post(bills, bill);
        long invoiceId = saved.get("id").asLong();
        assertEquals(0, new BigDecimal("318.60").compareTo(saved.get("total").decimalValue()));
        assertEquals(invoiceId, post(bills, bill).get("id").asLong());
        assertEquals(1, get("/salon/inventory/supplies").get(0).get("stock").asInt());
        call(200, "PATCH", "/salon/staff/" + firstStaffId + "/status", Map.of("status", "INACTIVE"));
        var data = get(report);
        var stats = data.get("summary");
        assertEquals(1, stats.get("customers").asInt());
        assertEquals(270, stats.get("revenue").asInt());
        assertEquals(300, stats.get("gross").asInt());
        assertEquals(30, stats.get("invoice_discounts").asInt());
        assertEquals("48.60", stats.get("service_gst").decimalValue().setScale(2).toPlainString());
        assertEquals(
            1,
            get(report + "?page=0&size=1")
                .get("services")
                .size()
        );
        assertEquals(
            3,
            get(report + "?page=0&size=1")
                .at("/summary/services")
                .asInt()
        );
        call(400, "GET", "/salon/inventory/supplies?size=0", null);
        call(400, "POST", "/salon/staff", Map.of());
        assertEquals(3, stats.get("services").asInt());
        assertEquals(0, stats.get("collected").asInt());
        assertEquals(1, get(report + "/" + secondStaffId + "/customers").size());
        assertEquals(2, get(report + "/" + firstStaffId + "/services").size());
        token = other;
        assertEquals(0, get("/salon/customers?search=Client").size());
        call(404, "PUT", "/salon/customers/" + customer, Map.of("name", "Unrelated", "mobile", "1234567890"));
        call(404, "DELETE", "/salon/customers/" + customer, null);
        call(404, "DELETE", "/salon/services/" + service, null);
        call(404, "DELETE", "/salon/inventory/supplies/" + product, null);
        call(404, "PATCH", bills + "/" + invoiceId + "/cancel", null);
        call(400, "POST", "/salon/payments", Map.of("invoice_id", invoiceId, "method", "UPI", "amount", 1));
        assertEquals(0, get(report).at("/summary/services").asInt());
        call(404, "GET", bills + "/" + invoiceId, null);
        call(404, "GET", report + "/" + firstStaffId, null);
        token = own;
        assertEquals("Client", get("/salon/customers").at("/0/name").asText());
        assertEquals(0, get(bills + "/" + invoiceId).get("paid").asInt());
        for (String type : List.of("excel", "pdf")) {
            var response = mockMvc
                .perform(buildRequest("GET", "/salon/dashboard/export/" + type, null))
                .andReturn()
                .getResponse();
            assertEquals(200, response.getStatus());
            assertTrue(response.getHeader("Content-Disposition").contains("dashboard"));
            if (type.equals("excel")) {
                assertTrue(response.getContentType().contains("spreadsheetml"));
                try (
                    var book = new XSSFWorkbook(new ByteArrayInputStream(response.getContentAsByteArray()))
                ) {
                    assertEquals(7, book.getNumberOfSheets());
                    assertEquals(270, book.getSheetAt(0).getRow(3).getCell(2).getNumericCellValue());
                }
            } else {
                assertEquals("application/pdf", response.getContentType());
                var reader = new PdfReader(response.getContentAsByteArray());
                assertTrue(new PdfTextExtractor(reader).getTextFromPage(1).contains("Alpha"));
                reader.close();
            }
        }
        post("/salon/payments", Map.of("invoice_id", invoiceId, "method", "CARD", "amount", 100));
        jdbcTemplate.update("update invoices set created_at='2025-12-31 18:30:00+00' where id=?", invoiceId);
        assertEquals(
            3,
            get(report + "?fromDate=2026-01-01&toDate=2026-01-01")
                .at("/summary/services")
                .asInt()
        );
        assertEquals(
            0,
            get(report + "?fromDate=2025-12-31")
                .at("/summary/services")
                .asInt()
        );
        call(200, "PATCH", bills + "/" + invoiceId + "/cancel", null);
        assertEquals(
            0,
            get(report + "?fromDate=2026-01-01")
                .at("/summary/services")
                .asInt()
        );
        assertEquals(1, get("/salon/inventory/supplies").get(0).get("stock").asInt());
        var reversed = get("/salon/dashboard/report?startDate=2026-01-01&endDate=2026-01-01");
        assertEquals("Cancelled", reversed.at("/invoices/0/status").asText());
        assertEquals(0, reversed.at("/summary/billed").asInt());
        assertEquals(0, get(report).at("/summary/collected").asInt());
        call(
            400,
            "POST",
            "/salon/inventory",
            Map.of("product_id", product, "quantity", -2, "reason", "Insufficient")
        );
        assertEquals(1, get("/salon/inventory/supplies").get(0).get("stock").asInt());
        bill.put("request_id", UUID.randomUUID());
        bill.remove("customer_id");
        bill.put("items", List.of(line(service, secondStaffId)));
        call(400, "POST", bills, bill);
        bill.put("customer", Map.of("mobile", "1111111111", "name", "New"));
        post(bills, bill);
        assertEquals(1, get("/salon/customers?search=1111111111").size());
        assertEquals(1, get(report).at("/summary/customers").asInt());
        assertEquals(70, get(report).at("/summary/revenue").asInt());
        for (long staffId : new long[] { foreign, 0, firstStaffId }) {
            bill.put("request_id", UUID.randomUUID());
            bill.put("items", List.of(line(service, staffId)));
            call(400, "POST", bills, bill);
        }
        call(400, "GET", report + "?fromDate=2026-02-02&toDate=2026-01-01", null);
        post("/auth/logout", null);

        call(401, "GET", report, null);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void concurrentComboRetriesAreIdempotent() throws Exception {
        String mobile = "9" + ThreadLocalRandom.current().nextInt(100000000, 999999999);
        long tenant = jdbcTemplate.queryForObject(
            "insert into salons(name) values('Concurrency fixture') returning id",
            Long.class
        );
        jdbcTemplate.update(
            "insert into accounts(salon_id,mobile,hash) values(?,?,?)",
            tenant,
            mobile,
            new BCryptPasswordEncoder().encode(password)
        );
        login(mobile);
        long a = post("/salon/services", Map.of("name", "A", "price", 80))
            .get("id")
            .asLong();
        long b = post("/salon/services", Map.of("name", "B", "price", 60))
            .get("id")
            .asLong();
        long combo = post(
            "/salon/services",
            Map.of("name", "Both", "price", 100, "component_ids", List.of(a, b))
        )
            .get("id")
            .asLong();
        assertEquals("A, B", get("/salon/services").get(0).get("included").asText());
        var item = line(combo, createStaff("Staff"));
        item.put("discount", 10);
        var bill = new HashMap<String, Object>();
        bill.put("request_id", UUID.randomUUID());
        bill.put("items", List.of(item));
        bill.put("discount", 5);
        bill.put("paid", 10);
        bill.put("method", "UPI");
        var other = new HashMap<>(bill);
        bill.put("customer", Map.of("mobile", mobile, "name", "Repeat"));
        other.putAll(bill);
        String url = "/salon/invoices";
        var gate = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var results = List.of(bill, other)
                .stream()
                .map(body ->
                    pool.submit(() -> {
                        gate.await();
                        return mockMvc
                            .perform(buildRequest("POST", url, body))
                            .andReturn()
                            .getResponse()
                            .getStatus();
                    })
                )
                .toList();
            gate.countDown();
            var codes = new ArrayList<Integer>();
            for (var result : results) {
                codes.add(result.get(20, TimeUnit.SECONDS));
            }
            Collections.sort(codes);
            assertEquals(List.of(200, 200), codes);
        }
        var invoices = get(url);
        assertEquals(1, invoices.size());
        long invoiceId = invoices.get(0).get("id").asLong();
        assertEquals(75, invoices.get(0).get("due").asInt());
        assertEquals(1, get("/salon/customers").size());
        call(400, "POST", "/salon/payments", Map.of("invoice_id", invoiceId, "method", "CARD", "amount", 76));
        post("/salon/payments", Map.of("invoice_id", invoiceId, "method", "CARD", "amount", 75));
        assertEquals(
            0,
            get(url + "/" + invoiceId)
                .get("due")
                .asInt()
        );
        call(200, "PATCH", url + "/" + invoiceId + "/cancel", Map.of("reason", "Fixture void"));
        call(409, "PATCH", url + "/" + invoiceId + "/cancel", null);
        assertEquals(4, get("/salon/payments").size());

        assertEquals(
            "Fixture void",
            jdbcTemplate.queryForObject(
                "select cancel_reason from invoices where salon_id=? and id=?",
                String.class,
                tenant,
                invoiceId
            )
        );
    }
}
