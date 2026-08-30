package com.license.core;

import com.license.util.CryptoUtil;

/**
 * 卡密生成与验证核心（设备码16位Base36，2格式×3长度=6种算法）
 *
 * 卡密结构：类型 + 设备码指纹 + 时间/随机 + 校验码
 * 设备码不直接嵌入卡密，而是：
 *   1. 取设备码指纹（MD5设备码提取短码）嵌入卡密，实现设备绑定
 *   2. 完整设备码参与HMAC校验码计算，防止伪造
 * 验证时同时校验：指纹匹配 + HMAC校验码匹配
 *
 * D-10: 类型(1)+指纹(2)+时间(1)+校验(6)=10,  HMAC-MD5,   纯数字
 * D-16: 类型(1)+指纹(3)+时间(3)+校验(9)=16,  HMAC-SHA1,  纯数字
 * D-32: 类型(1)+指纹(4)+随机(5)+时间(6)+校验(16)=32, HMAC-SHA256,纯数字
 * A-10: 类型(1)+指纹(2)+时间(1)+校验(6)=10,  HMAC-MD5,   Base36
 * A-16: 类型(1)+指纹(3)+时间(2)+校验(10)=16, HMAC-SHA1,  Base36
 * A-32: 类型(1)+指纹(4)+随机(3)+时间(4)+校验(20)=32, HMAC-SHA256,Base36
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

    // ---------- 纯数字 ----------

    private String generateDigit(CardType type, String device, CardLength length) {
        long nowSec = System.currentTimeMillis() / 1000;
        boolean digit = true;

        switch (length) {
            case LEN_10: {
                String typePart = String.valueOf(type.getCode());
                String fp = CryptoUtil.deviceFingerprint(device, 2, digit);
                String timePart = String.valueOf(nowSec % 10);
                String data = typePart + fp + timePart;
                String checksum = CryptoUtil.extractDigits(
                        CryptoUtil.hmacMd5(secretKey, data + device), 6);
                return data + checksum;
            }
            case LEN_16: {
                String typePart = String.valueOf(type.getCode());
                String fp = CryptoUtil.deviceFingerprint(device, 3, digit);
                String timePart = String.format("%03d", nowSec % 1000);
                String data = typePart + fp + timePart;
                String checksum = CryptoUtil.extractDigits(
                        CryptoUtil.hmacSha1(secretKey, data + device), 9);
                return data + checksum;
            }
            case LEN_32: {
                String typePart = String.valueOf(type.getCode());
                String fp = CryptoUtil.deviceFingerprint(device, 4, digit);
                String randomPart = CryptoUtil.randomDigits(5);
                String timePart = String.format("%06d", nowSec % 1000000);
                String data = typePart + fp + randomPart + timePart;
                String checksum = CryptoUtil.extractDigits(
                        CryptoUtil.hmacSha256(secretKey, data + device), 16);
                return data + checksum;
            }
            default: throw new IllegalArgumentException("不支持的长度");
        }
    }

    // ---------- 大写字母+数字 (Base36) ----------

    private String generateAlphaNumeric(CardType type, String device, CardLength length) {
        long nowSec = System.currentTimeMillis() / 1000;
        boolean digit = false;

        switch (length) {
            case LEN_10: {
                String typePart = CryptoUtil.toBase36(type.getCode(), 1);
                String fp = CryptoUtil.deviceFingerprint(device, 2, digit);
                String timePart = CryptoUtil.toBase36(nowSec % 36, 1);
                String data = typePart + fp + timePart;
                String checksum = CryptoUtil.extractBase36(
                        CryptoUtil.hmacMd5(secretKey, data + device), 6);
                return data + checksum;
            }
            case LEN_16: {
                String typePart = CryptoUtil.toBase36(type.getCode(), 1);
                String fp = CryptoUtil.deviceFingerprint(device, 3, digit);
                String timePart = CryptoUtil.toBase36(nowSec % 1296, 2);
                String data = typePart + fp + timePart;
                String checksum = CryptoUtil.extractBase36(
                        CryptoUtil.hmacSha1(secretKey, data + device), 10);
                return data + checksum;
            }
            case LEN_32: {
                String typePart = CryptoUtil.toBase36(type.getCode(), 1);
                String fp = CryptoUtil.deviceFingerprint(device, 4, digit);
                String randomPart = CryptoUtil.randomBase36(3);
                String timePart = CryptoUtil.toBase36(nowSec % 1679616, 4);
                String data = typePart + fp + randomPart + timePart;
                String checksum = CryptoUtil.extractBase36(
                        CryptoUtil.hmacSha256(secretKey, data + device), 20);
                return data + checksum;
            }
            default: throw new IllegalArgumentException("不支持的长度");
        }
    }

    // ==================== 验证 ====================

    /**
     * 完整验证：自动识别格式长度，校验设备指纹 + HMAC校验码 + 设备绑定
     */
    public boolean validate(String license, String deviceCode) {
        if (license == null || deviceCode == null) return false;
        if (!CryptoUtil.isValidDeviceCode(deviceCode)) return false;

        CardFormat format = CardFormat.detect(license);
        CardLength length = CardLength.fromLength(license.length());
        if (format == null || length == null) return false;

        try {
            return verifyInternal(license, deviceCode, format, length);
        } catch (Exception e) {
            return false;
        }
    }

    /** 仅验证格式与校验码（不检查设备绑定），用于解析卡密信息 */
    public boolean validateFormat(String license) {
        if (license == null) return false;
        CardFormat format = CardFormat.detect(license);
        CardLength length = CardLength.fromLength(license.length());
        if (format == null || length == null) return false;
        // 格式验证无法在不知道设备码的情况下完成，返回false
        return false;
    }

    private boolean verifyInternal(String license, String deviceCode,
                                    CardFormat format, CardLength length) {
        int[] segments = getSegments(format, length);
        // segments: [类型长度, 指纹长度, 时间长度, 随机长度, 校验长度]
        int typeLen = segments[0];
        int fpLen = segments[1];
        int timeLen = segments[2];
        int randomLen = segments[3];
        int checksumLen = segments[4];

        int pos = 0;
        String typePart = license.substring(pos, pos + typeLen); pos += typeLen;
        String fpPart = license.substring(pos, pos + fpLen); pos += fpLen;
        String randomPart = randomLen > 0 ? license.substring(pos, pos + randomLen) : "";
        pos += randomLen;
        String timePart = timeLen > 0 ? license.substring(pos, pos + timeLen) : "";
        pos += timeLen;
        String providedChecksum = license.substring(pos);

        // 重组数据段（注意顺序：类型+指纹+随机+时间）
        String data = typePart + fpPart + randomPart + timePart;

        // 1. 校验设备指纹
        boolean digit = (format == CardFormat.DIGIT_ONLY);
        String expectedFp = CryptoUtil.deviceFingerprint(deviceCode, fpLen, digit);
        if (!expectedFp.equals(fpPart)) return false;

        // 2. 校验HMAC校验码
        String hash = computeHash(data + deviceCode, length);
        String expectedChecksum = digit
                ? CryptoUtil.extractDigits(hash, checksumLen)
                : CryptoUtil.extractBase36(hash, checksumLen);
        return expectedChecksum.equals(providedChecksum);
    }

    private String computeHash(String data, CardLength length) {
        switch (length) {
            case LEN_10: return CryptoUtil.hmacMd5(secretKey, data);
            case LEN_16: return CryptoUtil.hmacSha1(secretKey, data);
            case LEN_32: return CryptoUtil.hmacSha256(secretKey, data);
            default: throw new IllegalArgumentException("不支持的长度");
        }
    }

    /**
     * 获取各段长度 [类型, 指纹, 时间, 随机, 校验]
     * 注意数据段顺序为：类型 + 指纹 + 随机 + 时间
     */
    private int[] getSegments(CardFormat format, CardLength length) {
        boolean digit = (format == CardFormat.DIGIT_ONLY);
        switch (length) {
            case LEN_10:
                return digit ? new int[]{1, 2, 1, 0, 6} : new int[]{1, 2, 1, 0, 6};
            case LEN_16:
                return digit ? new int[]{1, 3, 3, 0, 9} : new int[]{1, 3, 2, 0, 10};
            case LEN_32:
                return digit ? new int[]{1, 4, 6, 5, 16} : new int[]{1, 4, 4, 3, 20};
            default: throw new IllegalArgumentException("不支持的长度");
        }
    }

    // ==================== 解析 ====================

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

    // ==================== 工具 ====================

    public static void validateDeviceCode(String deviceCode) {
        if (!CryptoUtil.isValidDeviceCode(deviceCode)) {
            throw new IllegalArgumentException("设备码必须为16位大写字母和数字组合");
        }
    }
}
