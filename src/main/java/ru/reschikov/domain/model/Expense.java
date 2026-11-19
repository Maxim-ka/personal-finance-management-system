package ru.reschikov.domain.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import ru.reschikov.domain.*;
import ru.reschikov.domain.answer.Budget;
import ru.reschikov.util.Operations;

public class Expense implements Category {

    private static final BigDecimal LIMIT = new BigDecimal("0.2");

    private BigDecimal amount;
    private BigDecimal budget;
    private BigDecimal limit;

    public Expense(BigDecimal amount, BigDecimal budget) {
        this.amount = amount;
        limit = budget.add(BigDecimal.ZERO);
        this.budget = budget.subtract(amount);
    }

    @JsonCreator
    public Expense(
            @JsonProperty("amount") BigDecimal amount,
            @JsonProperty("budget") BigDecimal budget,
            @JsonProperty("limit") BigDecimal limit) {
        this.amount = amount;
        this.budget = budget;
        this.limit = limit;
    }

    public Expense(BigDecimal amount) {
        this.amount = amount;
    }

    public Expense() {
        amount = BigDecimal.ZERO;
    }

    public BigDecimal getLimit() {
        return limit;
    }

    @Override
    public Type what() {
        return Type.EXPENSE;
    }

    @Override
    public Budget add(BigDecimal bigDecimal) {
        this.amount = Operations.round(this.amount.add(bigDecimal));
        if (budget != null) {
            budget = Operations.round(budget.subtract(bigDecimal));
            if ((limit.multiply(LIMIT)).compareTo(budget) >= 0) {
                return new Budget(budget, limit);
            }
            if (budget.signum() <= 0) {
                return new Budget(budget, limit);
            }
        }
        return null;
    }

    @Override
    public BigDecimal get() {
        return amount;
    }

    @Override
    public BigDecimal getBudget() {
        return budget;
    }

    @Override
    public boolean setBudget(BigDecimal budget) {
        limit = budget.add(BigDecimal.ZERO);
        this.budget = budget;
        return true;
    }
}
