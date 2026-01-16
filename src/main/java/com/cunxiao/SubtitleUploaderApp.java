package com.cunxiao;

import com.cunxiao.ui.MainWindow;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;

/**
 * 字幕上传工具 - 主入口
 * 
 * 功能：
 * 1. 选择本地字幕压缩包（ZIP/RAR）
 * 2. 输入媒体名称、年份、类型
 * 3. 浏览WebDAV远程目录
 * 4. 解压、重命名、上传字幕文件
 */
public class SubtitleUploaderApp {

    public static void main(String[] args) {
        // 设置FlatLaf主题
        try {
            FlatLightLaf.setup();
            UIManager.put("Button.arc", 5);
            UIManager.put("Component.arc", 5);
            UIManager.put("TextComponent.arc", 5);
        } catch (Exception e) {
            System.err.println("无法设置FlatLaf主题: " + e.getMessage());
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ex) {
                // 忽略
            }
        }

        // 在EDT线程中启动GUI
        SwingUtilities.invokeLater(() -> {
            MainWindow mainWindow = new MainWindow();
            mainWindow.showWindow();
        });
    }
}
