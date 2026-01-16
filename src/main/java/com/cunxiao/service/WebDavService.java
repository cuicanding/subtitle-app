package com.cunxiao.service;

import com.github.sardine.DavResource;
import com.github.sardine.Sardine;
import com.github.sardine.SardineFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * WebDAV服务
 * 处理与WebDAV服务器的连接、浏览和上传
 */
public class WebDavService {

    private Sardine sardine;
    private String baseUrl;
    private String username;
    private String password;
    private boolean connected;

    public WebDavService() {
        this.connected = false;
    }

    /**
     * 连接到WebDAV服务器
     * @param url 服务器URL
     * @param username 用户名
     * @param password 密码
     * @return 是否连接成功
     */
    public boolean connect(String url, String username, String password) throws IOException {
        this.baseUrl = url.endsWith("/") ? url : url + "/";
        this.username = username;
        this.password = password;

        try {
            // 使用preemptive authentication
            sardine = SardineFactory.begin(username, password);
            sardine.enablePreemptiveAuthentication(new URL(baseUrl).getHost());
            
            // 先用简单的HTTP请求测试连接
            if (!testConnection()) {
                throw new IOException("无法连接到服务器");
            }
            
            connected = true;
            return true;
        } catch (Exception e) {
            connected = false;
            throw new IOException("连接WebDAV服务器失败: " + e.getMessage(), e);
        }
    }

    /**
     * 使用HTTP请求测试连接
     */
    private boolean testConnection() {
        try {
            URL url = new URL(baseUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("OPTIONS");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            
            // 添加Basic认证
            String auth = username + ":" + password;
            String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes("UTF-8"));
            conn.setRequestProperty("Authorization", "Basic " + encodedAuth);
            
            int responseCode = conn.getResponseCode();
            conn.disconnect();
            
            // 200, 207 (Multi-Status) 都表示成功
            return responseCode >= 200 && responseCode < 400;
        } catch (Exception e) {
            // 如果OPTIONS不支持，尝试PROPFIND
            try {
                sardine.list(baseUrl, 0);
                return true;
            } catch (Exception ex) {
                return false;
            }
        }
    }

    /**
     * 断开连接
     */
    public void disconnect() {
        if (sardine != null) {
            try {
                sardine.shutdown();
            } catch (Exception e) {
                // 忽略关闭错误
            }
        }
        sardine = null;
        connected = false;
    }

    /**
     * 检查是否已连接
     */
    public boolean isConnected() {
        return connected && sardine != null;
    }

    /**
     * 列出目录内容
     * @param path 相对路径
     * @return 资源列表
     */
    public List<DavResource> list(String path) throws IOException {
        checkConnection();
        String fullUrl = buildUrl(path);
        try {
            // 尝试深度为1的PROPFIND
            return sardine.list(fullUrl, 1);
        } catch (IOException e) {
            // 如果失败，尝试深度为0
            if (e.getMessage() != null && e.getMessage().contains("501")) {
                throw new IOException("服务器不支持目录列表功能，请直接输入目标路径");
            }
            throw e;
        }
    }

    /**
     * 列出目录中的子目录
     * @param path 相对路径
     * @return 子目录列表
     */
    public List<DavResource> listDirectories(String path) throws IOException {
        List<DavResource> all = list(path);
        List<DavResource> directories = new ArrayList<>();

        for (DavResource resource : all) {
            if (resource.isDirectory()) {
                directories.add(resource);
            }
        }

        return directories;
    }

    /**
     * 上传文件
     * @param localFile 本地文件
     * @param remotePath 远程路径（相对路径）
     */
    public void upload(File localFile, String remotePath) throws IOException {
        checkConnection();

        String fullUrl = buildUrl(remotePath);

        try (InputStream is = new FileInputStream(localFile)) {
            sardine.put(fullUrl, is);
        }
    }

    /**
     * 检查远程路径是否存在
     * @param path 相对路径
     * @return 是否存在
     */
    public boolean exists(String path) {
        if (!isConnected()) {
            return false;
        }
        try {
            String fullUrl = buildUrl(path);
            return sardine.exists(fullUrl);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 创建远程目录
     * @param path 相对路径
     */
    public void createDirectory(String path) throws IOException {
        checkConnection();
        String fullUrl = buildUrl(path);
        sardine.createDirectory(fullUrl);
    }

    /**
     * 构建完整URL（对路径进行URL编码）
     */
    private String buildUrl(String path) {
        if (path == null || path.isEmpty()) {
            return baseUrl;
        }
        if (path.startsWith("/")) {
            path = path.substring(1);
        }
        
        // 对路径进行URL编码，但保留路径分隔符
        String encodedPath = encodePath(path);
        return baseUrl + encodedPath;
    }

    /**
     * 对路径进行URL编码，保留路径分隔符
     */
    private String encodePath(String path) {
        if (path == null || path.isEmpty()) {
            return path;
        }
        
        StringBuilder result = new StringBuilder();
        String[] segments = path.split("/");
        
        for (int i = 0; i < segments.length; i++) {
            if (i > 0) {
                result.append("/");
            }
            try {
                // 对每个路径段进行编码
                String encoded = URLEncoder.encode(segments[i], "UTF-8");
                // URLEncoder将空格编码为+，但URL路径中应该是%20
                encoded = encoded.replace("+", "%20");
                result.append(encoded);
            } catch (UnsupportedEncodingException e) {
                result.append(segments[i]);
            }
        }
        
        // 如果原路径以/结尾，保留
        if (path.endsWith("/")) {
            result.append("/");
        }
        
        return result.toString();
    }

    /**
     * 检查连接状态
     */
    private void checkConnection() throws IOException {
        if (!isConnected()) {
            throw new IOException("未连接到WebDAV服务器");
        }
    }

    // Getters
    public String getBaseUrl() {
        return baseUrl;
    }

    public String getUsername() {
        return username;
    }
}
