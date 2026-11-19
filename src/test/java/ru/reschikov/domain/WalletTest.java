package ru.reschikov.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import ru.reschikov.domain.answer.*;
import ru.reschikov.domain.model.Expense;
import ru.reschikov.domain.model.Income;
import ru.reschikov.domain.model.Transaction;

class WalletTest {

    public static final String SALARY = "Salary";
    public static final String FOOD = "Food";
    public static final String TRANSPORT = "Transport";
    public static final String LUXURY = "Luxury";
    private Wallet wallet;

    @BeforeEach
    void setUp() {
        wallet = new Wallet();
    }

    @Test
    @DisplayName("Пустой конструктор создаёт кошелёк с нулями")
    void emptyConstructor() {
        Wallet w = new Wallet();
        assertEquals(BigDecimal.ZERO, w.getIncome());
        assertEquals(BigDecimal.ZERO, w.getExpense());
    }

    @Nested
    @DisplayName("Добавление категорий")
    class AddCategory {

        static Stream<Arguments> emptyNameCategories() {
            return Stream.of(
                    Arguments.of(new Income(new BigDecimal("1000"))),
                    Arguments.of(new Expense(new BigDecimal("1000"))));
        }

        @ParameterizedTest
        @MethodSource("emptyNameCategories")
        @DisplayName("Добавление категории c пустым именем")
        void addCategoryEmptyName(Category category) {

            Outcome outcome = wallet.addCategory("", category);

            assertNotNull(outcome);
            assertInstanceOf(Notice.class, outcome);
            assertEquals("", ((Notice) outcome).string());
        }

        @ParameterizedTest
        @ValueSource(strings = {"1", "500", "1000"})
        @DisplayName("Добавление категории расхода с суммой в кошелек с нулевым балансом")
        void addExpenseCategoryExceedingBalance(String amount) {

            Outcome result = wallet.addCategory(LUXURY, new Expense(new BigDecimal(amount)));
            assertInstanceOf(Empty.class, result);
        }

        @ParameterizedTest
        @ValueSource(strings = {"1000", "50000", "123456.78"})
        @DisplayName("Добавление категории дохода в кошелек с нулевым балансом")
        void addIncomeCategory(String amount) {
            String name = SALARY;
            assertTrue(wallet.getIncomeTransactions().isEmpty());
            Income salary = new Income(new BigDecimal(amount));
            Outcome result = wallet.addCategory(name, salary);

            assertNull(result);
            assertEquals(0, new BigDecimal(amount).compareTo(wallet.getIncome()));
            assertFalse(wallet.getIncomeTransactions().isEmpty());
            assertEquals(1, wallet.getIncomeTransactions().size());
            assertEquals(
                    amount, wallet.getBalanceCategories().get(Type.INCOME).get(name).toString());
        }

        @ParameterizedTest
        @CsvSource({"50000, 3000, 47000", "10000, 2500, 7500", "5000, 5000, 0"})
        @DisplayName("Добавление категории расхода с положительным бюджетом")
        void addExpenseCategoryPositiveBudget(String amount, String expense, String result) {
            String name = FOOD;
            wallet.addCategory(SALARY, new Income(new BigDecimal(amount)));
            assertEquals(0, new BigDecimal(amount).compareTo(wallet.getIncome()));

            assertTrue(wallet.getExpenseTransactions().isEmpty());
            assertNull(wallet.addCategory(name, new Expense(new BigDecimal(expense))));
            assertEquals(result, (wallet.getIncome().subtract(wallet.getExpense())).toString());
            assertFalse(wallet.getIncomeTransactions().isEmpty());
            assertEquals(1, wallet.getIncomeTransactions().size());
            assertFalse(wallet.getExpenseTransactions().isEmpty());
            assertEquals(1, wallet.getExpenseTransactions().size());
            assertEquals(
                    expense, wallet.getBalanceCategories().get(Type.EXPENSE).get(name).toString());
        }

        @ParameterizedTest
        @CsvSource({"1000, 3000, -2000", "500, 501, -1", "2500, 10000, -7500"})
        @DisplayName("Добавление категории расхода с превышением — Overrun")
        void addExpenseCategoryWithOverrun(String income, String expense, String result) {
            wallet.addCategory(SALARY, new Income(new BigDecimal(income)));
            assertEquals(0, new BigDecimal(income).compareTo(wallet.getIncome()));

            Expense luxury = new Expense(new BigDecimal(expense));
            Outcome outcome = wallet.addCategory(LUXURY, luxury);

            assertNotNull(outcome);
            assertInstanceOf(Overrun.class, outcome);
            assertEquals(result, ((Overrun) outcome).bigDecimal().toString());
        }

