package com.chengtai.fashionmgmt.module.pl.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.module.pl.dto.CutPackageSplitRequest;
import com.chengtai.fashionmgmt.module.pl.dto.CutReportContext;
import com.chengtai.fashionmgmt.module.pl.dto.CutReportRequest;
import com.chengtai.fashionmgmt.module.pl.dto.CutReportResult;
import com.chengtai.fashionmgmt.module.pl.entity.PlCutPackage;

import java.math.BigDecimal;
import java.util.List;

/**
 * 裁片包业务：裁剪报工录入、包生成、拆分、领料、完工、标签数据、扫码解析。
 */
public interface PlCutPackageService {

    /** 裁剪报工页初始化：可报计划、款式信息、规格字典、可代报组员。 */
    CutReportContext context();

    /** 提交裁剪报工：一次多行规格，保存同时生成报工与裁片包。 */
    CutReportResult submit(CutReportRequest request);

    /** 裁片包分页。 */
    IPage<PlCutPackage> page(long current, long size, String keyword, Long prodPlanId,
                             Integer status, String dateFrom, String dateTo);

    /** 包详情。 */
    PlCutPackage detail(Long id);

    /** 拆分：平均拆或自定义拆，原包作废并生成新包。 */
    List<PlCutPackage> split(CutPackageSplitRequest request);

    /** 扫码领料。 */
    PlCutPackage issue(String packageNo, BigDecimal issueQty, BigDecimal shortQty);

    /** 包完工。 */
    PlCutPackage finish(String packageNo);

    /** 标签打印数据。 */
    List<PlCutPackage> labels(List<Long> ids);

    /** 扫码解析：支持完整网址、CT1|PKG|包号、纯包号。 */
    PlCutPackage findByCode(String code);

    /** 规格字典。 */
    List<String> sizes();

    /** 维护规格：不存在则新增，返回最新字典。 */
    List<String> addSize(String sizeCode);
}