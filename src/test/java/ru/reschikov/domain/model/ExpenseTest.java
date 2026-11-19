package ru.reschikov.domain.model;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.reschikov.domain.answer.Budget;

class ExpenseTest {

    @Test
    @DisplayName("Создание категории с заданными параметрами, сумма > бюджет")
    void constructorAmountMoreLimit() {
        String amount = "900.45", limit = "505.26", budget = "-395.19";
        Expense expense = new Expense(new BigDecimal(amount), new BigDecimal(limit));
        assertEquals(amount, expense.get().toString());
        assertEquals(budget, expense.getBudget().toString());
        assertEquals(limit, expense.getLimit().toString());
    }

    @Test
    @DisplayName("Создание категории с заданными параметрами, сумма == бюджет")
    void constructorAmountEqualsLimit() {
        String amount = "900.00", limit = "900", budget = "0.00";
        Expense expense = new Expense(new BigDecimal(amount), new BigDecimal(limit));
        assertEquals(amount, expense.get().toString());
        assertEquals(budget, expense.getBudget().toString());
        assertEquals(limit, expense.getLimit().toString());
    }

    @Test
    @DisplayName("Создание категории с заданными параметрами, сумма < бюджет")
    void constructorAmountLessLimit() {
        String amount = "90.37", limit = "500", budget = "409.63";
        Expense expense = new Expense(new BigDecimal(amount), new BigDecimal(limit));
        assertEquals(amount, expense.get().toString());
        assertEquals(budget, expense.getBudget().toString());
        assertEquals(limit, expense.getLimit().toString());
    }

    @Test
    @DisplayName("Категории с заданными параметрами, сумма, бюджет добавляем сумму")
    void addToAmountLimit() {
        String amount = "90.37",
                limit = "500",
                remainder = "271.37",
                add = "138.26",
                sum = "228.63";
        Expense expense = new Expense(new BigDecimal(amount), new BigDecimal(limit));
        Budget budget = expense.add(new BigDecimal(add));
        assertNull(budget);
        assertEquals(sum, expense.get().toString());
        assertEquals(remainder, expense.getBudget().toString());
        assertEquals(limit, expense.getLimit().toString());
    }

    @Test
    @DisplayName("Категории с заданной суммой, добавляем сумму")
    void addToAmount() {
        String amount = "90.37", add = "138.26", sum = "228.63";
        Expense expense = new Expense(new BigDecimal(amount));

        assertEquals(amount, expense.get().toString());
        assertNull(expense.getBudget());
        assertNull(expense.getLimit());

        Budget budget = expense.add(new BigDecimal(add));
        assertNull(budget);
        assertEquals(sum, expense.get().toString());
        assertNull(expense.getBudget());
        assertNull(expense.getLimit());
    }

    @Test
    @DisplayName("Категории с заданными параметрами, сумма, бюджет добавляем сумму больше лимита")
    void addToAmountLimitWarning() {
        String amount = "90.37",
                limit = "500",
                remainder = "-328.63",
                add = "738.26",
                sum = "828.63";
        Expense expense = new Expense(new BigDecimal(amount), new BigDecimal(limit));
        Budget budget = expense.add(new BigDecimal(add));
        assertNotNull(budget);
        assertEquals(remainder, budget.bigDecimal().toString());
        assertEquals(sum, expense.get().toString());
        assertEquals(remainder, expense.getBudget().toString());
        assertEquals(limit, expense.getLimit().toString());
        assertEquals(165, budget.percentOf());
    }

    @Test
    @DisplayName(
            "Категории с заданными параметрами, сумма, бюджет. Получение процента от бюджета < 80%")
    void addToLess80() {
        String amount = "0", limit = "100", remainder = "21", add = "79", sum = "79";
        Expense expense = new Expense(new BigDecimal(amount), new BigDecimal(limit));
        Budget budget = expense.add(new BigDecimal(add));
        assertNull(budget);
        assertEquals(sum, expense.get().toString());
        assertEquals(remainder, expense.getBudget().toString());
        assertEquals(limit, expense.getLimit().toString());
    }

    @Test
    @DisplayName(
            "Категории с заданными параметрами, сумма, бюджет. Получение процента от бюджета 80%")
    void addToLimit80() {
        String amount = "0", limit = "100", remainder = "20", add = "80", sum = "80";
        Expense expense = new Expense(new BigDecimal(amount), new BigDecimal(limit));
        Budget budget = expense.add(new BigDecimal(add));
        assertNotNull(budget);
        assertEquals(remainder, budget.bigDecimal().toString());
        assertEquals(sum, expense.get().toString());
        assertEquals(remainder, expense.getBudget().toString());
        assertEquals(limit, expense.getLimit().toString());
        assertEquals(80, budget.percentOf());
    }

    @Test
    @DisplayName(
            "Категории с заданными параметрами, сумма, бюджет. Получение процента от бюджета > 80%")
    void addToLimitMore80() {
        String amount = "0", limit = "100", remainder = "19", add = "81", sum = "81";
        Expense expense = new Expense(new BigDecimal(amount), new BigDecimal(limit));
        Budget budget = expense.add(new BigDecimal(add));
        assertNotNull(budget);
        assertEquals(remainder, budget.bigDecimal().toString());
        assertEquals(sum, expense.get().toString());
        assertEquals(remainder, expense.getBudget().toString());
        assertEquals(limit, expense.getLimit().toString());
        assertEquals(81, budget.percentOf());
    }
}
