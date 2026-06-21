package org.university.library.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public final class FineDtos {
    private FineDtos() {
    }

    public record PayFineRequest(
            @NotNull @DecimalMin("0.00") BigDecimal paidAmount,
            @NotBlank String paymentMethod
    ) {
    }
}
