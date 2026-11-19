package ru.reschikov.presentation;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import ru.reschikov.autorisation.Authorization;
import ru.reschikov.autorisation.model.Account;
import ru.reschikov.domain.Category;
import ru.reschikov.domain.Type;
import ru.reschikov.domain.answer.*;
import ru.reschikov.domain.model.Expense;
import ru.reschikov.domain.model.Transaction;
import ru.reschikov.domain.model.Transfer;
import ru.reschikov.presentation.model.Balance;
import ru.reschikov.usecase.Service;

public class ControllerImpl implements Controller {

    private static final String PATTERN_AMOUNT = "^\\d+(\\.\\d{1,2})?$";

    private final Authorization users;
    private final Service service;
    private boolean isWork = true;

    public ControllerImpl(Authorization users, Service service) {
        this.users = users;
        this.service = service;
    }

    @Override
    public String take(String[] strings) {
        try {
            if (strings.length == 0
                    || strings.length == 1 && (strings[0].isEmpty() || strings[0].isBlank())) {
                return "Введена пустая команда";
            }
            switch (strings[0].toLowerCase()) {
                case BALANCE -> {
                    return assertLength(1, strings.length, this::outBalance);
                }
                case BUDGET -> {
                    return assertLength(1, strings.length, this::outBudget);
                }
                case SELECT -> {
                    List<String> names =
                            Arrays.stream(strings, 1, strings.length)
                                    .collect(Collectors.toCollection(ArrayList::new));
                    return outCategories(names);
                }
                case OPERATIONS -> {
                    if (strings[1].equalsIgnoreCase(SELECT)) {
                        List<String> names =
                                Arrays.stream(strings, 2, strings.length)
                                        .collect(Collectors.toCollection(ArrayList::new));
                        return selectTransactions(names);
                    }
                    return getTransactions(strings[1]);
                }
                case PRINT -> {
                    switch (strings[1].toLowerCase()) {
                        case BALANCE -> {
                            return assertLength(2, strings.length, () -> printBalance(strings[0]));
                        }
                        case BUDGET -> {
                            return assertLength(2, strings.length, () -> printBudget(strings[0]));
                        }
                        case SELECT -> {
                            List<String> names =
                                    Arrays.stream(strings, 2, strings.length)
                                            .collect(Collectors.toCollection(ArrayList::new));
                            return printCategories(strings[0], names);
                        }
                        default -> {
                            return "Неверная команда " + PRINT;
                        }
                    }
                }
                case SET -> {
                    switch (strings.length) {
                        case 3 -> {
                            return set("", strings[1], strings[2]);
                        }
                        case 4 -> {
                            return set(strings[1], strings[2], strings[3]);
                        }
                        default -> {
                            return String.format("Количество аргументов команды %s 2 или 3", SET);
                        }
                    }
                }
                case LIMIT -> {
                    return assertLength(3, strings.length, () -> setBudget(strings[1], strings[2]));
                }
                case CREATE -> {
                    switch (strings.length) {
                        case 3 -> {
                            return createCategory(strings[1], strings[2]);
                        }
                        case 4 -> {
                            return createCategory(strings[1], strings[2], strings[3]);
                        }
                        case 5 -> {
                            return createCategory(strings[1], strings[2], strings[3], strings[4]);
                        }
                        default -> {
                            return String.format(
                                    "Количество аргументов команды %s 3,4 или 5", CREATE);
                        }
                    }
                }
                case AUTH -> {
                    return assertLength(
                            3, strings.length, () -> authorisation(strings[1], strings[2]));
                }
                case REG -> {
                    return assertLength(
                            3, strings.length, () -> registration(strings[1], strings[2]));
                }
                case TRANSFER -> {
                    return assertLength(3, strings.length, () -> transfer(strings[1], strings[2]));
                }
                case DEL -> {
                    return assertLength(3, strings.length, () -> delete(strings[1], strings[2]));
                }
            }
            return "Непонятная команда, П - помощь";
        } catch (ArrayIndexOutOfBoundsException e) {
            return "Неполная команда";
        } catch (Exception e) {
            return e.getMessage();
        }
    }

    @Override
    public boolean isWork() {
        return isWork;
    }

    private String assertLength(int expert, int actual, Callable<String> supplier)
            throws Exception {
        if (expert == actual) {
            return supplier.call();
        }
        return "проверьте правильность команды, помощь -П";
    }

