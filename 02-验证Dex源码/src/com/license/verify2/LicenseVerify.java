package com.license.verify2;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 卡密验证核心（设备码16位Base36，2格式×3长度=6种算法自动识别）
 *
 * 卡密结构：类型 + 设备码指纹 + 时间/随机 + 校验码
 * 验证时同时校验：设备指纹匹配 + HMAC校验码匹配
 *
 * 使用方式：
 *   1. LicenseVerify.init("你的密钥");
 *   2. String deviceCode = LicenseVerify.getDeviceCode(context);  // 16位Base36
 *   3. VerifyResult result = LicenseVerify.activate(context, userInputCard);
 *   4. if (result.success) { 跳转原入口 }
 *   5. 每次启动: if (LicenseVerify.isValid(context)) { 直接进入 }
 */
public class LicenseVerify {

    public static final int DEVICE_CODE_LENGTH = 16;
    private static final String PREFS_NAME = "license_verify_data";
    private static final String KEY_ACTIVATE_TIME = "activate_time";
    private static final String KEY_CARD_CODE = "card_code";
    private static final String KEY_DEVICE_CODE = "device_code";

    private static String secretKey = null;
    private static String cachedDeviceCode = null;

    // ==================== 初始化 ====================

    public static void init(String key) {
        if (key == null || key.trim().isEmpty()) {
            throw new IllegalArgumentException("密钥不能为空");
        }
        secretKey = key;
    }

    public static boolean isInitialized() { return secretKey != null; }

    private static void checkInit() {
        if (secretKey == null) {
            throw new IllegalStateException("请先调用 LicenseVerify.init(secretKey)");
        }
    }

    // ==================== 设备码（16位Base36，一机一码） ====================

    /** 获取本机16位Base36设备码，基于 ANDROID_ID + 设备指纹 + 型号 + 序列号 哈希生成 */
    public static String getDeviceCode(Context context) {
        if (cachedDeviceCode != null) return cachedDeviceCode;
        cachedDeviceCode = CryptoUtil.generateAndroidDeviceCode(context);
        return cachedDeviceCode;
    }

    // ==================== 应用名 ====================

    public static String getAppName(Context context) {
        try {
            return context.getPackageManager()
                    .getApplicationLabel(context.getApplicationInfo()).toString();
        } catch (Exception e) { return ""; }
    }

    // ==================== 6种算法验证 ====================

    /**
     * 完整验证：自动识别格式长度，校验设备指纹 + HMAC校验码 + 设备绑定
     */
    public static VerifyResult verify(String cardCode, String deviceCode) {
        checkInit();
        if (cardCode == null || cardCode.isEmpty()) {
            return VerifyResult.fail("请输入卡密");
        }
        if (!CryptoUtil.isValidDeviceCode(deviceCode)) {
            return VerifyResult.fail("设备码无效（应为16位大写字母和数字组合）");
        }

        CardFormat format = CardFormat.detect(cardCode);
        CardLength length = CardLength.fromLength(cardCode.length());
        if (format == null) {
            return VerifyResult.fail("卡密包含非法字符（仅支持纯数字或大写字母+数字）");
        }
        if (length == null) {
            return VerifyResult.fail("卡密长度应为10/16/32位，当前" + cardCode.length() + "位");
        }

        try {
            if (!verifyInternal(cardCode, deviceCode, format, length)) {
                return VerifyResult.fail("卡密无效、密钥错误或设备不匹配");
            }
        } catch (Exception e) {
            return VerifyResult.fail("卡密验证异常: " + e.getMessage());
        }

        // 解析卡类型
        CardType cardType;
        try {
            cardType = parseCardTypeInternal(cardCode, format);
        } catch (Exception e) {
            return VerifyResult.fail("未知卡类型");
        }

        VerifyResult result = VerifyResult.ok("验证通过");
        result.cardTypeName = cardType.getName();
        result.durationText = cardType.getDurationText();
        result.boundDeviceCode = deviceCode;
        result.durationMillis = cardType.getDurationMillis();
        result.lifetime = cardType.isLifetime();
        result.formatName = format.getDisplayName();
        result.length = length.getLength();
        return result;
    }

    /** 仅验证格式与校验码（不检查设备绑定），用于解析卡密信息 */
    public static boolean validateFormat(String cardCode, String deviceCode) {
        if (cardCode == null || !CryptoUtil.isValidDeviceCode(deviceCode)) return false;
        CardFormat format = CardFormat.detect(cardCode);
        CardLength length = CardLength.fromLength(cardCode.length());
        if (format == null || length == null) return false;
        try { return verifyInternal(cardCode, deviceCode, format, length); }
        catch (Exception e) { return false; }
    }

    private static boolean verifyInternal(String license, String deviceCode,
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
        String expectedFp = CryptoUtil.deviceFingerprint(deviceCode, fpLen, digit);
        if (!expectedFp.equals(fpPart)) return false;

        // 2. HMAC校验码校验
        String hash = computeHash(data + deviceCode, length);
        String expected = digit ? CryptoUtil.extractDigits(hash, checksumLen)
                : CryptoUtil.extractBase36(hash, checksumLen);
        return expected.equals(providedChecksum);
    }

    private static String computeHash(String data, CardLength length) {
        switch (length) {
            case LEN_10: return CryptoUtil.hmacMd5(secretKey, data);
            case LEN_16: return CryptoUtil.hmacSha1(secretKey, data);
            case LEN_32: return CryptoUtil.hmacSha256(secretKey, data);
            default: throw new IllegalArgumentException("不支持的长度");
        }
    }

