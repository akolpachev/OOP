package ru.sub.subscriptions.model;

import java.util.Objects;


public final class Client {

    private final String fullName;
    private final String phone;
    private final boolean student;


    public Client(String fullName, String phone, boolean student) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("fullName must not be blank");
        }
        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException("phone must not be blank");
        }
        this.fullName = fullName;
        this.phone = phone;
        this.student = student;
    }


    public String getFullName() { return fullName; }


    public String getPhone() { return phone; }


    public boolean isStudent() { return student; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Client client)) return false;
        return phone.equals(client.phone);
    }

    @Override
    public int hashCode() {
        return phone.hashCode();
    }

    @Override
    public String toString() {
        return "Client{" + fullName + ", " + phone + (student ? ", студент" : "") + "}";
    }
}