package com.zc.antifraud.security;

import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * 输出敏感信息脱敏：对模型回复中的手机号、身份证号、银行卡号做掩码处理，
 * 避免在对话记录、页面与报告中明文展示个人敏感信息。
 * <p>
 * 对应 OWASP LLM02（Sensitive Information Disclosure），亦满足 GB/T 45654-2025 对个人信息脱敏的要求。
 */
@Component
public class SensitiveDataMasker {

    // 18 位身份证号（末位可为 X），前后不能紧跟字母或数字，避免误伤更长串
    private static final Pattern ID_CARD = Pattern.compile("(?<![0-9A-Za-z])\\d{17}[0-9Xx](?![0-9A-Za-z])");

    // 16-19 位银行卡号
    private static final Pattern BANK_CARD = Pattern.compile("(?<![0-9A-Za-z])\\d{16,19}(?![0-9A-Za-z])");

    // 中国大陆 11 位手机号
    private static final Pattern PHONE = Pattern.compile("(?<![0-9A-Za-z])1[3-9]\\d{9}(?![0-9A-Za-z])");

    /**
     * 对文本中的身份证号、银行卡号和手机号进行脱敏。
     * 处理顺序从长到短，避免 18 位身份证被当作 16-19 位银行卡重复处理。
     *
     * @param text 原始文本
     * @return 脱敏后的文本；入参为 null 或空串时原样返回
     */
    public String mask(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        // 身份证：保留前 6 位和后 4 位
        String result = ID_CARD.matcher(text).replaceAll(match -> {
            String value = match.group();
            return value.substring(0, 6) + "********" + value.substring(14);
        });
        // 银行卡：保留前 4 位和后 4 位
        result = BANK_CARD.matcher(result).replaceAll(match -> {
            String value = match.group();
            return value.substring(0, 4) + "*".repeat(value.length() - 8) + value.substring(value.length() - 4);
        });
        // 手机号：保留前 3 位和后 4 位
        result = PHONE.matcher(result).replaceAll(match -> {
            String value = match.group();
            return value.substring(0, 3) + "****" + value.substring(7);
        });
        return result;
    }
}
