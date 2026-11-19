package ru.reschikov.usecase;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ru.reschikov.domain.Category;
import ru.reschikov.domain.Type;
import ru.reschikov.domain.answer.Outcome;
import ru.reschikov.domain.answer.Result;
import ru.reschikov.domain.model.Expense;
import ru.reschikov.domain.model.Transaction;
import ru.reschikov.domain.model.Transfer;
import ru.reschikov.presentation.model.Balance;

public interface Service extends AutoCloseable {

    Result add(Transaction transaction);

    Outcome createCategory(UUID uuid, String name, Type type);

    Outcome createCategory(UUID uuid, String name, Type type, BigDecimal amount);

    Outcome createCategory(UUID uuid, String name, Type type, BigDecimal amount, BigDecimal budget);

    boolean setBudget(UUID uuid, String name, BigDecimal budget);

    Balance getBalance(UUID uuid);

    Map<String, Expense> getBudget(UUID uuid);

    Map<Type, Map<String, Category>> select(UUID uuid, List<String> names);

    Result transfer(Transfer transfer);

    List<Transaction> getIncomeTransactions(UUID uuid);

    List<Transaction> getExpenseTransactions(UUID uuid);

    List<Transaction> getTransactions(UUID uuid, List<String> names);

    void delete(UUID uuid);
}
