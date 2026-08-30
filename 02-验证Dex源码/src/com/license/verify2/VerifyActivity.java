package com.license.verify2;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * 卡密验证Activity —— 作为软件启动入口，验证成功后跳转原入口。
 *
 * ========== 对接时需要修改的地方 ==========
 * 1. SECRET_KEY      : 与卡密生成器使用相同的密钥
 * 2. TARGET_ACTIVITY : 验证成功后跳转的原入口Activity完整类名
 *                      （如 "com.example.yoloaim.MainActivity"）
 * 3. AndroidManifest.xml: 将本Activity设为 LAUNCHER，原入口去掉 LAUNCHER
 * ==========================================
 */
public class VerifyActivity extends Activity {

    // ==================== 【对接配置项 - 请修改】 ====================

    /** 密钥（必须与卡密生成器使用相同的密钥） */
    private static final String SECRET_KEY = "你的密钥";

    /**
     * 验证成功后跳转的目标Activity完整类名。
     * 填写软件原来的入口Activity，例如："com.example.yoloaim.MainActivity"
     */
    private static final String TARGET_ACTIVITY = "com.example.yoloaim.MainActivity";

    // ==================================================================

    private EditText cardInput;
    private String deviceCode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 初始化密钥
        try {
            LicenseVerify.init(SECRET_KEY);
        } catch (Exception e) {
            Toast.makeText(this, "密钥配置错误: " + e.getMessage(), Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        // 已激活且未过期 → 直接跳转原入口
        if (LicenseVerify.isValid(this)) {
            jumpToTarget();
            return;
        }

        deviceCode = LicenseVerify.getDeviceCode(this);
        buildUI();
    }

    // ==================== UI构建 ====================

    private void buildUI() {
        // 根布局
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFF0F2F5);
        root.setGravity(Gravity.CENTER);
        int pad = dp(24);
        root.setPadding(pad, pad, pad, pad);

        // 卡片容器
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundDrawable(roundRect(0xFFFFFFFF, dp(20)));
        card.setPadding(dp(24), dp(32), dp(24), dp(24));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        card.setLayoutParams(cardLp);

        // ---- 应用名 + 标题 ----
        String appName = LicenseVerify.getAppName(this);
        if (appName == null || appName.isEmpty()) appName = "应用";

        TextView appNameView = new TextView(this);
        appNameView.setText(appName);
        appNameView.setTextSize(32);
        appNameView.setTypeface(null, Typeface.BOLD);
        appNameView.setTextColor(0xFF1A1A2E);
        appNameView.setGravity(Gravity.CENTER);
        card.addView(appNameView);

        TextView titleView = new TextView(this);
        titleView.setText("请输入卡密");
        titleView.setTextSize(16);
        titleView.setTextColor(0xFF888899);
        titleView.setGravity(Gravity.CENTER);
        titleView.setPadding(0, dp(8), 0, dp(24));
        card.addView(titleView);

        // ---- 设备码行 ----
        LinearLayout deviceRow = new LinearLayout(this);
        deviceRow.setOrientation(LinearLayout.HORIZONTAL);
        deviceRow.setGravity(Gravity.CENTER_VERTICAL);
        deviceRow.setPadding(dp(12), dp(10), dp(12), dp(10));
        deviceRow.setBackgroundDrawable(roundRect(0xFFF5F6FA, dp(12)));

        TextView deviceLabel = new TextView(this);
        deviceLabel.setText("设备码");
        deviceLabel.setTextSize(14);
        deviceLabel.setTextColor(0xFF555566);
        deviceRow.addView(deviceLabel);

        deviceRow.addView(spacer(0, 0, 1f));

        TextView deviceValue = new TextView(this);
        deviceValue.setText(deviceCode);
        deviceValue.setTextSize(14);
        deviceValue.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        deviceValue.setTextColor(0xFF3C82DC);
        deviceValue.setPadding(dp(10), dp(4), dp(10), dp(4));
        deviceValue.setBackgroundDrawable(roundRect(0xFFE8F0FE, dp(8)));
        deviceRow.addView(deviceValue);

        Button copyBtn = new Button(this);
        copyBtn.setText("复制");
        copyBtn.setTextSize(13);
        copyBtn.setTextColor(0xFF3C82DC);
        copyBtn.setBackgroundColor(Color.TRANSPARENT);
        copyBtn.setPadding(dp(8), 0, dp(8), 0);
        copyBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copyToClipboard(deviceCode);
                Toast.makeText(VerifyActivity.this, "设备码已复制", Toast.LENGTH_SHORT).show();
            }
        });
        deviceRow.addView(copyBtn);

        card.addView(deviceRow);
        card.addView(spacer(0, dp(16), 0f));

        // ---- 卡密输入框 ----
        cardInput = new EditText(this);
        cardInput.setHint("请输入卡密（长按自动粘贴）");
        cardInput.setTextSize(16);
        cardInput.setTextColor(0xFF1A1A2E);
        cardInput.setHintTextColor(0xFFAAAAAA);
        cardInput.setBackgroundDrawable(roundRect(0xFFF5F6FA, dp(12)));
        cardInput.setPadding(dp(16), dp(14), dp(16), dp(14));
        cardInput.setSingleLine(true);
        cardInput.setGravity(Gravity.CENTER);
        // 允许大写字母和数字
        cardInput.setKeyListener(android.text.method.DigitsKeyListener.getInstance(
                "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ"));
        cardInput.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(32),
                new InputFilter.AllCaps()
        });
        // 长按粘贴
        cardInput.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null && cm.getPrimaryClip() != null && cm.getPrimaryClip().getItemCount() > 0) {
                    CharSequence paste = cm.getPrimaryClip().getItemAt(0).coerceToText(VerifyActivity.this);
                    if (paste != null) {
                        cardInput.setText(paste.toString().trim().toUpperCase());
                        cardInput.setSelection(cardInput.getText().length());
                        Toast.makeText(VerifyActivity.this, "已粘贴", Toast.LENGTH_SHORT).show();
                        return true;
                    }
                }
                return false;
            }
        });
        card.addView(cardInput);
        card.addView(spacer(0, dp(20), 0f));

        // ---- 按钮行 ----
        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        Button exitBtn = new Button(this);
        exitBtn.setText("退出");
        exitBtn.setTextSize(17);
        exitBtn.setTypeface(null, Typeface.BOLD);
        exitBtn.setTextColor(0xFFE53935);
        exitBtn.setBackgroundDrawable(roundRect(0xFFFFFFFF, dp(12)));
        exitBtn.setPadding(0, dp(12), 0, dp(12));
        LinearLayout.LayoutParams exitLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        exitLp.setMargins(0, 0, dp(8), 0);
        exitBtn.setLayoutParams(exitLp);
        exitBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        btnRow.addView(exitBtn);

        Button verifyBtn = new Button(this);
        verifyBtn.setText("验证");
        verifyBtn.setTextSize(17);
        verifyBtn.setTypeface(null, Typeface.BOLD);
        verifyBtn.setTextColor(0xFFFFFFFF);
        verifyBtn.setBackgroundDrawable(roundRect(0xFF3C82DC, dp(12)));
        verifyBtn.setPadding(0, dp(12), 0, dp(12));
        LinearLayout.LayoutParams verifyLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        verifyLp.setMargins(dp(8), 0, 0, 0);
        verifyBtn.setLayoutParams(verifyLp);
        verifyBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleVerify();
            }
        });
        btnRow.addView(verifyBtn);

        card.addView(btnRow);

        root.addView(card);
        setContentView(root);
    }

    // ==================== 验证逻辑 ====================

    private void handleVerify() {
        String input = cardInput.getText().toString().trim().toUpperCase();
        if (input.isEmpty()) {
            Toast.makeText(this, "请输入卡密", Toast.LENGTH_SHORT).show();
            return;
        }

        VerifyResult result = LicenseVerify.activate(this, input);
        if (result.success) {
            String msg = "验证成功：" + result.cardTypeName + " (" + result.durationText + ")";
            if (result.lifetime) {
                msg = "验证成功：终身卡";
            }
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            // 延迟跳转，让用户看到成功提示
            new android.os.Handler(LooperHelper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    jumpToTarget();
                }
            }, 800);
        } else {
            Toast.makeText(this, result.message, Toast.LENGTH_LONG).show();
            cardInput.setText("");
        }
    }

    /** 跳转到原入口Activity */
    private void jumpToTarget() {
        try {
            Intent intent = new Intent();
            intent.setClassName(getPackageName(), TARGET_ACTIVITY);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        } catch (Exception e) {
            Toast.makeText(this, "跳转失败，请检查 TARGET_ACTIVITY 配置: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    // ==================== 工具方法 ====================

    private void copyToClipboard(String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("设备码", text));
        }
    }

    private GradientDrawable roundRect(int color, int radius) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(color);
        gd.setCornerRadius(radius);
        return gd;
    }

    private View spacer(int w, int h, float weight) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(w, h, weight));
        return v;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    /** 辅助类，避免在API较低设备上直接引用android.os.Looper.getMainLooper()的问题 */
    private static class LooperHelper {
        static android.os.Looper getMainLooper() {
            return android.os.Looper.getMainLooper();
        }
    }
}
