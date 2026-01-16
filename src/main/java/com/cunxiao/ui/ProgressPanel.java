package com.cunxiao.ui;

import javax.swing.*;
import java.awt.*;

/**
 * 进度显示面板
 * 显示处理进度和日志信息
 */
public class ProgressPanel extends JPanel {

    private JProgressBar progressBar;
    private JTextArea logArea;
    private JScrollPane scrollPane;

    public ProgressPanel() {
        initComponents();
    }

    private void initComponents() {
        setLayout(new BorderLayout(5, 5));
        setBorder(BorderFactory.createTitledBorder("处理进度"));

        // 进度条
        progressBar = new JProgressBar();
        progressBar.setStringPainted(true);
        progressBar.setString("就绪");

        // 日志区域
        logArea = new JTextArea(8, 40);
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);

        scrollPane = new JScrollPane(logArea);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);

        add(progressBar, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
    }

    /**
     * 添加日志
     */
    public void addLog(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(message + "\n");
            // 自动滚动到底部
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    /**
     * 设置进度条状态
     */
    public void setProgress(String message) {
        SwingUtilities.invokeLater(() -> {
            progressBar.setString(message);
        });
    }

    /**
     * 设置进度条为不确定状态
     */
    public void setIndeterminate(boolean indeterminate) {
        SwingUtilities.invokeLater(() -> {
            progressBar.setIndeterminate(indeterminate);
        });
    }

    /**
     * 设置进度值
     */
    public void setValue(int value) {
        SwingUtilities.invokeLater(() -> {
            progressBar.setValue(value);
        });
    }

    /**
     * 设置进度条最大值
     */
    public void setMaximum(int max) {
        SwingUtilities.invokeLater(() -> {
            progressBar.setMaximum(max);
        });
    }

    /**
     * 清空日志
     */
    public void clearLog() {
        SwingUtilities.invokeLater(() -> {
            logArea.setText("");
        });
    }

    /**
     * 重置状态
     */
    public void reset() {
        SwingUtilities.invokeLater(() -> {
            progressBar.setIndeterminate(false);
            progressBar.setValue(0);
            progressBar.setString("就绪");
            logArea.setText("");
        });
    }

    /**
     * 显示完成状态
     */
    public void showComplete(boolean success) {
        SwingUtilities.invokeLater(() -> {
            progressBar.setIndeterminate(false);
            progressBar.setValue(progressBar.getMaximum());
            if (success) {
                progressBar.setString("完成");
            } else {
                progressBar.setString("失败");
            }
        });
    }
}
