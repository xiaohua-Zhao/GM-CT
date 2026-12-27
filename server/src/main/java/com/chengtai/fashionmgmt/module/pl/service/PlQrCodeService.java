package com.chengtai.fashionmgmt.module.pl.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.module.pl.dto.QrCodeDetail;
import com.chengtai.fashionmgmt.module.pl.dto.QrCodeGenerateRequest;
import com.chengtai.fashionmgmt.module.pl.dto.QrCodeOptions;
import com.chengtai.fashionmgmt.module.pl.dto.QrCodeRow;
import com.chengtai.fashionmgmt.module.pl.dto.QrRevokeRequest;
import com.chengtai.fashionmgmt.module.pl.dto.QrScanRequest;
import com.chengtai.fashionmgmt.module.pl.entity.PlQrCode;

import java.math.BigDecimal;
import java.util.List;

/** 扫码计件二维码业务接口。 */
public interface PlQrCodeService {

    /** 分页列表（带工序进度摘要与标红统计）。 */
    IPage<QrCodeRow> page(long current, long size, String keyword, Integer status, String dateFrom, String dateTo);

    /** 可生成二维码的订单与款式选项。 */
    QrCodeOptions options();

    /** 弹框选择生产订单：订单编码模糊、状态、客户单位、下单日期/预计交期分页查询。 */
    IPage<QrCodeOptions.OrderOption> orderPage(long current, long size, String keyword, Integer status,
                                               Long unitId, String orderDateStart, String orderDateEnd,
                                               String deliveryDateStart, String deliveryDateEnd);

    /** 生成二维码（一订单一款式唯一）。 */
    QrCodeDetail generate(QrCodeGenerateRequest request);

    /** 后台查看详情（含工序进度、标红、扫码记录）。 */
    QrCodeDetail detail(Long id);

    /** 扫码页按二维码编号读取。 */
    QrCodeDetail byNo(String qrNo);

    /** 扫码确认报工：固定扣一包，并生成待确认报工。 */
    QrCodeDetail scan(QrScanRequest request);

    /** 组长撤销扫码记录，回退进度并将报工置为已退回。 */
    QrCodeDetail revoke(QrRevokeRequest request);

    /** 作废二维码（仅没有任何有效扫码记录时允许）。 */
    QrCodeDetail voidQr(Long id);

    /** 标签打印数据。 */
    List<PlQrCode> labels(String ids);

    /** 报工被退回时回滚扫码进度（由报工模块调用）。 */
    void rollbackByReport(Long reportId, Long operatorId, String reason);

    /** 手动报工时由组长勾选「扣减二维码进度」调用。 */
    void deductManual(Long reportId, Long orderId, Long qrProcessId, String processName, Integer stage,
                      BigDecimal qty, Long staffId, String staffName, Long deptId, String workDate,
                      Long operatorId, String remark);
}