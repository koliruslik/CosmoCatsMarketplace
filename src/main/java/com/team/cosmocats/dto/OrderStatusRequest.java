package com.team.cosmocats.dto;

import com.team.cosmocats.model.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record OrderStatusRequest(@NotNull OrderStatus status) { }
