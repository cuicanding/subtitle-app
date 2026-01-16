package com.cunxiao.service;

import com.cunxiao.model.MediaInfo;
import com.cunxiao.model.MediaType;
import com.cunxiao.model.SubtitleDetail;
import com.cunxiao.model.SubtitleSearchResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 字幕搜索服务
 * 使用ASSRT API搜索和下载字幕
 */
public class SubtitleSearchService {

    private static final Logger logger = LoggerFactory.getLogger(SubtitleSearchService.class);
    
    private static final String API_TOKEN = "MCZmGIn9kAxZkuMWAURpjCIhGygrdvnV";
    private static final String BASE_URL = "https://api.assrt.net/v1/sub";
    private static final int TIMEOUT = 30000;

    private final ObjectMapper objectMapper;

    public SubtitleSearchService() {
        this.objectMapper = new ObjectMapper();
    }

    /**
     * 搜索字幕
     * @param mediaInfo 媒体信息
     * @return 搜索结果列表，按评分降序排列
     */
    public List<SubtitleSearchResult> search(MediaInfo mediaInfo) throws Exception {
        String query = buildSearchQuery(mediaInfo);
        String urlStr = BASE_URL + "/search?token=" + API_TOKEN 
                + "&q=" + URLEncoder.encode(query, "UTF-8") 
                + "&cnt=10&pos=0&no_muxer=1";
        
        logger.info("搜索字幕: {}", query);
        logger.debug("请求URL: {}", urlStr);
        
        String response = httpGet(urlStr);
        logger.debug("搜索响应: {}", response);
        
        return parseSearchResponse(response);
    }

    /**
     * 获取字幕详情
     * @param id 字幕ID
     * @return 字幕详情
     */
    public SubtitleDetail getDetail(int id) throws Exception {
        String urlStr = BASE_URL + "/detail?token=" + API_TOKEN + "&id=" + id;
        
        logger.info("获取字幕详情: id={}", id);
        
        String response = httpGet(urlStr);
        logger.debug("详情响应: {}", response);
        
        return parseDetailResponse(response);
    }

