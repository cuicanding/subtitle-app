package com.cunxiao.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 语种检测器
 * 从文件名中检测字幕语种
 */
public class LanguageDetector {

    // 简体中文关键词
    private static final Pattern CHS_PATTERN = Pattern.compile(
            "(chs|chi|简|sc|简中|简体|gb)",
            Pattern.CASE_INSENSITIVE
    );

    // 繁体中文关键词
    private static final Pattern CHT_PATTERN = Pattern.compile(
            "(cht|繁|tc|港|台|繁中|繁体|big5|yue-hant)",
            Pattern.CASE_INSENSITIVE
    );

    // 英语关键词
    private static final Pattern ENG_PATTERN = Pattern.compile(
            "(eng|en|英|english)",
            Pattern.CASE_INSENSITIVE
    );

    // 日语关键词
    private static final Pattern JPN_PATTERN = Pattern.compile(
            "(jpn|ja|日|japanese)",
            Pattern.CASE_INSENSITIVE
    );

    // 韩语关键词
    private static final Pattern KOR_PATTERN = Pattern.compile(
            "(kor|ko|韩|korean)",
            Pattern.CASE_INSENSITIVE
    );

    /**
     * 从文件名检测语种
     * @param filename 文件名
     * @return 语种代码，默认返回chs
     */
    public static String detect(String filename) {
        if (filename == null || filename.isEmpty()) {
            return "chs";
        }

        // 移除扩展名进行检测
        String nameWithoutExt = filename;
        int lastDot = filename.lastIndexOf('.');
        if (lastDot > 0) {
            nameWithoutExt = filename.substring(0, lastDot);
        }

        // 按优先级检测
        // 先检测繁体（港、台等更具体的标识）
        if (CHT_PATTERN.matcher(nameWithoutExt).find()) {
            return detectChineseVariant(nameWithoutExt);
        }

        // 检测简体
        if (CHS_PATTERN.matcher(nameWithoutExt).find()) {
            return "chs";
        }

        // 检测英语
        if (ENG_PATTERN.matcher(nameWithoutExt).find()) {
            return "eng";
        }

        // 检测日语
        if (JPN_PATTERN.matcher(nameWithoutExt).find()) {
            return "jpn";
        }

        // 检测韩语
        if (KOR_PATTERN.matcher(nameWithoutExt).find()) {
            return "kor";
        }

        // 默认返回简体中文
        return "chs";
    }

    /**
     * 进一步区分繁体中文的变体
     */
    private static String detectChineseVariant(String filename) {
        // 检测是否是港版繁体
        if (Pattern.compile("港|hk|hong", Pattern.CASE_INSENSITIVE).matcher(filename).find()) {
            return "港";
        }

        // 检测是否是台版繁体
        if (Pattern.compile("台|tw|taiwan", Pattern.CASE_INSENSITIVE).matcher(filename).find()) {
            return "台";
        }

        // 一般繁体
        return "cht";
    }

    /**
     * 获取语种的中文显示名称
     */
    public static String getDisplayName(String langCode) {
        if (langCode == null) {
            return "简体中文";
        }
        switch (langCode.toLowerCase()) {
            case "chs":
            case "chi":
                return "简体中文";
            case "cht":
                return "繁体中文";
            case "港":
                return "港版繁体";
            case "台":
                return "台版繁体";
            case "eng":
            case "en":
                return "英语";
            case "jpn":
            case "ja":
                return "日语";
            case "kor":
            case "ko":
                return "韩语";
            default:
                return langCode;
        }
    }
}
