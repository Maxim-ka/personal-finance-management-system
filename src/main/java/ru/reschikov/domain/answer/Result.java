package ru.reschikov.domain.answer;

import java.util.ArrayList;
import java.util.List;

public class Result {

    private final List<Outcome> list = new ArrayList<>();

    public Result(Outcome outcome) {
        if (outcome != null) {
            list.add(outcome);
        }
    }

    public Result set(Outcome outcome) {
        if (outcome != null) {
            list.add(outcome);
        }
        return this;
    }

    public List<Outcome> get() {
        return list;
    }

    public boolean isLackOfMoney() {
        return list.stream().anyMatch(o -> o instanceof Empty || o instanceof Overrun);
    }

    public <T extends Outcome> void suppress(Class<T> outcome) {
        list.removeIf(outcome::isInstance);
    }

    public boolean isEmpty() {
        return list.isEmpty();
    }
}
