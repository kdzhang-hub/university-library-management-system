package org.university.library.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public final class BorrowDtos {
    private BorrowDtos() {
    }

    public record BorrowRequest(
            @NotBlank String readerCardNo,
            @NotBlank String isbn
    ) {
    }

    public record ReturnRequest(
            LocalDate returnDate
    ) {
    }

    public record BorrowQuery(
            String readerCardNo,
            String isbn,
            String status,
            LocalDate startDate,
            LocalDate endDate
    ) {
    }
}
