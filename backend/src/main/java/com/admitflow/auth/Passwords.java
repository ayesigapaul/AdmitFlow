package com.admitflow.auth;

import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Checks a password at sign-in, for staff and applicants. */
@Component
public class Passwords {

    private final PasswordEncoder encoder;
    // checked when the login doesn't exist, so a wrong login takes as long as a wrong password
    private final String hashOfNothing;

    Passwords(PasswordEncoder encoder) {
        this.encoder = encoder;
        this.hashOfNothing = encoder.encode("no account has this password");
    }

    /** {@code hash} is empty when no account was found: same work, always false. */
    public boolean matches(String password, Optional<String> hash) {
        try {
            return encoder.matches(password, hash.orElse(hashOfNothing)) && hash.isPresent();
        } catch (IllegalArgumentException tooLongForBcrypt) {   // BCrypt refuses passwords over 72 bytes
            return false;
        }
    }
}
