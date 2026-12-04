package ru.sub.subscriptions;

import ru.sub.subscriptions.exception.SubscriptionException;
import ru.sub.subscriptions.exception.SubscriptionExpiredException;
import ru.sub.subscriptions.exception.SubscriptionFrozenException;
import ru.sub.subscriptions.model.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;


public final class Main {

    private static final LocalDate TODAY = LocalDate.of(2025, 3, 1);

    private Main() {}


    public static void main(String[] args) {
        System.out.println("Демонстрация: Тарифы и абонементы");
        System.out.println("Сегодня: " + TODAY);
        System.out.println();

        List<Subscription> subscriptions = buildSubscriptions();
        System.out.println("Создано абонементов: " + subscriptions.size());
        System.out.println();

        demonstrateActivation(subscriptions);
        demonstrateExtension(subscriptions);
        demonstrateFreeze(subscriptions);
        demonstrateTariffChange(subscriptions);
        demonstrateRefund(subscriptions);
        demonstrateExceptions(subscriptions);
        demonstrateReport(subscriptions);
    }

    private static List<Subscription> buildSubscriptions() {
        List<Subscription> list = new ArrayList<>();
        Tariff[] tariffs = Tariff.values();
        try {
            for (int i = 0; i < 30; i++) {
                Client client = new Client("Клиент " + i,
                        "+7900" + String.format("%07d", i),
                        i % 3 == 0);
                Tariff t = tariffs[i % tariffs.length];

                if (t == Tariff.STUDENT && !client.isStudent()) {
                    t = Tariff.MONTHLY;
                }
                list.add(Subscription.purchase(client, t, TODAY.minusDays(i % 10)));
            }
        } catch (SubscriptionException e) {
            System.err.println("Ошибка при создании: " + e.getMessage());
        }
        return list;
    }

    private static void demonstrateActivation(List<Subscription> subs) {
        System.out.println("Действие абонемента на заданную дату");
        Subscription s = subs.get(0);
        System.out.printf("%s: на %s активен = %s, статус = %s%n",
                s.getClient().getFullName(), TODAY, s.isActiveOn(TODAY), s.statusOn(TODAY));
        System.out.println();
    }

    private static void demonstrateExtension(List<Subscription> subs) {
        System.out.println("Продление");
        Subscription s = subs.get(1);
        try {
            LocalDate before = s.getEndDate();
            s.extend(10, TODAY);
            System.out.printf("%s: окончание %s -> %s, оплачено %d коп.%n",
                    s.getClient().getFullName(), before, s.getEndDate(), s.getPaidKop());
        } catch (SubscriptionException e) {
            System.err.println("Ошибка продления: " + e.getMessage());
        }
        System.out.println();
    }

    private static void demonstrateFreeze(List<Subscription> subs) {
        System.out.println("Заморозка");
        Subscription s = subs.get(2);
        try {
            LocalDate before = s.getEndDate();
            s.freeze(7, TODAY);
            System.out.printf("%s: окончание %s -> %s, статус на завтра = %s%n",
                    s.getClient().getFullName(), before, s.getEndDate(),
                    s.statusOn(TODAY.plusDays(1)));
        } catch (SubscriptionException e) {
            System.err.println("Ошибка заморозки: " + e.getMessage());
        }
        System.out.println();
    }

    private static void demonstrateTariffChange(List<Subscription> subs) {
        System.out.println("Смена тарифа");
        Subscription s = subs.get(3);
        try {
            s.changeTariff(Tariff.YEARLY, TODAY);
            System.out.printf("%s: новый тариф %s, окончание %s, оплачено %d коп.%n",
                    s.getClient().getFullName(), s.getTariff().displayName(),
                    s.getEndDate(), s.getPaidKop());
        } catch (SubscriptionException e) {
            System.err.println("Ошибка смены тарифа: " + e.getMessage());
        }
        System.out.println();
    }

    private static void demonstrateRefund(List<Subscription> subs) {
        System.out.println("Возврат неиспользованной части");
        Subscription s = subs.get(4);
        try {
            long refund = s.refundUnused(TODAY);
            System.out.printf("%s: возврат %d коп., окончание %s%n",
                    s.getClient().getFullName(), refund, s.getEndDate());
        } catch (SubscriptionException e) {
            System.err.println("Ошибка возврата: " + e.getMessage());
        }
        System.out.println();
    }

    private static void demonstrateExceptions(List<Subscription> subs) {
        System.out.println("Обработка исключений");
        Subscription s = subs.get(5);
        try {
            s.freeze(5, TODAY);
            s.use(TODAY.plusDays(1));
        } catch (SubscriptionFrozenException e) {
            System.out.println("Поймано SubscriptionFrozenException: " + e.getMessage());
        } catch (SubscriptionExpiredException e) {
            System.out.println("Поймано SubscriptionExpiredException: " + e.getMessage());
        } catch (SubscriptionException e) {
            System.out.println("Поймано SubscriptionException: " + e.getMessage());
        }

        Subscription expired = null;
        try {
            Client c = new Client("Просроченный Клиент", "+70000000000", false);
            expired = Subscription.purchase(c, Tariff.ONE_TIME, TODAY.minusDays(5));
            expired.use(TODAY);
        } catch (SubscriptionExpiredException e) {
            System.out.println("Поймано SubscriptionExpiredException: " + e.getMessage());
        } catch (SubscriptionException e) {
            System.out.println("Поймано SubscriptionException: " + e.getMessage());
        }
        System.out.println();
    }

    private static void demonstrateReport(List<Subscription> subs) {
        System.out.println("Отчёт по клиенту за период");
        Subscription s = subs.get(6);
        for (Operation op : s.report(TODAY.minusDays(30), TODAY.plusDays(30))) {
            System.out.printf("  %s %s %d коп. — %s%n",
                    op.date(), op.type(), op.amountKop(), op.description());
        }
        System.out.println();
        System.out.println("Всего абонементов в модели: " + subs.size());
    }
}