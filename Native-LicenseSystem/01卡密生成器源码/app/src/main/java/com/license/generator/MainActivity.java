package com.license.generator;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.license.generator.core.CardFormat;
import com.license.generator.core.CardLength;
import com.license.generator.core.CardType;
import com.license.generator.core.LicenseGenerator;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 卡密生成器主界面（纯代码构建UI）
 * 支持 2 格式 × 3 长度 = 6 种算法，密钥自动保存。
 */
public class MainActivity extends Activity {

    private static final SimpleDateFormat SDF =
            new SimpleDateFormat("yyyy/M/d HH:mm:ss", Locale.getDefault());

    private static final String PREFS_NAME = "license_generator_prefs";
    private static final String KEY_SAVED_SECRET = "saved_secret_key";

    private EditText keyField;
    private EditText deviceField;
    private Spinner cardTypeSpinner;
    private Spinner cardFormatSpinner;
    private Spinner cardLengthSpinner;
    private TextView resultView;
    private TextView timeView;
    private Handler handler;
    private Runnable clockRunnable;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        handler = new Handler(Looper.getMainLooper());
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        // 根布局：ScrollView
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(0xFFF5F6FA);
        scrollView.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, dp(24), pad, dp(16));
        scrollView.addView(root);

        // ===== 标题 =====
        TextView title = new TextView(this);
        title.setText("卡密生成器");
        title.setTextSize(26);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(0xFF1E283C);
        title.setGravity(Gravity.CENTER);
        root.addView(title);
        root.addView(space(16));

        // ===== 说明区域 =====
        LinearLayout infoBox = new LinearLayout(this);
        infoBox.setOrientation(LinearLayout.VERTICAL);
        infoBox.setBackgroundColor(0xFFDCEBF5);
        int infoPad = dp(14);
        infoBox.setPadding(infoPad, infoPad, infoPad, infoPad);
        LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        infoBox.setLayoutParams(infoLp);

        TextView infoTitle = new TextView(this);
        infoTitle.setText("Tips:");
        infoTitle.setTextSize(15);
        infoTitle.setTypeface(null, Typeface.BOLD);
        infoTitle.setTextColor(0xFF1E3250);
        infoBox.addView(infoTitle);

        String[] infoLines = {
                "• 支持纯数字 / 大写字母+数字 两种格式",
                "• 支持 10位 / 16位 / 32位 三种长度，共6种算法",
                "• 卡密绑定设备，激活时从当前时间开始计时",
                "• 密钥自动保存，下次启动自动填充，点击下方按钮以清除已保存的密钥",
        };
        for (String line : infoLines) {
            TextView tv = new TextView(this);
            tv.setText(line);
            tv.setTextSize(13);
            tv.setTextColor(0xFF324664);
            tv.setPadding(0, dp(2), 0, dp(2));
            infoBox.addView(tv);
        }
        root.addView(infoBox);
        root.addView(space(12));

        // ===== 当前时间 =====
        timeView = new TextView(this);
        timeView.setText("当前时间: --");
        timeView.setTextSize(13);
        timeView.setTextColor(0xFF787882);
        timeView.setGravity(Gravity.CENTER);
        root.addView(timeView);
        root.addView(space(16));

        // ===== 表单区域 =====
        LinearLayout formPanel = new LinearLayout(this);
        formPanel.setOrientation(LinearLayout.VERTICAL);
        formPanel.setBackgroundColor(0xFFF5F6FA);

        // 密钥
        formPanel.addView(makeLabel("密钥:"));
        keyField = new EditText(this);
        keyField.setHint("请输入您的密钥（自动保存）");
        keyField.setTextSize(15);
        keyField.setBackgroundColor(0xFFFFFFFF);
        keyField.setPadding(dp(12), dp(10), dp(12), dp(10));
        keyField.setSingleLine(true);
        formPanel.addView(keyField);
        formPanel.addView(space(12));

        // 设备码（16位大写字母+数字，由验证dex在目标设备生成，此处仅粘贴输入）
        formPanel.addView(makeLabel("设备码 (从验证界面复制16位大写字母+数字):"));
        deviceField = new EditText(this);
        deviceField.setHint("粘贴目标设备的16位设备码");
        deviceField.setTextSize(14);
        deviceField.setTypeface(Typeface.MONOSPACE);
        deviceField.setBackgroundColor(0xFFFFFFFF);
        deviceField.setPadding(dp(12), dp(10), dp(12), dp(10));
        deviceField.setSingleLine(true);
        deviceField.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(16),
                new InputFilter.AllCaps()
        });
        formPanel.addView(deviceField);
        formPanel.addView(space(12));

        // 卡类型
        formPanel.addView(makeLabel("卡类型:"));
        List<String> cardItems = new ArrayList<>();
        cardItems.add("请选择卡类型");
        for (CardType type : CardType.values()) {
            cardItems.add(type.getDisplayText());
        }
        cardTypeSpinner = new Spinner(this);
        cardTypeSpinner.setBackgroundColor(0xFFFFFFFF);
        cardTypeSpinner.setPadding(dp(12), dp(4), dp(12), dp(4));
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, cardItems);
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        cardTypeSpinner.setAdapter(typeAdapter);
        formPanel.addView(cardTypeSpinner);
        formPanel.addView(space(12));

        // 卡密格式
        formPanel.addView(makeLabel("卡密格式:"));
        List<String> formatItems = new ArrayList<>();
        for (CardFormat fmt : CardFormat.values()) {
            formatItems.add(fmt.getDisplayName());
        }
        cardFormatSpinner = new Spinner(this);
        cardFormatSpinner.setBackgroundColor(0xFFFFFFFF);
        cardFormatSpinner.setPadding(dp(12), dp(4), dp(12), dp(4));
        ArrayAdapter<String> fmtAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, formatItems);
        fmtAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        cardFormatSpinner.setAdapter(fmtAdapter);
        formPanel.addView(cardFormatSpinner);
        formPanel.addView(space(12));

        // 卡密长度
        formPanel.addView(makeLabel("卡密长度:"));
        List<String> lengthItems = new ArrayList<>();
        for (CardLength len : CardLength.values()) {
            lengthItems.add(len.getDisplayName());
        }
        cardLengthSpinner = new Spinner(this);
        cardLengthSpinner.setBackgroundColor(0xFFFFFFFF);
        cardLengthSpinner.setPadding(dp(12), dp(4), dp(12), dp(4));
        ArrayAdapter<String> lenAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, lengthItems);
        lenAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        cardLengthSpinner.setAdapter(lenAdapter);
        formPanel.addView(cardLengthSpinner);
        formPanel.addView(space(20));

        // 生成按钮
        Button generateBtn = new Button(this);
        generateBtn.setText("生成卡密");
        generateBtn.setTextSize(18);
        generateBtn.setTypeface(null, Typeface.BOLD);
        generateBtn.setTextColor(0xFFFFFFFF);
        generateBtn.setBackgroundColor(0xFF3C82DC);
        generateBtn.setPadding(0, dp(12), 0, dp(12));
        generateBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleGenerate();
            }
        });
        formPanel.addView(generateBtn);
        formPanel.addView(space(16));

        root.addView(formPanel);

        // ===== 结果区域 =====
        LinearLayout resultBox = new LinearLayout(this);
        resultBox.setOrientation(LinearLayout.VERTICAL);
        resultBox.setBackgroundColor(0xFFFAFCFF);
        resultBox.setPadding(dp(14), dp(12), dp(14), dp(12));
        root.addView(resultBox);

        resultView = new TextView(this);
        resultView.setText("卡密将显示在这里");
        resultView.setTextSize(18);
        resultView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        resultView.setTextColor(0xFF1E643C);
        resultView.setGravity(Gravity.CENTER);
        resultView.setPadding(0, dp(4), 0, dp(8));
        resultBox.addView(resultView);

        // 复制 + 清除密钥 按钮行
        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(Gravity.END);

        Button clearKeyBtn = new Button(this);
        clearKeyBtn.setText("清除密钥");
        clearKeyBtn.setTextSize(12);
        clearKeyBtn.setTextColor(0xFFE53935);
        clearKeyBtn.setBackgroundColor(0x00000000);
        clearKeyBtn.setPadding(dp(8), 0, dp(8), 0);
        clearKeyBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.edit().remove(KEY_SAVED_SECRET).apply();
                keyField.setText("");
                Toast.makeText(MainActivity.this, "已清除保存的密钥", Toast.LENGTH_SHORT).show();
            }
        });
        btnRow.addView(clearKeyBtn);

        Button copyBtn = new Button(this);
        copyBtn.setText("复制卡密");
        copyBtn.setTextSize(13);
        copyBtn.setTextColor(0xFFFFFFFF);
        copyBtn.setBackgroundColor(0xFF5A9EE8);
        copyBtn.setPadding(dp(12), dp(6), dp(12), dp(6));
        LinearLayout.LayoutParams copyLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        copyLp.setMargins(dp(8), 0, 0, 0);
        copyBtn.setLayoutParams(copyLp);
        copyBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String text = resultView.getText().toString();
                if (text != null && !text.isEmpty() && !text.equals("卡密将显示在这里")
                        && !text.contains("自验证失败")) {
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText("卡密", text));
                    Toast.makeText(MainActivity.this, "已复制到剪贴板", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(MainActivity.this, "没有可复制的卡密", Toast.LENGTH_SHORT).show();
                }
            }
        });
        btnRow.addView(copyBtn);
        resultBox.addView(btnRow);

        root.addView(space(24));

        // ===== 底部信息 =====
        TextView groupLabel = new TextView(this);
        groupLabel.setText("");
        groupLabel.setTextSize(13);
        groupLabel.setTextColor(0xFF82828C);
        groupLabel.setGravity(Gravity.CENTER);
        root.addView(groupLabel);
        root.addView(space(4));

        TextView verifyLabel = new TextView(this);
        verifyLabel.setText("");
        verifyLabel.setTextSize(13);
        verifyLabel.setTextColor(0xFF3C82DC);
        verifyLabel.setGravity(Gravity.CENTER);
        root.addView(verifyLabel);

        setContentView(scrollView);

        // 加载已保存的密钥
        loadSavedKey();
        startClock();
    }

    // ==================== 密钥保存/加载 ====================

    private void loadSavedKey() {
        String savedKey = prefs.getString(KEY_SAVED_SECRET, null);
        if (savedKey != null && !savedKey.isEmpty()) {
            keyField.setText(savedKey);
            keyField.setSelection(savedKey.length());
        }
    }

    private void saveKey(String key) {
        prefs.edit().putString(KEY_SAVED_SECRET, key).apply();
    }

    // ==================== 生成逻辑 ====================

    private void handleGenerate() {
        String key = keyField.getText().toString().trim();
        String device = deviceField.getText().toString().trim().toUpperCase();
        int typePos = cardTypeSpinner.getSelectedItemPosition();
        int formatPos = cardFormatSpinner.getSelectedItemPosition();
        int lengthPos = cardLengthSpinner.getSelectedItemPosition();

        if (key.isEmpty()) {
            toast("请输入密钥");
            keyField.requestFocus();
            return;
        }
        if (device.isEmpty()) {
            toast("请输入设备码");
            deviceField.requestFocus();
            return;
        }
        if (!device.matches("[0-9A-Z]{16}")) {
            toast("设备码必须为16位大写字母和数字组合");
            deviceField.requestFocus();
            return;
        }
        if (typePos <= 0) {
            toast("请选择卡类型");
            cardTypeSpinner.performClick();
            return;
        }

        try {
            CardType cardType = CardType.values()[typePos - 1];
            CardFormat format = CardFormat.values()[formatPos];
            CardLength length = CardLength.values()[lengthPos];

            LicenseGenerator generator = new LicenseGenerator(key);
            String license = generator.generate(cardType, device, format, length);
            boolean valid = generator.validate(license, device);

            // 自动保存密钥
            saveKey(key);

            // 根据长度调整显示字体
            if (license.length() >= 32) {
                resultView.setTextSize(14);
            } else if (license.length() >= 16) {
                resultView.setTextSize(16);
            } else {
                resultView.setTextSize(20);
            }

            resultView.setText(valid ? license : license + " (自验证失败!)");
            if (valid) {
                toast("生成成功，密钥已保存");
            }
        } catch (Exception e) {
            toast("生成失败: " + e.getMessage());
        }
    }

    // ==================== 工具方法 ====================

    private TextView makeLabel(String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(15);
        label.setTypeface(null, Typeface.BOLD);
        label.setTextColor(0xFF283246);
        label.setPadding(0, 0, 0, dp(6));
        return label;
    }

    private View space(int dp) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(dp)));
        return v;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private void startClock() {
        clockRunnable = new Runnable() {
            @Override
            public void run() {
                timeView.setText("当前时间: " + SDF.format(new Date()));
                handler.postDelayed(this, 1000);
            }
        };
        handler.post(clockRunnable);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (handler != null && clockRunnable != null) {
            handler.removeCallbacks(clockRunnable);
        }
    }
}