    private String registration(String login, String password) {
        Account account = users.checkIn(login);
        if (users.getCurrent() != null) {
            if (account != null) {
                if (account.getUuid() == users.getCurrent()
                        && account.getPassword().equals(password)) {
                    return "Вы уже авторизованы";
                }
            }
            users.out();
            return "Вы пытаетесь зарегистрироваться,в авторизованном аккаунте. Выход из авторизации";
        }
        if (account == null) {
            users.singUp(login, password);
            return "Вы зарегистрированы";
        }
        return String.format("логин %s уже занят", login);
    }

    private String authorisation(String login, String password) {
        Account account = users.checkIn(login);
        if (users.getCurrent() == null) {
            if (account == null) {
                return String.format(
                        "Вы не зарегистрированы.\nВведите строкой: %s логин и пароль", REG);
            }
            if (!account.getPassword().equals(password)) {
                return "Пароль не совпадает";
            }
            users.singIn(login, account);
            return "Вы авторизовались";
        }
        if (account != null) {
            if (users.getCurrent() == account.getUuid()) {
                return "Вы уже авторизованы";
            }
        }
        users.out();
        return "Вы пытаетесь авторизоваться, в авторизованном аккаунте. Выход из авторизации";
    }

    private String delete(String login, String password) {
        Account account = users.checkIn(login);
        if (users.getCurrentUser() != null) {
            if (account != null) {
                if (users.getCurrent() == account.getUuid()) {
                    if (account.getPassword().equals(password)) {
                        service.delete(account.getUuid());
                        users.delete(login);
                        return "Вы удалили аккаунт";
                    }
                    return "Пароль не совпадает";
                }
            }
            users.out();
            return "Выход из авторизации. Вы не авторизованы.";
        }
        return "Вы не авторизованы. Для удаления аккаунта войдите в аккаунт";
    }

    private UUID checkAuthorisation() throws Exception {
        UUID uuid = users.getCurrent();
        if (uuid != null) {
            return uuid;
        }
        throw new Exception("Вы не авторизованны. Авторизуйтесь или зарегистрируйтесь");
    }

    private Type getType(String string) throws Exception {
        if (string.equalsIgnoreCase("доход")) {
            return Type.INCOME;
        }
        if (string.equalsIgnoreCase("расход")) {
            return Type.EXPENSE;
        }
        throw new Exception("Неопределенный тип операции " + string);
    }

    private BigDecimal getAmount(String string) throws Exception {
        if (string.matches(PATTERN_AMOUNT)) {
            return new BigDecimal(string);
        }
        throw new Exception("Ошибка в сумме " + string);
    }

    private String set(String name, String string, String money) {
        try {
            var uuid = checkAuthorisation();
            var type = getType(string);
            var amount = getAmount(money);
            var dateTime = LocalDateTime.now();
            var result =
                    service.add(
                            new Transaction(
                                    uuid,
                                    type,
                                    name,
                                    amount,
                                    dateTime,
                                    users.getCurrentUser(),
                                    false));
            return getResult(result);
        } catch (Exception e) {
            return e.getMessage();
        }
    }

    private String getResult(Result result) {
        if (result.get().isEmpty()) {
            return "Операция выполнена успешно";
        }
        StringBuilder sb = new StringBuilder();
        for (Outcome o : result.get()) {
            getOutcome(o, sb);
        }
        return sb.toString();
    }

    private String setBudget(String name, String string) {
        try {
            var uuid = checkAuthorisation();
            var amount = getAmount(string);
            if (service.setBudget(uuid, name, amount)) {
                return "В категории " + name + " установлен бюджет " + amount;
            }
            return "Проверьте название категории для установки бюджета.\nБюджет устанавливается в расходные категории  "
                    + name;
        } catch (Exception e) {
            return e.getMessage();
        }
    }

    private String createCategory(String name, String string) {
        try {
            var uuid = checkAuthorisation();
            var type = getType(string);
            return out(name, () -> service.createCategory(uuid, name, type));
        } catch (Exception e) {
            return e.getMessage();
        }
    }

    private String createCategory(String name, String string, String money) {
        try {
            var uuid = checkAuthorisation();
            var type = getType(string);
            var amount = getAmount(money);
            return out(name, () -> service.createCategory(uuid, name, type, amount));
        } catch (Exception e) {
            return e.getMessage();
        }
    }

    private String createCategory(String name, String string, String money, String limit) {
        try {
            var uuid = checkAuthorisation();
            var type = getType(string);
            if (type == Type.INCOME) {
                return "В категориях дохода не устанавливается бюджет";
            }
            var amount = getAmount(money);
            var budget = getAmount(limit);
            return out(name, () -> service.createCategory(uuid, name, type, amount, budget));
        } catch (Exception e) {
            return e.getMessage();
        }
    }

