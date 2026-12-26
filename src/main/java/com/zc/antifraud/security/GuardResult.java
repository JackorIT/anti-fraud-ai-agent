package com.zc.antifraud.security;

/**
 * 输入安全护栏的检查结果
 *
 * @param blocked 是否拦截
 * @param rule    命中的规则标识（未拦截时为 null）
 * @param reason  命中的规则说明（未拦截时为 null）
 */
public record GuardResult(boolean blocked, String rule, String reason) {

    public static GuardResult safe() {
        return new GuardResult(false, null, null);
    }

    public static GuardResult blocked(String rule, String reason) {
        return new GuardResult(true, rule, reason);
    }
}
