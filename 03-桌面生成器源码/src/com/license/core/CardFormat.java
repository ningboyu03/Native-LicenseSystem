package com.license.core;

/**
 * 卡密格式
 */
public enum CardFormat {

    DIGIT_ONLY("纯数字", "0123456789"),
    ALPHA_NUMERIC("大写字母+数字", "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ");

    private final String displayName;
    private final String charset;

    CardFormat(String displayName, String charset) {
        this.displayName = displayName;
        this.charset = charset;
    }

    public String getDisplayName() { return displayName; }
    public String getCharset() { return charset; }

    /** 检测字符串是否符合本格式（所有字符都在字符集中） */
    public boolean matches(String text) {
        if (text == null || text.isEmpty()) return false;
        for (char c : text.toCharArray()) {
            if (charset.indexOf(c) < 0) return false;
        }
        return true;
    }

    /** 自动检测卡密格式：全数字→DIGIT_ONLY，含字母→ALPHA_NUMERIC */
    public static CardFormat detect(String license) {
        if (license == null) return null;
        if (DIGIT_ONLY.matches(license)) return DIGIT_ONLY;
        if (ALPHA_NUMERIC.matches(license)) return ALPHA_NUMERIC;
        return null;
    }
}
