package ru.reschikov.domain.answer;

import java.math.BigDecimal;

public record Overrun(BigDecimal bigDecimal) implements Outcome {}
