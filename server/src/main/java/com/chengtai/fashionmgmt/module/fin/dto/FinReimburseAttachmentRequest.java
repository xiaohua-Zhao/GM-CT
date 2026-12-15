package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

/** 报账附件保存请求。 */
@Data
public class FinReimburseAttachmentRequest {
    private String fileName;
    private String fileExt;
    private Long fileSize;
    private String mimeType;
    private String fileUrl;
    private String fileHash;
}
