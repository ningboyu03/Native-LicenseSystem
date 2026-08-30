package com.license.generator.core;

import com.license.generator.util.CryptoUtil;

/**
 * 卡密生成与验证核心（设备码16位Base36，2格式×3长度=6种算法）
 *
 * 卡密结构：类型 + 设备码指纹 + 时间/随机 + 校验码
 * 设备码不直接嵌入，而是取指纹嵌入 + 完整参与HMAC
 * 验证时同时校验：指纹匹配 + HMAC校验码匹配
 */
public class LicenseGenerator {

    public static final int DEVICE_CODE_LENGTH = 16;

    private final String secretKey;

    public LicenseGenerator(String secretKey) {
        if (secretKey == null || secretKey.trim().isEmpty()) {
            throw new IllegalArgumentException("密钥不能为空");
        }
        this.secretKey = secretKey;
    }

    public String generate(CardType cardType, String deviceCode,
                           CardFormat format, CardLength length) {
        validateDeviceCode(deviceCode);
        if (cardType == null) throw new IllegalArgumentException("卡类型不能为空");
        if (format == null) throw new IllegalArgumentException("卡密格式不能为空");
        if (length == null) throw new IllegalArgumentException("卡密长度不能为空");

        return format == CardFormat.DIGIT_ONLY
                ? generateDigit(cardType, deviceCode, length)
                : generateAlphaNumeric(cardType, deviceCode, length);
    }

    private String generateDigit(CardType type, String device, CardLength length) {
        long nowSec = System.currentTimeMillis() / 1000;
        boolean digit = true;
        switch (length) {
            case LEN_10: {
                String data = type.getCode() + CryptoUtil.deviceFingerprint(device, 2, digit)
                        + (nowSec % 10);
                return data + CryptoUtil.extractDigits(CryptoUtil.hmacMd5(secretKey, data + device), 6);
            }
            case LEN_16: {
                String data = type.getCode() + CryptoUtil.deviceFingerprint(device, 3, digit)
                        + String.format("%03d", nowSec % 1000);
                return data + CryptoUtil.extractDigits(CryptoUtil.hmacSha1(secretKey, data + device), 9);
            }
            case LEN_32: {
                String data = type.getCode() + CryptoUtil.deviceFingerprint(device, 4, digit)
                        + CryptoUtil.randomDigits(5) + String.format("%06d", nowSec % 1000000);
                return data + CryptoUtil.extractDigits(CryptoUtil.hmacSha256(secretKey, data + device), 16);
            }
            default: throw new IllegalArgumentException("不支持的长度");
        }
    }

    private String generateAlphaNumeric(CardType type, String device, CardLength length) {
        long nowSec = System.currentTimeMillis() / 1000;
        boolean digit = false;
        switch (length) {
            case LEN_10: {
                String data = CryptoUtil.toBase36(type.getCode(), 1)
                        + CryptoUtil.deviceFingerprint(device, 2, digit)
                        + CryptoUtil.toBase36(nowSec % 36, 1);
                return data + CryptoUtil.extractBase36(CryptoUtil.hmacMd5(secretKey, data + device), 6);
            }
            case LEN_16: {
                String data = CryptoUtil.toBase36(type.getCode(), 1)
                        + CryptoUtil.deviceFingerprint(device, 3, digit)
                        + CryptoUtil.toBase36(nowSec % 1296, 2);
                return data + CryptoUtil.extractBase36(CryptoUtil.hmacSha1(secretKey, data + device), 10);
            }
            case LEN_32: {
                String data = CryptoUtil.toBase36(type.getCode(), 1)
                        + CryptoUtil.deviceFingerprint(device, 4, digit)
                        + CryptoUtil.randomBase36(3) + CryptoUtil.toBase36(nowSec % 1679616, 4);
                return data + CryptoUtil.extractBase36(CryptoUtil.hmacSha256(secretKey, data + device), 20);
            }
            default: throw new IllegalArgumentException("不支持的长度");
        }
    }

    public boolean validate(String license, String deviceCode) {
        if (license == null || deviceCode == null) return false;
        if (!CryptoUtil.isValidDeviceCode(deviceCode)) return false;
        CardFormat format = CardFormat.detect(license);
        CardLength length = CardLength.fromLength(license.length());
        if (format == null || length == null) return false;
        try { return verifyInternal(license, deviceCode, format, length); }
        catch (Exception e) { return false; }
    }

    private boolean verifyInternal(String license, String deviceCode,
                                    CardFormat format, CardLength length) {
        int[] seg = getSegments(format, length);
        int typeLen = seg[0], fpLen = seg[1], timeLen = seg[2], randomLen = seg[3], checksumLen = seg[4];
        int pos = 0;
        String typePart = license.substring(pos, pos + typeLen); pos += typeLen;
        String fpPart = license.substring(pos, pos + fpLen); pos += fpLen;
        String randomPart = randomLen > 0 ? license.substring(pos, pos + randomLen) : ""; pos += randomLen;
        String timePart = timeLen > 0 ? license.substring(pos, pos + timeLen) : ""; pos += timeLen;
        String providedChecksum = license.substring(pos);
        String data = typePart + fpPart + randomPart + timePart;
        boolean digit = (format == CardFormat.DIGIT_ONLY);
        // 1. 设备指纹校验
        if (!CryptoUtil.deviceFingerprint(deviceCode, fpLen, digit).equals(fpPart)) return false;
        // 2. HMAC校验码校验
        String hash = computeHash(data + deviceCode, length);
        String expected = digit ? CryptoUtil.extractDigits(hash, checksumLen)
                : CryptoUtil.extractBase36(hash, checksumLen);
        return expected.equals(providedChecksum);
    }

    private String computeHash(String data, CardLength length) {
        switch (length) {
            case LEN_10: return CryptoUtil.hmacMd5(secretKey, data);
            case LEN_16: return CryptoUtil.hmacSha1(secretKey, data);
            case LEN_32: return CryptoUtil.hmacSha256(secretKey, data);
            default: throw new IllegalArgumentException("不支持的长度");
        }
    }

    private int[] getSegments(CardFormat format, CardLength length) {
        boolean digit = (format == CardFormat.DIGIT_ONLY);
        switch (length) {
            case LEN_10: return new int[]{1, 2, 1, 0, 6};
            case LEN_16: return digit ? new int[]{1, 3, 3, 0, 9} : new int[]{1, 3, 2, 0, 10};
            case LEN_32: return digit ? new int[]{1, 4, 6, 5, 16} : new int[]{1, 4, 4, 3, 20};
            default: throw new IllegalArgumentException("不支持的长度");
        }
    }

    public CardType parseCardType(String license, String deviceCode) {
        if (!validate(license, deviceCode)) throw new IllegalArgumentException("卡密无效");
        CardFormat format = CardFormat.detect(license);
        String typeStr = license.substring(0, 1);
        int code = format == CardFormat.DIGIT_ONLY
                ? Integer.parseInt(typeStr) : (int) CryptoUtil.fromBase36(typeStr);
        return CardType.fromCode(code);
    }

    public long calculateExpireTime(String license, String deviceCode, long activateTime) {
        CardType type = parseCardType(license, deviceCode);
        if (type.isLifetime()) return Long.MAX_VALUE;
        return activateTime + type.getDurationMillis();
    }

    public static void validateDeviceCode(String deviceCode) {
        if (!CryptoUtil.isValidDeviceCode(deviceCode)) {
            throw new IllegalArgumentException("设备码必须为16位大写字母和数字组合");
        }
    }
}
