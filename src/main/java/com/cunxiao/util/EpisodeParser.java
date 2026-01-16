package com.cunxiao.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 季集信息解析器
 * 从文件名中提取电视剧的季和集数信息
 */
public class EpisodeParser {

    // S01E01 格式
    private static final Pattern SXXEXX_PATTERN = Pattern.compile(
            "[Ss](\\d{1,2})[Ee](\\d{1,2})",
            Pattern.CASE_INSENSITIVE
    );

    // 1x01 格式
    private static final Pattern XFORMAT_PATTERN = Pattern.compile(
            "(\\d{1,2})x(\\d{1,2})",
            Pattern.CASE_INSENSITIVE
    );

    // EP01 或 E01 格式（无季数）
    private static final Pattern EP_PATTERN = Pattern.compile(
            "[Ee][Pp]?(\\d{1,2})",
            Pattern.CASE_INSENSITIVE
    );

    // 第X集 格式
    private static final Pattern CHINESE_PATTERN = Pattern.compile(
            "第(\\d{1,2})集"
    );

    /**
     * 解析结果
     */
    public static class EpisodeInfo {
        private int season;
        private int episode;
        private boolean found;

        public EpisodeInfo() {
            this.season = 1;
            this.episode = 0;
            this.found = false;
        }

        public EpisodeInfo(int season, int episode) {
            this.season = season;
            this.episode = episode;
            this.found = true;
        }

        public int getSeason() {
            return season;
        }

        public int getEpisode() {
            return episode;
        }

        public boolean isFound() {
            return found;
        }

        /**
         * 获取格式化的季集字符串，如 S01E02
         */
        public String getSeasonEpisodeCode() {
            return String.format("S%02dE%02d", season, episode);
        }

        /**
         * 获取中文集数表示，如 第2集
         */
        public String getChineseEpisode() {
            return "第" + episode + "集";
        }

        @Override
        public String toString() {
            return "EpisodeInfo{season=" + season + ", episode=" + episode + ", found=" + found + "}";
        }
    }

    /**
     * 从文件名解析季集信息
     * @param filename 文件名
     * @return 解析结果
     */
    public static EpisodeInfo parse(String filename) {
        if (filename == null || filename.isEmpty()) {
            return new EpisodeInfo();
        }

        // 尝试 S01E01 格式
        Matcher matcher = SXXEXX_PATTERN.matcher(filename);
        if (matcher.find()) {
            int season = Integer.parseInt(matcher.group(1));
            int episode = Integer.parseInt(matcher.group(2));
            return new EpisodeInfo(season, episode);
        }

        // 尝试 1x01 格式
        matcher = XFORMAT_PATTERN.matcher(filename);
        if (matcher.find()) {
            int season = Integer.parseInt(matcher.group(1));
            int episode = Integer.parseInt(matcher.group(2));
            return new EpisodeInfo(season, episode);
        }

        // 尝试 EP01 格式（默认第1季）
        matcher = EP_PATTERN.matcher(filename);
        if (matcher.find()) {
            int episode = Integer.parseInt(matcher.group(1));
            return new EpisodeInfo(1, episode);
        }

        // 尝试 第X集 格式（默认第1季）
        matcher = CHINESE_PATTERN.matcher(filename);
        if (matcher.find()) {
            int episode = Integer.parseInt(matcher.group(1));
            return new EpisodeInfo(1, episode);
        }

        return new EpisodeInfo();
    }

    /**
     * 检查文件名是否包含季集信息（用于判断是否为电视剧字幕）
     */
    public static boolean hasEpisodeInfo(String filename) {
        return parse(filename).isFound();
    }
}
