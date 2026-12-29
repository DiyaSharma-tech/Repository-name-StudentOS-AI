package com.studentos.auth;

import com.studentos.auth.dto.OtpSendResponse;
import com.studentos.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class OtpService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final EmailOtpRepository emailOtpRepository;
    private final PhoneOtpRepository phoneOtpRepository;
    private final OtpProvider otpProvider;
    private final EmailService emailService;
    private final OtpAttemptService otpAttemptService;

    private final int expirationMinutes;
    private final int resendWaitSeconds;
    private final int maxAttempts;
    private final String mockOtp;

    public OtpService(UserRepository userRepository,
                      EmailOtpRepository emailOtpRepository,
                      PhoneOtpRepository phoneOtpRepository,
                      OtpProvider otpProvider,
                      EmailService emailService,
                      OtpAttemptService otpAttemptService,
                      @Value("${otp.expiration-minutes}") int expirationMinutes,
                      @Value("${otp.resend-wait-seconds}") int resendWaitSeconds,
                      @Value("${otp.max-attempts}") int maxAttempts,
                      @Value("${otp.mock-code:123456}") String mockOtp) {
        this.userRepository = userRepository;
        this.emailOtpRepository = emailOtpRepository;
        this.phoneOtpRepository = phoneOtpRepository;
        this.otpProvider = otpProvider;
        this.emailService = emailService;
        this.otpAttemptService = otpAttemptService;
        this.expirationMinutes = expirationMinutes;
        this.resendWaitSeconds = resendWaitSeconds;
        this.maxAttempts = maxAttempts;
        this.mockOtp = mockOtp;
    }

    @Transactional
    public OtpSendResponse sendEmailOtp(String email) {
        User user = requireByEmail(email);
        user = lockUserForOtpIssuance(user.getId());
        checkEmailRateLimit(emailOtpRepository.findTopByUserIdOrderByCreatedAtDesc(user.getId()));
        emailOtpRepository.deleteAllForUser(user.getId());

        String otp = generateOtp();
        saveOtp(new EmailOtp(), user, otp);
        String devOtp = emailService.sendOtp(user.getEmail(), otp);
        return new OtpSendResponse("Email OTP sent", devOtp);
    }

    @Transactional
    public String verifyEmailOtp(String email, String code) {
        User user = requireByEmail(email);
        EmailOtp otp = emailOtpRepository.findTopByUserIdOrderByCreatedAtDesc(user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "No OTP request found for this email"));
        validateOtp(otp.getVerifiedAt(), otp.getAttemptCount(), otp.getExpiresAt(), otp.getOtpHash(), code, otp);
        otp.setVerifiedAt(LocalDateTime.now());
        emailOtpRepository.save(otp);
        user.setEmailVerified(true);
        userRepository.save(user);
        return "Email verified successfully";
    }

    @Transactional
    public OtpSendResponse sendPhoneOtp(String phone) {
        User user = requireByPhone(phone);
        user = lockUserForOtpIssuance(user.getId());
        checkPhoneRateLimit(phoneOtpRepository.findTopByUserIdOrderByCreatedAtDesc(user.getId()));
        phoneOtpRepository.deleteAllForUser(user.getId());

        String otp = generateOtp();
        saveOtp(new PhoneOtp(), user, otp);
        String devOtp = otpProvider.send(user.getPhone(), otp, OtpChannel.SMS);
        return new OtpSendResponse("Phone OTP sent", devOtp);
    }

    @Transactional
    public String verifyPhoneOtp(String phone, String code) {
        User user = requireByPhone(phone);
        PhoneOtp otp = phoneOtpRepository.findTopByUserIdOrderByCreatedAtDesc(user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "No OTP request found for this phone number"));
        validateOtp(otp.getVerifiedAt(), otp.getAttemptCount(), otp.getExpiresAt(), otp.getOtpHash(), code, otp);
        otp.setVerifiedAt(LocalDateTime.now());
        phoneOtpRepository.save(otp);
        user.setPhoneVerified(true);
        userRepository.save(user);
        return "Phone verified successfully";
    }

    @Transactional
    public OtpSendResponse sendLoginOtp(String phone) {
        User user = requireByPhone(phone);
        user = lockUserForOtpIssuance(user.getId());
        checkPhoneRateLimit(phoneOtpRepository.findTopByUserIdOrderByCreatedAtDesc(user.getId()));
        phoneOtpRepository.deleteAllForUser(user.getId());

        String otp = generateOtp();
        saveOtp(new PhoneOtp(), user, otp);
        String devOtp = otpProvider.send(user.getPhone(), otp, OtpChannel.SMS);
        return new OtpSendResponse("Login OTP sent", devOtp);
    }

    @Transactional
    public OtpSendResponse sendEmailLoginOtp(String email) {
        User user = requireByEmail(email);
        user = lockUserForOtpIssuance(user.getId());
        checkEmailRateLimit(emailOtpRepository.findTopByUserIdOrderByCreatedAtDesc(user.getId()));
        emailOtpRepository.deleteAllForUser(user.getId());

        String otp = generateOtp();
        saveOtp(new EmailOtp(), user, otp);
        String devOtp = emailService.sendOtp(user.getEmail(), otp);
        return new OtpSendResponse("Login OTP sent", devOtp);
    }

    @Transactional
    public Long verifyEmailLoginOtp(String email, String code) {
        User user = requireByEmail(email);
        EmailOtp otp = emailOtpRepository.findTopByUserIdOrderByCreatedAtDesc(user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "No OTP request found for this email"));
        validateOtp(otp.getVerifiedAt(), otp.getAttemptCount(), otp.getExpiresAt(), otp.getOtpHash(), code, otp);
        otp.setVerifiedAt(LocalDateTime.now());
        emailOtpRepository.save(otp);
        if (!user.isEmailVerified()) {
            user.setEmailVerified(true);
            userRepository.save(user);
        }
        return user.getId();
    }

    @Transactional
    public Long verifyLoginOtp(String phone, String code) {
        User user = requireByPhone(phone);
        PhoneOtp otp = phoneOtpRepository.findTopByUserIdOrderByCreatedAtDesc(user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "No OTP request found for this phone number"));
        validateOtp(otp.getVerifiedAt(), otp.getAttemptCount(), otp.getExpiresAt(), otp.getOtpHash(), code, otp);
        otp.setVerifiedAt(LocalDateTime.now());
        phoneOtpRepository.save(otp);
        if (!user.isPhoneVerified()) {
            user.setPhoneVerified(true);
            userRepository.save(user);
        }
        return user.getId();
    }

    private void validateOtp(LocalDateTime verifiedAt, int attemptCount, LocalDateTime expiresAt,
                             String otpHash, String code, Object otpEntity) {
        if (verifiedAt != null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This OTP has already been used");
        }
        if (attemptCount >= maxAttempts) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Too many attempts. Please request a new OTP");
        }
        if (expiresAt.isBefore(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This OTP has expired. Please request a new one");
        }
        if (!JwtService.sha256Hex(code).equals(otpHash)) {
            if (otpEntity instanceof EmailOtp emailOtp) {
                otpAttemptService.incrementEmailAttempts(emailOtp.getId());
            } else if (otpEntity instanceof PhoneOtp phoneOtp) {
                otpAttemptService.incrementPhoneAttempts(phoneOtp.getId());
            }
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid OTP code");
        }
    }

    private void checkEmailRateLimit(Optional<EmailOtp> latestEmailOtp) {
        latestEmailOtp.ifPresent(otp -> checkRateLimit(otp.getCreatedAt()));
    }

    private void checkPhoneRateLimit(Optional<PhoneOtp> latestPhoneOtp) {
        latestPhoneOtp.ifPresent(otp -> checkRateLimit(otp.getCreatedAt()));
    }

    private void checkRateLimit(LocalDateTime createdAt) {
        if (createdAt != null) {
            long wait = resendWaitSeconds - Duration.between(createdAt, LocalDateTime.now()).getSeconds();
            if (wait > 0) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                        "Please wait " + wait + " seconds before requesting another OTP");
            }
        }
    }

    private void saveOtp(EmailOtp otp, User user, String plainOtp) {
        otp.setUser(user);
        otp.setOtpHash(JwtService.sha256Hex(plainOtp));
        otp.setExpiresAt(LocalDateTime.now().plusMinutes(expirationMinutes));
        emailOtpRepository.save(otp);
    }

    private void saveOtp(PhoneOtp otp, User user, String plainOtp) {
        otp.setUser(user);
        otp.setOtpHash(JwtService.sha256Hex(plainOtp));
        otp.setExpiresAt(LocalDateTime.now().plusMinutes(expirationMinutes));
        phoneOtpRepository.save(otp);
    }

    private User lockUserForOtpIssuance(Long userId) {
        return userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account no longer exists"));
    }

    private User requireByEmail(String email) {
        return userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No account found with this email"));
    }

    private User requireByPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Phone number is required");
        }
        java.util.List<String> candidates = AuthService.getPhoneCandidates(phone);
        String p1 = !candidates.isEmpty() ? candidates.get(0) : phone;
        String p2 = candidates.size() > 1 ? candidates.get(1) : phone;
        String p3 = candidates.size() > 2 ? candidates.get(2) : phone;
        String p4 = candidates.size() > 3 ? candidates.get(3) : phone;
        return userRepository.findByPhoneCandidates(p1, p2, p3, p4)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No account found with this phone number"));
    }

    private String generateOtp() {
        if (mockOtp != null && mockOtp.matches("^\\d{6}$")) {
            return mockOtp;
        }
        return String.format("%06d", RANDOM.nextInt(1_000_000));
    }
}
