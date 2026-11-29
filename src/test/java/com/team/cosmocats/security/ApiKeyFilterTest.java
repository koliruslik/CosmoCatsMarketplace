package com.team.cosmocats.security;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class ApiKeyFilterTest {
    @Test
    void refusesAnUnconfiguredApiKey() {
        assertThatThrownBy(() -> new ApiKeyFilter(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ApiKeyFilter("")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ApiKeyFilter("  ")).isInstanceOf(IllegalArgumentException.class);
    }
}
