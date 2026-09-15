package com.codeWithBishwash.scan_and_dine.service.notification;

import com.codeWithBishwash.scan_and_dine.service.auth.TokenPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class EmailMessageFactoryService {

    @Value("${app.frontend-url}")
    private String frontendUrl;

    private final TokenPolicy tokenPolicy;

    public EmailMessage inviteMessage(String rawToken) {
        String link = frontendUrl + "/accept-invite?token=" + rawToken;
        String body = "Click the link below to set up your account:\n\n" + link
                + "\n\nThis link expires in " + describe(tokenPolicy.getInviteTtl()) + ".";
        return new EmailMessage("You've been invited to join ScanAndDine", body);
    }

    public EmailMessage passwordResetMessage(String rawToken) {
        String link = frontendUrl + "/reset-password?token=" + rawToken;
        String body = "Click the link below to reset your password:\n\n" + link
                + "\n\nThis link expires in " + describe(tokenPolicy.getPasswordResetTtl())
                + ". If you didn't request this, ignore this email.";
        return new EmailMessage("Reset your ScanAndDine password", body);
    }

    private String describe(Duration d) {
        if (d.toDays() >= 1) return d.toDays() + " day" + (d.toDays() > 1 ? "s" : "");
        return d.toHours() + " hour" + (d.toHours() > 1 ? "s" : "");
    }

    public EmailMessage staffDeactivatedMessage(String staffName) {
        String body = "Hi " + staffName + ",\n\nYour staff account has been deactivated. "
                + "Please contact your restaurant owner or manager if you believe this is a mistake.";
        return new EmailMessage("Your ScanAndDine account has been deactivated", body);
    }

    public EmailMessage staffReactivatedMessage(String staffName) {
        String body = "Hi " + staffName + ",\n\nYour staff account has been reactivated. "
                + "You can now log in as usual.";
        return new EmailMessage("Your ScanAndDine account has been reactivated", body);
    }

    public record EmailMessage(String subject, String body) {
    }
    public EmailMessage invoiceMessage(String restaurantName, String invoiceNumber) {
        String body = "Dear " + restaurantName + ",\n\nPlease find attached invoice " + invoiceNumber
                + ".\n\nThank you for using ScanAndDine.";
        return new EmailMessage("Invoice " + invoiceNumber + " — ScanAndDine", body);
    }
}