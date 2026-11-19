package ru.reschikov.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class Operations {

    public static BigDecimal round(BigDecimal bigDecimal) {
        if (bigDecimal == null) {
            return null;
        }
        if (bigDecimal.scale() > 0) {
            return bigDecimal.setScale(2, RoundingMode.HALF_UP);
        }
        return bigDecimal;
    }
}
