package ru.sub.subscriptions.model;

import ru.sub.subscriptions.exception.SubscriptionException;
import ru.sub.subscriptions.exception.SubscriptionExpiredException;
import ru.sub.subscriptions.exception.SubscriptionFrozenException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;


public final class Subscription {

    private final Client client;
    private final LocalDate startDate;
    private LocalDate endDate;
    private LocalDate frozenUntil;
    private Tariff tariff;
    private long paidKop;
    private final List<Operation> history = new ArrayList<>();


    public Subscription(Client client, Tariff tariff, LocalDate start) throws SubscriptionException {
        Objects.requireNonNull(client, "client");
        Objects.requireNonNull(tariff, "tariff");
        Objects.requireNonNull(start, "start");
        if (tariff == Tariff.STUDENT && !client.isStudent()) {
            throw new SubscriptionException("Студенческий тариф доступен только студентам");
        }
        this.client = client;
        this.tariff = tariff;
        this.startDate = start;
        this.endDate = tariff.endDate(start);
        this.paidKop = tariff.priceFor(start, 1);
        history.add(new Operation(start, OperationType.PURCHASE, paidKop,
                "Покупка тарифа " + tariff.displayName()));
    }


    public static Subscription purchase(Client client, Tariff tariff, LocalDate start)
            throws SubscriptionException {
        return new Subscription(client, tariff, start);
    }


    public Client getClient() { return client; }


    public LocalDate getStartDate() { return startDate; }


    public LocalDate getEndDate() { return endDate; }


    public Tariff getTariff() { return tariff; }


    public long getPaidKop() { return paidKop; }


    public List<Operation> getHistory() {
        return Collections.unmodifiableList(new ArrayList<>(history));
    }


    public boolean isActiveOn(LocalDate date) {
        Objects.requireNonNull(date, "date");
        if (date.isBefore(startDate) || date.isAfter(endDate)) {
            return false;
        }
        return frozenUntil == null || date.isAfter(frozenUntil);
    }


    public void extend(int days, LocalDate when) throws SubscriptionException {
        if (days <= 0) {
            throw new SubscriptionException("Число дней продления должно быть > 0");
        }
        long cost = tariff.priceFor(when, days);
        endDate = endDate.plusDays(days);
        paidKop += cost;
        history.add(new Operation(when, OperationType.EXTENSION, cost,
                "Продление на " + days + " дн."));
    }


    public void freeze(int days, LocalDate when) throws SubscriptionException {
        if (days <= 0) {
            throw new SubscriptionException("Число дней заморозки должно быть > 0");
        }
        if (when.isAfter(endDate)) {
            throw new SubscriptionExpiredException(when);
        }
        frozenUntil = when.plusDays(days - 1L);
        endDate = endDate.plusDays(days);
        history.add(new Operation(when, OperationType.FREEZE, 0,
                "Заморозка на " + days + " дн., до " + frozenUntil));
    }


    public void use(LocalDate date) throws SubscriptionException {
        Objects.requireNonNull(date, "date");
        if (date.isBefore(startDate) || date.isAfter(endDate)) {
            throw new SubscriptionExpiredException(date);
        }
        if (frozenUntil != null && !date.isAfter(frozenUntil)) {
            throw new SubscriptionFrozenException(frozenUntil);
        }
        history.add(new Operation(date, OperationType.USAGE, 0, "Использование абонемента"));
    }


    public static long costOf(Tariff tariff, LocalDate date) {
        Objects.requireNonNull(tariff, "tariff");
        Objects.requireNonNull(date, "date");
        return tariff.priceFor(date, 1);
    }


    public void changeTariff(Tariff newTariff, LocalDate when) throws SubscriptionException {
        Objects.requireNonNull(newTariff, "newTariff");
        Objects.requireNonNull(when, "when");
        if (newTariff == Tariff.STUDENT && !client.isStudent()) {
            throw new SubscriptionException("Студенческий тариф доступен только студентам");
        }
        long remaining = ChronoUnit.DAYS.between(when, endDate) + 1;
        long oldDaily = paidKop / Math.max(1, ChronoUnit.DAYS.between(startDate, endDate) + 1);
        long unused = oldDaily * remaining;
        long newCost = newTariff.priceFor(when, (int) remaining);
        long delta = newCost - unused;
        this.tariff = newTariff;
        this.endDate = newTariff.endDate(when);
        this.paidKop += delta;
        history.add(new Operation(when, OperationType.TARIFF_CHANGE, Math.max(delta, 0),
                "Смена тарифа на " + newTariff.displayName() + ", доплата " + delta + " коп."));
    }


    public long refundUnused(LocalDate when) throws SubscriptionException {
        Objects.requireNonNull(when, "when");
        if (when.isAfter(endDate)) {
            throw new SubscriptionExpiredException(when);
        }
        long total = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        long left = ChronoUnit.DAYS.between(when, endDate) + 1;
        long refund = paidKop * left / total;
        endDate = when.minusDays(1);
        history.add(new Operation(when, OperationType.REFUND, refund,
                "Возврат за " + left + " дн."));
        return refund;
    }


    public List<Operation> report(LocalDate from, LocalDate to) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("from must be <= to");
        }
        return history.stream()
                .filter(op -> !op.date().isBefore(from) && !op.date().isAfter(to))
                .toList();
    }


    public SubscriptionStatus statusOn(LocalDate date) {
        if (frozenUntil != null && !date.isAfter(frozenUntil)) {
            return SubscriptionStatus.FROZEN;
        }
        if (date.isAfter(endDate)) {
            return SubscriptionStatus.EXPIRED;
        }
        return SubscriptionStatus.ACTIVE;
    }
}