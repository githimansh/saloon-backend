package com.salon.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "payments")
public class ReportPayment {

    @Id
    private Long id;

    private Long salonId;
    private String method;
    private BigDecimal amount;
    private OffsetDateTime createdAt;

    protected ReportPayment() {}
}
