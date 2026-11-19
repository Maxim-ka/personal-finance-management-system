package ru.reschikov.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import ru.reschikov.domain.answer.*;
import ru.reschikov.domain.model.Expense;
import ru.reschikov.domain.model.Transaction;
import ru.reschikov.util.Operations;

public class Wallet {

    private final List<Transaction> transactions = new ArrayList<>();
    private final Map<String, Category> categories = new HashMap<>();
    private BigDecimal income = BigDecimal.ZERO;
    private BigDecimal expense = BigDecimal.ZERO;

    @JsonCreator
    public Wallet(
            @JsonProperty("transactions") List<Transaction> transactions,
            @JsonProperty("categories") Map<String, Category> categories,
            @JsonProperty("income") BigDecimal income,
            @JsonProperty("expense") BigDecimal expense) {
        this.transactions.addAll(transactions);
        this.categories.putAll(categories);
        this.income = income == null ? BigDecimal.ZERO : income;
        this.expense = expense == null ? BigDecimal.ZERO : expense;
    }

    public Wallet() {}

    public BigDecimal getIncome() {
        return income;
    }

    public BigDecimal getExpense() {
        return expense;
    }

    public Result addTransaction(Transaction transaction) {
        if (transaction.destination().isEmpty()) {
            return new Result(addBalance(transaction));
        } else {
            var category = takeCategory(transaction.destination(), transaction.type());
            if (category != null || transaction.isTransfer()) {
                var result = new Result(addBalance(transaction));
                if (result.isLackOfMoney()) {
                    return result;
                }
                if (category != null) {
                    var added = category.add(transaction.amount());
                    if (added != null) {
                        return result.set(new Caution(transaction.destination(), added));
                    }
                }
                return result;
            }
            return new Result(new Notice(transaction.destination()));
        }
    }

    private Outcome addBalance(Transaction transaction) {
        switch (transaction.type()) {
            case INCOME -> income = Operations.round(income.add(transaction.amount()));

            case EXPENSE -> {
                var outcome = checkBalance(transaction.amount());
                if (outcome != null) {
                    return outcome;
                }
                expense = Operations.round(expense.add(transaction.amount()));
            }
        }
        transactions.add(transaction);
        return null;
    }

    public Outcome addCategory(String name, Category category) {
        if (name.isEmpty()) {
            return new Notice(name);
        }
        if (category.get().signum() > 0) {
            switch (category.what()) {
                case INCOME -> {
                    income = Operations.round(income.add(category.get()));
                    transactions.add(
                            new Transaction(
                                    null,
                                    Type.INCOME,
                                    name,
                                    category.get(),
                                    LocalDateTime.now(),
                                    "",
                                    false));
                }
                case EXPENSE -> {
                    var outcome = checkBalance(category.get());
                    if (outcome != null) {
                        return outcome;
                    }
                    expense = Operations.round(expense.add(category.get()));
                    transactions.add(
                            new Transaction(
                                    null,
                                    Type.EXPENSE,
                                    name,
                                    category.get(),
                                    LocalDateTime.now(),
                                    "",
                                    false));
                }
            }
        }
        categories.put(name, category);
        return null;
    }

    private Outcome checkBalance(BigDecimal bigDecimal) {
        if (income.compareTo(expense) == 0) {
            return new Empty();
        }
        var tmp = Operations.round(income.subtract(expense.add(bigDecimal)));
        if (tmp.signum() < 0) {
            return new Overrun(tmp);
        }
        return null;
    }

    private Category takeCategory(String name, Type type) {
        if (!name.isEmpty()) {
            Category category = categories.get(name);
            if (category != null && category.what() == type) {
                return category;
            }
        }
        return null;
    }

    public boolean setBudget(String name, BigDecimal amount) {
        Category category = categories.get(name);
        if (category != null && category.what() == Type.EXPENSE) {
            return category.setBudget(amount);
        }
        return false;
    }

    public Map<Type, Map<String, BigDecimal>> getBalanceCategories() {
        return categories.entrySet().stream()
                .collect(
                        Collectors.groupingBy(
                                (Map.Entry<String, Category> e) -> e.getValue().what(),
                                () -> new EnumMap<>(Type.class),
                                Collectors.toMap(
                                        Map.Entry::getKey,
                                        e -> e.getValue().get(),
                                        (existing, replacement) -> existing,
                                        HashMap::new)));
    }

    public Map<String, Expense> getBudgetCategories() {
        return categories.entrySet().stream()
                .filter(e -> e.getValue().what() == Type.EXPENSE)
                .map(e -> Map.entry(e.getKey(), (Expense) e.getValue()))
                .collect(
                        Collectors.toMap(
                                Map.Entry::getKey,
                                Map.Entry::getValue,
                                (existing, replacement) -> existing,
                                HashMap::new));
    }

    public Map<Type, Map<String, Category>> select(List<String> names) {
        return categories.entrySet().stream()
                .filter(e -> names.contains(e.getKey()))
                .collect(
                        Collectors.groupingBy(
                                (Map.Entry<String, Category> e) -> e.getValue().what(),
                                () -> new EnumMap<>(Type.class),
                                Collectors.toMap(
                                        Map.Entry::getKey,
                                        Map.Entry::getValue,
                                        (existing, replacement) -> existing,
                                        HashMap::new)));
    }

    public List<Transaction> getIncomeTransactions() {
        return transactions.stream().filter(t -> t.type() == Type.INCOME).toList();
    }

    public List<Transaction> getExpenseTransactions() {
        return transactions.stream().filter(t -> t.type() == Type.EXPENSE).toList();
    }

    public List<Transaction> getTransactions(List<String> names) {
        return transactions.stream().filter(t -> names.contains(t.destination())).toList();
    }
}
