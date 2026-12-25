package com.chengtai.fashionmgmt.module.file.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.nio.file.Paths;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "file.attachment")
public class AttachmentProperties {
    private Path root = Paths.get("attachments");
    private long maxSize = 20 * 1024 * 1024L;
    /** 附件下载是否要求登录凭证；默认开启，仅在紧急排障时可临时关闭。 */
    private boolean requireAuth = true;
    /** 允许上传的扩展名白名单（小写、不带点）。如业务还需要其他类型，改配置 file.attachment.allowed-extensions 即可，无需改代码。 */
    private java.util.List<String> allowedExtensions = new java.util.ArrayList<>(java.util.List.of(
            "jpg", "jpeg", "png", "gif", "bmp", "webp", "heic", "tif", "tiff",
            "pdf", "ofd", "doc", "docx", "xls", "xlsx", "csv", "ppt", "pptx", "txt",
            "zip", "rar", "7z", "dwg", "dxf", "mp4", "mp3", "m4a"
    ));
}