        @ParameterizedTest
        @CsvSource({"50000, 10000, 400, -9600", "50000, 1000, 5000, 4000", "50000, 2500, 2500, 0"})
        @DisplayName("Добавление категории с бюджетом")
        void addCategoryWithBudget(String income, String expense, String budget, String result) {
            String name = FOOD;
            wallet.addCategory(SALARY, new Income(new BigDecimal(income)));
            assertEquals(0, new BigDecimal(income).compareTo(wallet.getIncome()));

            Expense cat = new Expense(new BigDecimal(expense), new BigDecimal(budget));
            wallet.addCategory(name, cat);

            Category category = wallet.select(List.of(name)).get(Type.EXPENSE).get(name);

            assertEquals(expense, category.get().toString());
            assertEquals(result, category.getBudget().toString());
        }
    }

    @Nested
    @DisplayName("Добавление транзакций")
    class AddTransaction {

        @ParameterizedTest
        @ValueSource(strings = {"500", "5000", "99999.99"})
        @DisplayName("Добавление дохода без назначения")
        void addIncomeNoDestination(String income) {
            Transaction tx = transaction(Type.INCOME, "", new BigDecimal(income));

            Result result = wallet.addTransaction(tx);

            assertTrue(result.isEmpty());
            assertEquals(income, wallet.getIncome().toString());
            assertEquals(0, wallet.getExpense().compareTo(BigDecimal.ZERO));
            assertTrue(wallet.getIncomeTransactions().contains(tx));
            assertTrue(wallet.getBalanceCategories().isEmpty());
        }

        @ParameterizedTest
        @CsvSource({"1000, 5000", "2500, 2500", "150, 10000"})
        @DisplayName("Добавление расхода без назначения")
        void addExpenseNoDestination(String expense, String income) {
            Transaction tx = transaction(Type.EXPENSE, "", new BigDecimal(expense));

            Result result = wallet.addTransaction(tx);

            assertFalse(result.isEmpty());
            assertInstanceOf(Empty.class, result.get().getFirst());
            assertEquals(0, wallet.getIncome().compareTo(BigDecimal.ZERO));
            assertEquals(0, wallet.getExpense().compareTo(BigDecimal.ZERO));
            assertFalse(wallet.getIncomeTransactions().contains(tx));
            assertFalse(wallet.getExpenseTransactions().contains(tx));
            assertTrue(wallet.getBalanceCategories().isEmpty());

            Transaction txI = transaction(Type.INCOME, "", new BigDecimal(income));
            wallet.addTransaction(txI);
            Result result1 = wallet.addTransaction(tx);

            assertTrue(result1.isEmpty());
            assertEquals(income, wallet.getIncome().toString());
            assertEquals(expense, wallet.getExpense().toString());
            assertTrue(wallet.getIncomeTransactions().contains(txI));
            assertTrue(wallet.getExpenseTransactions().contains(tx));
            assertTrue(wallet.getBalanceCategories().isEmpty());
        }

        @ParameterizedTest
        @CsvSource({"1000, 2000, -1000", "500, 501, -1", "3000, 7500, -4500"})
        @DisplayName("Расход с превышением баланса — Overrun")
        void expenseExceedingBalance(String income, String expense, String remainder) {
            wallet.addTransaction(transaction(Type.INCOME, "", new BigDecimal(income)));

            wallet.addCategory(LUXURY, new Expense(BigDecimal.ZERO));
            Result result =
                    wallet.addTransaction(
                            transaction(Type.EXPENSE, LUXURY, new BigDecimal(expense)));

            assertInstanceOf(Overrun.class, result.get().getFirst());
            assertTrue(result.isLackOfMoney());

            Optional<Overrun> overrun =
                    result.get().stream()
                            .filter(o -> o instanceof Overrun)
                            .map(o -> (Overrun) o)
                            .findFirst();
            assertTrue(overrun.isPresent());
            assertEquals(remainder, overrun.get().bigDecimal().toString());
        }

