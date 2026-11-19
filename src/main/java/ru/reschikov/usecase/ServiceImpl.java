package ru.reschikov.usecase;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ru.reschikov.data.Storage;
import ru.reschikov.domain.Category;
import ru.reschikov.domain.Type;
import ru.reschikov.domain.Wallet;
import ru.reschikov.domain.answer.Notice;
import ru.reschikov.domain.answer.Outcome;
import ru.reschikov.domain.answer.Result;
import ru.reschikov.domain.model.*;
import ru.reschikov.presentation.model.Balance;

public class ServiceImpl implements Service {

    private final Map<UUID, Wallet> wallets;
    private final Storage storage;

    public ServiceImpl(Storage storage) {
        this.storage = storage;
        wallets = storage.upload(Storage.WALLETS_FILE);
    }

    @Override
    public Result add(Transaction transaction) {
        Wallet wallet = check(transaction.uuid());
        return wallet.addTransaction(transaction);
    }

    @Override
    public Outcome createCategory(UUID uuid, String name, Type type) {
        Wallet wallet = check(uuid);
        Category category = type == Type.INCOME ? new Income() : new Expense();
        return wallet.addCategory(name, category);
    }

    @Override
    public Outcome createCategory(UUID uuid, String name, Type type, BigDecimal amount) {
        Wallet wallet = check(uuid);
        Category category = type == Type.INCOME ? new Income(amount) : new Expense(amount);
        return wallet.addCategory(name, category);
    }

    @Override
    public Outcome createCategory(
            UUID uuid, String name, Type type, BigDecimal amount, BigDecimal budget) {
        Wallet wallet = check(uuid);
        Category category = type == Type.INCOME ? new Income(amount) : new Expense(amount, budget);
        return wallet.addCategory(name, category);
    }

    @Override
    public boolean setBudget(UUID uuid, String name, BigDecimal budget) {
        Wallet wallet = check(uuid);
        return wallet.setBudget(name, budget);
    }

    @Override
    public Balance getBalance(UUID uuid) {
        Wallet wallet = check(uuid);
        return new Balance(wallet.getBalanceCategories(), wallet.getIncome(), wallet.getExpense());
    }

    @Override
    public Map<String, Expense> getBudget(UUID uuid) {
        Wallet wallet = check(uuid);
        return wallet.getBudgetCategories();
    }

    @Override
    public Map<Type, Map<String, Category>> select(UUID uuid, List<String> names) {
        Wallet wallet = check(uuid);
        return wallet.select(names);
    }

    @Override
    public Result transfer(Transfer transfer) {
        Wallet sender = check(transfer.sender().uuid());
        var resSender = sender.addTransaction(transfer.sender());
        if (resSender.isLackOfMoney()) {
            return resSender;
        }
        Wallet recipient = check(transfer.recipient().uuid());
        recipient.addTransaction(transfer.recipient());
        resSender.suppress(Notice.class);
        return resSender;
    }

    @Override
    public List<Transaction> getIncomeTransactions(UUID uuid) {
        Wallet wallet = check(uuid);
        return wallet.getIncomeTransactions();
    }

    @Override
    public List<Transaction> getExpenseTransactions(UUID uuid) {
        Wallet wallet = check(uuid);
        return wallet.getExpenseTransactions();
    }

    @Override
    public List<Transaction> getTransactions(UUID uuid, List<String> names) {
        Wallet wallet = check(uuid);
        return wallet.getTransactions(names);
    }

    @Override
    public void delete(UUID uuid) {
        wallets.remove(uuid);
    }

    private Wallet check(UUID uuid) {
        Wallet wallet = wallets.get(uuid);
        if (wallet == null) {
            wallet = new Wallet();
            wallets.put(uuid, wallet);
        }
        return wallet;
    }

    @Override
    public void close() throws Exception {
        storage.save(Storage.WALLETS_FILE, wallets);
    }
}
