package com.license.ui;

import com.license.core.CardFormat;
import com.license.core.CardLength;
import com.license.core.CardType;
import com.license.core.LicenseGenerator;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 卡密生成器主界面
 * 还原截图中的布局与功能。
 */
public class LicenseGeneratorUI extends JFrame {

    private static final String TITLE = "透明卡密生成器";
    private static final String QQ_GROUP = "QQ交流群: 1031891543";
    private static final String CLOUD_VERIFY = "强大的云验证: epic.t60.top";

    private JTextField keyField;
    private JTextField deviceField;
    private JComboBox<String> cardTypeCombo;
    private JComboBox<String> cardFormatCombo;
    private JComboBox<String> cardLengthCombo;
    private JTextArea resultArea;
    private JLabel timeLabel;
    private Timer clockTimer;

    public LicenseGeneratorUI() {
        super(TITLE);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(480, 720);
        setMinimumSize(new Dimension(420, 640));
        setLocationRelativeTo(null);

        initComponents();
        startClock();
    }

    private void initComponents() {
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(new EmptyBorder(20, 24, 16, 24));
        mainPanel.setBackground(new Color(245, 246, 250));

        // ===== 标题 =====
        JLabel titleLabel = new JLabel(TITLE);
        titleLabel.setFont(new Font("微软雅黑", Font.BOLD, 28));
        titleLabel.setForeground(new Color(30, 40, 60));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainPanel.add(titleLabel);
        mainPanel.add(Box.createVerticalStrut(16));

        // ===== 说明区域 =====
        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setBackground(new Color(220, 235, 245));
        infoPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(180, 210, 230), 1, true),
                new EmptyBorder(12, 16, 12, 16)
        ));
        infoPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        infoPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 160));

        JLabel infoTitle = new JLabel("说明:");
        infoTitle.setFont(new Font("微软雅黑", Font.BOLD, 14));
        infoTitle.setForeground(new Color(30, 50, 80));
        infoPanel.add(infoTitle);

        String[] infoLines = {
                "• 卡密为10位数字串，绑定设备。",
                "• 激活时从用户手机当前时间开始计时。",
                "• 本地验证，无需联网。",
                "• 李贺QQ-2441800534"
        };
        for (String line : infoLines) {
            JLabel lbl = new JLabel(line);
            lbl.setFont(new Font("微软雅黑", Font.PLAIN, 13));
            lbl.setForeground(new Color(50, 70, 100));
            infoPanel.add(lbl);
        }
        mainPanel.add(infoPanel);
        mainPanel.add(Box.createVerticalStrut(12));

        // ===== 当前时间 =====
        timeLabel = new JLabel("当前时间: --");
        timeLabel.setFont(new Font("微软雅黑", Font.PLAIN, 13));
        timeLabel.setForeground(new Color(120, 120, 130));
        timeLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainPanel.add(timeLabel);
        mainPanel.add(Box.createVerticalStrut(16));

        // ===== 表单区域 =====
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(new Color(245, 246, 250));
        formPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // 密钥
        formPanel.add(createFormLabel("密钥:"));
        keyField = new JTextField();
        keyField.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        keyField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        keyField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 205, 215), 1, true),
                new EmptyBorder(6, 12, 6, 12)
        ));
        formPanel.add(keyField);
        formPanel.add(Box.createVerticalStrut(12));

        // 设备码（16位大写字母+数字，由验证dex在目标设备生成，此处仅粘贴输入）
        formPanel.add(createFormLabel("设备码 (从验证界面复制16位大写字母+数字):"));
        deviceField = new JTextField();
        deviceField.setFont(new Font("Consolas", Font.PLAIN, 14));
        deviceField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        deviceField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 205, 215), 1, true),
                new EmptyBorder(6, 12, 6, 12)
        ));
        deviceField.setInputVerifier(new InputVerifier() {
            @Override
            public boolean verify(JComponent input) {
                String text = ((JTextField) input).getText().trim().toUpperCase();
                if (text.isEmpty()) return true;
                return text.matches("[0-9A-Z]{16}");
            }
        });
        formPanel.add(deviceField);
        formPanel.add(Box.createVerticalStrut(12));

        // 卡类型
        formPanel.add(createFormLabel("卡类型:"));
        DefaultComboBoxModel<String> comboModel = new DefaultComboBoxModel<>();
        comboModel.addElement("请选择卡类型");
        for (CardType type : CardType.values()) {
            comboModel.addElement(type.getDisplayText());
        }
        cardTypeCombo = new JComboBox<>(comboModel);
        cardTypeCombo.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        cardTypeCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        cardTypeCombo.setBackground(Color.WHITE);
        formPanel.add(cardTypeCombo);
        formPanel.add(Box.createVerticalStrut(12));

        // 卡密格式
        formPanel.add(createFormLabel("卡密格式:"));
        DefaultComboBoxModel<String> formatModel = new DefaultComboBoxModel<>();
        for (CardFormat fmt : CardFormat.values()) {
            formatModel.addElement(fmt.getDisplayName());
        }
        cardFormatCombo = new JComboBox<>(formatModel);
        cardFormatCombo.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        cardFormatCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        cardFormatCombo.setBackground(Color.WHITE);
        formPanel.add(cardFormatCombo);
        formPanel.add(Box.createVerticalStrut(12));

        // 卡密长度
        formPanel.add(createFormLabel("卡密长度:"));
        DefaultComboBoxModel<String> lengthModel = new DefaultComboBoxModel<>();
        for (CardLength len : CardLength.values()) {
            lengthModel.addElement(len.getDisplayName());
        }
        cardLengthCombo = new JComboBox<>(lengthModel);
        cardLengthCombo.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        cardLengthCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        cardLengthCombo.setBackground(Color.WHITE);
        formPanel.add(cardLengthCombo);
        formPanel.add(Box.createVerticalStrut(20));

        // 生成按钮
        JButton generateBtn = new JButton("生成卡密");
        generateBtn.setFont(new Font("微软雅黑", Font.BOLD, 18));
        generateBtn.setForeground(Color.WHITE);
        generateBtn.setBackground(new Color(60, 130, 220));
        generateBtn.setFocusPainted(false);
        generateBtn.setBorderPainted(false);
        generateBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        generateBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        generateBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        generateBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleGenerate();
            }
        });
        formPanel.add(generateBtn);
        formPanel.add(Box.createVerticalStrut(16));

        mainPanel.add(formPanel);

        // ===== 结果区域 =====
        JPanel resultPanel = new JPanel(new BorderLayout());
        resultPanel.setBackground(new Color(245, 246, 250));
        resultPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        resultPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        resultArea = new JTextArea();
        resultArea.setFont(new Font("Consolas", Font.BOLD, 20));
        resultArea.setForeground(new Color(30, 100, 60));
        resultArea.setBackground(new Color(250, 252, 255));
        resultArea.setEditable(false);
        resultArea.setLineWrap(true);
        resultArea.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 210, 225), 1, true),
                new EmptyBorder(10, 14, 10, 14)
        ));
        resultPanel.add(resultArea, BorderLayout.CENTER);

        JButton copyBtn = new JButton("复制");
        copyBtn.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        copyBtn.setPreferredSize(new Dimension(60, 30));
        copyBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String text = resultArea.getText().trim();
                if (!text.isEmpty()) {
                    Toolkit.getDefaultToolkit().getSystemClipboard()
                            .setContents(new StringSelection(text), null);
                    JOptionPane.showMessageDialog(LicenseGeneratorUI.this,
                            "已复制到剪贴板", "提示", JOptionPane.INFORMATION_MESSAGE);
                }
            }
        });
        JPanel copyWrapper = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        copyWrapper.setBackground(new Color(245, 246, 250));
        copyWrapper.add(copyBtn);
        resultPanel.add(copyWrapper, BorderLayout.SOUTH);

        mainPanel.add(resultPanel);
        mainPanel.add(Box.createVerticalGlue());

        // ===== 底部信息 =====
        JPanel footer = new JPanel();
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBackground(new Color(245, 246, 250));
        footer.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel groupLabel = new JLabel(QQ_GROUP);
        groupLabel.setFont(new Font("微软雅黑", Font.PLAIN, 13));
        groupLabel.setForeground(new Color(130, 130, 140));
        groupLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        footer.add(groupLabel);

        JLabel verifyLabel = new JLabel(CLOUD_VERIFY);
        verifyLabel.setFont(new Font("微软雅黑", Font.PLAIN, 13));
        verifyLabel.setForeground(new Color(60, 130, 220));
        verifyLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        footer.add(verifyLabel);

        mainPanel.add(footer);

        // 滚动包装
        JScrollPane scrollPane = new JScrollPane(mainPanel);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane);
    }

    private JLabel createFormLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("微软雅黑", Font.BOLD, 14));
        label.setForeground(new Color(40, 50, 70));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setBorder(new EmptyBorder(0, 0, 6, 0));
        return label;
    }

    private void handleGenerate() {
        String key = keyField.getText().trim();
        String device = deviceField.getText().trim().toUpperCase();
        int selectedIndex = cardTypeCombo.getSelectedIndex();
        int formatIndex = cardFormatCombo.getSelectedIndex();
        int lengthIndex = cardLengthCombo.getSelectedIndex();

        // 校验
        if (key.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请输入密钥", "输入错误", JOptionPane.WARNING_MESSAGE);
            keyField.requestFocus();
            return;
        }
        if (device.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请输入设备码", "输入错误", JOptionPane.WARNING_MESSAGE);
            deviceField.requestFocus();
            return;
        }
        if (!device.matches("[0-9A-Z]{16}")) {
            JOptionPane.showMessageDialog(this, "设备码必须为16位大写字母和数字组合", "输入错误", JOptionPane.WARNING_MESSAGE);
            deviceField.requestFocus();
            return;
        }
        if (selectedIndex <= 0) {
            JOptionPane.showMessageDialog(this, "请选择卡类型", "输入错误", JOptionPane.WARNING_MESSAGE);
            cardTypeCombo.requestFocus();
            return;
        }

        try {
            CardType cardType = CardType.values()[selectedIndex - 1];
            CardFormat format = CardFormat.values()[formatIndex];
            CardLength length = CardLength.values()[lengthIndex];
            LicenseGenerator generator = new LicenseGenerator(key);
            String license = generator.generate(cardType, device, format, length);

            // 自验证
            boolean valid = generator.validate(license, device);
            String result = license;
            if (!valid) {
                result = license + " (自验证失败!)";
            }
            resultArea.setText(result);

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "生成失败: " + ex.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void startClock() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy/M/d HH:mm:ss");
        clockTimer = new Timer(1000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                timeLabel.setText("当前时间: " + sdf.format(new Date()));
            }
        });
        clockTimer.start();
        timeLabel.setText("当前时间: " + sdf.format(new Date()));
    }

    @Override
    public void dispose() {
        if (clockTimer != null) {
            clockTimer.stop();
        }
        super.dispose();
    }
}