        @ParameterizedTest
        @CsvSource({"5000, 1000, 2500, -1500", "10000, 2000, 2001, -1", "8000, 500, 3000, -2500"})
        @DisplayName("Расход в категорию с существующим бюджетом — Budget outcome")
        void expenseWithExistingBudget(String income, String limit, String expense, String budget) {
            String exName = FOOD;

            wallet.addTransaction(transaction(Type.INCOME, "", new BigDecimal(income)));

            Expense foodBudget = new Expense(BigDecimal.ZERO, new BigDecimal(limit));
            wallet.addCategory(exName, foodBudget);

            Transaction tx = transaction(Type.EXPENSE, exName, new BigDecimal(expense));

            Result result = wallet.addTransaction(tx);

            assertFalse(result.isLackOfMoney());
            assertFalse(result.isEmpty());
            assertInstanceOf(Caution.class, result.get().getFirst());
            assertEquals(exName, ((Caution) result.get().getFirst()).name());
            assertEquals(
                    budget, ((Caution) result.get().getFirst()).budget().bigDecimal().toString());
        }

        @ParameterizedTest
        @CsvSource({"5000, 2500, " + FOOD, "10000, 1500, " + TRANSPORT, "3000, 3000, " + LUXURY})
        @DisplayName("Расход в категорию  — Warning")
        void expenseWithoutBudget(String income, String expense, String exName) {

            wallet.addTransaction(transaction(Type.INCOME, "", new BigDecimal(income)));

            Transaction tx = transaction(Type.EXPENSE, exName, new BigDecimal(expense));

            Result result = wallet.addTransaction(tx);

            assertFalse(result.isLackOfMoney());
            assertFalse(result.isEmpty());
            assertInstanceOf(Notice.class, result.get().getFirst());
            assertEquals(exName, ((Notice) result.get().getFirst()).string());
        }

        @ParameterizedTest
        @CsvSource({"10000, 2500, 500", "20000, 5000, 1500"})
        @DisplayName("Несколько транзакций подряд без категорий  — Notice, и с категориями")
        void multipleTransactions(String income, String expense1, String expense2) {

            var txIncome =
                    wallet.addTransaction(transaction(Type.INCOME, SALARY, new BigDecimal(income)));
            var txExpense1 =
                    wallet.addTransaction(
                            transaction(Type.EXPENSE, FOOD, new BigDecimal(expense1)));
            var txExpense2 =
                    wallet.addTransaction(
                            transaction(Type.EXPENSE, TRANSPORT, new BigDecimal(expense2)));

            assertEquals(BigDecimal.ZERO, wallet.getIncome());
            assertEquals(BigDecimal.ZERO, wallet.getExpense());
            assertNotNull(txIncome);
            assertNotNull(txExpense1);
            assertFalse(txExpense1.isEmpty());
            assertNotNull(txExpense2);
            assertFalse(txExpense2.isEmpty());
            assertInstanceOf(Notice.class, txIncome.get().getFirst());
            assertEquals(SALARY, ((Notice) txIncome.get().getFirst()).string());
            assertInstanceOf(Notice.class, txExpense1.get().getFirst());
            assertEquals(FOOD, ((Notice) txExpense1.get().getFirst()).string());
            assertInstanceOf(Notice.class, txExpense2.get().getFirst());
            assertEquals(TRANSPORT, ((Notice) txExpense2.get().getFirst()).string());

            wallet.addCategory(SALARY, new Income());
            wallet.addCategory(FOOD, new Expense());
            wallet.addCategory(TRANSPORT, new Expense());

            wallet.addTransaction(transaction(Type.INCOME, SALARY, new BigDecimal(income)));
            wallet.addTransaction(transaction(Type.EXPENSE, FOOD, new BigDecimal(expense1)));
            wallet.addTransaction(transaction(Type.EXPENSE, TRANSPORT, new BigDecimal(expense2)));

            var map = wallet.select(List.of(SALARY, FOOD, TRANSPORT));

            assertEquals(income, map.get(Type.INCOME).get(SALARY).get().toString());
            assertEquals(expense1, map.get(Type.EXPENSE).get(FOOD).get().toString());
            assertEquals(expense2, map.get(Type.EXPENSE).get(TRANSPORT).get().toString());
        }
    }

    @Nested
    @DisplayName("Установка бюджета")
    class SetCaution {

