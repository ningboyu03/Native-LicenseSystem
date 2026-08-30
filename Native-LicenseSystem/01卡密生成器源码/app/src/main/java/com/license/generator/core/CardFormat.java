package com.license.generator.core;

/** 卡密格式 */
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

    public boolean matches(String text) {
        if (text == null || text.isEmpty()) return false;
        for (char c : text.toCharArray()) {
            if (charset.indexOf(c) < 0) return false;
        }
        return true;
    }

    public static CardFormat detect(String license) {
        if (license == null) return null;
        if (DIGIT_ONLY.matches(license)) return DIGIT_ONLY;
        if (ALPHA_NUMERIC.matches(license)) return ALPHA_NUMERIC;
        return null;
    }
}