    private static int[] getSegments(CardFormat format, CardLength length) {
        boolean digit = (format == CardFormat.DIGIT_ONLY);
        switch (length) {
            case LEN_10: return new int[]{1, 2, 1, 0, 6};
            case LEN_16: return digit ? new int[]{1, 3, 3, 0, 9} : new int[]{1, 3, 2, 0, 10};
            case LEN_32: return digit ? new int[]{1, 4, 6, 5, 16} : new int[]{1, 4, 4, 3, 20};
            default: throw new IllegalArgumentException("不支持的长度");
        }
    }

    // ==================== 解析 ====================

    public static CardType parseCardType(String cardCode, String deviceCode) {
        if (!validateFormat(cardCode, deviceCode)) throw new IllegalArgumentException("卡密无效");
        return parseCardTypeInternal(cardCode, CardFormat.detect(cardCode));
    }

    private static CardType parseCardTypeInternal(String cardCode, CardFormat format) {
        String typeStr = cardCode.substring(0, 1);
        int code = format == CardFormat.DIGIT_ONLY
                ? Integer.parseInt(typeStr) : (int) CryptoUtil.fromBase36(typeStr);
        return CardType.fromCode(code);
    }

    // ==================== 过期时间 ====================

    public static long calculateExpireTime(String cardCode, String deviceCode, long activateTime) {
        CardType type = parseCardType(cardCode, deviceCode);
        if (type.isLifetime()) return Long.MAX_VALUE;
        return activateTime + type.getDurationMillis();
    }

    public static boolean isExpired(String cardCode, String deviceCode, long activateTime, long currentTime) {
        if (parseCardType(cardCode, deviceCode).isLifetime()) return false;
        return currentTime >= calculateExpireTime(cardCode, deviceCode, activateTime);
    }

    public static String getRemainingTimeText(String cardCode, String deviceCode,
                                                long activateTime, long currentTime) {
        CardType type = parseCardType(cardCode, deviceCode);
        if (type.isLifetime()) return "永久有效";
        long remain = calculateExpireTime(cardCode, deviceCode, activateTime) - currentTime;
        if (remain <= 0) return "已过期";
        long days = remain / 86400000L;
        long hours = (remain % 86400000L) / 3600000L;
        long minutes = (remain % 3600000L) / 60000L;
        if (days > 0) return String.format(Locale.getDefault(), "还剩 %d天%d小时%d分", days, hours, minutes);
        if (hours > 0) return String.format(Locale.getDefault(), "还剩 %d小时%d分", hours, minutes);
        return String.format(Locale.getDefault(), "还剩 %d分", minutes);
    }

    public static String formatExpireTime(long expireTime) {
        if (expireTime == Long.MAX_VALUE) return "永久";
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                .format(new Date(expireTime));
    }

    // ==================== 激活管理 ====================

    private static SharedPreferences getPrefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** 验证并激活卡密，存储激活时间 */
    public static VerifyResult activate(Context context, String cardCode) {
        String deviceCode = getDeviceCode(context);
        VerifyResult result = verify(cardCode, deviceCode);
        if (!result.success) return result;

        long now = System.currentTimeMillis();
        result.expireTime = calculateExpireTime(cardCode, deviceCode, now);
        getPrefs(context).edit()
                .putLong(KEY_ACTIVATE_TIME, now)
                .putString(KEY_CARD_CODE, cardCode)
                .putString(KEY_DEVICE_CODE, deviceCode)
                .apply();
        result.message = "激活成功，" + result.durationText;
        return result;
    }

    public static boolean isActivated(Context context) {
        return getPrefs(context).contains(KEY_ACTIVATE_TIME);
    }

    public static long getActivateTime(Context context) {
        return getPrefs(context).getLong(KEY_ACTIVATE_TIME, 0);
    }

    public static String getCurrentCardCode(Context context) {
        return getPrefs(context).getString(KEY_CARD_CODE, null);
    }

    public static String getActivatedDeviceCode(Context context) {
        return getPrefs(context).getString(KEY_DEVICE_CODE, null);
    }

    /** 当前是否有效（已激活+未过期+设备一致） */
    public static boolean isValid(Context context) {
        if (!isActivated(context)) return false;
        String cardCode = getCurrentCardCode(context);
        String activatedDevice = getActivatedDeviceCode(context);
        String currentDevice = getDeviceCode(context);
        long activateTime = getActivateTime(context);
        if (cardCode == null || activateTime == 0) return false;
        if (activatedDevice != null && !activatedDevice.equals(currentDevice)) return false;
        if (!validateFormat(cardCode, currentDevice)) return false;
        return !isExpired(cardCode, currentDevice, activateTime, System.currentTimeMillis());
    }

    public static String getCurrentRemainingText(Context context) {
        if (!isActivated(context)) return "未激活";
        String cardCode = getCurrentCardCode(context);
        String deviceCode = getDeviceCode(context);
        return getRemainingTimeText(cardCode, deviceCode, getActivateTime(context), System.currentTimeMillis());
    }

    public static String getCurrentExpireText(Context context) {
        if (!isActivated(context)) return "未激活";
        String cardCode = getCurrentCardCode(context);
        String deviceCode = getDeviceCode(context);
        return formatExpireTime(calculateExpireTime(cardCode, deviceCode, getActivateTime(context)));
    }

    public static void clearActivation(Context context) {
        getPrefs(context).edit().clear().apply();
    }
}