    /**
     * 下载字幕文件
     * @param downloadUrl 下载地址
     * @param targetFile 目标文件
     */
    public void downloadSubtitle(String downloadUrl, File targetFile) throws Exception {
        logger.info("下载字幕: {} -> {}", downloadUrl, targetFile.getAbsolutePath());
        
        URL url = new URL(downloadUrl);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(TIMEOUT);
        conn.setReadTimeout(TIMEOUT);
        conn.setRequestProperty("User-Agent", "SubtitleUploader/1.0");

        int responseCode = conn.getResponseCode();
        if (responseCode != 200) {
            String error = "下载失败，HTTP状态码: " + responseCode;
            logger.error(error);
            throw new IOException(error);
        }

        try (InputStream in = conn.getInputStream();
             FileOutputStream out = new FileOutputStream(targetFile)) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            long totalBytes = 0;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
                totalBytes += bytesRead;
            }
            logger.info("下载完成，大小: {} bytes", totalBytes);
        }
    }

    /**
     * 构建搜索查询字符串
     */
    private String buildSearchQuery(MediaInfo mediaInfo) {
        StringBuilder query = new StringBuilder();
        query.append(mediaInfo.getName());
        
        if (mediaInfo.getType() == MediaType.TV_SERIES) {
            if (mediaInfo.getSeason() != null) {
                query.append(" S").append(String.format("%02d", mediaInfo.getSeason()));
            }
        } else {
            if (mediaInfo.getYear() > 0) {
                query.append(" ").append(mediaInfo.getYear());
            }
        }
        
        return query.toString();
    }

    /**
     * 发送HTTP GET请求
     */
    private String httpGet(String urlStr) throws Exception {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(TIMEOUT);
        conn.setReadTimeout(TIMEOUT);
        conn.setRequestProperty("User-Agent", "SubtitleUploader/1.0");
        conn.setRequestProperty("Accept", "application/json");

        int responseCode = conn.getResponseCode();
        if (responseCode != 200) {
            String error = "API请求失败，HTTP状态码: " + responseCode;
            logger.error(error);
            throw new IOException(error);
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            return response.toString();
        }
    }

    /**
     * 解析搜索响应
     */
    private List<SubtitleSearchResult> parseSearchResponse(String response) throws Exception {
        List<SubtitleSearchResult> results = new ArrayList<>();
        
        try {
            JsonNode root = objectMapper.readTree(response);
            JsonNode status = root.get("status");
            if (status == null || status.asInt() != 0) {
                String msg = root.has("msg") ? root.get("msg").asText() : "搜索失败";
                logger.error("API错误: {}", msg);
                throw new Exception("API错误: " + msg);
            }
            
            JsonNode subsNode = root.path("sub").path("subs");
            if (subsNode.isArray()) {
                for (JsonNode subNode : subsNode) {
                    SubtitleSearchResult result = objectMapper.treeToValue(subNode, SubtitleSearchResult.class);
                    results.add(result);
                }
            }
            
            // 按评分降序排列
            results.sort(Comparator.comparingInt(SubtitleSearchResult::getVoteScore).reversed());
            
            logger.info("搜索到 {} 个字幕", results.size());
            return results;
        } catch (Exception e) {
            logger.error("解析搜索响应失败: {}", e.getMessage());
            logger.error("响应内容: {}", response);
            throw e;
        }
    }

    /**
     * 解析详情响应
     */
    private SubtitleDetail parseDetailResponse(String response) throws Exception {
        try {
            JsonNode root = objectMapper.readTree(response);
            JsonNode status = root.get("status");
            if (status == null || status.asInt() != 0) {
                String msg = root.has("msg") ? root.get("msg").asText() : "获取详情失败";
                logger.error("API错误: {}", msg);
                throw new Exception("API错误: " + msg);
            }
            
            JsonNode subNode = root.path("sub");
            SubtitleDetail detail = new SubtitleDetail();
            
            // 手动解析基本字段
            if (subNode.has("id")) {
                detail.setId(subNode.get("id").asInt());
            }
            if (subNode.has("native_name")) {
                detail.setNativeName(subNode.get("native_name").asText());
            }
            if (subNode.has("subtype")) {
                detail.setSubtype(subNode.get("subtype").asText());
            }
            if (subNode.has("vote_score")) {
                detail.setVoteScore(subNode.get("vote_score").asInt());
            }
            
            // 手动解析 subs 字段 - 尝试多种可能的结构
            List<SubtitleDetail.SubFile> subFiles = new ArrayList<>();
            JsonNode subsNode = subNode.path("subs");
            
            logger.debug("subs节点类型: {}, 内容: {}", 
                    subsNode.getNodeType(), subsNode.toString());
            
            if (subsNode.isArray()) {
                // subs 直接是数组
                for (JsonNode fileNode : subsNode) {
                    SubtitleDetail.SubFile subFile = parseSubFile(fileNode);
                    if (subFile != null && subFile.getUrl() != null) {
                        subFiles.add(subFile);
                    }
                }
            } else if (subsNode.isObject()) {
                // subs 是对象，可能包含 subs 子数组
                JsonNode innerSubs = subsNode.path("subs");
                if (innerSubs.isArray()) {
                    for (JsonNode fileNode : innerSubs) {
                        SubtitleDetail.SubFile subFile = parseSubFile(fileNode);
                        if (subFile != null && subFile.getUrl() != null) {
                            subFiles.add(subFile);
                        }
                    }
                }
            }
            
            detail.setSubFiles(subFiles);
            logger.info("解析到 {} 个下载链接", subFiles.size());
            
            return detail;
        } catch (Exception e) {
            logger.error("解析详情响应失败: {}", e.getMessage());
            logger.error("响应内容: {}", response);
            throw e;
        }
    }
    
    /**
     * 解析单个字幕文件节点
     */
    private SubtitleDetail.SubFile parseSubFile(JsonNode fileNode) {
        SubtitleDetail.SubFile subFile = new SubtitleDetail.SubFile();
        if (fileNode.has("url")) {
            subFile.setUrl(fileNode.get("url").asText());
        }
        if (fileNode.has("filename")) {
            subFile.setFilename(fileNode.get("filename").asText());
        }
        if (fileNode.has("lang")) {
            subFile.setLang(fileNode.get("lang").asText());
        }
        if (fileNode.has("file_ext")) {
            subFile.setFileExt(fileNode.get("file_ext").asText());
        }
        return subFile;
    }
}
