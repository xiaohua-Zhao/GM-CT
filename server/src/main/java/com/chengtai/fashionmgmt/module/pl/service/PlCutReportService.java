package com.chengtai.fashionmgmt.module.pl.service;

import com.chengtai.fashionmgmt.module.pl.dto.CutReportContext;
import com.chengtai.fashionmgmt.module.pl.dto.CutReportRequest;
import com.chengtai.fashionmgmt.module.pl.dto.CutReportResult;

/**
 * 裁剪报工业务：裁剪报工录入与查询上下文。
 */
public interface PlCutReportService {

    /** 裁剪报工页初始化：可报计划、款式信息、规格字典、可代报组员。 */
    CutReportContext context();

    /** 提交裁剪报工：一次多行规格，每行保存一条待确认报工。 */
    CutReportResult submit(CutReportRequest request);
}