package com.app.agriven.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateProductAvailabilityRequest {

    @NotNull(message = "Availability flag is required")
    private Boolean available;
}
