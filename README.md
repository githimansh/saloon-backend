# saloon-backend

Run commands from the project root. See [database maintenance](database/README.md). The service is a single Java 25 and Spring Boot 3.5.16 application.

## Local start

Use JDK 25 and Maven 3.9. Create a dedicated PostgreSQL database and initialize it using the database guide. Export DB_URL, DB_USERNAME, DB_PASSWORD and JWT_SECRET in the server environment. For first launch also export ADMIN_MOBILE and ADMIN_PASSWORD. See .env.example for the template. Run `mvn spring-boot:run` and connect the frontend to `http://localhost:8080/api/v1`.

## Deployment

1. Back up PostgreSQL and stop writers. On an existing database, rehearse the upgrade on a restored copy. Run `psql -h localhost -U salon -d salon -v ON_ERROR_STOP=1 -f src/main/resources/db/upgrade.sql` with the appropriate host, user and database. Reconcile pending checks as described in the database guide. For new installations use schema.sql then indexes.sql. Application startup never migrates data.
2. Export the variables in .env.example for a native launch. DB_URL overrides DB_HOST, DB_PORT and DB_NAME. DB_USERNAME and DB_PASSWORD take precedence over the compatible POSTGRES_USER and POSTGRES_PASSWORD. Use a random JWT_SECRET of at least 32 bytes. Keep signing keys stable across restarts. Use bootstrap admin variables only for an empty installation. Do not check secrets into source control.
3. Run `mvn -f pom.xml clean package` then `java -jar target/salon-1.0.jar`. Default dev binds to loopback. Set SPRING_PROFILES_ACTIVE=prod behind a TLS reverse proxy. Production binds to all interfaces by default. Restrict direct access to the backend and PostgreSQL. SERVER_ADDRESS and SERVER_PORT override the bind address and port. DB_POOL_SIZE defaults to 6. Budget for the database, JVM, font rendering and temporary spreadsheet files.
4. Alternatively configure the root .env.example as .env and use `docker compose up --build -d`. Compose initializes a new volume only. Run the manual upgrade before starting new code on an existing volume. The internal backend port remains 8080. Check `docker compose logs backend`, sign in and verify a representative report and invoice before reopening access.

The frontend and API share an origin by default. Set CORS_ALLOWED_ORIGINS only for cross-origin clients, as a comma-separated list of exact origins including scheme and port. Include the browser-facing origin if a reverse proxy rewrites Host. There are no cookie credentials. The bearer token filter checks the database account version and salon activation on every authenticated request. Staff are never principals. Logging excludes request bodies and credentials.

## Source inventory

The application uses Java 25 records, constructor injection and method-level transactions. Paths below are relative to src/main/java/com/salon. Test classes are in src/test/java/com/salon. The inventory compares the source tree before and after the explicit Java refactor. Renames appear in both the removed and added lists.

Each resource has typed endpoints. Staff, customers, services, products, appointments and expenses have dedicated services and repositories. Billing coordinates stock and payment transactions. LedgerRepository handles both kinds of ledger entry. JdbcClient handles typed record mapping, JdbcTemplate handles explicit updates and batches, and NamedParameterJdbcTemplate with a reusable RowMapper loads catalog items in groups.

### Modified (28)

| Package | Top-level types |
|---|---|
| root | `SalonManagementApplication` |
| config | `SecurityConfig` |
| controller | `AuthController`, `BillingController`, `ReportController`, `SalonController` |
| dto/response | `ErrorResponse` |
| entity | `Account`, `PeriodFilter` |
| exception | `BusinessException`, `GlobalExceptionHandler` |
| repository | `InvoiceRepository`, `LedgerRepository`, `ReportRepository`, `SalonRepository` |
| security | `Session` |
| service | `AuthService`, `BillingService`, `DashboardExportService`, `ExcelExportService`, `InventoryService`, `InvoiceCalculationService`, `PaymentService`, `PdfExportService`, `ReportService`, `SalonService` |
| tests | `BillingServiceTest`, `TenantIsolationTest` |

### Removed (7)

| Package | Top-level types |
|---|---|
| dto/request | `Requests` |
| dto/response | `InvoiceDetail`, `Report`, `Results`, `Rows` |
| entity | `Sale` |
| repository | `Accounts` |

### Added (78)

