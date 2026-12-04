package ru.sub.subscriptions.exception;

import java.time.LocalDate;


public class SubscriptionFrozenException extends SubscriptionException {

    private final LocalDate frozenUntil;


    public SubscriptionFrozenException(LocalDate frozenUntil) {
        super("Абонемент заморожен до " + frozenUntil);
        this.frozenUntil = frozenUntil;
    }


    public LocalDate getFrozenUntil() {
        return frozenUntil;
    }
}