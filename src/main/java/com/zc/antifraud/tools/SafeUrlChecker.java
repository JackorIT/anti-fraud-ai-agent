package com.zc.antifraud.tools;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;

/**
 * 出站 URL 安全校验
 * <p>
 * 项目部署到公网后，网页抓取、资源下载这类工具不能访问服务器本机、内网以及云平台元数据服务等内部地址，
 * 否则可能被诱导读取服务器上的敏感信息。
 */
public final class SafeUrlChecker {

    private SafeUrlChecker() {
    }

    /**
     * 校验 URL 是否允许访问
     *
     * @param url 待校验的 URL
     * @return 校验不通过时返回错误说明，通过时返回 null
     */
    public static String check(String url) {
        if (url == null || url.isBlank()) {
            return "URL 不能为空";
        }
        URI uri;
        try {
            uri = new URI(url.trim());
        } catch (Exception e) {
            return "无效的 URL";
        }
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
            return "只允许访问 http / https 地址";
        }
        if (host == null || host.isBlank()) {
            return "无效的 URL";
        }
        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(host);
        } catch (UnknownHostException e) {
            return "域名无法解析";
        }
        for (InetAddress address : addresses) {
            if (isInternal(address)) {
                return "出于安全考虑，不允许访问内部地址";
            }
        }
        return null;
    }

    /**
     * 判断地址是否属于本机、内网或保留网段
     */
    static boolean isInternal(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress()) {
            return true;
        }
        byte[] b = address.getAddress();
        if (b.length == 4) {
            int first = b[0] & 0xff;
            int second = b[1] & 0xff;
            // 100.64.0.0/10：运营商级 NAT 网段，云平台的元数据服务通常位于此网段
            if (first == 100 && second >= 64 && second <= 127) {
                return true;
            }
            // 0.0.0.0/8 与 198.18.0.0/15：保留网段
            if (first == 0 || (first == 198 && (second == 18 || second == 19))) {
                return true;
            }
            return false;
        }
        // IPv6 唯一本地地址 fc00::/7（链路本地地址已在上面的判断中覆盖）
        return (b[0] & 0xfe) == 0xfc;
    }
}
