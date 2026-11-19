package ru.reschikov.autorisation.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.UUID;

public class Account {

    private final String password;
    private final UUID uuid;

    @JsonCreator
    public Account(@JsonProperty("password") String password, @JsonProperty("uuid") UUID uuid) {
        this.password = password;
        this.uuid = uuid;
    }

    public String getPassword() {
        return password;
    }

    public UUID getUuid() {
        return uuid;
    }
}
