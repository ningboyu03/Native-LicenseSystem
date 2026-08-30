package com.license.generator.core;

/** 卡密长度 */
public enum CardLength {

    LEN_10(10, "10位"),
    LEN_16(16, "16位"),
    LEN_32(32, "32位");

    private final int length;
    private final String displayName;

    CardLength(int length, String displayName) {
        this.length = length;
        this.displayName = displayName;
    }

    public int getLength() { return length; }
    public String getDisplayName() { return displayName; }

    public static CardLength fromLength(int len) {
        for (CardLength cl : values()) {
            if (cl.length == len) return cl;
        }
        return null;
    }
}
