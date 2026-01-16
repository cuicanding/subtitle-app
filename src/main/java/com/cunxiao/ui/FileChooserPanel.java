package com.cunxiao.ui;

import com.cunxiao.config.AppConfig;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;

/**
 * 文件选择面板
 * 用于选择本地字幕压缩包文件
 */
public class FileChooserPanel extends JPanel {

    private JTextField filePathField;
    private JButton browseButton;
    private File selectedFile;

    public FileChooserPanel() {
        initComponents();
    }

    private void initComponents() {
        setLayout(new BorderLayout(10, 0));
        setBorder(BorderFactory.createTitledBorder("选择字幕文件"));

        // 文件路径输入框
        filePathField = new JTextField();
        filePathField.setEditable(false);
        filePathField.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));

        // 浏览按钮
        browseButton = new JButton("浏览...");
        browseButton.setPreferredSize(new Dimension(100, 30));
        browseButton.addActionListener(e -> browseFile());

        add(filePathField, BorderLayout.CENTER);
        add(browseButton, BorderLayout.EAST);
    }

    /**
     * 打开文件选择对话框
     */
    private void browseFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("选择字幕压缩包");
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);

        // 设置文件过滤器
        FileNameExtensionFilter filter = new FileNameExtensionFilter(
                "压缩包文件 (*.zip, *.rar)", "zip", "rar"
        );
        chooser.setFileFilter(filter);

        // 设置上次的目录
        String lastPath = AppConfig.getInstance().getLastLocalPath();
        if (lastPath != null && !lastPath.isEmpty()) {
            File lastDir = new File(lastPath);
            if (lastDir.exists()) {
                chooser.setCurrentDirectory(lastDir);
            }
        }

        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            selectedFile = chooser.getSelectedFile();
            filePathField.setText(selectedFile.getAbsolutePath());

            // 保存目录
            AppConfig.getInstance().setLastLocalPath(selectedFile.getParent());
            AppConfig.getInstance().save();
        }
    }

    /**
     * 获取选择的文件
     */
    public File getSelectedFile() {
        return selectedFile;
    }

    /**
     * 检查是否已选择文件
     */
    public boolean hasSelectedFile() {
        return selectedFile != null && selectedFile.exists();
    }

    /**
     * 清空选择
     */
    public void clear() {
        selectedFile = null;
        filePathField.setText("");
    }

    /**
     * 设置选中的文件（用于自动下载后填充）
     */
    public void setSelectedFile(File file) {
        this.selectedFile = file;
        if (file != null) {
            filePathField.setText(file.getAbsolutePath());
        } else {
            filePathField.setText("");
        }
    }
}
