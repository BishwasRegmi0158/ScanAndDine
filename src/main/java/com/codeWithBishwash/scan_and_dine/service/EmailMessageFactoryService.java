package com.codeWithBishwash.scan_and_dine.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class EmailMessageFactoryService {

    @Value("${app.frontend-url}")
    private String frontendUrl;

    public EmailMessage inviteMessage(String rawToken) {
        String link = frontendUrl + "/accept-invite?token=" + rawToken;
        String body = "Click the link below to set up your account:\n\n" + link
                + "\n\nThis link expires in " + describe(TokenPolicy.INVITE_TTL) + ".";
        return new EmailMessage("You've been invited to join ScanAndDine", body);
    }

    public EmailMessage passwordResetMessage(String rawToken) {
        String link = frontendUrl + "/reset-password?token=" + rawToken;
        String body = "Click the link below to reset your password:\n\n" + link
                + "\n\nThis link expires in " + describe(TokenPolicy.PASSWORD_RESET_TTL)
                + ". If you didn't request this, ignore this email.";
        return new EmailMessage("Reset your ScanAndDine password", body);
    }

    private String describe(Duration d) {
        if (d.toDays() >= 1) return d.toDays() + " day" + (d.toDays() > 1 ? "s" : "");
        return d.toHours() + " hour" + (d.toHours() > 1 ? "s" : "");
    }

    public record EmailMessage(String subject, String body) {}
}