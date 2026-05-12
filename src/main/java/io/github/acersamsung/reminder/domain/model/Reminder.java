package io.github.acersamsung.reminder.domain.model;

import io.github.acersamsung.reminder.domain.exception.IllegalReminderTransitionException;

import java.time.Instant;
import java.util.Objects;

public final class Reminder {

    public static final int MAX_ATTEMPTS = 3;

    private final ReminderId id;
    private final UserId userId;
    private final Instant fireAt;
    private final String message;
    private final IdempotencyKey idempotencyKey;
    private final Instant createdAt;
    private final ReminderStatus status;
    private final int attemptCount;

    private Reminder(ReminderId id,
                     UserId userId,
                     Instant fireAt,
                     String message,
                     IdempotencyKey idempotencyKey,
                     Instant createdAt,
                     ReminderStatus status,
                     int attemptCount) {
        this.id = Objects.requireNonNull(id, "id");
        this.userId = Objects.requireNonNull(userId, "userId");
        this.fireAt = Objects.requireNonNull(fireAt, "fireAt");
        this.message = Objects.requireNonNull(message, "message");
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.status = Objects.requireNonNull(status, "status");
        if (message.isBlank()) {
            throw new IllegalArgumentException("message cannot be blank");
        }
        if (attemptCount < 0) {
            throw new IllegalArgumentException("attemptCount cannot be negative");
        }
        this.attemptCount = attemptCount;
    }

    /** Factory for newly scheduled reminders. Validates business rules. */
    public static Reminder schedule(ReminderId id,
                                    UserId userId,
                                    Instant fireAt,
                                    String message,
                                    IdempotencyKey idempotencyKey,
                                    Instant now) {
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(fireAt, "fireAt");
        if (fireAt.isBefore(now)) {
            throw new IllegalArgumentException("Cannot schedule a reminder in the past");
        }
        return new Reminder(id, userId, fireAt, message, idempotencyKey,
                now, ReminderStatus.SCHEDULED, 0);
    }

    /** Factory for rehydrating from persistence. Trusts the stored state. */
    public static Reminder rehydrate(ReminderId id,
                                     UserId userId,
                                     Instant fireAt,
                                     String message,
                                     IdempotencyKey idempotencyKey,
                                     Instant createdAt,
                                     ReminderStatus status,
                                     int attemptCount) {
        return new Reminder(id, userId, fireAt, message, idempotencyKey,
                createdAt, status, attemptCount);
    }

    // ---- Behavior: every state change returns a new Reminder ----

    public Reminder cancel() {
        requireStatus(ReminderStatus.SCHEDULED, "cancel");
        return withStatus(ReminderStatus.CANCELLED);
    }

    public Reminder recordAttempt() {
        requireStatus(ReminderStatus.SCHEDULED, "recordAttempt");
        return new Reminder(id, userId, fireAt, message, idempotencyKey,
                createdAt, status, attemptCount + 1);
    }

    public Reminder markSent() {
        requireStatus(ReminderStatus.SCHEDULED, "markSent");
        return withStatus(ReminderStatus.SENT);
    }

    public Reminder markFailed() {
        requireStatus(ReminderStatus.SCHEDULED, "markFailed");
        if (canRetry()) {
            throw new IllegalReminderTransitionException(
                    "Cannot mark failed while retries remain (" +
                            attemptCount + " of " + MAX_ATTEMPTS + " attempts used)");
        }
        return withStatus(ReminderStatus.FAILED);
    }

    // ---- Queries: pure functions ----

    public boolean isDue(Instant now) {
        return status == ReminderStatus.SCHEDULED && !fireAt.isAfter(now);
    }

    public boolean canRetry() {
        return attemptCount < MAX_ATTEMPTS;
    }

    // ---- Helpers ----

    private void requireStatus(ReminderStatus required, String action) {
        if (status != required) {
            throw new IllegalReminderTransitionException(
                    "Cannot " + action + ": reminder is " + status + ", expected " + required);
        }
    }

    private Reminder withStatus(ReminderStatus newStatus) {
        return new Reminder(id, userId, fireAt, message, idempotencyKey,
                createdAt, newStatus, attemptCount);
    }

    // ---- Getters ----

    public ReminderId id() { return id; }
    public UserId userId() { return userId; }
    public Instant fireAt() { return fireAt; }
    public String message() { return message; }
    public IdempotencyKey idempotencyKey() { return idempotencyKey; }
    public Instant createdAt() { return createdAt; }
    public ReminderStatus status() { return status; }
    public int attemptCount() { return attemptCount; }

    // ---- Identity-based equality ----

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Reminder other)) return false;
        return id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Reminder[id=" + id + ", status=" + status +
                ", attemptCount=" + attemptCount + "]";
    }
}