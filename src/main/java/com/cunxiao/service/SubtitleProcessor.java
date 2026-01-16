package com.cunxiao.service;

import com.cunxiao.model.MediaInfo;
import com.cunxiao.model.MediaType;
import com.cunxiao.model.SubtitleFile;
import com.cunxiao.util.EpisodeParser;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 字幕处理主流程服务
 * 编排解压、重命名、上传的完整流程
 */
public class SubtitleProcessor {

    // 季数提取正则
    private static final Pattern SEASON_PATTERN = Pattern.compile(
            "[Ss](\\d{1,2})", Pattern.CASE_INSENSITIVE
    );

    /**
     * 处理结果
     */
    public static class ProcessResult {
        private boolean success;
        private String message;
        private List<String> uploadedFiles;
        private List<String> logs;

        public ProcessResult() {
            this.uploadedFiles = new ArrayList<>();
            this.logs = new ArrayList<>();
        }

        public boolean isSuccess() {
            return success;
        }

        public void setSuccess(boolean success) {
            this.success = success;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }

        public List<String> getUploadedFiles() {
            return uploadedFiles;
        }

        public void addUploadedFile(String fileName) {
            this.uploadedFiles.add(fileName);
        }

        public List<String> getLogs() {
            return logs;
        }

        public void addLog(String log) {
            this.logs.add(log);
        }
    }

    /**
     * 进度回调接口
     */
    public interface ProgressCallback {
        void onProgress(String message);
        void onError(String error);
    }

    private FileDecompressor decompressor;
    private SubtitleRenamer renamer;
    private WebDavService webDavService;

    public SubtitleProcessor(WebDavService webDavService) {
        this.decompressor = new FileDecompressor();
        this.renamer = new SubtitleRenamer();
        this.webDavService = webDavService;
    }

    /**
     * 处理字幕文件
     * @param sourceFile 源文件（压缩包）
     * @param mediaInfo 媒体信息
     * @param remotePath 远程目标路径
     * @param callback 进度回调
     * @return 处理结果
     */
    public ProcessResult process(File sourceFile, MediaInfo mediaInfo, String remotePath, ProgressCallback callback) {
        ProcessResult result = new ProcessResult();
        File tempDir = null;
        File outputDir = null;

        try {
            // 1. 验证输入
            if (callback != null) callback.onProgress("验证输入参数...");
            validateInput(sourceFile, mediaInfo, remotePath);
            result.addLog("输入验证通过");

            // 2. 创建临时目录
            if (callback != null) callback.onProgress("创建临时目录...");
            tempDir = decompressor.createTempDir();
            outputDir = new File(tempDir, "output");
            outputDir.mkdirs();
            result.addLog("临时目录创建成功: " + tempDir.getAbsolutePath());

            // 3. 解压文件
            if (callback != null) callback.onProgress("解压文件: " + sourceFile.getName());
            List<File> extractedFiles = decompressor.decompress(sourceFile, tempDir);
            result.addLog("解压完成，共 " + extractedFiles.size() + " 个文件");

            // 4. 重命名字幕文件
            if (callback != null) callback.onProgress("重命名字幕文件...");
            List<SubtitleFile> renamedFiles = renamer.rename(extractedFiles, mediaInfo, outputDir);
            result.addLog("重命名完成，共 " + renamedFiles.size() + " 个字幕文件");

            if (renamedFiles.isEmpty()) {
                throw new Exception("未找到有效的字幕文件");
            }

            // 5. 构建上传目录路径
            if (callback != null) callback.onProgress("开始上传到WebDAV服务器...");
            
            String subsPath;
            
            if (mediaInfo.getType() == MediaType.TV_SERIES) {
                // 电视剧：定位到 Season X/subs 目录结构
                // 如果未选择季数，默认使用 Season 1
                int seasonNum = mediaInfo.getSeason() != null ? mediaInfo.getSeason() : 1;
                String seasonDir = "Season " + seasonNum;
                
                if (callback != null) callback.onProgress("上传到第 " + seasonNum + " 季");
                result.addLog("目标季数: " + seasonNum);
                
                // 构建路径: remotePath/Season X/subs
                String seasonPath = remotePath.endsWith("/") 
                        ? remotePath + seasonDir
                        : remotePath + "/" + seasonDir;
                subsPath = seasonPath + "/subs";
                
                // 检查Season目录是否存在（不自动创建）
                if (callback != null) callback.onProgress("检查目录: " + seasonDir);
                if (!webDavService.exists(seasonPath)) {
                    throw new Exception("Season目录不存在: " + seasonPath + "\n请确认远程服务器上已存在该目录");
                }
                result.addLog("Season目录存在: " + seasonPath);
            } else {
                // 电影：直接在目标目录下创建subs
                subsPath = remotePath.endsWith("/") 
                        ? remotePath + "subs" 
                        : remotePath + "/subs";
            }
            
            // 创建subs目录（不存在则创建，存在则跳过）
            if (callback != null) callback.onProgress("准备subs子目录...");
            try {
                if (!webDavService.exists(subsPath)) {
                    webDavService.createDirectory(subsPath);
                    result.addLog("创建subs目录: " + subsPath);
                } else {
                    result.addLog("subs目录已存在: " + subsPath);
                }
            } catch (Exception e) {
                result.addLog("subs目录准备完成");
            }
            
            // 6. 上传文件
            for (SubtitleFile subtitleFile : renamedFiles) {
                String newName = subtitleFile.getNewName();
                File localFile = new File(outputDir, newName);
                String remoteFilePath = subsPath + "/" + newName;

                if (callback != null) callback.onProgress("上传: " + newName);
                webDavService.upload(localFile, remoteFilePath);
                result.addUploadedFile(newName);
                result.addLog("上传成功: " + newName);
            }

            // 7. 完成
            result.setSuccess(true);
            result.setMessage("处理完成，共上传 " + result.getUploadedFiles().size() + " 个字幕文件到 " + subsPath);
            if (callback != null) callback.onProgress(result.getMessage());

        } catch (Exception e) {
            result.setSuccess(false);
            result.setMessage("处理失败: " + e.getMessage());
            result.addLog("错误: " + e.getMessage());
            if (callback != null) callback.onError(e.getMessage());
        } finally {
            // 8. 清理临时文件
            if (tempDir != null && tempDir.exists()) {
                try {
                    decompressor.deleteDir(tempDir);
                } catch (Exception e) {
                    // 忽略清理错误
                }
            }
        }

        return result;
    }

