package com.cunxiao.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 字幕搜索结果模型
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class SubtitleSearchResult {
    
    private int id;
    
    @JsonProperty("native_name")
    private String nativeName;
    
    private String videoname;
    
    private String subtype;
    
    @JsonProperty("vote_score")
    private int voteScore;
    
    @JsonProperty("release_site")
    private String releaseSite;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNativeName() {
        return nativeName;
    }

    public void setNativeName(String nativeName) {
        this.nativeName = nativeName;
    }

    public String getVideoname() {
        return videoname;
    }

    public void setVideoname(String videoname) {
        this.videoname = videoname;
    }

    public String getSubtype() {
        return subtype;
    }

    public void setSubtype(String subtype) {
        this.subtype = subtype;
    }

    public int getVoteScore() {
        return voteScore;
    }

    public void setVoteScore(int voteScore) {
        this.voteScore = voteScore;
    }

    public String getReleaseSite() {
        return releaseSite;
    }

    public void setReleaseSite(String releaseSite) {
        this.releaseSite = releaseSite;
    }

    @Override
    public String toString() {
        return nativeName + " [" + subtype + "] - 评分:" + voteScore;
    }
}
