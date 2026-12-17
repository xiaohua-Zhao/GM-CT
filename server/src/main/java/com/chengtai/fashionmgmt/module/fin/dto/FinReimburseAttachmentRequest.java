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
    /** 附件类型：报账附件、发票、账单/对账单、付款凭证、其他；为空时默认报账附件。 */
    private String category;
}
