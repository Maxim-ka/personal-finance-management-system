package ru.reschikov.domain.answer;

public sealed interface Outcome permits Notice, Caution, Overrun, Empty {}
