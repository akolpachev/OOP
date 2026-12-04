package ru.sub.subscriptions.model;

import java.time.LocalDate;
import java.util.Objects;


public record Operation(LocalDate date, OperationType type, long amountKop, String description) {


    public Operation {
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(description, "description");
        if (amountKop < 0) {
            throw new IllegalArgumentException("amountKop must be >= 0");
        }
    }
}