| Package | Top-level types |
|---|---|
| controller | `AppointmentController`, `CustomerController`, `DashboardController`, `ExpenseController`, `InventoryController`, `PaymentController`, `ProductController`, `ServiceController`, `StaffController` |
| dto/request | `AppointmentRequest`, `CancelInvoiceRequest`, `CreateInvoiceRequest`, `CreatePaymentRequest`, `CustomerRequest`, `ExpenseRequest`, `InvoiceItemRequest`, `LoginRequest`, `ProductRequest`, `ReportFilter`, `SalonOwnerRequest`, `ServiceRequest`, `StaffRequest`, `StockAdjustmentRequest`, `UpdateSettingsRequest`, `UpdateStaffStatusRequest` |
| dto/response | `AppointmentResponse`, `CustomerResponse`, `DashboardResponse`, `DashboardSummaryResponse`, `ExpenseReportResponse`, `ExpenseResponse`, `IdResponse`, `InventoryMovementResponse`, `InvoiceDetailResponse`, `InvoiceItemResponse`, `InvoiceResponse`, `LoginResponse`, `LogoutResponse`, `LowStockResponse`, `PaymentReportResponse`, `PaymentResponse`, `ProductResponse`, `SalesReportResponse`, `SalonOwnerResponse`, `ServedCustomerResponse`, `ServiceDetailResponse`, `ServiceResponse`, `SettingsResponse`, `StaffPerformanceResponse`, `StaffResponse`, `StockAdjustmentResponse` |
| entity | `BillingSettings`, `CatalogItem`, `InvoiceTotals`, `PricedInvoiceItem`, `ReportSalon`, `ReportSnapshot` |
| enums | `AppointmentStatus`, `InvoiceItemType`, `InvoiceStatus`, `MovementType`, `PaymentMethod`, `StaffStatus` |
| exception | `InsufficientStockException`, `ResourceNotFoundException` |
| repository | `AccountRepository`, `AppointmentRepository`, `CustomerRepository`, `ExpenseRepository`, `ProductRepository`, `ServiceCatalogRepository`, `StaffRepository` |
| service | `AppointmentService`, `CustomerService`, `ExpenseService`, `ProductService`, `ServiceCatalogService`, `StaffService` |

The old Requests, Results, Rows, Report and Sale containers were split into individual records and enums. InvoiceDetail became InvoiceDetailResponse. Accounts became AccountRepository. Create and update operations share one validated request record per resource when the fields and constraints are identical. Java component names use camelCase and Jackson preserves the existing snake_case JSON. The schema, initialization scripts and frontend are unchanged in this refactor.

## Contract notes

All existing URLs, role names, snake_case fields, successful list/object shapes and download filenames are retained. Failures keep message and add success, errorCode and timestamp. Domain conflicts return 409, including a second cancellation. A missing or foreign invoice detail returns 404. JSON numbers with fractional parts are rejected for integer quantities. Client tenant IDs are never used.

Invoice creation locks the salon counter, checks request_id, reads the catalog in groups and locks product rows by ascending ID. The first committed request wins for a given tenant and UUID. The transaction includes invoice lines, inventory movements and any initial payment. Multiple payment requests can split a balance between methods. The atomic update rejects amounts above the remaining due. The cancellation endpoint accepts an optional JSON body such as `{"reason":"Customer cancelled"}`. With no body it records that no reason was supplied. Cancellation locks the invoice, restores products in order and inserts accounting refunds by method. Original paid amounts and receipts remain. REFUND entries record ledger reversals only. Operators return funds separately.

Reports accept optional page and size. The first page is zero, the default page size with page specified is 50 and maximum explicit size is 500. Each detail list pages independently. Summary figures span the full filter. Omitting both parameters preserves the existing bounded response of up to 10,000 rows per dataset. Exports cover the whole selected date range and retain the same cap. Reduce the range if it is exceeded. Excel uses a 100-row streaming window. Result rows and final response bytes remain memory-resident. Both exports use a consistent snapshot and release the SQL transaction before rendering.

Staff performance uses billed service units, independent of payment. Revenue excludes GST and products. Additional gross, item_discounts, invoice_discounts and service_gst fields reconcile the service portion. Invoice GST is attributed proportionally across net lines in item order, using differences of rounded cumulative amounts. Date-wise detail uses created_at and salon-local inclusive date filters. The exports use the owner mobile as the available salon contact. Printing individual invoices remains the existing browser workflow.

## Verification

Use an isolated disposable PostgreSQL database with TEST_DB_URL, the datasource credentials and JWT_SECRET set. Leave bootstrap variables unset. The concurrent test commits records to exercise independent transactions. Never point it at live data. Run each command from the project root.

```powershell
mvn -f pom.xml clean compile
mvn -f pom.xml test
mvn -f pom.xml package
```

Without TEST_DB_URL the three database tests are skipped. BillingServiceTest covers rounding. TenantIsolationTest exercises the end-to-end API, both export formats, master data edits, archives and competing checkouts. The existing frontend/smoke.mjs is an additional Chrome test for a disposable native installation.
