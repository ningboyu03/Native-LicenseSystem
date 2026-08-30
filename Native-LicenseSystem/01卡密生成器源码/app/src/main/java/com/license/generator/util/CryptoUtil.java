package com.license.generator.util;

import android.content.Context;
import android.os.Build;
import android.provider.Settings;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.ThreadLocalRandom;

/** 加密工具类（支持 HMAC-MD5/SHA1/SHA256 + Base36 + 设备码指纹 + Android设备码生成） */
public class CryptoUtil {

    private static final String BASE36_CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";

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

    /** 设备码指纹（嵌入卡密，实现设备绑定） */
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

    /**
     * Android端生成16位Base36设备码（基于设备固定特征）
     * 特征：ANDROID_ID + FINGERPRINT + BOARD + BRAND + DEVICE + MODEL + PRODUCT + SERIAL
     */
    public static String generateAndroidDeviceCode(Context context) {
        try {
            String androidId = Settings.Secure.getString(
                    context.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (androidId == null) androidId = "";
            StringBuilder sb = new StringBuilder();
            sb.append(androidId).append('|').append(Build.FINGERPRINT).append('|')
                    .append(Build.BOARD).append('|').append(Build.BRAND).append('|')
                    .append(Build.DEVICE).append('|').append(Build.MODEL).append('|')
                    .append(Build.PRODUCT).append('|').append(getSerialSafe());
            return extractBase36(md5(sb.toString()), 16);
        } catch (Exception e) {
            return extractBase36(md5(Build.FINGERPRINT + Build.MODEL), 16);
        }
    }

    @SuppressWarnings("deprecation")
    private static String getSerialSafe() {
        try {
            return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ? Build.getSerial() : Build.SERIAL;
        } catch (Exception e) { return "unknown"; }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) sb.append(String.format("%02x", b & 0xff));
        return sb.toString();
    }
}
