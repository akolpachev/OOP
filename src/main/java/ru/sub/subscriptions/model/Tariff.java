package ru.sub.subscriptions.model;

import java.time.LocalDate;


public enum Tariff {


    ONE_TIME("Разовый") {
        @Override
        public long priceFor(LocalDate start, int days) {
            return BASE_ONE_TIME_PRICE;
        }

        @Override
        public LocalDate endDate(LocalDate start) {
            return start;
        }
    },


    MONTHLY("Месячный") {
        @Override
        public long priceFor(LocalDate start, int days) {
            return BASE_MONTHLY_PRICE;
        }

        @Override
        public LocalDate endDate(LocalDate start) {
            return start.plusDays(29);
        }
    },


    YEARLY("Годовой") {
        @Override
        public long priceFor(LocalDate start, int days) {
            return BASE_YEARLY_PRICE;
        }

        @Override
        public LocalDate endDate(LocalDate start) {
            return start.plusDays(364);
        }
    },


    STUDENT("Студенческий") {
        @Override
        public long priceFor(LocalDate start, int days) {
            return BASE_MONTHLY_PRICE / 2;
        }

        @Override
        public LocalDate endDate(LocalDate start) {
            return start.plusDays(29);
        }
    };


    protected static final long BASE_ONE_TIME_PRICE = 50_000L;   // 500.00 руб.

    protected static final long BASE_MONTHLY_PRICE = 300_000L;   // 3000.00 руб.

    protected static final long BASE_YEARLY_PRICE = 2_500_000L;  // 25000.00 руб.

    private final String displayName;

    Tariff(String displayName) {
        this.displayName = displayName;
    }


    public String displayName() {
        return displayName;
    }


    public abstract long priceFor(LocalDate start, int days);


    public abstract LocalDate endDate(LocalDate start);
}