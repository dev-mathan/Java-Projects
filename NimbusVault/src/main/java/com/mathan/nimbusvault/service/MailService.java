
package com.mathan.nimbusvault.service;

import java.util.UUID;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MailService {

    private final JavaMailSender mailSender;


 // Password reset email link
 public void sendPasswordResetLink(String email, String token) {

	 String resetLink =
		        "http://localhost:5173/reset-password?token=" + token;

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
                "http://localhost:8080/api/v1/auth/verify-email?token=" + token;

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

    // File sharing notification email
 // File sharing notification email
    public void sendFileShareNotification(
            String receiverEmail,
            String ownerName,
            String fileName,
            String permission,
            UUID shareId) {

        String frontendUrl = "http://localhost:5173/user/shared-with-me";

        String viewLink = frontendUrl + "?shareId=" + shareId + "&action=view";
        String downloadLink = frontendUrl + "?shareId=" + shareId + "&action=download";

        SimpleMailMessage message = new SimpleMailMessage();

        message.setTo(receiverEmail);
        message.setSubject("NimbusVault - A File Has Been Shared With You");

        String emailBody =
                "Hello,\n\n" +
                ownerName + " has shared a file with you on NimbusVault.\n\n" +
                "File Name: " + fileName + "\n" +
                "Permission: " + permission + "\n\n";

        if ("VIEW".equals(permission)) {
            emailBody += "View File:\n" + viewLink + "\n\n";
        } else if ("DOWNLOAD".equals(permission)) {
            emailBody += "Download File:\n" + downloadLink + "\n\n";
        }

        emailBody +=
                "Log in to your NimbusVault account to access this file.\n\n" +
                "Regards,\nNimbusVault Team";

        message.setText(emailBody);

        mailSender.send(message);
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
        message.setSubject("NimbusVault - Password Changed Successfully");

        message.setText(
                "Hello,\n\n" +
                "Your NimbusVault password has been changed successfully.\n\n" +
                "If you did not make this change, please contact our support team immediately.\n\n" +
                "Regards,\nNimbusVault Team"
        );

        mailSender.send(message);
    }
}
