// src/main/java/io/github/user/reminder/domain/model/IdempotencyKey.java
package io.github.acersamsung.reminder.domain.model;

import java.util.Objects;

public record IdempotencyKey(String value) {
    public IdempotencyKey {
        Objects.requireNonNull(value, "IdempotencyKey value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("IdempotencyKey cannot be blank");
        }
    }
}