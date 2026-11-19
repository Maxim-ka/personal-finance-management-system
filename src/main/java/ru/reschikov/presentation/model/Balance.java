package ru.reschikov.presentation.model;

import java.math.BigDecimal;
import java.util.Map;
import ru.reschikov.domain.Type;

public record Balance(
        Map<Type, Map<String, BigDecimal>> categories, BigDecimal income, BigDecimal expense) {}
