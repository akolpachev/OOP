package ru.sub.subscriptions.exception;

import java.time.LocalDate;


public class SubscriptionExpiredException extends SubscriptionException {

    private final LocalDate expiredOn;


    public SubscriptionExpiredException(LocalDate expiredOn) {
        super("Абонемент истёк на дату " + expiredOn);
        this.expiredOn = expiredOn;
    }


    public LocalDate getExpiredOn() {
        return expiredOn;
    }
}