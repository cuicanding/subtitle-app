package com.cunxiao.model;

/**
 * 媒体信息模型
 */
public class MediaInfo {
    private String name;
    private int year;
    private Integer season; // 季数，仅用于电视剧，可选
    private MediaType type;

    public MediaInfo() {
    }

    public MediaInfo(String name, int year, MediaType type) {
        this.name = name;
        this.year = year;
        this.type = type;
    }

    public MediaInfo(String name, Integer season, MediaType type) {
        this.name = name;
        this.season = season;
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }

    public Integer getSeason() {
        return season;
    }

    public void setSeason(Integer season) {
        this.season = season;
    }

    public MediaType getType() {
        return type;
    }

    public void setType(MediaType type) {
        this.type = type;
    }

    @Override
    public String toString() {
        if (type == MediaType.TV_SERIES && season != null) {
            return name + " S" + String.format("%02d", season) + " - " + type.getDisplayName();
        }
        return name + "(" + year + ") - " + type.getDisplayName();
    }
}