    /**
     * 从压缩包名或字幕文件名中提取季数
     * @param zipFileName 压缩包文件名
     * @param subtitleFiles 字幕文件列表
     * @return 季数，默认返回1
     */
    private int extractSeasonNumber(String zipFileName, List<File> subtitleFiles) {
        // 首先尝试从压缩包名提取
        Matcher matcher = SEASON_PATTERN.matcher(zipFileName);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        
        // 然后尝试从字幕文件名提取
        for (File file : subtitleFiles) {
            matcher = SEASON_PATTERN.matcher(file.getName());
            if (matcher.find()) {
                return Integer.parseInt(matcher.group(1));
            }
            
            // 也尝试使用EpisodeParser
            EpisodeParser.EpisodeInfo info = EpisodeParser.parse(file.getName());
            if (info.isFound()) {
                return info.getSeason();
            }
        }
        
        // 默认返回第1季
        return 1;
    }

    /**
     * 验证输入参数
     */
    private void validateInput(File sourceFile, MediaInfo mediaInfo, String remotePath) throws Exception {
        // 验证源文件
        if (sourceFile == null) {
            throw new Exception("请选择字幕文件");
        }
        if (!sourceFile.exists()) {
            throw new Exception("字幕文件不存在: " + sourceFile.getAbsolutePath());
        }
        String fileName = sourceFile.getName().toLowerCase();
        if (!fileName.endsWith(".zip") && !fileName.endsWith(".rar")) {
            throw new Exception("不支持的文件格式，请选择ZIP或RAR文件");
        }

        // 验证媒体信息
        if (mediaInfo == null) {
            throw new Exception("媒体信息不能为空");
        }
        if (mediaInfo.getName() == null || mediaInfo.getName().trim().isEmpty()) {
            throw new Exception("请输入媒体名称");
        }
        // 电影模式才验证年份
        if (mediaInfo.getType() == MediaType.MOVIE) {
            if (mediaInfo.getYear() < 1900 || mediaInfo.getYear() > 2100) {
                throw new Exception("年份不合法");
            }
        }
        if (mediaInfo.getType() == null) {
            throw new Exception("请选择媒体类型");
        }

        // 验证远程路径
        if (remotePath == null || remotePath.trim().isEmpty()) {
            throw new Exception("请选择远程目标目录");
        }

        // 验证WebDAV连接
        if (webDavService == null || !webDavService.isConnected()) {
            throw new Exception("未连接到WebDAV服务器");
        }
    }

    /**
     * 获取解压器
     */
    public FileDecompressor getDecompressor() {
        return decompressor;
    }

    /**
     * 获取重命名器
     */
    public SubtitleRenamer getRenamer() {
        return renamer;
    }
}
