package com.zc.antifraud.security;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class SensitiveDataMaskerTest {

    private final SensitiveDataMasker masker = new SensitiveDataMasker();

    @Test
    void masksPhoneIdCardAndBankCard() {
        Assertions.assertEquals("联系电话：138****5678", masker.mask("联系电话：13812345678"));
        Assertions.assertEquals("身份证：110101********1234", masker.mask("身份证：110101199001011234"));
        Assertions.assertEquals("身份证：110101********123X", masker.mask("身份证：11010119900101123X"));
        Assertions.assertEquals("银行卡：6222***********0123", masker.mask("银行卡：6222021234567890123"));
    }

    @Test
    void masksAllSensitiveNumbersInSameText() {
        String text = "请拨打13812345678，身份证110101199001011234，银行卡6222021234567890123";
        String masked = masker.mask(text);
        Assertions.assertEquals("请拨打138****5678，身份证110101********1234，银行卡6222***********0123", masked);
        Assertions.assertFalse(masked.contains("13812345678"));
        Assertions.assertFalse(masked.contains("110101199001011234"));
        Assertions.assertFalse(masked.contains("6222021234567890123"));
    }

    @Test
    void keepsNormalTextUnchanged() {
        String text = "96110 是全国反诈专线，紧急情况请拨打 110 报警，2025年12月25日";
        Assertions.assertEquals(text, masker.mask(text));
        Assertions.assertNull(masker.mask(null));
        Assertions.assertEquals("", masker.mask(""));
    }
}
