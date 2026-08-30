package com.license.core;

/**
 * 卡类型枚举
 * 每种卡对应一个编号(0-9)和有效时长（毫秒），终身卡为 -1 表示永久。
 */
public enum CardType {

    MINUTE_CARD(0, "分钟卡", "1分钟", 1L * 60 * 1000),
    HOUR_CARD(1, "小时卡", "1小时", 1L * 60 * 60 * 1000),
    DAY_CARD(2, "天卡", "1天", 1L * 24 * 60 * 60 * 1000),
    WEEK_CARD(3, "周卡", "7天", 7L * 24 * 60 * 60 * 1000),
    MONTH_CARD(4, "月卡", "30天", 30L * 24 * 60 * 60 * 1000),
    QUARTER_CARD(5, "季卡", "90天", 90L * 24 * 60 * 60 * 1000),
    HALF_YEAR_CARD(6, "半年卡", "180天", 180L * 24 * 60 * 60 * 1000),
    YEAR_CARD(7, "年卡", "365天", 365L * 24 * 60 * 60 * 1000),
    LIFETIME_CARD(8, "终身卡", "永久", -1L),
    CUSTOM_CARD(9, "自定义卡", "自定义", -2L);

    private final int code;
    private final String name;
    private final String durationText;
    private final long durationMillis;

    CardType(int code, String name, String durationText, long durationMillis) {
        this.code = code;
        this.name = name;
        this.durationText = durationText;
        this.durationMillis = durationMillis;
    }

    public int getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getDurationText() {
        return durationText;
    }

    public long getDurationMillis() {
        return durationMillis;
    }

    /** 是否为永久卡 */
    public boolean isLifetime() {
        return durationMillis == -1L;
    }

    /** 下拉框显示文本 */
    public String getDisplayText() {
        return name + " (" + durationText + ")";
    }

    /** 根据编号查找卡类型 */
    public static CardType fromCode(int code) {
        for (CardType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知卡类型编号: " + code);
    }

    /** 根据显示文本查找卡类型 */
    public static CardType fromDisplayText(String text) {
        for (CardType type : values()) {
            if (type.getDisplayText().equals(text)) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知卡类型: " + text);
    }
}
