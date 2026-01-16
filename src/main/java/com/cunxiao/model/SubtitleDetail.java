package com.cunxiao.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * 字幕详情模型
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class SubtitleDetail {
    
    private int id;
    
    @JsonProperty("native_name")
    private String nativeName;
    
    private String subtype;
    
    @JsonProperty("vote_score")
    private int voteScore;
    
    // 下载文件列表，手动解析填充
    private List<SubFile> subFiles;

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

    public List<SubFile> getSubFiles() {
        return subFiles;
    }

    public void setSubFiles(List<SubFile> subFiles) {
        this.subFiles = subFiles;
    }

    /**
     * 单个字幕文件
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SubFile {
        private String url;
        private String filename;
        private String lang;
        
        @JsonProperty("file_ext")
        private String fileExt;

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public String getFilename() {
            return filename;
        }

        public void setFilename(String filename) {
            this.filename = filename;
        }

        public String getLang() {
            return lang;
        }

        public void setLang(String lang) {
            this.lang = lang;
        }

        public String getFileExt() {
            return fileExt;
        }

        public void setFileExt(String fileExt) {
            this.fileExt = fileExt;
        }
    }
}