        @ParameterizedTest
        @CsvSource({"2000, 5000, " + FOOD, "1000, 10000, " + TRANSPORT, "500, 0, " + SALARY})
        @DisplayName("Установка бюджета существующей категории расхода")
        void setBudgetExistingExpenseCategory(String oldBudget, String newBudget, String name) {
            Expense expense = new Expense(BigDecimal.ZERO, new BigDecimal(oldBudget));
            wallet.addCategory(name, expense);

            boolean result = wallet.setBudget(name, new BigDecimal(newBudget));

            assertTrue(result);
            assertEquals(newBudget, wallet.getBudgetCategories().get(name).getBudget().toString());
            assertEquals(newBudget, wallet.getBudgetCategories().get(name).getLimit().toString());
        }

        @ParameterizedTest
        @CsvSource({"Hobby, 1000", "Magazines, 5000", "'', 2000"})
        @DisplayName("Установка бюджета несуществующей категории")
        void setBudgetNonExistentCategory(String name, String budget) {

            boolean result = wallet.setBudget(name, new BigDecimal(budget));
            assertFalse(result);
        }

        @ParameterizedTest
        @CsvSource({"50000, 10000", "10000, 5000"})
        @DisplayName("Установка бюджета категории дохода — false")
        void setBudgetIncomeCategory(String amount, String budget) {
            Income salary = new Income(new BigDecimal(amount));
            wallet.addCategory(SALARY, salary);

            boolean result = wallet.setBudget(SALARY, new BigDecimal(budget));

            assertFalse(result);
        }
    }

    @Nested
    @DisplayName("Получение балансов")
    class GetBalances {

        @ParameterizedTest
        @CsvSource({"50000, 2000, 5000", "10000, 1500, 3000"})
        @DisplayName("getBalanceCategories возвращает категории по типу")
        void getBalanceCategories(String income, String expense, String limit) {
            wallet.addCategory(SALARY, new Income(new BigDecimal(income)));
            wallet.addCategory(FOOD, new Expense(new BigDecimal(expense), new BigDecimal(limit)));

            Map<Type, Map<String, BigDecimal>> balances = wallet.getBalanceCategories();

            assertEquals(2, balances.size());
            assertTrue(balances.containsKey(Type.EXPENSE));
            assertTrue(balances.containsKey(Type.INCOME));
            assertEquals(expense, balances.get(Type.EXPENSE).get(FOOD).toString());
            assertEquals(income, balances.get(Type.INCOME).get(SALARY).toString());
        }

        @ParameterizedTest
        @CsvSource({"100500, 5000, 10000", "1000, 500, 2000"})
        @DisplayName("getBalanceCategories пустой баланс категорий")
        void getBalanceCategoriesEmpty(String initial, String limit, String amount) {

            wallet.addCategory(FOOD, new Expense(new BigDecimal(initial), new BigDecimal(limit)));
            wallet.addTransaction(transaction(Type.EXPENSE, FOOD, new BigDecimal(amount)));

            Map<Type, Map<String, BigDecimal>> balances = wallet.getBalanceCategories();
            assertTrue(balances.isEmpty());
        }

        @ParameterizedTest
        @CsvSource({"50000, 2000, 5000, 500", "25000, 1000, 4000, 200"})
        @DisplayName("getBudgetCategories возвращает только расходы")
        void getBudgetCategories(String salary, String food, String foodLimit, String transport) {

            wallet.addCategory(SALARY, new Income(new BigDecimal(salary)));
            wallet.addCategory(FOOD, new Expense(new BigDecimal(food), new BigDecimal(foodLimit)));
            wallet.addCategory(TRANSPORT, new Expense(new BigDecimal(transport)));

            Map<String, Expense> budgets = wallet.getBudgetCategories();

            assertEquals(2, budgets.size());
            assertTrue(budgets.containsKey(FOOD));
            assertTrue(budgets.containsKey(TRANSPORT));
            assertFalse(budgets.containsKey(SALARY));
        }

        @ParameterizedTest
        @CsvSource({"100500, 5000, 10000", "500, 100, 1000"})
        @DisplayName("getBudgetCategories пустой кошелёк")
        void getBudgetCategoriesEmpty(String init, String limit, String amount) {

            wallet.addCategory(FOOD, new Expense(new BigDecimal(init), new BigDecimal(limit)));
            wallet.addTransaction(transaction(Type.EXPENSE, FOOD, new BigDecimal(amount)));

            Map<String, Expense> budgets = wallet.getBudgetCategories();
            assertTrue(budgets.isEmpty());
        }
    }

    @Nested
    @DisplayName("Выборка транзакций")
    class SelectTransactions {

