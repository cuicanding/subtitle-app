package com.cunxiao.ui;

import com.cunxiao.model.MediaInfo;
import com.cunxiao.model.SubtitleDetail;
import com.cunxiao.model.SubtitleSearchResult;
import com.cunxiao.service.SubtitleProcessor;
import com.cunxiao.service.SubtitleProcessor.ProcessResult;
import com.cunxiao.service.SubtitleSearchService;
import com.cunxiao.service.WebDavService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.List;

/**
 * 主窗口
 * 组合所有UI组件，提供完整的用户界面
 */
public class MainWindow extends JFrame {

    private static final Logger logger = LoggerFactory.getLogger(MainWindow.class);

    private FileChooserPanel fileChooserPanel;
    private MediaInfoPanel mediaInfoPanel;
    private WebDavBrowserPanel webDavBrowserPanel;
    private ProgressPanel progressPanel;
    private JButton confirmButton;
    private JButton downloadButton;
    private JButton cancelButton;
    
    private SubtitleSearchService searchService;

    public MainWindow() {
        searchService = new SubtitleSearchService();
        initComponents();
        initLayout();
        initEventHandlers();
    }

    private void initComponents() {
        setTitle("字幕上传工具");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(800, 900));
        setPreferredSize(new Dimension(850, 950));

        // 初始化各个面板
        fileChooserPanel = new FileChooserPanel();
        mediaInfoPanel = new MediaInfoPanel();
        webDavBrowserPanel = new WebDavBrowserPanel();
        // 设置默认搜索关键字为媒体名称
        webDavBrowserPanel.setDefaultKeywordSupplier(() -> mediaInfoPanel.getMediaName());
        progressPanel = new ProgressPanel();

        // 按钮
        downloadButton = new JButton("搜索下载");
        downloadButton.setPreferredSize(new Dimension(100, 35));
        downloadButton.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        downloadButton.setToolTipText("根据媒体信息搜索并下载字幕文件");

        confirmButton = new JButton("上传");
        confirmButton.setPreferredSize(new Dimension(100, 35));
        confirmButton.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        confirmButton.setToolTipText("解压并上传字幕文件到服务器");

