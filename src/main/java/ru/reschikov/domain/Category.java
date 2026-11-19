package ru.reschikov.domain;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.math.BigDecimal;
import ru.reschikov.domain.answer.Budget;
import ru.reschikov.domain.model.Expense;
import ru.reschikov.domain.model.Income;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
@JsonSubTypes({
    @JsonSubTypes.Type(value = Income.class, name = "INCOME"),
    @JsonSubTypes.Type(value = Expense.class, name = "EXPENSE")
})
public interface Category {

    Type what();

    Budget add(BigDecimal bigDecimal);

    BigDecimal get();

    BigDecimal getBudget();

    boolean setBudget(BigDecimal budget);
}
