package com.cunxiao.service;

import com.github.junrar.Archive;
import com.github.junrar.rarfile.FileHeader;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream;

import java.io.*;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * 文件解压服务
 * 支持ZIP和RAR格式
 */
public class FileDecompressor {

    /**
     * 解压文件到指定目录
     * @param compressedFile 压缩文件
     * @param targetDir 目标目录
     * @return 解压出的文件列表
     * @throws IOException 解压失败
     */
    public List<File> decompress(File compressedFile, File targetDir) throws IOException {
        if (compressedFile == null || !compressedFile.exists()) {
            throw new IOException("压缩文件不存在");
        }

        // 确保目标目录存在
        if (!targetDir.exists()) {
            targetDir.mkdirs();
        }

        String fileName = compressedFile.getName().toLowerCase();

        if (fileName.endsWith(".zip")) {
            return decompressZip(compressedFile, targetDir);
        } else if (fileName.endsWith(".rar")) {
            return decompressRar(compressedFile, targetDir);
        } else {
            throw new IOException("不支持的压缩格式: " + fileName);
        }
    }

    /**
     * 解压ZIP文件
     */
    private List<File> decompressZip(File zipFile, File targetDir) throws IOException {
        List<File> extractedFiles = new ArrayList<>();

        try (InputStream fis = new FileInputStream(zipFile);
             BufferedInputStream bis = new BufferedInputStream(fis);
             ZipArchiveInputStream zis = new ZipArchiveInputStream(bis, "GBK")) {

            ZipArchiveEntry entry;
            while ((entry = zis.getNextZipEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }

                String entryName = entry.getName();
                // 处理路径中的目录分隔符
                if (entryName.contains("/")) {
                    entryName = entryName.substring(entryName.lastIndexOf('/') + 1);
                }
                if (entryName.contains("\\")) {
                    entryName = entryName.substring(entryName.lastIndexOf('\\') + 1);
                }

                File outputFile = new File(targetDir, entryName);

                // 防止路径遍历攻击
                if (!outputFile.getCanonicalPath().startsWith(targetDir.getCanonicalPath())) {
                    throw new IOException("非法的压缩包条目: " + entry.getName());
                }

                try (OutputStream os = new FileOutputStream(outputFile)) {
                    byte[] buffer = new byte[8192];
                    int len;
                    while ((len = zis.read(buffer)) > 0) {
                        os.write(buffer, 0, len);
                    }
                }

                extractedFiles.add(outputFile);
            }
        }

        return extractedFiles;
    }

    /**
     * 解压RAR文件
     */
    private List<File> decompressRar(File rarFile, File targetDir) throws IOException {
        List<File> extractedFiles = new ArrayList<>();

        try (Archive archive = new Archive(rarFile)) {
            if (archive.isEncrypted()) {
                throw new IOException("RAR文件已加密，无法解压");
            }

            FileHeader fileHeader;
            while ((fileHeader = archive.nextFileHeader()) != null) {
                if (fileHeader.isDirectory()) {
                    continue;
                }

                String entryName = fileHeader.getFileName();
                // 处理路径中的目录分隔符
                if (entryName.contains("/")) {
                    entryName = entryName.substring(entryName.lastIndexOf('/') + 1);
                }
                if (entryName.contains("\\")) {
                    entryName = entryName.substring(entryName.lastIndexOf('\\') + 1);
                }

                File outputFile = new File(targetDir, entryName);

                // 防止路径遍历攻击
                if (!outputFile.getCanonicalPath().startsWith(targetDir.getCanonicalPath())) {
                    throw new IOException("非法的压缩包条目: " + fileHeader.getFileName());
                }

                try (OutputStream os = new FileOutputStream(outputFile)) {
                    archive.extractFile(fileHeader, os);
                }

                extractedFiles.add(outputFile);
            }
        } catch (Exception e) {
            throw new IOException("解压RAR文件失败: " + e.getMessage(), e);
        }

        return extractedFiles;
    }

    /**
     * 创建临时目录
     */
    public File createTempDir() throws IOException {
        return Files.createTempDirectory("subtitle_temp").toFile();
    }

    /**
     * 删除目录及其内容
     */
    public void deleteDir(File dir) {
        if (dir == null || !dir.exists()) {
            return;
        }
        if (dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File file : files) {
                    deleteDir(file);
                }
            }
        }
        dir.delete();
    }
}