        cancelButton = new JButton("取消");
        cancelButton.setPreferredSize(new Dimension(100, 35));
    }

    private void initLayout() {
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // 添加各个面板
        fileChooserPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        mediaInfoPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));

        mainPanel.add(fileChooserPanel);
        mainPanel.add(Box.createVerticalStrut(10));
        mainPanel.add(mediaInfoPanel);
        mainPanel.add(Box.createVerticalStrut(10));
        mainPanel.add(webDavBrowserPanel);
        mainPanel.add(Box.createVerticalStrut(10));
        mainPanel.add(progressPanel);

        // 按钮面板
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        buttonPanel.add(downloadButton);
        buttonPanel.add(confirmButton);
        buttonPanel.add(cancelButton);

        // 主布局
        setLayout(new BorderLayout());
        add(mainPanel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    private void initEventHandlers() {
        // 搜索下载按钮 - 只负责下载字幕文件
        downloadButton.addActionListener(e -> searchAndDownloadSubtitles());

        // 上传按钮 - 处理本地文件的解压和上传
        confirmButton.addActionListener(e -> uploadLocalSubtitles());

        // 取消按钮
        cancelButton.addActionListener(e -> {
            int result = JOptionPane.showConfirmDialog(this,
                    "确定要退出吗？",
                    "确认",
                    JOptionPane.YES_NO_OPTION);
            if (result == JOptionPane.YES_OPTION) {
                System.exit(0);
            }
        });
    }

    /**
     * 上传本地字幕文件（上传按钮）
     */
    private void uploadLocalSubtitles() {
        // 验证文件选择
        if (!fileChooserPanel.hasSelectedFile()) {
            showError("请选择字幕压缩包文件");
            return;
        }

        // 验证媒体信息
        String mediaError = mediaInfoPanel.validateInput();
        if (mediaError != null) {
            showError(mediaError);
            return;
        }

        // 验证WebDAV连接
        if (!webDavBrowserPanel.isConnected()) {
            showError("请先连接到WebDAV服务器");
            return;
        }

        // 获取参数
        File sourceFile = fileChooserPanel.getSelectedFile();
        MediaInfo mediaInfo = mediaInfoPanel.getMediaInfo();
        String remotePath = webDavBrowserPanel.getSelectedPath();
        WebDavService webDavService = webDavBrowserPanel.getWebDavService();

        processWithLocalFile(sourceFile, mediaInfo, remotePath, webDavService);
    }

    /**
     * 搜索并下载字幕（搜索下载按钮）- 只负责下载，不上传
     */
    private void searchAndDownloadSubtitles() {
        // 只验证媒体名称
        String mediaError = mediaInfoPanel.validateInput();
        if (mediaError != null) {
            showError(mediaError);
            return;
        }

        MediaInfo mediaInfo = mediaInfoPanel.getMediaInfo();
        searchAndDownloadOnly(mediaInfo);
    }

    /**
     * 使用本地文件处理
     */
    private void processWithLocalFile(File sourceFile, MediaInfo mediaInfo, 
                                       String remotePath, WebDavService webDavService) {
        setButtonsEnabled(false);
        progressPanel.reset();
        progressPanel.setIndeterminate(true);

        SwingWorker<ProcessResult, String> worker = new SwingWorker<ProcessResult, String>() {
            @Override
            protected ProcessResult doInBackground() throws Exception {
                SubtitleProcessor processor = new SubtitleProcessor(webDavService);
                return processor.process(sourceFile, mediaInfo, remotePath,
                        new SubtitleProcessor.ProgressCallback() {
                            @Override
                            public void onProgress(String message) {
                                publish(message);
                            }

                            @Override
                            public void onError(String error) {
                                publish("错误: " + error);
                            }
                        });
            }

            @Override
            protected void process(java.util.List<String> chunks) {
                for (String message : chunks) {
                    progressPanel.addLog(message);
                    progressPanel.setProgress(message);
                }
            }

            @Override
            protected void done() {
                setButtonsEnabled(true);
                progressPanel.setIndeterminate(false);
                handleProcessResult(this);
            }
        };

        worker.execute();
    }

    /**
     * 搜索并下载字幕（只下载，不上传）
     */
    private void searchAndDownloadOnly(MediaInfo mediaInfo) {
        setButtonsEnabled(false);
        progressPanel.reset();
        progressPanel.setIndeterminate(true);
        progressPanel.addLog("正在搜索字幕...");

        SwingWorker<List<SubtitleSearchResult>, String> searchWorker = 
                new SwingWorker<List<SubtitleSearchResult>, String>() {
            @Override
            protected List<SubtitleSearchResult> doInBackground() throws Exception {
                return searchService.search(mediaInfo);
            }

            @Override
            protected void done() {
                progressPanel.setIndeterminate(false);
                try {
                    List<SubtitleSearchResult> results = get();
                    
                    if (results == null || results.isEmpty()) {
                        setButtonsEnabled(true);
                        progressPanel.addLog("未找到字幕");
                        JOptionPane.showMessageDialog(MainWindow.this,
                                "未找到相关字幕，请尝试调整搜索条件或手动选择字幕文件",
                                "未找到字幕",
                                JOptionPane.INFORMATION_MESSAGE);
                        return;
                    }

                    progressPanel.addLog("找到 " + results.size() + " 个字幕");
                    
                    // 显示选择对话框
                    SubtitleSelectionDialog dialog = new SubtitleSelectionDialog(MainWindow.this, results);
                    dialog.setVisible(true);

                    if (dialog.isConfirmed() && dialog.getSelectedResult() != null) {
                        // 用户选择了字幕，下载文件
                        downloadSubtitleFile(dialog.getSelectedResult());
                    } else {
                        setButtonsEnabled(true);
                        progressPanel.addLog("取消选择");
                    }
                } catch (Exception e) {
                    setButtonsEnabled(true);
                    String errorMsg = e.getMessage();
                    logger.error("搜索字幕失败", e);
                    progressPanel.addLog("搜索失败: " + errorMsg);
                    JOptionPane.showMessageDialog(MainWindow.this,
                            "搜索字幕失败: " + errorMsg,
                            "错误",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        };

        searchWorker.execute();
    }

    /**
     * 下载字幕文件（只下载，不上传）
     */
    private void downloadSubtitleFile(SubtitleSearchResult selected) {
        progressPanel.setIndeterminate(true);
        progressPanel.addLog("正在获取字幕详情...");

        SwingWorker<File, String> worker = new SwingWorker<File, String>() {
            @Override
            protected File doInBackground() throws Exception {
                // 获取详情
                SubtitleDetail detail = searchService.getDetail(selected.getId());
                
                List<SubtitleDetail.SubFile> subFiles = detail.getSubFiles();
                if (subFiles == null || subFiles.isEmpty()) {
                    throw new Exception("字幕下载链接不存在");
                }

                // 获取第一个下载链接
                SubtitleDetail.SubFile subFile = subFiles.get(0);
                String downloadUrl = subFile.getUrl();
                String fileName = subFile.getFilename();
                
                if (fileName == null || fileName.isEmpty()) {
                    fileName = selected.getNativeName();
                }

                publish("正在下载: " + fileName);

                // 确定文件扩展名
                String ext = subFile.getFileExt();
                if (ext == null || ext.isEmpty()) {
                    ext = getExtensionFromUrl(downloadUrl);
                }
                
                // 创建下载文件（放到系统临时目录，但不自动删除）
                File downloadDir = new File(System.getProperty("java.io.tmpdir"), "subtitle_downloads");
                downloadDir.mkdirs();
                
                // 使用原文件名或生成文件名
                String safeFileName = fileName.replaceAll("[\\\\/:*?\"<>|]", "_");
                if (!safeFileName.toLowerCase().endsWith("." + ext)) {
                    safeFileName = safeFileName + "." + ext;
                }
                File downloadFile = new File(downloadDir, safeFileName);

                // 下载文件
                searchService.downloadSubtitle(downloadUrl, downloadFile);
                publish("下载完成: " + downloadFile.getAbsolutePath());

                return downloadFile;
            }

            private String getExtensionFromUrl(String url) {
                if (url.contains(".zip")) return "zip";
                if (url.contains(".rar")) return "rar";
                if (url.contains(".7z")) return "7z";
                return "zip";
            }

            @Override
            protected void process(java.util.List<String> chunks) {
                for (String message : chunks) {
                    progressPanel.addLog(message);
                    progressPanel.setProgress(message);
                }
            }

            @Override
            protected void done() {
                setButtonsEnabled(true);
                progressPanel.setIndeterminate(false);

                try {
                    File downloadedFile = get();
                    progressPanel.showComplete(true);
                    
                    // 设置到文件选择器
                    fileChooserPanel.setSelectedFile(downloadedFile);
                    
                    progressPanel.addLog("字幕文件已就绪，点击[上传]按钮上传到服务器");
                    JOptionPane.showMessageDialog(MainWindow.this,
                            "字幕下载完成！\n文件: " + downloadedFile.getName() + "\n\n请点击[上传]按钮将字幕上传到服务器",
                            "下载成功",
                            JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception e) {
                    progressPanel.showComplete(false);
                    logger.error("下载字幕失败", e);
                    progressPanel.addLog("下载失败: " + e.getMessage());
                    JOptionPane.showMessageDialog(MainWindow.this,
                            "下载字幕失败: " + e.getMessage(),
                            "错误",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        };

        worker.execute();
    }

    /**
     * 处理结果通用方法
     */
    private void handleProcessResult(SwingWorker<ProcessResult, String> worker) {
        try {
            ProcessResult result = worker.get();
            progressPanel.showComplete(result.isSuccess());

            if (result.isSuccess()) {
                StringBuilder sb = new StringBuilder();
                sb.append("处理完成！\n\n");
                sb.append("上传的文件：\n");
                for (String fileName : result.getUploadedFiles()) {
                    sb.append("  - ").append(fileName).append("\n");
                }
                JOptionPane.showMessageDialog(MainWindow.this,
                        sb.toString(),
                        "成功",
                        JOptionPane.INFORMATION_MESSAGE);
            } else {
                logger.error("处理失败: {}", result.getMessage());
                JOptionPane.showMessageDialog(MainWindow.this,
                        result.getMessage(),
                        "失败",
                        JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception e) {
            progressPanel.showComplete(false);
            logger.error("处理出错", e);
            JOptionPane.showMessageDialog(MainWindow.this,
                    "处理出错: " + e.getMessage(),
                    "错误",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * 设置按钮启用/禁用状态
     */
    private void setButtonsEnabled(boolean enabled) {
        confirmButton.setEnabled(enabled);
        downloadButton.setEnabled(enabled);
    }

    /**
     * 显示错误消息
     */
    private void showError(String message) {
        JOptionPane.showMessageDialog(this,
                message,
                "输入错误",
                JOptionPane.WARNING_MESSAGE);
    }

    /**
     * 显示窗口
     */
    public void showWindow() {
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
        
        // 自动连接WebDAV服务器
        webDavBrowserPanel.autoConnect();
    }
}
