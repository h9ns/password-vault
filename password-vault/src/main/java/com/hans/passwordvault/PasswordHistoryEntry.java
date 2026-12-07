package com.hans.passwordvault;

import java.time.Instant;

/**
 * An earlier password of a login and when it was replaced.
 *
 * @param password  the old password
 * @param changedAt when it was replaced by a new one
 */
public record PasswordHistoryEntry(String password, Instant changedAt) {

    /**
     * Returns the date only. The password is left out so it never ends up in a log.
     *
     * @return text such as {@code changed 2026-12-06T21:40:00Z}
     */
    @Override
    public String toString() {
        return "changed " + changedAt;
    }
}
