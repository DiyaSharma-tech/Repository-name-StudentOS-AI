package com.studentos.auth;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Separate bean so the REQUIRES_NEW propagation goes through the Spring proxy:
 * the attempt counter must be committed even though the enclosing verification
 * transaction rolls back after a wrong code.
 */
@Service
public class OtpAttemptService {

    private final EmailOtpRepository emailOtpRepository;
    private final PhoneOtpRepository phoneOtpRepository;

    public OtpAttemptService(EmailOtpRepository emailOtpRepository, PhoneOtpRepository phoneOtpRepository) {
        this.emailOtpRepository = emailOtpRepository;
        this.phoneOtpRepository = phoneOtpRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void incrementEmailAttempts(Long otpId) {
        emailOtpRepository.findById(otpId).ifPresent(otp -> {
            otp.setAttemptCount(otp.getAttemptCount() + 1);
            emailOtpRepository.save(otp);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void incrementPhoneAttempts(Long otpId) {
        phoneOtpRepository.findById(otpId).ifPresent(otp -> {
            otp.setAttemptCount(otp.getAttemptCount() + 1);
            phoneOtpRepository.save(otp);
        });
    }
}