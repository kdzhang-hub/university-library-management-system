package org.university.library.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class BasicDtos {
    private BasicDtos() {
    }

    public record PublisherRequest(
            @NotBlank String publisherName,
            String orderNo,
            String phone,
            String postalCode,
            String address
    ) {
    }

    public record CategoryRequest(
            @NotBlank String categoryName,
            @NotNull @Min(1) Integer defaultBorrowDays
    ) {
    }

    public record LocationRequest(
            @NotBlank String areaName,
            @NotBlank String shelfNo,
            String layerDesc
    ) {
    }

    public record ReaderTypeRequest(
            @NotBlank String typeName,
            @NotNull @Min(1) Integer maxBorrowCount,
            @NotNull @Min(1) Integer borrowDays,
            @NotNull @Min(1) Integer validYears
    ) {
    }
}
