package ru.reschikov.domain.answer;

import java.math.BigDecimal;

public record Budget(BigDecimal bigDecimal, BigDecimal limit) {

    public int percentOf() {
        return 100
                - (((bigDecimal.multiply(BigDecimal.valueOf(100))).divideToIntegralValue(limit)))
                        .intValue();
    }
}
