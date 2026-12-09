package com.fluxa.service;

import com.fluxa.model.User;
import com.fluxa.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class UserService {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    public static final int MIN_PASSWORD = 8;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public static String normaliseEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    public User findByEmail(String email) {
        return userRepository.findByEmail(normaliseEmail(email))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    @Transactional
    public User register(String fullName, String email, String password, String companyName) {
        String cleanEmail = normaliseEmail(email);
        if (fullName == null || fullName.isBlank()) throw new IllegalArgumentException("Enter your name.");
        if (fullName.trim().length() > 120) throw new IllegalArgumentException("Your name is too long.");
        if (cleanEmail.length() > 120 || !EMAIL.matcher(cleanEmail).matches()) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        checkPassword(password);
        if (userRepository.existsByEmail(cleanEmail)) {
            throw new IllegalArgumentException("That email is already registered. Sign in instead.");
        }
        User user = new User();
        user.setFullName(fullName.trim());
        user.setEmail(cleanEmail);
        user.setPasswordHash(passwordEncoder.encode(password));
        String clinic = WorkspaceService.optionalText(companyName, 120);
        user.setCompanyName(clinic == null ? "" : clinic);
        user.setPlan("CLINIC");
        return userRepository.save(user);
    }

    @Transactional
    public User updateProfile(User user, String fullName, String companyName) {
        user.setFullName(WorkspaceService.requireText(fullName, "Your name", 120));
        String clinic = WorkspaceService.optionalText(companyName, 120);
        user.setCompanyName(clinic == null ? "" : clinic);
        return userRepository.save(user);
    }

    @Transactional
    public void changePassword(User user, String current, String next, String confirm) {
        if (user.isDemo()) {
            throw new IllegalArgumentException("The demo account's password can't be changed. Register your own clinic to set one.");
        }
        if (current == null || !passwordEncoder.matches(current, user.getPasswordHash())) {
            throw new IllegalArgumentException("Your current password is not correct.");
        }
        checkPassword(next);
        if (!next.equals(confirm)) throw new IllegalArgumentException("The new passwords don't match.");
        user.setPasswordHash(passwordEncoder.encode(next));
        userRepository.save(user);
    }

    private static void checkPassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD) {
            throw new IllegalArgumentException("Use a password of at least " + MIN_PASSWORD + " characters.");
        }
        if (password.length() > 72) {
            throw new IllegalArgumentException("Use a password of 72 characters or fewer.");
        }
    }
}
