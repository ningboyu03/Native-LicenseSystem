package com.license.verify2;

/** 卡密验证结果 */
public class VerifyResult {

    public boolean success;
    public String message;
    public String cardTypeName;
    public String durationText;
    public String boundDeviceCode;
    public long durationMillis;
    public boolean lifetime;
    public long expireTime;
    public String formatName;
    public int length;

    public VerifyResult() {}

    public VerifyResult(boolean success, String message) {
        this.success = success;
        this.message = message;
    }

    public static VerifyResult ok(String message) { return new VerifyResult(true, message); }
    public static VerifyResult fail(String message) { return new VerifyResult(false, message); }

    @Override
    public String toString() {
        return "VerifyResult{success=" + success + ", message='" + message + '\''
                + ", cardType='" + cardTypeName + "', duration='" + durationText + '\''
                + ", format='" + formatName + "', length=" + length + '}';
    }
}
