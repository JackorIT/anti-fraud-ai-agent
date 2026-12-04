package com.zc.antifraud.tools;

import cn.hutool.core.io.FileUtil;
import cn.hutool.http.HttpUtil;
import com.zc.antifraud.constant.FileConstant;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.io.File;

/**
 * 资源下载工具
 * <p>
 * 注意：该工具会把外部文件写入服务器磁盘，属于高风险工具，生产环境通过
 * app.tools.download-enabled=false 关闭（见 application-prod.yml）。
 */
public class ResourceDownloadTool {

    @Tool(description = "Download a resource from a given URL")
    public String downloadResource(@ToolParam(description = "URL of the resource to download") String url, @ToolParam(description = "Name of the file to save the downloaded resource") String fileName) {
        // 校验目标地址，禁止访问服务器本机、内网等内部地址
        String urlError = SafeUrlChecker.check(url);
        if (urlError != null) {
            return "Error downloading resource: " + urlError;
        }
        // 文件名只保留文件名部分，去掉路径，防止文件被写到其他目录
        String safeName = sanitizeFileName(fileName);
        if (safeName == null) {
            return "Error downloading resource: 文件名不合法";
        }
        String fileDir = FileConstant.FILE_SAVE_DIR + "/download";
        String filePath = fileDir + "/" + safeName;
        try {
            // 创建目录
            FileUtil.mkdir(fileDir);
            // 使用 Hutool 的 downloadFile 方法下载资源
            HttpUtil.downloadFile(url, new File(filePath));
            return "Resource downloaded successfully to: " + filePath;
        } catch (Exception e) {
            return "Error downloading resource: " + e.getMessage();
        }
    }

    /**
     * 去掉文件名中的路径部分；文件名为空或是当前/上级目录时返回 null
     */
    static String sanitizeFileName(String fileName) {
        if (fileName == null) {
            return null;
        }
        String name = fileName.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).trim();
        if (name.isEmpty() || name.equals(".") || name.equals("..")) {
            return null;
        }
        return name;
    }
}
