package ru.reschikov.autorisation;

import java.util.Map;
import java.util.UUID;
import ru.reschikov.autorisation.model.Account;
import ru.reschikov.data.Storage;

public class Users implements Authorization {

    private final Storage storage;
    private final Map<String, Account> users;
    private Current current;

    public Users(Storage storage) {
        this.storage = storage;
        users = storage.upload(Storage.USERS_FILE);
    }

    @Override
    public UUID getCurrent() {
        return current != null ? current.uuid : null;
    }

    @Override
    public String getCurrentUser() {
        return current != null ? current.login : null;
    }

    @Override
    public void singUp(String login, String password) {
        UUID uuid = UUID.randomUUID();
        users.put(login, new Account(password, uuid));
        current = new Current(login, uuid);
    }

    @Override
    public Account checkIn(String login) {
        if (users.isEmpty()) {
            return null;
        }
        return users.entrySet().stream()
                .filter(e -> e.getKey().equalsIgnoreCase(login))
                .map(Map.Entry::getValue)
                .findAny()
                .orElse(null);
    }

    @Override
    public void singIn(String login, Account account) {
        current = new Current(login, account.getUuid());
    }

    @Override
    public void out() {
        current = null;
    }

    @Override
    public void delete(String login) {
        users.remove(login);
        current = null;
    }

    @Override
    public void close() throws Exception {
        storage.save(Storage.USERS_FILE, users);
    }

    private record Current(String login, UUID uuid) {}
}
