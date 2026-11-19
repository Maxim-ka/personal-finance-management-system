package ru.reschikov.presentation;

public interface Controller extends AutoCloseable {

    String AUTH = "auth";
    String REG = "reg";
    String SET = "set";
    String CREATE = "create";
    String LIMIT = "limit";
    String BALANCE = "balance";
    String BUDGET = "budget";
    String PRINT = "print";
    String SEPARATOR_COMMAND = "/";
    String SELECT = "select";
    String TRANSFER = "transfer";
    String OPERATIONS = "operations";
    String DEL = "del";

    String take(String[] strings);

    boolean isWork();
}
