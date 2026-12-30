package com.salon;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

@EnabledIfEnvironmentVariable(named = "TEST_DB_URL", matches = "jdbc:postgresql:.*")
class FlywayLifecycleTest {
    private final String url = System.getenv("TEST_DB_URL");
    private final String user = System.getenv("DB_USERNAME");
    private final String password = System.getenv("DB_PASSWORD");
    private final String schema = "qa_" + UUID.randomUUID().toString().replace("-", "");

    private Flyway migrations(String... locations) {
        return Flyway.configure()
            .dataSource(url, user, password)
            .schemas(schema)
            .locations(locations)
            .baselineOnMigrate(false)
            .validateOnMigrate(true)
            .cleanDisabled(true)
            .load();
    }

    @Test
    void repeatMigratePreservesRowsAndChecksums(@TempDir Path temp) throws Exception {
        String prod = "classpath:db/migration";
        var base = migrations(prod);
        assertEquals(2, base.migrate().migrationsExecuted);
        try (var connection = DriverManager.getConnection(url, user, password);
             var sql = connection.createStatement()) {
            connection.setSchema(schema);
            sql.executeUpdate("insert into salons(name) values ('Migration fixture')");
            assertEquals(0, base.migrate().migrationsExecuted);
            try (var rows = sql.executeQuery("select id, name from salons")) {
                assertTrue(rows.next());
                assertEquals(1, rows.getLong(1));
                assertEquals("Migration fixture", rows.getString(2));
            }
            var next = Files.createDirectory(temp.resolve("next"));
            var altered = Files.createDirectory(temp.resolve("altered"));
            String file = "V3__fixture.sql";
            Files.writeString(next.resolve(file), "create table probe(id bigint primary key);");
            var version3 = migrations(prod, "filesystem:" + next);
            assertEquals(1, version3.migrate().migrationsExecuted);
            Files.writeString(altered.resolve(file), "create table probe(id int primary key);");
            var mismatch = migrations(prod, "filesystem:" + altered);
            assertTrue(assertThrows(FlywayException.class, mismatch::migrate)
                .getMessage().toLowerCase().contains("checksum"));
            Files.writeString(next.resolve("V4__broken.sql"),
                "create table rollback_probe(id int); select * from missing_flyway_fixture;");
            assertThrows(FlywayException.class, version3::migrate);
            try (var rows = sql.executeQuery(
                "select count(*), to_regclass('rollback_probe') is null from flyway_schema_history where success and type = 'SQL'")) {
                assertTrue(rows.next());
                assertEquals(3, rows.getInt(1));
                assertTrue(rows.getBoolean(2));
            }
        }
    }
}
