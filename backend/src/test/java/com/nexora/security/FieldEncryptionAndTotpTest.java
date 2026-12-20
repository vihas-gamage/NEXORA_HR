package com.nexora.security;

import com.nexora.platform.security.FieldEncryptionService;
import com.nexora.platform.security.SecurityProperties;
import com.nexora.platform.security.TotpService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FieldEncryptionAndTotpTest {

    @Test
    void aesGcmEncryptsWithUniqueIvAndDecryptsCleanly() {
        SecurityProperties props = new SecurityProperties();
        props.getEncryption().setFieldKeyBase64("bmV4b3JhLWZpZWxkLWVuY3J5cHRpb24ta2V5LTMyYg==");
        FieldEncryptionService svc = new FieldEncryptionService(props);

        String secretAcct = "00112233448812";
        String enc1 = svc.encrypt(secretAcct);
        String enc2 = svc.encrypt(secretAcct);

        assertThat(enc1).startsWith("v1:");
        assertThat(enc1).isNotEqualTo(enc2); // Random 96-bit IV per encryption
        assertThat(svc.decrypt(enc1)).isEqualTo(secretAcct);
        assertThat(svc.decrypt(enc2)).isEqualTo(secretAcct);
        assertThat(FieldEncryptionService.maskLast4(FieldEncryptionService.last4(secretAcct))).isEqualTo("•••• •••• 8812");
    }

    @Test
    void totpGeneratesAndVerifiesSixDigitCodes() {
        TotpService totp = new TotpService();
        String secret = totp.generateSecret();
        String code = totp.currentCode(secret);

        assertThat(code).matches("\\d{6}");
        assertThat(totp.verifyCode(secret, code)).isTrue();
        assertThat(totp.verifyCode(secret, "000000")).isFalse();
        assertThat(totp.buildOtpAuthUri("NEXORA HR", "admin@lankaprime.lk", secret))
                .contains("otpauth://totp/")
                .contains("secret=" + secret);
    }
}
