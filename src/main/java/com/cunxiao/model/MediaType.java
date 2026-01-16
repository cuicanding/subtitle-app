package com.cunxiao.model;

/**
 * 媒体类型枚举
 */
public enum MediaType {
    MOVIE("电影"),
    TV_SERIES("电视剧");

    private final String displayName;

    MediaType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