        @ParameterizedTest
        @CsvSource({"5000, 1000, 3000", "10000, 2000, 4000"})
        @DisplayName("getIncomeTransactions")
        void getIncomeTransactions(String income1, String expense, String income2) {

            wallet.addTransaction(transaction(Type.INCOME, "", new BigDecimal(income1)));
            wallet.addTransaction(transaction(Type.EXPENSE, FOOD, new BigDecimal(expense)));
            wallet.addTransaction(transaction(Type.INCOME, "", new BigDecimal(income2)));

            List<Transaction> incomes = wallet.getIncomeTransactions();

            assertEquals(2, incomes.size());
            assertTrue(incomes.stream().allMatch(t -> t.type() == Type.INCOME));
        }

        @ParameterizedTest
        @CsvSource({"5000, 1000, 500", "15000, 3000, 1200"})
        @DisplayName("getExpenseTransactions")
        void getExpenseTransactions(String income, String food, String transport) {

            wallet.addCategory(FOOD, new Expense());
            wallet.addCategory(TRANSPORT, new Expense());

            wallet.addTransaction(transaction(Type.INCOME, "", new BigDecimal(income)));
            wallet.addTransaction(transaction(Type.EXPENSE, FOOD, new BigDecimal(food)));
            wallet.addTransaction(transaction(Type.EXPENSE, TRANSPORT, new BigDecimal(transport)));

            List<Transaction> expenses = wallet.getExpenseTransactions();

            assertEquals(2, expenses.size());
            assertTrue(expenses.stream().allMatch(t -> t.type() == Type.EXPENSE));
        }

        @ParameterizedTest
        @CsvSource({FOOD + ", 2", TRANSPORT + ", 1"})
        @DisplayName("getTransactions по именам категорий")
        void getTransactionsByNames(String name, int count) {

            wallet.addCategory(FOOD, new Expense());
            wallet.addCategory(TRANSPORT, new Expense());

            wallet.addTransaction(transaction(Type.INCOME, "", new BigDecimal("10000")));
            wallet.addTransaction(transaction(Type.EXPENSE, FOOD, new BigDecimal("1000")));
            wallet.addTransaction(transaction(Type.EXPENSE, TRANSPORT, new BigDecimal("500")));
            wallet.addTransaction(transaction(Type.EXPENSE, FOOD, new BigDecimal("2000")));

            List<Transaction> foodTransactions = wallet.getTransactions(List.of(name));

            assertEquals(count, foodTransactions.size());
            assertTrue(foodTransactions.stream().allMatch(t -> name.equals(t.destination())));
        }

        static Stream<Arguments> multipleCategoryNames() {
            return Stream.of(
                    Arguments.of(List.of(FOOD, TRANSPORT), 2),
                    Arguments.of(List.of(FOOD), 1),
                    Arguments.of(List.of(TRANSPORT), 1));
        }

        @ParameterizedTest
        @MethodSource("multipleCategoryNames")
        @DisplayName("getTransactions по нескольким именам")
        void getTransactionsByMultipleNames(List<String> names, int size) {

            wallet.addCategory(FOOD, new Expense());
            wallet.addCategory(TRANSPORT, new Expense());

            wallet.addTransaction(transaction(Type.INCOME, "", new BigDecimal("10000")));
            wallet.addTransaction(transaction(Type.EXPENSE, FOOD, new BigDecimal("1000")));
            wallet.addTransaction(transaction(Type.EXPENSE, TRANSPORT, new BigDecimal("500")));

            List<Transaction> result = wallet.getTransactions(names);

            assertEquals(size, result.size());
        }

        @ParameterizedTest
        @ValueSource(strings = {"LALALAALA", "ascvs ", ""})
        @DisplayName("getTransactions с несуществующим именем")
        void getTransactionsNonExistent(String string) {
            wallet.addTransaction(transaction(Type.INCOME, SALARY, new BigDecimal("10000")));

            List<Transaction> result = wallet.getTransactions(List.of(string));

            assertTrue(result.isEmpty());
        }
    }

    @Nested
    @DisplayName("Выборка категорий")
    class SelectCategories {

        static Stream<Arguments> categorySelections() {
            return Stream.of(
                    Arguments.of(
                            List.of(TRANSPORT, SALARY), 2, 1, 1, true, true, false, true, true),
                    Arguments.of(
                            List.of(FOOD, TRANSPORT), 1, 1, 0, true, false, false, false, true),
                    Arguments.of(List.of(SALARY), 1, 0, 1, false, true, false, true, false));
        }

