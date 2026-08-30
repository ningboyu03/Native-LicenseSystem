package com.license.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigInteger;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Enumeration;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 加密工具类（支持 HMAC-MD5/SHA1/SHA256 + Base36 + 设备码指纹）
 */
public class CryptoUtil {

    private static final String BASE36_CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    // ==================== HMAC ====================

    public static String hmacMd5(String key, String data) { return hmac("HmacMD5", key, data); }
    public static String hmacSha1(String key, String data) { return hmac("HmacSHA1", key, data); }
    public static String hmacSha256(String key, String data) { return hmac("HmacSHA256", key, data); }

    private static String hmac(String algorithm, String key, String data) {
        try {
            Mac mac = Mac.getInstance(algorithm);
            SecretKeySpec keySpec = new SecretKeySpec(
                    key.getBytes(StandardCharsets.UTF_8), algorithm);
            mac.init(keySpec);
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(raw);
        } catch (Exception e) {
            throw new RuntimeException(algorithm + " 计算失败", e);
        }
    }

    public static String md5(String data) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            return bytesToHex(md.digest(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new RuntimeException("MD5 计算失败", e);
        }
    }

    // ==================== 提取纯数字 ====================

    public static String extractDigits(String hex, int length) {
        StringBuilder digits = new StringBuilder();
        for (char c : hex.toCharArray()) {
            if (c >= '0' && c <= '9') {
                digits.append(c);
                if (digits.length() >= length) return digits.toString();
            }
        }
        for (char c : hex.toCharArray()) {
            if (digits.length() >= length) break;
            if (c >= 'a' && c <= 'f') digits.append((c - 'a' + 1) % 10);
            else if (c >= 'A' && c <= 'F') digits.append((c - 'A' + 1) % 10);
        }
        while (digits.length() < length) digits.append('0');
        return digits.toString();
    }

    // ==================== Base36 ====================

    public static String extractBase36(String hex, int length) {
        try {
            BigInteger bi = new BigInteger(hex, 16);
            String base36 = bi.toString(36).toUpperCase();
            while (base36.length() < length) base36 = "0" + base36;
            return base36.substring(0, length);
        } catch (Exception e) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < length; i++) sb.append(BASE36_CHARS.charAt(i % 36));
            return sb.toString();
        }
    }

    public static String toBase36(long value, int length) {
        String s = Long.toString(value, 36).toUpperCase();
        while (s.length() < length) s = "0" + s;
        return s.substring(s.length() - length);
    }

    public static long fromBase36(String base36) {
        return Long.parseLong(base36, 36);
    }

    public static String randomDigits(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) sb.append(ThreadLocalRandom.current().nextInt(10));
        return sb.toString();
    }

    public static String randomBase36(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++)
            sb.append(BASE36_CHARS.charAt(ThreadLocalRandom.current().nextInt(36)));
        return sb.toString();
    }

    // ==================== 设备码指纹 ====================

    /**
     * 计算设备码指纹（用于嵌入卡密，实现设备绑定）
     * @param deviceCode 16位Base36设备码
     * @param length 指纹长度
     * @param digitOnly true=纯数字指纹, false=Base36指纹
     */
    public static String deviceFingerprint(String deviceCode, int length, boolean digitOnly) {
        String hash = md5(deviceCode + "::license_salt::" + deviceCode);
        return digitOnly ? extractDigits(hash, length) : extractBase36(hash, length);
    }

    /** 校验16位Base36设备码格式 */
    public static boolean isValidDeviceCode(String deviceCode) {
        if (deviceCode == null || deviceCode.length() != 16) return false;
        for (char c : deviceCode.toCharArray()) {
            if (BASE36_CHARS.indexOf(c) < 0) return false;
        }
        return true;
    }

    // ==================== 桌面端设备码生成（基于PC硬件特征） ====================

    /**
     * 桌面端生成16位Base36设备码（基于PC固定特征）
     * 特征：主机名 + 用户名 + MAC地址 + OS信息 + CPU架构
     */
    public static String generateDesktopDeviceCode() {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append(System.getenv("COMPUTERNAME")).append('|');
            sb.append(System.getProperty("user.name")).append('|');
            sb.append(System.getProperty("os.name")).append('|');
            sb.append(System.getProperty("os.arch")).append('|');
            sb.append(System.getProperty("os.version")).append('|');
            sb.append(getMacAddress()).append('|');
            sb.append(Runtime.getRuntime().availableProcessors());
            String hash = md5(sb.toString());
            return extractBase36(hash, 16);
        } catch (Exception e) {
            // 兜底：用系统属性生成
            String fallback = md5(System.getProperty("user.name") + System.getProperty("os.name")
                    + System.getProperty("os.arch") + System.currentTimeMillis());
            return extractBase36(fallback, 16);
        }
    }

    private static String getMacAddress() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                byte[] mac = ni.getHardwareAddress();
                if (mac != null && mac.length > 0 && !ni.isLoopback() && !ni.isVirtual()) {
                    StringBuilder sb = new StringBuilder();
                    for (byte b : mac) sb.append(String.format("%02X", b));
                    return sb.toString();
                }
            }
        } catch (Exception ignored) {}
        return "NO_MAC";
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) sb.append(String.format("%02x", b & 0xff));
        return sb.toString();
    }
}
