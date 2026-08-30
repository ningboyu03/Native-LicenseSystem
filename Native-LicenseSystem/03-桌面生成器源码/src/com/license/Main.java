package com.license;

import com.license.ui.LicenseGeneratorUI;

import javax.swing.*;

/**
 * 程序入口
 */
public class Main {

    public static void main(String[] args) {
        // 使用系统外观
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // 忽略，使用默认外观
        }

        // 在 EDT 线程中启动 GUI
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                new LicenseGeneratorUI().setVisible(true);
            }
        });
    }
}