        @ParameterizedTest
        @MethodSource("categorySelections")
        @DisplayName("select по списку имён")
        void selectCategories(
                List<String> names,
                int types,
                int expenses,
                int incomes,
                boolean hasExpense,
                boolean hasIncome,
                boolean hasFood,
                boolean hasSalary,
                boolean hasTransport) {
            Expense food = new Expense(new BigDecimal("2000"), new BigDecimal("5000"));
            Income salary = new Income(new BigDecimal("50000"));
            Expense transport = new Expense(new BigDecimal("500"), new BigDecimal("1000"));

            wallet.addCategory(FOOD, food);
            wallet.addCategory(SALARY, salary);
            wallet.addCategory(TRANSPORT, transport);

            Map<Type, Map<String, Category>> result = wallet.select(names);

            var mapIncome = result.get(Type.INCOME);
            var mapExpense = result.get(Type.EXPENSE);

            assertEquals(types, result.size());
            assertEquals(hasExpense, result.containsKey(Type.EXPENSE));
            assertEquals(hasIncome, result.containsKey(Type.INCOME));
            assertEquals(expenses, mapExpense != null ? mapExpense.size() : 0);
            assertEquals(
                    incomes, result.get(Type.INCOME) != null ? result.get(Type.INCOME).size() : 0);
            assertEquals(hasFood, mapExpense != null && mapExpense.containsKey(FOOD));
            assertEquals(hasTransport, mapExpense != null && mapExpense.containsKey(TRANSPORT));
            assertEquals(hasSalary, mapIncome != null && mapIncome.containsKey(SALARY));
        }
    }

    @Nested
    @DisplayName("Граничные случаи")
    class EdgeCases {

        @ParameterizedTest
        @ValueSource(strings = {"1000", "5000", "0.01"})
        @DisplayName("Расход равен доходу — не Empty, не Overrun")
        void expenseEqualsIncome(String amount) {

            wallet.addCategory(SALARY, new Income());
            wallet.addCategory(FOOD, new Expense());

            wallet.addTransaction(transaction(Type.INCOME, SALARY, new BigDecimal(amount)));
            Result result =
                    wallet.addTransaction(transaction(Type.EXPENSE, FOOD, new BigDecimal(amount)));

            assertFalse(result.isLackOfMoney());
            assertEquals(amount, wallet.getIncome().toString());
            assertEquals(amount, wallet.getExpense().toString());
        }

        @ParameterizedTest
        @CsvSource({"1000, 1001, -1", "500, 505, -5", "100, 200, -100"})
        @DisplayName("Расход ровно до нуля — Overrun с нулём")
        void expenseExactZero(String income, String expense, String overrun) {

            wallet.addCategory(SALARY, new Income());
            wallet.addCategory(FOOD, new Expense());

            wallet.addTransaction(transaction(Type.INCOME, SALARY, new BigDecimal(income)));
            Result result =
                    wallet.addTransaction(transaction(Type.EXPENSE, FOOD, new BigDecimal(expense)));

            assertTrue(result.isLackOfMoney());
            assertEquals(overrun, ((Overrun) result.get().getFirst()).bigDecimal().toString());
            assertEquals(income, wallet.getIncome().toString());
            assertNotEquals(0, new BigDecimal(expense).compareTo(wallet.getExpense()));
        }

        @ParameterizedTest
        @CsvSource({"2000, 5000, 4000, 10000", "1000, 3000, 500, 5000"})
        @DisplayName("Добавление одинаковой категории перезаписывает")
        void addSameCategoryTwice(String limit1, String limit2, String expanse, String income) {

            wallet.addTransaction(transaction(Type.INCOME, SALARY, new BigDecimal(income)));

            Expense food1 = new Expense(new BigDecimal(expanse), new BigDecimal(limit1));
            Expense food2 = new Expense(BigDecimal.ZERO, new BigDecimal(limit2));

            wallet.addCategory(FOOD, food1);
            wallet.addCategory(FOOD, food2);

            Map<Type, Map<String, Category>> map = wallet.select(List.of(FOOD));
            assertEquals(1, map.size());
            assertEquals(
                    BigDecimal.ZERO.toString(), map.get(Type.EXPENSE).get(FOOD).get().toString());
            assertEquals(limit2, map.get(Type.EXPENSE).get(FOOD).getBudget().toString());
        }
    }

    private static Transaction transaction(Type type, String name, BigDecimal amount) {
        return new Transaction(
                UUID.randomUUID(), type, name, amount, LocalDateTime.now(), "", false);
    }
}
