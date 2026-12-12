package com.zc.antifraud.common;

/**
 * 统一错误响应
 */
public record ErrorResponse(long code, String message) {
}
