package com.marketplace.migration;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderCurrencyMigrationTests {

	@Test
	void convertsExistingCurrencyValuesToTheTypeExpectedByHibernate() throws IOException {
		var resource = getClass().getClassLoader()
				.getResourceAsStream("db/migration/V9__use_varchar_for_order_currency.sql");
		assertNotNull(resource, "Order currency migration must be on the test classpath");
		String migration;
		try (resource) {
			migration = new String(resource.readAllBytes(), StandardCharsets.UTF_8)
					.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
		}

		assertTrue(migration.contains("alter table customer_orders"));
		assertTrue(migration.contains("alter column currency type varchar(3)"));
		assertTrue(migration.contains("using currency::text"));
	}
}
