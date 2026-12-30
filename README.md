# saloon-backend

Run commands from the project root. See [database maintenance](database/README.md). The service is a single Java 25 and Spring Boot 3.5.16 application.

## Local start

Use Java 25, Maven 3.9+ and PostgreSQL 18. Provision a dedicated empty database and a local role with USAGE and CREATE on public. Export DB_URL, DB_USERNAME, DB_PASSWORD and a private JWT_SECRET of at least 32 random bytes encoded as hex. See .env.example. Export ADMIN_MOBILE and ADMIN_PASSWORD only for initial admin bootstrap.

Run `mvn spring-boot:run`. Spring Boot starts Flyway before Hibernate validation. Fresh databases need no manual SQL. Never start against an unreviewed existing installation. See [adoption and migration rules](database/README.md) and [Ubuntu deployment](deploy/README.md).

Use [the frontend](https://github.com/githimansh/saloon-frontend) with the API on port 8080. Set CORS_ALLOWED_ORIGINS to the exact browser origin for separate hosting. Production uses separate runtime and migration credentials. Staff records are not login accounts.

## Contract notes

All existing URLs, role names, snake_case fields, successful list/object shapes and download filenames are retained. Failures keep message and add success, errorCode and timestamp. Domain conflicts return 409, including a second cancellation. A missing or foreign invoice detail returns 404. JSON numbers with fractional parts are rejected for integer quantities. Client tenant IDs are never used.

Invoice creation locks the salon counter, checks request_id, reads the catalog in groups and locks product rows by ascending ID. The first committed request wins for a given tenant and UUID. The transaction includes invoice lines, inventory movements and any initial payment. Multiple payment requests can split a balance between methods. The atomic update rejects amounts above the remaining due. The cancellation endpoint accepts an optional JSON body such as `{"reason":"Customer cancelled"}`. With no body it records that no reason was supplied. Cancellation locks the invoice, restores products in order and inserts accounting refunds by method. Original paid amounts and receipts remain. REFUND entries record ledger reversals only. Operators return funds separately.

Reports accept optional page and size. The first page is zero, the default page size with page specified is 50 and maximum explicit size is 500. Each detail list pages independently. Summary figures span the full filter. Omitting both parameters preserves the existing bounded response of up to 10,000 rows per dataset. Exports cover the whole selected date range and retain the same cap. Reduce the range if it is exceeded. Excel uses a 100-row streaming window. Result rows and final response bytes remain memory-resident. Both exports use a consistent snapshot and release the SQL transaction before rendering.

Staff performance uses billed service units, independent of payment. Revenue excludes GST and products. Additional gross, item_discounts, invoice_discounts and service_gst fields reconcile the service portion. Invoice GST is attributed proportionally across net lines in item order, using differences of rounded cumulative amounts. Date-wise detail uses created_at and salon-local inclusive date filters. The exports use the owner mobile as the available salon contact. Printing individual invoices remains the existing browser workflow.

## Migration verification

Use the [schema comparison procedure](database/README.md) on an authorized copy before any baseline. For production grant testing, run [the deployment setup](deploy/README.md) against a fresh QA database. Verify read and write permissions using the application login. Creating tables, truncating application data and accessing Flyway history must be denied. Use a separate disposable database for Maven tests.

## Verification

Set DB_URL and TEST_DB_URL to the same fresh disposable PostgreSQL JDBC URL. Use a test-only role that can create schemas in that disposable database. Supply DB_USERNAME, DB_PASSWORD and a random JWT_SECRET. Leave bootstrap credentials, custom Flyway locations and migration overrides unset. Use SPRING_PROFILES_ACTIVE=prod for release verification. Never run tests on a live database. Tests commit synthetic rows and create isolated fixture schemas.

Run `mvn -Pcoverage clean verify`. Check that integration tests were not skipped. The executable JAR is target/salon-1.0.jar and JaCoCo HTML is in target/site/jacoco. The lifecycle test generates temporary migration files outside the application classpath. Simulated migration failures in this test are intentional assertions.

For the Chrome suite use a separate fresh test database on 127.0.0.1 port 55483. Set DB_URL to its JDBC URL and PGPORT=55483. Use SERVER_ADDRESS=127.0.0.1, SERVER_PORT=8183, TEST_API=http://127.0.0.1:8183, CORS_ALLOWED_ORIGINS=http://localhost:5183, ADMIN_MOBILE=9000000001 and a fresh random ADMIN_PASSWORD for this test process only. Leave Spring SQL initialization disabled. Start the JAR, wait for HTTP 401 on /api/v1/salon/settings without credentials, then run the frontend dev server on localhost:5183. In the frontend checkout run npm ci before starting Vite, then node smoke.mjs, node qa-edge.mjs and node qa-api.mjs in order with the same synthetic test settings. Use a new database for each suite run.
