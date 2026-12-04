package ru.sub.subscriptions;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.sub.subscriptions.exception.SubscriptionException;
import ru.sub.subscriptions.exception.SubscriptionExpiredException;
import ru.sub.subscriptions.exception.SubscriptionFrozenException;
import ru.sub.subscriptions.model.*;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SubscriptionTest {

    private static final LocalDate TODAY = LocalDate.of(2025, 3, 1);

    private Client student;
    private Client regular;

    @BeforeEach
    void setUp() {
        student = new Client("Иван Студентов", "+79000000001", true);
        regular = new Client("Пётр Обычный", "+79000000002", false);
    }

    // 1. Покупка и стоимость
    @Test
    void purchaseSetsPaidAndDates() throws SubscriptionException {
        Subscription s = Subscription.purchase(regular, Tariff.MONTHLY, TODAY);
        assertEquals(Tariff.MONTHLY, s.getTariff());
        assertEquals(TODAY, s.getStartDate());
        assertEquals(TODAY.plusDays(29), s.getEndDate());
        assertEquals(Tariff.MONTHLY.priceFor(TODAY, 1), s.getPaidKop());
        assertEquals(1, s.getHistory().size());
    }

    // 2. Студенческий тариф недоступен не-студенту
    @Test
    void studentTariffRejectedForNonStudent() {
        assertThrows(SubscriptionException.class,
                () -> Subscription.purchase(regular, Tariff.STUDENT, TODAY));
    }

    // 3. Студенческий тариф дешевле месячного
    @Test
    void studentTariffCheaperThanMonthly() throws SubscriptionException {
        Subscription s = Subscription.purchase(student, Tariff.STUDENT, TODAY);
        assertTrue(s.getPaidKop() < Tariff.MONTHLY.priceFor(TODAY, 1));
    }

    // 4. isActiveOn — границы
    @Test
    void isActiveOnBoundaries() throws SubscriptionException {
        Subscription s = Subscription.purchase(regular, Tariff.MONTHLY, TODAY);
        assertFalse(s.isActiveOn(TODAY.minusDays(1)));
        assertTrue(s.isActiveOn(TODAY));
        assertTrue(s.isActiveOn(s.getEndDate()));
        assertFalse(s.isActiveOn(s.getEndDate().plusDays(1)));
    }

    // 5. Продление сдвигает дату окончания
    @Test
    void extendMovesEndDate() throws SubscriptionException {
        Subscription s = Subscription.purchase(regular, Tariff.MONTHLY, TODAY);
        LocalDate oldEnd = s.getEndDate();
        s.extend(10, TODAY);
        assertEquals(oldEnd.plusDays(10), s.getEndDate());
    }

    // 6. Продление на неположительное число дней — исключение
    @Test
    void extendRejectsNonPositive() throws SubscriptionException {
        Subscription s = Subscription.purchase(regular, Tariff.MONTHLY, TODAY);
        assertThrows(SubscriptionException.class, () -> s.extend(0, TODAY));
        assertThrows(SubscriptionException.class, () -> s.extend(-5, TODAY));
    }

    // 7. Заморозка сдвигает окончание и блокирует использование
    @Test
    void freezeShiftsEndAndBlocksUse() throws SubscriptionException {
        Subscription s = Subscription.purchase(regular, Tariff.MONTHLY, TODAY);
        LocalDate oldEnd = s.getEndDate();
        s.freeze(7, TODAY);
        assertEquals(oldEnd.plusDays(7), s.getEndDate());
        assertThrows(SubscriptionFrozenException.class, () -> s.use(TODAY.plusDays(1)));
        assertEquals(SubscriptionStatus.FROZEN, s.statusOn(TODAY.plusDays(1)));
    }

    // 8. После заморозки абонемент снова активен
    @Test
    void activeAfterFreezeEnds() throws SubscriptionException {
        Subscription s = Subscription.purchase(regular, Tariff.MONTHLY, TODAY);
        s.freeze(7, TODAY);
        LocalDate afterFreeze = TODAY.plusDays(7);
        assertTrue(s.isActiveOn(afterFreeze));
        assertDoesNotThrow(() -> s.use(afterFreeze));
    }

    // 9. Использование просроченного абонемента — исключение
    @Test
    void useExpiredThrows() throws SubscriptionException {
        Subscription s = Subscription.purchase(regular, Tariff.ONE_TIME, TODAY.minusDays(5));
        assertThrows(SubscriptionExpiredException.class, () -> s.use(TODAY));
    }

    // 10. Заморозка просроченного абонемента — исключение
    @Test
    void freezeExpiredThrows() throws SubscriptionException {
        Subscription s = Subscription.purchase(regular, Tariff.ONE_TIME, TODAY.minusDays(5));
        assertThrows(SubscriptionExpiredException.class, () -> s.freeze(3, TODAY));
    }

    // 11. Возврат неиспользованной части
    @Test
    void refundReturnsProportionalPart() throws SubscriptionException {
        Subscription s = Subscription.purchase(regular, Tariff.MONTHLY, TODAY);
        long initialPaid = s.getPaidKop();
        long refund = s.refundUnused(TODAY.plusDays(15));
        assertEquals(initialPaid / 2, refund, 1);
    }

    // 12. Возврат после истечения — исключение
    @Test
    void refundAfterExpiryThrows() throws SubscriptionException {
        Subscription s = Subscription.purchase(regular, Tariff.ONE_TIME, TODAY.minusDays(5));
        assertThrows(SubscriptionExpiredException.class, () -> s.refundUnused(TODAY));
    }

    // 13. Смена тарифа и проверка доступности
    @Test
    void changeTariffUpdatesTariffAndRejectsStudent() throws SubscriptionException {
        Subscription s = Subscription.purchase(regular, Tariff.MONTHLY, TODAY);
        s.changeTariff(Tariff.YEARLY, TODAY);
        assertEquals(Tariff.YEARLY, s.getTariff());
        assertThrows(SubscriptionException.class, () -> s.changeTariff(Tariff.STUDENT, TODAY));
    }

    // 14. Контракт equals/hashCode клиента
    @Test
    void clientEqualsHashCodeContract() {
        Client a = new Client("A", "+79990000000", true);
        Client b = new Client("B", "+79990000000", false);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertEquals(a, a);
        assertNotEquals(a, null);
        assertNotEquals(a, new Client("A", "+79990000001", true));
    }

    // 15. Отчёт по клиенту фильтрует по датам
    @Test
    void reportFiltersByDate() throws SubscriptionException {
        Subscription s = Subscription.purchase(regular, Tariff.MONTHLY, TODAY);
        s.extend(5, TODAY.plusDays(1));
        List<Operation> ops = s.report(TODAY.plusDays(1), TODAY.plusDays(2));
        assertEquals(1, ops.size());
        assertEquals(OperationType.EXTENSION, ops.get(0).type());
    }

    // 16. История операций не утекает наружу
    @Test
    void historyIsDefensiveCopy() throws SubscriptionException {
        Subscription s = Subscription.purchase(regular, Tariff.MONTHLY, TODAY);
        List<Operation> hist = s.getHistory();
        assertThrows(UnsupportedOperationException.class,
                () -> hist.add(new Operation(TODAY, OperationType.USAGE, 0, "hack")));
    }
}