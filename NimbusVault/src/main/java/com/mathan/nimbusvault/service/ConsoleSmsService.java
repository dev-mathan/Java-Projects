
package com.mathan.nimbusvault.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!prod")
public class ConsoleSmsService implements SmsService {

    private static final Logger log =
            LoggerFactory.getLogger(ConsoleSmsService.class);

    @Override
    public void sendOtp(String mobileNumber, String otp) {

        log.info("========== MOBILE OTP ==========");
        log.info("Mobile Number: {}", mobileNumber);
        log.info("Verification OTP: {}", otp);
        log.info("OTP expires in 5 minutes");
        log.info("================================");
    }
}
