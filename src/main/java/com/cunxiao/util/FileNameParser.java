package com.cunxiao.util;

import com.cunxiao.util.EpisodeParser.EpisodeInfo;

import java.io.File;

/**
 * 文件名解析器
 * 综合解析字幕文件名，提取语种和季集信息
 */
public class FileNameParser {

    /**
     * 解析结果
     */
    public static class ParsedFileName {
        private String originalName;
        private String language;
        private EpisodeInfo episodeInfo;
        private String extension;

        public ParsedFileName(String originalName) {
            this.originalName = originalName;
            this.language = LanguageDetector.detect(originalName);
            this.episodeInfo = EpisodeParser.parse(originalName);
            this.extension = extractExtension(originalName);
        }

        private String extractExtension(String filename) {
            if (filename == null) {
                return "";
            }
            int lastDot = filename.lastIndexOf('.');
            if (lastDot > 0) {
                return filename.substring(lastDot + 1).toLowerCase();
            }
            return "";
        }

        public String getOriginalName() {
            return originalName;
        }

        public String getLanguage() {
            return language;
        }

        public EpisodeInfo getEpisodeInfo() {
            return episodeInfo;
        }

        public String getExtension() {
            return extension;
        }

        @Override
        public String toString() {
            return "ParsedFileName{" +
                    "originalName='" + originalName + '\'' +
                    ", language='" + language + '\'' +
                    ", episodeInfo=" + episodeInfo +
                    ", extension='" + extension + '\'' +
                    '}';
        }
    }

    /**
     * 解析文件名
     * @param filename 文件名
     * @return 解析结果
     */
    public static ParsedFileName parse(String filename) {
        return new ParsedFileName(filename);
    }

    /**
     * 解析文件
     * @param file 文件
     * @return 解析结果
     */
    public static ParsedFileName parse(File file) {
        if (file == null) {
            return new ParsedFileName("");
        }
        return new ParsedFileName(file.getName());
    }

    /**
     * 判断是否为支持的字幕文件格式
     */
    public static boolean isSubtitleFile(String filename) {
        if (filename == null) {
            return false;
        }
        String lower = filename.toLowerCase();
        return lower.endsWith(".srt") ||
                lower.endsWith(".ass") ||
                lower.endsWith(".ssa") ||
                lower.endsWith(".sub") ||
                lower.endsWith(".idx") ||
                lower.endsWith(".sup") ||
                lower.endsWith(".vtt");
    }

    /**
     * 判断文件是否为字幕文件
     */
    public static boolean isSubtitleFile(File file) {
        if (file == null || file.isDirectory()) {
            return false;
        }
        return isSubtitleFile(file.getName());
    }
}
