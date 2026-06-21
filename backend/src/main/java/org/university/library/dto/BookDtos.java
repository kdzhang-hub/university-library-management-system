package org.university.library.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class BookDtos {
    private BookDtos() {
    }

    public record BookRequest(
            @NotBlank String isbn,
            @NotBlank String title,
            @NotBlank String author,
            @NotEmpty List<Long> publisherIds,
            @NotEmpty List<Long> categoryIds,
            @NotNull @DecimalMin("0.00") BigDecimal price,
            LocalDate publishDate,
            @NotNull @Min(0) Integer collectionCount,
            @NotNull @Min(0) Integer availableCount,
            @NotNull Long locationId
    ) {
    }

    public record BookUpdateRequest(
            @NotBlank String title,
            @NotBlank String author,
            @NotEmpty List<Long> publisherIds,
            @NotEmpty List<Long> categoryIds,
            @NotNull @DecimalMin("0.00") BigDecimal price,
            LocalDate publishDate,
            @NotNull @Min(0) Integer collectionCount,
            @NotNull @Min(0) Integer availableCount,
            @NotNull Long locationId
    ) {
    }

    public record PurchaseRequest(@NotNull @Min(1) Integer count) {
    }

    public record DisposeRequest(
            @NotNull @Min(1) Integer count,
            @NotBlank String reason
    ) {
    }

    public record BookResponse(
            String isbn,
            String title,
            String author,
            List<Long> publisherIds,
            List<String> publisherNames,
            List<Long> categoryIds,
            List<String> categoryNames,
            BigDecimal price,
            LocalDate publishDate,
            Integer collectionCount,
            Integer availableCount,
            Long locationId,
            String bookStatus,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }
}
