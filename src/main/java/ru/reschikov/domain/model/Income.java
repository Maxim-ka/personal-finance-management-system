package ru.reschikov.domain.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import ru.reschikov.domain.*;
import ru.reschikov.domain.answer.Budget;
import ru.reschikov.util.Operations;

public class Income implements Category {

    private BigDecimal amount;

    @JsonCreator
    public Income(@JsonProperty("amount") BigDecimal amount) {
        this.amount = amount;
    }

    public Income() {
        amount = BigDecimal.ZERO;
    }

    @Override
    public Type what() {
        return Type.INCOME;
    }

    @Override
    public Budget add(BigDecimal bigDecimal) {
        this.amount = Operations.round(this.amount.add(bigDecimal));
        return null;
    }

    @Override
    public BigDecimal get() {
        return amount;
    }

    @Override
    public BigDecimal getBudget() {
        return null;
    }

    @Override
    public boolean setBudget(BigDecimal budget) {
        return false;
    }
}
