package com.cunxiao.service;

import com.cunxiao.model.MediaInfo;
import com.cunxiao.model.MediaType;
import com.cunxiao.model.SubtitleFile;
import com.cunxiao.util.EpisodeParser;
import com.cunxiao.util.EpisodeParser.EpisodeInfo;
import com.cunxiao.util.FileNameParser;
import com.cunxiao.util.LanguageDetector;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * 字幕重命名服务
 * 根据媒体信息重命名字幕文件
 */
public class SubtitleRenamer {

    /**
     * 重命名字幕文件
     * @param subtitleFiles 原始字幕文件列表
     * @param mediaInfo 媒体信息
     * @param outputDir 输出目录
     * @return 重命名后的字幕文件列表
     */
    public List<SubtitleFile> rename(List<File> subtitleFiles, MediaInfo mediaInfo, File outputDir) throws IOException {
        List<SubtitleFile> result = new ArrayList<>();

        // 确保输出目录存在
        if (!outputDir.exists()) {
            outputDir.mkdirs();
        }

        // 过滤出字幕文件
        List<File> validSubtitles = new ArrayList<>();
        for (File file : subtitleFiles) {
            if (FileNameParser.isSubtitleFile(file)) {
                validSubtitles.add(file);
            }
        }

        if (validSubtitles.isEmpty()) {
            throw new IOException("未找到有效的字幕文件");
        }

        // 根据媒体类型处理
        if (mediaInfo.getType() == MediaType.MOVIE) {
            result = renameForMovie(validSubtitles, mediaInfo, outputDir);
        } else {
            result = renameForTvSeries(validSubtitles, mediaInfo, outputDir);
        }

        return result;
    }

    /**
     * 电影字幕重命名
     * 格式：{电影名称}({年份}).{语种}.{后缀}
     */
    private List<SubtitleFile> renameForMovie(List<File> subtitles, MediaInfo mediaInfo, File outputDir) throws IOException {
        List<SubtitleFile> result = new ArrayList<>();

        for (File file : subtitles) {
            SubtitleFile subtitleFile = new SubtitleFile(file);

            // 提取语种
            String language = LanguageDetector.detect(file.getName());
            subtitleFile.setLanguage(language);

            // 获取扩展名
            String extension = subtitleFile.getExtension();

            // 生成新文件名
            String newName = String.format("%s(%d).%s.%s",
                    mediaInfo.getName(),
                    mediaInfo.getYear(),
                    language,
                    extension
            );
            subtitleFile.setNewName(newName);

            // 复制并重命名文件
            File newFile = new File(outputDir, newName);
            Files.copy(file.toPath(), newFile.toPath(), StandardCopyOption.REPLACE_EXISTING);

            result.add(subtitleFile);
        }

        return result;
    }

    /**
     * 电视剧字幕重命名
     * 格式：{名称}({年份}) - {S01E01} - {第1集}.{语种}.{后缀}
     */
    private List<SubtitleFile> renameForTvSeries(List<File> subtitles, MediaInfo mediaInfo, File outputDir) throws IOException {
        List<SubtitleFile> result = new ArrayList<>();

        for (File file : subtitles) {
            SubtitleFile subtitleFile = new SubtitleFile(file);

            // 提取语种
            String language = LanguageDetector.detect(file.getName());
            subtitleFile.setLanguage(language);

            // 提取季集信息
            EpisodeInfo episodeInfo = EpisodeParser.parse(file.getName());
            if (!episodeInfo.isFound()) {
                // 如果无法提取季集信息，跳过或使用默认值
                System.err.println("警告: 无法从文件名提取季集信息: " + file.getName());
                continue;
            }
            subtitleFile.setSeason(String.format("S%02d", episodeInfo.getSeason()));
            subtitleFile.setEpisode(episodeInfo.getEpisode());

            // 获取扩展名
            String extension = subtitleFile.getExtension();

            // 生成新文件名
            // 格式：{名称}({年份}) - S01E01 - 第1集.{语种}.{后缀}
            String newName = String.format("%s(%d) - %s - 第%d集.%s.%s",
                    mediaInfo.getName(),
                    mediaInfo.getYear(),
                    episodeInfo.getSeasonEpisodeCode(),
                    episodeInfo.getEpisode(),
                    language,
                    extension
            );
            subtitleFile.setNewName(newName);

            // 复制并重命名文件
            File newFile = new File(outputDir, newName);
            Files.copy(file.toPath(), newFile.toPath(), StandardCopyOption.REPLACE_EXISTING);

            result.add(subtitleFile);
        }

        return result;
    }

    /**
     * 获取支持的字幕扩展名列表
     */
    public static String[] getSupportedExtensions() {
        return new String[]{".srt", ".ass", ".ssa", ".sub", ".idx", ".sup", ".vtt"};
    }
}