    private String out(String name, Supplier<Outcome> outcome) {
        var result = outcome.get();
        if (result != null) {
            var sb = new StringBuilder();
            getOutcome(outcome.get(), sb);
            return sb.toString();
        }
        return "Вы создали категорию " + name;
    }

    private void getOutcome(Outcome outcome, StringBuilder sb) {
        switch (outcome) {
            case Caution caution ->
                    sb.append(
                            String.format(
                                    "В категории %s остаток бюджета %s от %s, использовано %s%%\n",
                                    caution.name(),
                                    caution.budget().bigDecimal(),
                                    caution.budget().limit(),
                                    caution.budget().percentOf()));
            case Empty() -> sb.append("Операция отклонена. Нулевой баланс\n");
            case Overrun overrun ->
                    sb.append("Превышение расходов над доходами на ")
                            .append(overrun.bigDecimal())
                            .append(" Операция отклонена")
                            .append("\n");
            case Notice notice ->
                    sb.append(
                            String.format(
                                    "Проверьте правильность категории %s и тип. Операция отклонена",
                                    notice.string()));
        }
    }

    private String outBalance() throws Exception {
        var uuid = checkAuthorisation();
        var balance = service.getBalance(uuid);
        return create(balance).toString();
    }

    private String printBalance(String command) throws Exception {
        var out = outBalance();
        var user = users.getCurrentUser().concat("_" + BALANCE);
        return outPrint(command, user, out);
    }

