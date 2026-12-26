package com.mediconnect.auth.service;

import com.mediconnect.user.entity.AccountStatus;
import com.mediconnect.user.repository.UserRepository;
import jakarta.validation.constraints.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

@Service
public class PasswordRecovery {
    public record Forgot(@NotBlank @Email @Size(max=254) String email) {}
    public record Reset(@NotBlank @Size(max=100) String token,
                        @NotBlank @Size(min=12,max=72) String newPassword) {
        @Override public String toString() { return "Reset[redacted]"; }
    }

    private final UserRepository users;
    private final JdbcTemplate db;
    private final PasswordEncoder passwords;
    private final ObjectProvider<MailSender> mail;
    private final String resetUrl;
    private final String from;
    private final SecureRandom random = new SecureRandom();

    public PasswordRecovery(UserRepository users, JdbcTemplate db, PasswordEncoder passwords,
                            ObjectProvider<MailSender> mail, @Value("${RESET_URL:}") String resetUrl,
                            @Value("${RESET_FROM:}") String from) {
        this.users = users;
        this.db = db;
        this.passwords = passwords;
        this.mail = mail;
        this.resetUrl = resetUrl;
        this.from = from;
    }

    private String digest(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    @Transactional
    public void request(String email) {
        var sender = mail.getIfAvailable();
        if (sender == null || !resetUrl.startsWith("https://") || from.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }
        users.findByEmailIgnoreCaseAndAccountStatus(email, AccountStatus.ACTIVE).ifPresent(user -> {
            byte[] bytes = new byte[32];
            random.nextBytes(bytes);
            var token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            db.update("""
                    UPDATE users SET reset_digest=?, reset_expires_at=now()+interval '15 minutes'
                    WHERE id=?
                    """, digest(token), user.getId());
            var message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(user.getEmail());
            message.setSubject("Reset your MediConnect password");
            message.setText("This link expires in 15 minutes. " + resetUrl + "#token=" + token);
            sender.send(message);
        });
    }

    @Transactional
    public void reset(Reset body) {
        if (body.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) throw new IllegalArgumentException();
        // Consume the token and invalidate existing logins in one conditional update.
        int changed = db.update("""
                UPDATE users SET password_hash=?, reset_digest=NULL, reset_expires_at=NULL,
                                 token_version=token_version+1, updated_at=now()
                WHERE reset_digest=? AND reset_expires_at>now() AND account_status='ACTIVE'
                """, passwords.encode(body.newPassword()), digest(body.token()));
        if (changed != 1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }
}
