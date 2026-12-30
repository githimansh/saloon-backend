package com.salon;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.salon.service.InvoiceCalculationService;
import java.math.BigDecimal;
import java.util.Collections;
import org.junit.jupiter.api.Test;

public class BillingServiceTest {

    @Test
    public void allocatesDiscountWithoutLosingPaise() {
        var shares = InvoiceCalculationService.allocateDiscount(
            Collections.nCopies(3, BigDecimal.ONE),
            BigDecimal.ONE
        );
        assertEquals("[0.33, 0.34, 0.33]", shares.toString());
    }
}
