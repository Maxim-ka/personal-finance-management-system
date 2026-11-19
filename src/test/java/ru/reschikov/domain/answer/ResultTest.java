package ru.reschikov.domain.answer;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ResultTest {

    public static final String TEST = "test";
    private Result result;

    @BeforeEach
    void setUp() {
        result = new Result(null);
    }

    @Test
    @DisplayName("Result с null outcome")
    void constructorNullOutcome() {

        assertTrue(result.isEmpty());
        assertFalse(result.isLackOfMoney());
    }

    @Test
    void set() {
        result.set(new Notice(TEST))
                .set(new Caution(TEST, new Budget(new BigDecimal("1000"), new BigDecimal("100"))));

        assertEquals(2, result.get().size());
    }

    @Test
    void get() {
        result.set(new Notice(TEST));

        assertEquals(1, result.get().size());
        assertInstanceOf(Notice.class, result.get().getFirst());
    }

    @Test
    void isLackOfMoney() {
        result.set(new Overrun(new BigDecimal("500")));
        assertTrue(result.isLackOfMoney());

        Result empty = new Result(new Empty());
        assertTrue(empty.isLackOfMoney());

        Result notice = new Result(new Notice(TEST));
        assertFalse(notice.isLackOfMoney());
    }

    @Test
    void suppress() {
        result = new Result(new Notice(TEST));
        result.set(new Empty());
        result.suppress(Notice.class);

        assertEquals(1, result.get().size());
        assertInstanceOf(Empty.class, result.get().getFirst());
    }

    @Test
    void isEmpty() {

        assertTrue(result.isEmpty());

        result.set(new Empty());

        assertFalse(result.isEmpty());

        result.suppress(Empty.class);

        assertTrue(result.isEmpty());
    }
}
