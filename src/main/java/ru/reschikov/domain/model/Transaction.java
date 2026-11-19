package ru.reschikov.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import ru.reschikov.domain.Type;

public record Transaction(
        UUID uuid,
        Type type,
        String destination,
        BigDecimal amount,
        LocalDateTime time,
        String sender,
        boolean isTransfer) {}
