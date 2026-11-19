package ru.reschikov.autorisation;

import java.util.UUID;
import ru.reschikov.autorisation.model.Account;

public interface Authorization extends AutoCloseable {

    UUID getCurrent();

    String getCurrentUser();

    void singUp(String login, String password);

    Account checkIn(String login);

    void singIn(String login, Account account);

    void out();

    void delete(String login);
}
