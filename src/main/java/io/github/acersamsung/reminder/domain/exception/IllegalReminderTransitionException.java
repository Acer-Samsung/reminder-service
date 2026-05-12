package io.github.acersamsung.reminder.domain.exception;

public class IllegalReminderTransitionException extends RuntimeException {
    public IllegalReminderTransitionException(String message) {
        super(message);
    }
}