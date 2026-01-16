package com.cunxiao.model;

import java.io.File;

/**
 * 字幕文件模型
 */
public class SubtitleFile {
    private File originalFile;
    private String newName;
    private String language;
    private String season;
    private int episode;

    public SubtitleFile() {
    }

    public SubtitleFile(File originalFile) {
        this.originalFile = originalFile;
    }

    public File getOriginalFile() {
        return originalFile;
    }

    public void setOriginalFile(File originalFile) {
        this.originalFile = originalFile;
    }

    public String getNewName() {
        return newName;
    }

    public void setNewName(String newName) {
        this.newName = newName;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getSeason() {
        return season;
    }

    public void setSeason(String season) {
        this.season = season;
    }

    public int getEpisode() {
        return episode;
    }

    public void setEpisode(int episode) {
        this.episode = episode;
    }

    /**
     * 获取文件扩展名
     */
    public String getExtension() {
        if (originalFile == null) {
            return "";
        }
        String name = originalFile.getName();
        int lastDot = name.lastIndexOf('.');
        if (lastDot > 0) {
            return name.substring(lastDot + 1).toLowerCase();
        }
        return "";
    }

    @Override
    public String toString() {
        return "SubtitleFile{" +
                "originalFile=" + (originalFile != null ? originalFile.getName() : "null") +
                ", newName='" + newName + '\'' +
                ", language='" + language + '\'' +
                ", season='" + season + '\'' +
                ", episode=" + episode +
                '}';
    }
}