    private StringBuilder create(Balance balance) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Общий доход %s", balance.income()));
        sb.append("\n");
        var iMap = balance.categories().get(Type.INCOME);
        if (iMap != null && !iMap.isEmpty()) {
            sb.append("Доходы по категориям:");
            sb.append("\n");
            iMap.forEach(
                    (key, value) -> {
                        sb.append(String.format("%s: %s", key, value));
                        sb.append("\n");
                    });
        }
        sb.append(String.format("Общий расход %s", balance.expense()));
        sb.append("\n");
        var eMap = balance.categories().get(Type.EXPENSE);
        if (eMap != null && !eMap.isEmpty()) {
            sb.append("Расходы по категориям:");
            sb.append("\n");
            eMap.forEach(
                    (key, value) -> {
                        sb.append(String.format("%s: %s", key, value));
                        sb.append("\n");
                    });
        }
        sb.append("Общий баланс: ")
                .append(balance.income().subtract(balance.expense()))
                .append("\n");
        return sb;
    }

    private String outBudget() throws Exception {
        var uuid = checkAuthorisation();
        var budget = service.getBudget(uuid);
        if (budget.isEmpty()) {
            return "Категорий расходов не найдено";
        }
        return create(budget).toString();
    }

    private String printBudget(String command) throws Exception {
        var out = outBudget();
        var user = users.getCurrentUser().concat("_" + BUDGET);
        return outPrint(command, user, out);
    }

    private StringBuilder create(Map<String, Expense> map) {
        StringBuilder sb = new StringBuilder("Бюджет по категориям:\n");
        map.forEach(
                (key, value) ->
                        sb.append(
                                String.format(
                                        "%s: расходы %s, лимит %s, оставшийся бюджет %s\n",
                                        key,
                                        value.get(),
                                        value.getLimit() != null ? value.getLimit() : "не задан",
                                        value.getBudget() != null
                                                ? value.getBudget()
                                                : "не задан")));
        var budgets =
                map.values().stream().map(Expense::getBudget).filter(Objects::nonNull).toList();
        if (!budgets.isEmpty()) {
            sb.append("Оставшийся общий бюджет: ")
                    .append(budgets.stream().reduce(BigDecimal.ZERO, BigDecimal::add))
                    .append("\n");
        }
        return sb;
    }

    private String outCategories(List<String> strings) throws Exception {
        var uuid = checkAuthorisation();
        var selected = service.select(uuid, strings);
        if (selected.isEmpty()) {
            return "Заданных категорий не найдено. Проверьте правильность ввода";
        }
        var sb = create(selected, strings);
        return sb.toString();
    }

    private StringBuilder create(Map<Type, Map<String, Category>> map, List<String> names) {
        StringBuilder sb = new StringBuilder();
        var incomes = map.get(Type.INCOME);
        if (incomes != null && !incomes.isEmpty()) {
            sb.append("Доходы по категориям: \n");
            incomes.forEach(
                    (key, value) -> sb.append(key).append("=").append(value.get()).append("\n"));
            sb.append("Общий доход по категориям ")
                    .append(
                            incomes.values().stream()
                                    .map(Category::get)
                                    .reduce(BigDecimal.ZERO, BigDecimal::add))
                    .append("\n");
            names.removeAll(incomes.keySet());
        }
        var expense = map.get(Type.EXPENSE);
        if (expense != null && !expense.isEmpty()) {
            sb.append("Расходы по категориям: \n");
            expense.forEach(
                    (key, value) -> {
                        var ex = (Expense) value;
                        sb.append(key)
                                .append("=")
                                .append(ex.get())
                                .append(" лимит ")
                                .append(ex.getLimit() == null ? "не задан" : ex.getLimit())
                                .append(" оставшийся бюджет ")
                                .append(ex.getBudget() == null ? "не задан" : ex.getBudget())
                                .append("\n");
                    });
            sb.append("Общий расход по категориям ")
                    .append(
                            expense.values().stream()
                                    .map(Category::get)
                                    .filter(Objects::nonNull)
                                    .reduce(BigDecimal.ZERO, BigDecimal::add))
                    .append("\n");
            var budgets =
                    expense.values().stream()
                            .map(Category::getBudget)
                            .filter(Objects::nonNull)
                            .toList();
            if (!budgets.isEmpty()) {
                sb.append("Общий оставшийся бюджет по категориям ")
                        .append(budgets.stream().reduce(BigDecimal.ZERO, BigDecimal::add))
                        .append("\n");
            }
            names.removeAll(expense.keySet());
        }
        addNotFindNames(names, sb);
        return sb;
    }

    private String printCategories(String string, List<String> strings) throws Exception {
        var out = outCategories(strings);
        var user = users.getCurrentUser().concat("_" + SELECT);
        return outPrint(string, user, out);
    }

    private String outPrint(String command, String user, CharSequence sb) {
        return command + SEPARATOR_COMMAND + user + SEPARATOR_COMMAND + sb;
    }

    private String transfer(String recipient, String money) {
        try {
            var uuid = checkAuthorisation();
            var account = users.checkIn(recipient);
            if (account == null) {
                return "Нет такого получателя " + recipient;
            }
            var amount = getAmount(money);
            var transfer =
                    new Transfer(
                            new Transaction(
                                    uuid,
                                    Type.EXPENSE,
                                    recipient,
                                    amount,
                                    LocalDateTime.now(),
                                    users.getCurrentUser(),
                                    true),
                            new Transaction(
                                    account.getUuid(),
                                    Type.INCOME,
                                    "",
                                    amount,
                                    LocalDateTime.now(),
                                    users.getCurrentUser(),
                                    true));
            return getResult(service.transfer(transfer));
        } catch (Exception e) {
            return e.getMessage();
        }
    }

    private String getTransactions(String string) {
        try {
            var uuid = checkAuthorisation();
            var type = getType(string);
            var list =
                    type == Type.INCOME
                            ? service.getIncomeTransactions(uuid)
                            : service.getExpenseTransactions(uuid);
            return create(list).toString();
        } catch (Exception e) {
            return e.getMessage();
        }
    }

    private String selectTransactions(List<String> names) {
        try {
            var uuid = checkAuthorisation();
            var list = service.getTransactions(uuid, names);
            return create(list, names);
        } catch (Exception e) {
            return e.getMessage();
        }
    }

    private String create(List<Transaction> transactions, List<String> names) {
        var sb = create(transactions);
        var destinations = transactions.stream().map(Transaction::destination).toList();
        names.removeAll(destinations);
        addNotFindNames(names, sb);
        return sb.toString();
    }

    private void addNotFindNames(List<String> names, StringBuilder sb) {
        if (!names.isEmpty()) {
            sb.append("Не найденные категории:\n");
            names.forEach(s -> sb.append(s).append("\n"));
        }
    }

    private StringBuilder create(List<Transaction> transactions) {
        StringBuilder sb = new StringBuilder();
        transactions.forEach(
                t -> {
                    sb.append("тип: ")
                            .append(t.type() == Type.INCOME ? "доход" : "расход")
                            .append("\n")
                            .append("назначение: ")
                            .append(t.destination())
                            .append("\n")
                            .append("сумма: ")
                            .append(t.amount())
                            .append("\n")
                            .append("дата, время: ")
                            .append(t.time().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
                            .append("\n")
                            .append("отправитель: ")
                            .append(t.sender())
                            .append("\n");
                    sb.append("---------------------------------------------------\n");
                });
        return sb;
    }

    @Override
    public void close() throws Exception {
        isWork = false;
        users.close();
        service.close();
    }
}
