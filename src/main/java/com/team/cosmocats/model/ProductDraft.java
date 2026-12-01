package com.team.cosmocats.model;

import java.math.BigDecimal;

public record ProductDraft(String name, BigDecimal price, Long categoryId) {
}
