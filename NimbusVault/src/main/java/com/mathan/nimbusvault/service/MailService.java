
package com.mathan.nimbusvault.service;

import java.util.UUID;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MailService {

    private final JavaMailSender mailSender;

    @Value("${app.frontend-url:http://localhost:5173}")
    private String appFrontendUrl;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    // Password reset email link
    public void sendPasswordResetLink(String email, String token) {

        String resetLink =
                appFrontendUrl + "/reset-password?token=" + token;

        SimpleMailMessage message = new SimpleMailMessage();

        message.setTo(email);
        message.setSubject("NimbusVault - Password Reset Request");

        message.setText(
                "Hello,\n\n" +
                "We received a request to reset your NimbusVault password.\n\n" +
                "Click the link below to verify your email and continue:\n\n" +
                resetLink + "\n\n" +
                "This link is valid for 15 minutes.\n\n" +
                "If you did not request this, please ignore this email.\n\n" +
                "Regards,\nNimbusVault Team"
        );

        mailSender.send(message);
    }

    // Email verification link for registration
    public void sendEmailVerification(String email, String token) {

        String verificationLink =
                baseUrl + "/api/v1/auth/verify-email?token=" + token;

        SimpleMailMessage message = new SimpleMailMessage();

        message.setTo(email);
        message.setSubject("NimbusVault - Verify Your Email");

        message.setText(
                "Hello,\n\n" +
                "Please verify your email by clicking the link below:\n\n" +
                verificationLink + "\n\n" +
                "This link is valid for 15 minutes.\n\n" +
                "Regards,\nNimbusVault Team"
        );

        mailSender.send(message);
    }

    // Google account linking OTP email
    public void sendGoogleLinkOtp(String email, String otp) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setTo(email);
        message.setSubject("NimbusVault - Google Account Linking OTP");

        message.setText(
                "Hello,\n\n" +
                "We received a request to link your Google account " +
                "with your NimbusVault account.\n\n" +
                "Your verification OTP is: " + otp + "\n\n" +
                "This OTP is valid for 5 minutes.\n\n" +
                "If you did not request this, please ignore this email.\n\n" +
                "Regards,\nNimbusVault Team"
        );

        mailSender.send(message);
    }

    // File sharing notification email with HTML buttons
    public void sendFileShareNotification(
            String receiverEmail,
            String ownerName,
            String fileName,
            String permission,
            UUID shareId) {

        if (!"VIEW".equals(permission)
                && !"DOWNLOAD".equals(permission)) {
            throw new IllegalArgumentException(
                    "Permission must be VIEW or DOWNLOAD");
        }

        String frontendUrl =
                appFrontendUrl + "/user/shared-with-me";

        String viewLink =
                frontendUrl + "?shareId=" + shareId + "&action=view";

        String downloadLink =
                frontendUrl + "?shareId=" + shareId + "&action=download";

        String safeOwnerName = escapeHtml(ownerName);
        String safeFileName = escapeHtml(fileName);

        StringBuilder buttons = new StringBuilder();

        // VIEW permission: show only View button
        buttons.append(
                "<a href=\"" + viewLink + "\" " +
                "style=\"display:inline-block;" +
                "background-color:#2563eb;" +
                "color:#ffffff;" +
                "padding:12px 25px;" +
                "margin:8px;" +
                "border-radius:6px;" +
                "text-decoration:none;" +
                "font-weight:bold;\">" +
                "VIEW FILE</a>"
        );

        // DOWNLOAD permission: show both View and Download buttons
        if ("DOWNLOAD".equals(permission)) {

            buttons.append(
                    "<a href=\"" + downloadLink + "\" " +
                    "style=\"display:inline-block;" +
                    "background-color:#16a34a;" +
                    "color:#ffffff;" +
                    "padding:12px 25px;" +
                    "margin:8px;" +
                    "border-radius:6px;" +
                    "text-decoration:none;" +
                    "font-weight:bold;\">" +
                    "DOWNLOAD FILE</a>"
            );
        }

        String htmlBody =
                "<!DOCTYPE html>" +
                "<html>" +
                "<body style=\"margin:0;padding:25px;" +
                "font-family:Arial,sans-serif;" +
                "background-color:#f4f6f9;\">" +

                "<div style=\"max-width:600px;margin:auto;" +
                "background-color:#ffffff;padding:30px;" +
                "border-radius:10px;\">" +

                "<h2 style=\"color:#2563eb;\">" +
                "NimbusVault</h2>" +

                "<h3>A File Has Been Shared With You</h3>" +

                "<p>Hello,</p>" +

                "<p><strong>" + safeOwnerName +
                "</strong> has shared a file with you on NimbusVault.</p>" +

                "<p><strong>File Name:</strong> " +
                safeFileName + "</p>" +

                "<p><strong>Permission:</strong> " +
                permission + "</p>" +

                "<div style=\"margin-top:25px;margin-bottom:25px;\">" +
                buttons +
                "</div>" +

                "<p style=\"color:#666666;font-size:13px;\">" +
                "Sign in to your NimbusVault account to access this file. " +
                "You must use the account to which this file was shared." +
                "</p>" +

                "<hr style=\"border:none;border-top:1px solid #eeeeee;\">" +

                "<p style=\"color:#777777;font-size:13px;\">" +
                "Regards,<br>NimbusVault Team</p>" +

                "</div>" +
                "</body>" +
                "</html>";

        String plainText =
                "Hello,\n\n" +
                ownerName + " has shared a file with you on NimbusVault.\n\n" +
                "File Name: " + fileName + "\n" +
                "Permission: " + permission + "\n\n" +
                "View File:\n" + viewLink + "\n\n" +
                ("DOWNLOAD".equals(permission)
                        ? "Download File:\n" + downloadLink + "\n\n"
                        : "") +
                "Log in to your NimbusVault account to access this file.\n\n" +
                "Regards,\nNimbusVault Team";

        try {

            MimeMessage mimeMessage = mailSender.createMimeMessage();

            MimeMessageHelper helper = new MimeMessageHelper(
                    mimeMessage,
                    true,
                    "UTF-8"
            );

            helper.setTo(receiverEmail);
            helper.setSubject(
                    "NimbusVault - A File Has Been Shared With You"
            );

            helper.setText(plainText, htmlBody);

            mailSender.send(mimeMessage);

        } catch (MessagingException e) {

            throw new IllegalStateException(
                    "Unable to send file sharing notification email", e
            );
        }
    }

    // Escape user-provided text before inserting it into HTML
    private String escapeHtml(String value) {

        if (value == null) {
            return "";
        }

        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    // Password reset OTP email
    public void sendPasswordResetOtp(String email, String otp) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setTo(email);
        message.setSubject("NimbusVault - Password Reset OTP");

        message.setText(
                "Hello,\n\n" +
                "Your NimbusVault password reset OTP is: " + otp + "\n\n" +
                "This OTP is valid for 5 minutes.\n\n" +
                "If you did not request this, please ignore this email.\n\n" +
                "Regards,\nNimbusVault Team"
        );

        mailSender.send(message);
    }

    // Password reset success confirmation email
    public void sendPasswordResetSuccess(String email) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setTo(email);
        message.setSubject(
                "NimbusVault - Password Changed Successfully"
        );

        message.setText(
                "Hello,\n\n" +
                "Your NimbusVault password has been changed successfully.\n\n" +
                "If you did not make this change, please contact our support team immediately.\n\n" +
                "Regards,\nNimbusVault Team"
        );

        mailSender.send(message);
    }
}
