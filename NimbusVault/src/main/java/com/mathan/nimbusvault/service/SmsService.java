package com.mathan.nimbusvault.service;

public interface SmsService {

    void sendOtp(String mobileNumber, String otp);
    
}