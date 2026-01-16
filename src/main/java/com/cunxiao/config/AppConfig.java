package com.cunxiao.config;

import java.io.*;
import java.util.Properties;
import java.util.Base64;

/**
 * 应用配置管理
 * 负责保存和加载WebDAV账号密码等配置
 */
public class AppConfig {

    private static final String CONFIG_FILE_NAME = ".subtitle_uploader.properties";
    private static final String KEY_WEBDAV_URL = "webdav.url";
    private static final String KEY_WEBDAV_USERNAME = "webdav.username";
    private static final String KEY_WEBDAV_PASSWORD = "webdav.password";
    private static final String KEY_LAST_LOCAL_PATH = "last.local.path";
    private static final String KEY_LAST_REMOTE_PATH = "last.remote.path";

    // 默认WebDAV服务器配置
    public static final String DEFAULT_WEBDAV_URL = "https://coralcentury.cn:8880/dav";
    public static final String DEFAULT_USERNAME = "admin";
    public static final String DEFAULT_PASSWORD = "821Anger2013";

    private static AppConfig instance;
    private Properties properties;
    private File configFile;

    private AppConfig() {
        properties = new Properties();
        configFile = new File(System.getProperty("user.home"), CONFIG_FILE_NAME);
        load();
    }

    /**
     * 获取单例实例
     */
    public static synchronized AppConfig getInstance() {
        if (instance == null) {
            instance = new AppConfig();
        }
        return instance;
    }

    /**
     * 加载配置
     */
    private void load() {
        if (configFile.exists()) {
            try (InputStream in = new FileInputStream(configFile)) {
                properties.load(in);
            } catch (IOException e) {
                System.err.println("加载配置文件失败: " + e.getMessage());
            }
        }
    }

    /**
     * 保存配置
     */
    public void save() {
        try (OutputStream out = new FileOutputStream(configFile)) {
            properties.store(out, "Subtitle Uploader Configuration");
        } catch (IOException e) {
            System.err.println("保存配置文件失败: " + e.getMessage());
        }
    }

    // WebDAV URL
    public String getWebDavUrl() {
        return properties.getProperty(KEY_WEBDAV_URL, DEFAULT_WEBDAV_URL);
    }

    public void setWebDavUrl(String url) {
        properties.setProperty(KEY_WEBDAV_URL, url);
    }

    // WebDAV用户名
    public String getWebDavUsername() {
        return properties.getProperty(KEY_WEBDAV_USERNAME, DEFAULT_USERNAME);
    }

    public void setWebDavUsername(String username) {
        properties.setProperty(KEY_WEBDAV_USERNAME, username);
    }

    // WebDAV密码（简单编码存储）
    public String getWebDavPassword() {
        String encoded = properties.getProperty(KEY_WEBDAV_PASSWORD);
        if (encoded == null || encoded.isEmpty()) {
            return DEFAULT_PASSWORD;
        }
        try {
            return new String(Base64.getDecoder().decode(encoded), "UTF-8");
        } catch (Exception e) {
            return DEFAULT_PASSWORD;
        }
    }

    public void setWebDavPassword(String password) {
        try {
            String encoded = Base64.getEncoder().encodeToString(password.getBytes("UTF-8"));
            properties.setProperty(KEY_WEBDAV_PASSWORD, encoded);
        } catch (Exception e) {
            properties.setProperty(KEY_WEBDAV_PASSWORD, "");
        }
    }

    // 上次本地路径
    public String getLastLocalPath() {
        return properties.getProperty(KEY_LAST_LOCAL_PATH, System.getProperty("user.home"));
    }

    public void setLastLocalPath(String path) {
        properties.setProperty(KEY_LAST_LOCAL_PATH, path);
    }

    // 上次远程路径
    public String getLastRemotePath() {
        return properties.getProperty(KEY_LAST_REMOTE_PATH, "/");
    }

    public void setLastRemotePath(String path) {
        properties.setProperty(KEY_LAST_REMOTE_PATH, path);
    }
}
