package com.chengtai.fashionmgmt.module.pl.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.entity.OdOrderItem;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderItemMapper;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.pl.dto.QrCodeDetail;
import com.chengtai.fashionmgmt.module.pl.dto.QrCodeGenerateRequest;
import com.chengtai.fashionmgmt.module.pl.dto.QrCodeOptions;
import com.chengtai.fashionmgmt.module.pl.dto.QrCodeRow;
import com.chengtai.fashionmgmt.module.pl.dto.QrRevokeRequest;
import com.chengtai.fashionmgmt.module.pl.dto.QrScanRequest;
import com.chengtai.fashionmgmt.module.pl.entity.PlQrCode;
import com.chengtai.fashionmgmt.module.pl.entity.PlQrProcess;
import com.chengtai.fashionmgmt.module.pl.entity.PlQrScan;
import com.chengtai.fashionmgmt.module.pl.mapper.PlQrCodeMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlQrProcessMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlQrScanMapper;
import com.chengtai.fashionmgmt.module.pl.service.PlQrCodeService;
import com.chengtai.fashionmgmt.module.sm.entity.SmSample;
import com.chengtai.fashionmgmt.module.sm.mapper.SmSampleMapper;
import com.chengtai.fashionmgmt.module.auth.context.CompanyContext;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyle;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyleProcess;
import com.chengtai.fashionmgmt.module.sys.entity.SysUnit;
import com.chengtai.fashionmgmt.module.sys.mapper.SysStyleMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysStyleProcessMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysUnitMapper;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import com.chengtai.fashionmgmt.module.wg.entity.PrReport;
import com.chengtai.fashionmgmt.module.wg.mapper.PrReportMapper;
import com.chengtai.fashionmgmt.module.wg.service.ReportScopeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 扫码计件二维码业务实现。
 * <p>
 * 口径：一个订单 + 一个款式唯一一个二维码；分包量必填，包数向上取整，最后一包为余数；
 * 每次扫码确认固定扣一包，写一条扫码记录 + 一条待确认报工；
 * 后道工序累计超过前道只标红提示不拦截，并写清原因。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlQrCodeServiceImpl implements PlQrCodeService {

    private static final String CONFIG_QR_BASE = "QR_BASE_URL";
    private static final String DEFAULT_QR_BASE = "https://www.17335796788.top";
    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static final int STATUS_NOT_STARTED = 1;
    public static final int STATUS_PRODUCING = 2;
    public static final int STATUS_DONE = 3;
    public static final int STATUS_VOID = 4;

    private static final int ORDER_SAMPLE_COMPLETED = 40;
    private static final int ORDER_WAIT_PRODUCTION = 50;
    private static final int ORDER_PRODUCING = 60;

    private static final int SAMPLE_STATUS_PASSED = 4;
    private static final int SAMPLE_STATUS_VOID = 6;

    private final PlQrCodeMapper qrCodeMapper;
    private final PlQrProcessMapper qrProcessMapper;
    private final PlQrScanMapper qrScanMapper;
    private final OdOrderMapper orderMapper;
    private final OdOrderItemMapper orderItemMapper;
    private final SysStyleMapper styleMapper;
    private final SysStyleProcessMapper styleProcessMapper;
    private final SmSampleMapper sampleMapper;
    private final CtStaffMapper staffMapper;
    private final CtDeptMapper deptMapper;
    private final SysUnitMapper unitMapper;
    private final PrReportMapper reportMapper;
    private final ReportScopeService reportScopeService;
    private final CodeGeneratorService codeGeneratorService;

    // ===================== 列表 =====================

    @Override
    public IPage<QrCodeRow> page(long current, long size, String keyword, Integer status,
                                 String dateFrom, String dateTo) {
        QueryWrapper<PlQrCode> wrapper = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like("qr_no", kw).or().like("order_no", kw)
                    .or().like("style_code", kw).or().like("style_name", kw));
        }
        if (status != null) {
            wrapper.eq("status", status);
        }
        if (StringUtils.hasText(dateFrom)) {
            wrapper.ge("created_at", dateFrom.trim() + " 00:00:00");
        }
        if (StringUtils.hasText(dateTo)) {
            wrapper.le("created_at", dateTo.trim() + " 23:59:59");
        }
        if (com.chengtai.fashionmgmt.module.auth.context.CompanyContext.available()) {
            Long filterCompanyId = com.chengtai.fashionmgmt.module.auth.context.CompanyContext.filterCompanyId();
            if (filterCompanyId != null) {
                wrapper.inSql("order_id", "SELECT order_id FROM ct_gm.t_od_order WHERE company_id = "
                        + filterCompanyId + " AND is_del = 0");
            }
        }
        wrapper.orderByDesc("qr_id");
        Page<PlQrCode> page = qrCodeMapper.selectPage(new Page<>(current, size), wrapper);
        List<PlQrCode> records = page.getRecords();
        Map<Long, List<PlQrProcess>> processMap = loadProcessMap(records.stream().map(PlQrCode::getId).toList());
        List<QrCodeRow> rows = new ArrayList<>();
        for (PlQrCode qr : records) {
            List<PlQrProcess> processes = processMap.getOrDefault(qr.getId(), List.of());
            List<QrCodeDetail.ProcessView> views = buildProcessViews(qr, processes);
            QrCodeRow row = new QrCodeRow();
            row.setQrId(qr.getId());
            row.setQrNo(qr.getQrNo());
            row.setOrderId(qr.getOrderId());
            row.setOrderNo(qr.getOrderNo());
            row.setStyleId(qr.getStyleId());
            row.setStyleCode(qr.getStyleCode());
            row.setStyleName(qr.getStyleName());
            row.setTotalQty(qr.getTotalQty());
            row.setPackQty(qr.getPackQty());
            row.setPackTotal(qr.getPackTotal());
            row.setLastPackQty(qr.getLastPackQty());
            row.setQrUrl(qr.getQrUrl());
            row.setStatus(qr.getStatus());
            row.setStatusName(statusName(qr.getStatus()));
            row.setRemark(qr.getRemark());
            row.setCreatedAt(format(qr.getCreatedAt()));
            row.setProcessTotal(views.size());
            row.setProcessDone((int) views.stream().filter(v -> Objects.equals(v.getStatus(), 2)).count());
            StringBuilder sb = new StringBuilder();
            int warn = 0;
            String firstWarn = null;
            for (QrCodeDetail.ProcessView v : views) {
                if (sb.length() > 0) {
                    sb.append("；");
                }
                sb.append(v.getProcessName()).append(" ").append(plain(v.getQtyDone()))
                        .append("/").append(plain(v.getQtyPlan()));
                if (v.isExceeded()) {
                    warn++;
                    if (firstWarn == null) {
                        firstWarn = v.getWarnText();
                    }
                }
            }
            row.setProcessSummary(sb.toString());
            row.setWarningCount(warn);
            row.setWarningFirst(firstWarn);
            rows.add(row);
        }
        Page<QrCodeRow> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(rows);
        return result;
    }

    // ===================== 选项 =====================

    @Override
    public IPage<QrCodeOptions.OrderOption> orderPage(long current, long size, String keyword, Integer status,
                                                      Long unitId, String orderDateStart, String orderDateEnd,
                                                      String deliveryDateStart, String deliveryDateEnd) {
        QueryWrapper<OdOrder> wrapper = new QueryWrapper<OdOrder>().eq("is_del", 0);
        if (status != null) {
            wrapper.eq("status", status);
        } else {
            wrapper.in("status", ORDER_SAMPLE_COMPLETED, ORDER_WAIT_PRODUCTION, ORDER_PRODUCING);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like("order_no", keyword.trim());
        }
        if (unitId != null) {
            wrapper.eq("unit_id", unitId);
        }
        if (StringUtils.hasText(orderDateStart)) {
            wrapper.ge("order_date", orderDateStart.trim());
        }
        if (StringUtils.hasText(orderDateEnd)) {
            wrapper.le("order_date", orderDateEnd.trim());
        }
        if (StringUtils.hasText(deliveryDateStart)) {
            wrapper.ge("delivery_date_plan", deliveryDateStart.trim());
        }
        if (StringUtils.hasText(deliveryDateEnd)) {
            wrapper.le("delivery_date_plan", deliveryDateEnd.trim());
        }
        if (CompanyContext.available() && CompanyContext.filterCompanyId() != null) {
            wrapper.eq("company_id", CompanyContext.filterCompanyId());
        }
        wrapper.orderByDesc("order_id");
        Page<OdOrder> page = orderMapper.selectPage(new Page<>(current, size), wrapper);
        List<OdOrder> orders = page.getRecords();
        Map<Long, String> unitNames = new HashMap<>();
        List<Long> unitIds = orders.stream().map(OdOrder::getUnitId)
                .filter(Objects::nonNull).distinct().toList();
        if (!unitIds.isEmpty()) {
            for (SysUnit unit : unitMapper.selectBatchIds(unitIds)) {
                unitNames.put(unit.getId(), unit.getUnitName());
            }
        }
        List<QrCodeOptions.OrderOption> rows = new ArrayList<>();
        for (OdOrder order : orders) {
            rows.add(buildOrderOption(order, unitNames.get(order.getUnitId())));
        }
        Page<QrCodeOptions.OrderOption> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(rows);
        return result;
    }

    private QrCodeOptions.OrderOption buildOrderOption(OdOrder order, String unitName) {
        QrCodeOptions.OrderOption option = new QrCodeOptions.OrderOption();
        option.setOrderId(order.getId());
        option.setOrderNo(order.getOrderNo());
        option.setUnitId(order.getUnitId());
        option.setUnitName(unitName);
        option.setOrderDate(order.getOrderDate());
        option.setDeliveryDatePlan(order.getDeliveryDatePlan());
        option.setQtyTotal(order.getQtyTotal());
        option.setStatus(order.getStatus());
        option.setStatusName(orderStatusName(order.getStatus()));

        boolean statusOk = order.getStatus() != null
                && (order.getStatus() == ORDER_SAMPLE_COMPLETED
                || order.getStatus() == ORDER_WAIT_PRODUCTION
                || order.getStatus() == ORDER_PRODUCING);
        long pendingSamples = countPendingSamples(order.getId());
        String orderReason = null;
        if (!statusOk) {
            orderReason = "订单当前状态为「" + orderStatusName(order.getStatus()) + "」，需样衣客户确认通过后才能生成二维码";
        } else if (pendingSamples > 0) {
            orderReason = "订单下还有 " + pendingSamples + " 件样衣未客户确认，不能生成二维码";
        }
        option.setReady(orderReason == null);
        option.setReason(orderReason);

        Map<Long, List<OdOrderItem>> byStyle = new LinkedHashMap<>();
        List<OdOrderItem> items = orderItemMapper.selectList(new QueryWrapper<OdOrderItem>()
                .eq("order_id", order.getId()).eq("is_del", 0).orderByAsc("item_no"));
        for (OdOrderItem item : items) {
            if (item.getStyleId() == null) {
                continue;
            }
            byStyle.computeIfAbsent(item.getStyleId(), k -> new ArrayList<>()).add(item);
        }
        for (Map.Entry<Long, List<OdOrderItem>> entry : byStyle.entrySet()) {
            Long styleId = entry.getKey();
            List<OdOrderItem> styleItems = entry.getValue();
            QrCodeOptions.StyleOption so = new QrCodeOptions.StyleOption();
            so.setStyleId(styleId);
            OdOrderItem first = styleItems.get(0);
            SysStyle style = styleMapper.selectById(styleId);
            so.setStyleCode(style != null && StringUtils.hasText(style.getStyleCode())
                    ? style.getStyleCode() : first.getStyleCode());
            so.setStyleName(style != null ? style.getStyleName() : null);
            BigDecimal totalQty = BigDecimal.ZERO;
            for (OdOrderItem item : styleItems) {
                totalQty = totalQty.add(nonNull(item.getQty()));
            }
            so.setTotalQty(totalQty);
            List<SysStyleProcess> processes = activeStyleProcesses(styleId);
            so.setProcessCount(processes.size());
            List<PlQrCode> exist = qrCodeMapper.selectList(new QueryWrapper<PlQrCode>()
                    .eq("order_id", order.getId()).eq("style_id", styleId).last("LIMIT 1"));
            boolean hasQr = !exist.isEmpty();
            so.setHasQr(hasQr);
            so.setExistQrNo(hasQr ? exist.get(0).getQrNo() : null);

            String reason = orderReason;
            if (reason == null) {
                if (totalQty.signum() <= 0) {
                    reason = "该订单下没有这个款式的明细数量";
                } else if (processes.isEmpty()) {
                    reason = "该款式还没有在款式管理里维护工序";
                } else if (hasQr) {
                    reason = "该订单该款已生成二维码（" + exist.get(0).getQrNo() + "），不能重复生成";
                }
            }
            so.setReady(reason == null);
            so.setReason(reason);
            option.getStyles().add(so);
        }
        return option;
    }

    @Override
    public QrCodeOptions options() {
        QrCodeOptions result = new QrCodeOptions();
        List<OdOrder> orders = orderMapper.selectList(new QueryWrapper<OdOrder>()
                .in("status", ORDER_SAMPLE_COMPLETED, ORDER_WAIT_PRODUCTION, ORDER_PRODUCING)
                .eq("is_del", 0)
                .orderByDesc("order_id")
                .last("LIMIT 100"));
        Map<Long, String> unitNames = new HashMap<>();
        List<Long> unitIds = orders.stream().map(OdOrder::getUnitId)
                .filter(Objects::nonNull).distinct().toList();
        if (!unitIds.isEmpty()) {
            for (SysUnit unit : unitMapper.selectBatchIds(unitIds)) {
                unitNames.put(unit.getId(), unit.getUnitName());
            }
        }
        for (OdOrder order : orders) {
            result.getOrders().add(buildOrderOption(order, unitNames.get(order.getUnitId())));
        }
        return result;
    }

    // ===================== 生成 =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QrCodeDetail generate(QrCodeGenerateRequest request) {
        if (request == null || request.getOrderId() == null || request.getStyleId() == null) {
            throw new BusinessValidationException("请选择订单和款式");
        }
        BigDecimal packQty = request.getPackQty();
        if (packQty == null || packQty.signum() <= 0) {
            throw new BusinessValidationException("请填写分包量（每包件数），且必须大于 0");
        }
        OdOrder order = orderMapper.selectActiveById(request.getOrderId());
        if (order == null) {
            throw new BusinessValidationException("订单不存在或已删除");
        }
        if (order.getStatus() == null || (order.getStatus() != ORDER_SAMPLE_COMPLETED
                && order.getStatus() != ORDER_WAIT_PRODUCTION
                && order.getStatus() != ORDER_PRODUCING)) {
            throw new BusinessValidationException("订单当前状态为「" + orderStatusName(order.getStatus())
                    + "」，需样衣客户确认通过后才能生成二维码");
        }
        long pendingSamples = countPendingSamples(order.getId());
        if (pendingSamples > 0) {
            throw new BusinessValidationException("订单下还有 " + pendingSamples + " 件样衣未客户确认，不能生成二维码");
        }
        List<OdOrderItem> items = orderItemMapper.selectList(new QueryWrapper<OdOrderItem>()
                .eq("order_id", order.getId()).eq("style_id", request.getStyleId()).eq("is_del", 0));
        if (items.isEmpty()) {
            throw new BusinessValidationException("该订单下没有这个款式的明细");
        }
        BigDecimal totalQty = BigDecimal.ZERO;
        for (OdOrderItem item : items) {
            totalQty = totalQty.add(nonNull(item.getQty()));
        }
        if (totalQty.signum() <= 0) {
            throw new BusinessValidationException("该订单该款总件数必须大于 0");
        }
        if (packQty.compareTo(totalQty) > 0) {
            throw new BusinessValidationException("分包量不能超过该款总件数 " + plain(totalQty) + " 件");
        }
        SysStyle style = styleMapper.selectById(request.getStyleId());
        List<SysStyleProcess> styleProcesses = activeStyleProcesses(request.getStyleId());
        if (styleProcesses.isEmpty()) {
            throw new BusinessValidationException("该款式还没有在款式管理里维护工序，不能生成二维码");
        }
        List<PlQrCode> exist = qrCodeMapper.selectList(new QueryWrapper<PlQrCode>()
                .eq("order_id", order.getId()).eq("style_id", request.getStyleId()).last("LIMIT 1"));
        if (!exist.isEmpty()) {
            throw new BusinessValidationException("该订单该款已经生成过二维码（" + exist.get(0).getQrNo() + "），不能重复生成");
        }

        int packTotal = totalQty.divide(packQty, 0, RoundingMode.CEILING).intValue();
        BigDecimal lastPackQty = totalQty.subtract(packQty.multiply(BigDecimal.valueOf(packTotal - 1)));

        ReportScopeService.Scope scope = reportScopeService.current();
        String qrNo = codeGeneratorService.generate("QR").getPreviewCode();
        PlQrCode qr = new PlQrCode();
        qr.setQrNo(qrNo);
        qr.setOrderId(order.getId());
        qr.setOrderNo(order.getOrderNo());
        qr.setStyleId(request.getStyleId());
        qr.setStyleCode(style != null && StringUtils.hasText(style.getStyleCode()) ? style.getStyleCode() : items.get(0).getStyleCode());
        qr.setStyleName(style != null ? style.getStyleName() : null);
        qr.setTotalQty(totalQty);
        qr.setPackQty(packQty);
        qr.setPackTotal(packTotal);
        qr.setLastPackQty(lastPackQty);
        qr.setQrUrl(qrBaseUrl() + "/m/qr/" + qrNo);
        qr.setStatus(STATUS_NOT_STARTED);
        qr.setRemark(request.getRemark());
        qr.setCreatedBy(scope.staffId());
        qrCodeMapper.insert(qr);

        int seq = 0;
        for (SysStyleProcess sp : styleProcesses) {
            seq++;
            PlQrProcess process = new PlQrProcess();
            process.setQrId(qr.getId());
            process.setStyleProcessId(sp.getId());
            process.setProcessId(sp.getProcessId());
            process.setProcessName(StringUtils.hasText(sp.getProcessName()) ? sp.getProcessName() : "工序" + seq);
            process.setProcessStage(sp.getProcessStage() == null ? 2 : sp.getProcessStage());
            process.setSeqNo(sp.getSeqNo() == null ? seq : sp.getSeqNo());
            process.setPiecePrice(effectivePrice(sp));
            process.setQtyPlan(totalQty);
            process.setQtyDone(BigDecimal.ZERO);
            process.setPackDone(0);
            process.setStatus(0);
            qrProcessMapper.insert(process);
        }
        log.info("[QR_CODE][GENERATE] qrNo={} orderId={} styleId={} totalQty={} packQty={} packTotal={} processes={}",
                qrNo, order.getId(), request.getStyleId(), plain(totalQty), plain(packQty), packTotal, styleProcesses.size());
        return detail(qr.getId());
    }

    // ===================== 详情与扫码读取 =====================

    @Override
    public QrCodeDetail detail(Long id) {
        PlQrCode qr = qrCodeMapper.selectById(id);
        if (qr == null) {
            throw new BusinessValidationException("二维码不存在或已删除");
        }
        assertQrCompany(qr);
        return buildDetail(qr, true);
    }

    @Override
    public QrCodeDetail byNo(String qrNo) {
        String no = normalizeQrNo(qrNo);
        PlQrCode qr = qrCodeMapper.selectByNo(no);
        if (qr == null) {
            throw new BusinessValidationException("二维码 " + no + " 不存在，请确认标签是否正确");
        }
        assertQrCompany(qr);
        return buildDetail(qr, true);
    }

    /** 校验二维码所属订单在当前所选公司范围内（二维码表本身无 company_id）。 */
    private void assertQrCompany(PlQrCode qr) {
        if (qr == null || qr.getOrderId() == null || orderMapper.selectById(qr.getOrderId()) == null) {
            throw new BusinessValidationException("二维码不存在或无权访问");
        }
    }

    private QrCodeDetail buildDetail(PlQrCode qr, boolean withScans) {
        QrCodeDetail detail = new QrCodeDetail();
        detail.setQrId(qr.getId());
        detail.setQrNo(qr.getQrNo());
        detail.setOrderId(qr.getOrderId());
        detail.setOrderNo(qr.getOrderNo());
        detail.setStyleId(qr.getStyleId());
        detail.setStyleCode(qr.getStyleCode());
        detail.setStyleName(qr.getStyleName());
        detail.setTotalQty(qr.getTotalQty());
        detail.setPackQty(qr.getPackQty());
        detail.setPackTotal(qr.getPackTotal());
        detail.setLastPackQty(qr.getLastPackQty());
        detail.setQrUrl(qr.getQrUrl());
        detail.setStatus(qr.getStatus());
        detail.setStatusName(statusName(qr.getStatus()));
        detail.setRemark(qr.getRemark());
        detail.setCreatedAt(format(qr.getCreatedAt()));
        detail.setUpdatedAt(format(qr.getUpdatedAt()));

        ReportScopeService.Scope scope = reportScopeService.current();
        detail.setCurrentStaffId(scope.staffId());
        detail.setCurrentStaffName(scope.staffName());
        detail.setCanAudit(scope.canAudit());
        CtDept currentDept = scope.deptId() == null ? null : deptMapper.selectById(scope.deptId());
        Integer allowedStage = currentDept == null ? null : currentDept.getProcessStage();
        boolean stageConfigured = allowedStage != null;
        detail.setCurrentDeptId(scope.deptId());
        detail.setCurrentDeptName(currentDept == null ? scope.deptName() : currentDept.getDeptName());
        detail.setStageConfigured(stageConfigured);
        detail.setAllowedProcessStage(allowedStage);
        detail.setAllowedStageName(allowedStage == null ? null : stageName(allowedStage));

        List<PlQrProcess> processes = listProcesses(qr.getId());
        List<QrCodeDetail.ProcessView> views = buildProcessViews(qr, processes);
        if (stageConfigured) {
            views = views.stream().filter(v -> Objects.equals(v.getProcessStage(), allowedStage)).toList();
        } else if (!scope.canAudit()) {
            // 普通工人所属部门未配置大工序时，不允许任选全部工序；管理员/组长仍可查看全部用于管理排查。
            views = List.of();
        }
        detail.setProcesses(views);
        if (withScans) {
            detail.setScans(loadScanViews(qr.getId(), processes));
        }
        return detail;
    }

    // ===================== 扫码确认 =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QrCodeDetail scan(QrScanRequest request) {
        if (request == null || !StringUtils.hasText(request.getQrNo()) || request.getQrProcessId() == null) {
            throw new BusinessValidationException("请先选择要报工的工序");
        }
        String qrNo = normalizeQrNo(request.getQrNo());
        PlQrCode found = qrCodeMapper.selectByNo(qrNo);
        if (found == null) {
            throw new BusinessValidationException("二维码 " + qrNo + " 不存在");
        }
        OdOrder qrOrder = found.getOrderId() == null ? null : orderMapper.selectById(found.getOrderId());
        if (qrOrder == null) {
            throw new BusinessValidationException("二维码所属订单不存在或无权访问");
        }
        if (Objects.equals(found.getStatus(), STATUS_VOID)) {
            throw new BusinessValidationException("该二维码已作废，不能继续报工");
        }
        // 行锁二维码，避免同一工序两人同时扫导致超扣
        PlQrCode qr = qrCodeMapper.lockById(found.getId());
        if (Objects.equals(qr.getStatus(), STATUS_VOID)) {
            throw new BusinessValidationException("该二维码已作废，不能继续报工");
        }
        PlQrProcess process = qrProcessMapper.lockById(request.getQrProcessId());
        if (process == null || !Objects.equals(process.getQrId(), qr.getId())) {
            throw new BusinessValidationException("所选工序不属于这个二维码，请刷新页面后重试");
        }
        BigDecimal plan = nonNull(process.getQtyPlan());
        BigDecimal done = nonNull(process.getQtyDone());
        BigDecimal remain = plan.subtract(done);
        if (remain.signum() <= 0 || Objects.equals(process.getStatus(), 2)) {
            throw new BusinessValidationException("工序「" + process.getProcessName() + "」已经做完了，不能再报工");
        }
        BigDecimal qty = nonNull(qr.getPackQty()).min(remain);
        if (qty.signum() <= 0) {
            throw new BusinessValidationException("分包量必须大于 0，请联系管理员检查二维码");
        }
        ReportScopeService.Scope scope = reportScopeService.current();
        CtDept currentDept = scope.deptId() == null ? null : deptMapper.selectById(scope.deptId());
        Integer allowedStage = currentDept == null ? null : currentDept.getProcessStage();
        if (allowedStage != null && !Objects.equals(process.getProcessStage(), allowedStage)) {
            throw new BusinessValidationException("当前部门【" + currentDept.getDeptName() + "】只能选择「"
                    + stageName(allowedStage) + "」阶段工序下的工序，不能操作「" + process.getProcessName() + "」");
        }
        if (allowedStage == null && !scope.canAudit()) {
            String deptName = currentDept == null ? "未分配部门" : currentDept.getDeptName();
            throw new BusinessValidationException("当前部门【" + deptName + "】未配置阶段工序，请联系管理员在部门管理中设置后再报工");
        }
        CtStaff staff = staffMapper.selectById(scope.staffId());
        Long deptId = staff == null ? scope.deptId() : staff.getDeptId();
        int packNo = (process.getPackDone() == null ? 0 : process.getPackDone()) + 1;
        LocalDate workDate = LocalDate.now();
        BigDecimal price = nonNull(process.getPiecePrice());
        BigDecimal amount = qty.multiply(price).setScale(2, RoundingMode.HALF_UP);

        PrReport report = new PrReport();
        report.setCompanyId(qrOrder.getCompanyId());
        report.setDeptId(deptId);
        report.setReportNo(codeGeneratorService.generate("PIECE_REPORT").getPreviewCode());
        report.setSeqNo(1);
        report.setProdPlanId(null);
        report.setTaskId(null);
        report.setPlanProcessId(null);
        report.setQrId(qr.getId());
        report.setQrProcessId(process.getId());
        report.setOrderId(qr.getOrderId());
        report.setStyleId(qr.getStyleId());
        report.setStyleProcessId(process.getStyleProcessId());
        report.setPackNo(packNo);
        report.setProcessStage(process.getProcessStage());
        report.setLeaderId(reportScopeService.leaderOfDept(deptId));
        report.setStaffId(scope.staffId());
        report.setWorkDate(workDate.toString());
        report.setQty(qty);
        report.setQtyReject(BigDecimal.ZERO);
        report.setPrice(price);
        report.setAmount(amount);
        report.setStatus(BizEnums.PieceReportStatus.WAIT_AUDIT.getCode());
        report.setRemark("扫码报工：" + qr.getQrNo() + " 第" + packNo + "包");
        report.setCreatedBy(scope.staffId());
        reportMapper.insert(report);

        PlQrScan scan = new PlQrScan();
        scan.setQrId(qr.getId());
        scan.setQrProcessId(process.getId());
        scan.setReportId(report.getId());
        scan.setStaffId(scope.staffId());
        scan.setStaffName(scope.staffName());
        scan.setDeptId(deptId);
        scan.setWorkDate(workDate.toString());
        scan.setQty(qty);
        scan.setPackNo(packNo);
        scan.setSource(1);
        scan.setStatus(1);
        scan.setRemark("扫码报工");
        scan.setCreatedBy(scope.staffId());
        qrScanMapper.insert(scan);

        BigDecimal newDone = done.add(qty);
        process.setQtyDone(newDone);
        process.setPackDone(packNo);
        process.setStatus(newDone.compareTo(plan) >= 0 ? 2 : 1);
        qrProcessMapper.updateById(process);

        refreshQrStatus(qr);
        log.info("[QR_CODE][SCAN] qrNo={} process={} staff={} qty={} packNo={} reportId={} amount={}",
                qr.getQrNo(), process.getProcessName(), scope.staffId(), plain(qty), packNo, report.getId(), amount);
        return detail(qr.getId());
    }

    // ===================== 组长撤销 =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QrCodeDetail revoke(QrRevokeRequest request) {
        if (request == null || request.getScanId() == null) {
            throw new BusinessValidationException("请选择要撤销的扫码记录");
        }
        ReportScopeService.Scope scope = reportScopeService.current();
        if (!scope.canAudit()) {
            throw new BusinessValidationException("只有组长或生产部负责人可以撤销扫码记录");
        }
        PlQrScan scan = qrScanMapper.selectById(request.getScanId());
        if (scan == null) {
            throw new BusinessValidationException("扫码记录不存在");
        }
        PlQrCode scanQr = qrCodeMapper.selectById(scan.getQrId());
        assertQrCompany(scanQr);
        if (!Objects.equals(scan.getStatus(), 1)) {
            throw new BusinessValidationException("该扫码记录已经撤销，无需重复操作");
        }
        PrReport report = scan.getReportId() == null ? null : reportMapper.selectById(scan.getReportId());
        if (report != null && !Objects.equals(report.getStatus(), BizEnums.PieceReportStatus.WAIT_AUDIT.getCode())) {
            throw new BusinessValidationException("该扫码对应的报工已确认，请先在报工流水里撤销确认后再撤销扫码");
        }
        PlQrProcess process = qrProcessMapper.lockById(scan.getQrProcessId());
        if (process != null) {
            BigDecimal newDone = nonNull(process.getQtyDone()).subtract(nonNull(scan.getQty())).max(BigDecimal.ZERO);
            int newPack = (process.getPackDone() == null ? 0 : process.getPackDone())
                    - (Objects.equals(scan.getSource(), 1) ? 1 : 0);
            process.setQtyDone(newDone);
            process.setPackDone(Math.max(0, newPack));
            process.setStatus(processStatus(process, newDone));
            qrProcessMapper.updateById(process);
        }
        String now = LocalDateTime.now().format(DATE_TIME_FMT);
        scan.setStatus(2);
        scan.setRevokedBy(scope.staffId());
        scan.setRevokedAt(LocalDateTime.now());
        scan.setRemark(appendRemark(scan.getRemark(), "组长撤销"));
        qrScanMapper.updateById(scan);

        if (report != null) {
            report.setStatus(BizEnums.PieceReportStatus.REJECTED.getCode());
            report.setAuditorId(scope.staffId());
            report.setAuditTime(now);
            report.setRemark(appendRemark(report.getRemark(), "组长撤销扫码"));
            reportMapper.updateById(report);
        }
        PlQrCode qr = qrCodeMapper.lockById(scan.getQrId());
        if (qr != null) {
            refreshQrStatus(qr);
        }
        log.info("[QR_CODE][REVOKE] scanId={} qrId={} operator={} qty={}",
                scan.getId(), scan.getQrId(), scope.staffId(), plain(scan.getQty()));
        return detail(scan.getQrId());
    }

    // ===================== 作废 =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QrCodeDetail voidQr(Long id) {
        ReportScopeService.Scope scope = reportScopeService.current();
        if (!scope.canAudit()) {
            throw new BusinessValidationException("只有组长或生产部负责人可以作废二维码");
        }
        PlQrCode qr = qrCodeMapper.lockById(id);
        if (qr == null) {
            throw new BusinessValidationException("二维码不存在");
        }
        assertQrCompany(qr);
        if (Objects.equals(qr.getStatus(), STATUS_VOID)) {
            throw new BusinessValidationException("该二维码已经作废");
        }
        long validScans = qrScanMapper.selectCount(new QueryWrapper<PlQrScan>()
                .eq("qr_id", id).eq("status", 1));
        if (validScans > 0) {
            throw new BusinessValidationException("该二维码已有 " + validScans + " 条有效扫码记录，不能直接作废，请先撤销全部扫码记录");
        }
        qr.setStatus(STATUS_VOID);
        qr.setRemark(appendRemark(qr.getRemark(), "作废人:" + scope.staffName()));
        qrCodeMapper.updateById(qr);
        log.info("[QR_CODE][VOID] qrNo={} operator={}", qr.getQrNo(), scope.staffId());
        return detail(id);
    }

    // ===================== 标签 =====================

    @Override
    public List<PlQrCode> labels(String ids) {
        if (!StringUtils.hasText(ids)) {
            throw new BusinessValidationException("缺少要打印的二维码参数");
        }
        List<Long> idList = new ArrayList<>();
        for (String part : ids.split(",")) {
            String v = part.trim();
            if (!v.isEmpty()) {
                try {
                    idList.add(Long.valueOf(v));
                } catch (NumberFormatException ignored) {
                    // 忽略非法ID
                }
            }
        }
        if (idList.isEmpty()) {
            throw new BusinessValidationException("缺少要打印的二维码参数");
        }
        List<PlQrCode> list = qrCodeMapper.selectBatchIds(idList);
        for (PlQrCode qr : list) {
            assertQrCompany(qr);
        }
        list.sort(Comparator.comparing(PlQrCode::getQrNo));
        return list;
    }

    // ===================== 报工退回回滚 =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rollbackByReport(Long reportId, Long operatorId, String reason) {
        if (reportId == null) {
            return;
        }
        List<PlQrScan> scans = qrScanMapper.selectList(new QueryWrapper<PlQrScan>()
                .eq("report_id", reportId).eq("status", 1).orderByDesc("scan_id").last("LIMIT 1"));
        if (scans.isEmpty()) {
            return;
        }
        PlQrScan scan = scans.get(0);
        PlQrProcess process = qrProcessMapper.lockById(scan.getQrProcessId());
        if (process != null) {
            BigDecimal newDone = nonNull(process.getQtyDone()).subtract(nonNull(scan.getQty())).max(BigDecimal.ZERO);
            int newPack = (process.getPackDone() == null ? 0 : process.getPackDone())
                    - (Objects.equals(scan.getSource(), 1) ? 1 : 0);
            process.setQtyDone(newDone);
            process.setPackDone(Math.max(0, newPack));
            process.setStatus(processStatus(process, newDone));
            qrProcessMapper.updateById(process);
        }
        scan.setStatus(2);
        scan.setRevokedBy(operatorId);
        scan.setRevokedAt(LocalDateTime.now());
        scan.setRemark(appendRemark(scan.getRemark(), StringUtils.hasText(reason) ? reason : "报工被退回"));
        qrScanMapper.updateById(scan);
        PlQrCode qr = qrCodeMapper.lockById(scan.getQrId());
        if (qr != null) {
            refreshQrStatus(qr);
        }
        log.info("[QR_CODE][ROLLBACK] reportId={} scanId={} operator={}", reportId, scan.getId(), operatorId);
    }

    // ===================== 手动报工扣减 =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deductManual(Long reportId, Long orderId, Long qrProcessId, String processName, Integer stage,
                             BigDecimal qty, Long staffId, String staffName, Long deptId, String workDate,
                             Long operatorId, String remark) {
        if (qty == null || qty.signum() <= 0) {
            return;
        }
        PlQrProcess target = null;
        PlQrCode qr = null;
        if (qrProcessId != null) {
            target = qrProcessMapper.selectById(qrProcessId);
            if (target == null) {
                throw new BusinessValidationException("指定的二维码工序不存在，请刷新页面后重试");
            }
            qr = qrCodeMapper.selectById(target.getQrId());
            if (qr == null || !Objects.equals(qr.getOrderId(), orderId)) {
                throw new BusinessValidationException("指定的二维码工序不属于该订单");
            }
        } else {
            List<PlQrCode> active = qrCodeMapper.selectList(new QueryWrapper<PlQrCode>()
                    .eq("order_id", orderId).in("status", STATUS_NOT_STARTED, STATUS_PRODUCING)
                    .orderByAsc("qr_id"));
            if (active.isEmpty()) {
                throw new BusinessValidationException("该订单还没有可用的二维码（未生成/已完成/已作废），不能扣减二维码进度");
            }
            List<PlQrProcess> exact = new ArrayList<>();
            List<PlQrCode> exactQr = new ArrayList<>();
            List<PlQrProcess> stageMatch = new ArrayList<>();
            List<PlQrCode> stageQr = new ArrayList<>();
            for (PlQrCode item : active) {
                for (PlQrProcess p : listProcesses(item.getId())) {
                    if (Objects.equals(p.getStatus(), 2)) {
                        continue;
                    }
                    if (stage != null && Objects.equals(p.getProcessStage(), stage)) {
                        boolean nameEq = StringUtils.hasText(processName)
                                && StringUtils.hasText(p.getProcessName())
                                && p.getProcessName().trim().equals(processName.trim());
                        if (nameEq) {
                            exact.add(p);
                            exactQr.add(item);
                        } else {
                            stageMatch.add(p);
                            stageQr.add(item);
                        }
                    }
                }
            }
            if (exact.size() == 1) {
                target = exact.get(0);
                qr = exactQr.get(0);
            } else if (exact.isEmpty() && stageMatch.size() == 1) {
                target = stageMatch.get(0);
                qr = stageQr.get(0);
            } else if (exact.size() + stageMatch.size() == 0) {
                throw new BusinessValidationException("二维码中没有找到与「"
                        + (StringUtils.hasText(processName) ? processName : stageName(stage)) + "」对应的工序");
            } else {
                throw new BusinessValidationException("该订单匹配到多个二维码工序，请先指定要扣减的二维码工序");
            }
        }
        if (Objects.equals(qr.getStatus(), STATUS_VOID)) {
            throw new BusinessValidationException("该二维码已作废，不能扣减进度");
        }
        PlQrCode lockedQr = qrCodeMapper.lockById(qr.getId());
        if (lockedQr == null || Objects.equals(lockedQr.getStatus(), STATUS_VOID)) {
            throw new BusinessValidationException("该二维码已作废，不能扣减进度");
        }
        PlQrProcess locked = qrProcessMapper.lockById(target.getId());
        if (locked == null || Objects.equals(locked.getStatus(), 2)) {
            throw new BusinessValidationException("二维码工序「" + target.getProcessName() + "」已经做完，不能再扣减");
        }
        BigDecimal remain = nonNull(locked.getQtyPlan()).subtract(nonNull(locked.getQtyDone()));
        if (qty.compareTo(remain) > 0) {
            throw new BusinessValidationException("二维码工序「" + locked.getProcessName() + "」剩余 "
                    + plain(remain) + " 件，本次填写 " + plain(qty) + " 件，请调整");
        }
        BigDecimal newDone = nonNull(locked.getQtyDone()).add(qty);
        locked.setQtyDone(newDone);
        locked.setStatus(processStatus(locked, newDone));
        qrProcessMapper.updateById(locked);

        PlQrScan scan = new PlQrScan();
        scan.setQrId(lockedQr.getId());
        scan.setQrProcessId(locked.getId());
        scan.setReportId(reportId);
        scan.setStaffId(staffId);
        scan.setStaffName(staffName);
        scan.setDeptId(deptId);
        scan.setWorkDate(workDate);
        scan.setQty(qty);
        scan.setPackNo(0);
        scan.setSource(2);
        scan.setStatus(1);
        scan.setRemark(StringUtils.hasText(remark) ? remark : "手动报工扣减");
        scan.setCreatedBy(operatorId);
        qrScanMapper.insert(scan);

        refreshQrStatus(lockedQr);
        log.info("[QR_CODE][MANUAL_DEDUCT] qrNo={} process={} qty={} reportId={}",
                lockedQr.getQrNo(), locked.getProcessName(), plain(qty), reportId);
    }

    // ===================== 内部工具 =====================

    private Map<Long, List<PlQrProcess>> loadProcessMap(List<Long> qrIds) {
        Map<Long, List<PlQrProcess>> map = new HashMap<>();
        if (qrIds == null || qrIds.isEmpty()) {
            return map;
        }
        List<PlQrProcess> all = qrProcessMapper.selectList(new QueryWrapper<PlQrProcess>()
                .in("qr_id", qrIds).orderByAsc("seq_no", "id"));
        for (PlQrProcess p : all) {
            map.computeIfAbsent(p.getQrId(), k -> new ArrayList<>()).add(p);
        }
        return map;
    }

    private List<PlQrProcess> listProcesses(Long qrId) {
        return qrProcessMapper.selectList(new QueryWrapper<PlQrProcess>()
                .eq("qr_id", qrId).orderByAsc("seq_no", "id"));
    }

    /** 把工序进度行转成视图，并按顺序计算「后道超过前道」标红。 */
    private List<QrCodeDetail.ProcessView> buildProcessViews(PlQrCode qr, List<PlQrProcess> processes) {
        List<PlQrProcess> sorted = new ArrayList<>(processes);
        sorted.sort(Comparator.comparing((PlQrProcess p) -> p.getSeqNo() == null ? 0 : p.getSeqNo())
                .thenComparing(p -> p.getId() == null ? 0L : p.getId()));
        List<QrCodeDetail.ProcessView> views = new ArrayList<>();
        QrCodeDetail.ProcessView prev = null;
        boolean qrActive = Objects.equals(qr.getStatus(), STATUS_NOT_STARTED) || Objects.equals(qr.getStatus(), STATUS_PRODUCING);
        for (PlQrProcess p : sorted) {
            QrCodeDetail.ProcessView v = new QrCodeDetail.ProcessView();
            v.setId(p.getId());
            v.setStyleProcessId(p.getStyleProcessId());
            v.setProcessId(p.getProcessId());
            v.setProcessName(p.getProcessName());
            v.setProcessStage(p.getProcessStage());
            v.setStageName(stageName(p.getProcessStage()));
            v.setSeqNo(p.getSeqNo());
            v.setPiecePrice(nonNull(p.getPiecePrice()));
            BigDecimal plan = nonNull(p.getQtyPlan());
            BigDecimal done = nonNull(p.getQtyDone());
            BigDecimal remain = plan.subtract(done).max(BigDecimal.ZERO);
            v.setQtyPlan(plan);
            v.setQtyDone(done);
            v.setQtyRemain(remain);
            v.setPackDone(p.getPackDone() == null ? 0 : p.getPackDone());
            v.setPackTotal(qr.getPackTotal());
            int st = p.getStatus() == null ? 0 : p.getStatus();
            v.setStatus(st);
            v.setStatusName(processStatusName(st));
            boolean canScan = qrActive && st != 2 && remain.signum() > 0;
            v.setCanScan(canScan);
            v.setNextQty(canScan ? nonNull(qr.getPackQty()).min(remain) : BigDecimal.ZERO);
            v.setNextPackNo((p.getPackDone() == null ? 0 : p.getPackDone()) + 1);
            if (prev != null && done.compareTo(nonNull(prev.getQtyDone())) > 0) {
                BigDecimal over = done.subtract(nonNull(prev.getQtyDone()));
                v.setExceeded(true);
                v.setPreviousProcessName(prev.getProcessName());
                v.setPreviousQtyDone(nonNull(prev.getQtyDone()));
                v.setOverQty(over);
                v.setWarnText("后道「" + p.getProcessName() + "」已做 " + plain(done)
                        + " 件，超过前道「" + prev.getProcessName() + "」的 " + plain(prev.getQtyDone())
                        + " 件，超出 " + plain(over) + " 件；请组长核实是否跳序生产或报工录错。");
            }
            views.add(v);
            prev = v;
        }
        return views;
    }

    private List<QrCodeDetail.ScanView> loadScanViews(Long qrId, List<PlQrProcess> processes) {
        Map<Long, String> nameMap = new HashMap<>();
        for (PlQrProcess p : processes) {
            nameMap.put(p.getId(), p.getProcessName());
        }
        List<PlQrScan> scans = qrScanMapper.selectList(new QueryWrapper<PlQrScan>()
                .eq("qr_id", qrId).orderByDesc("scan_id").last("LIMIT 100"));
        Map<Long, PrReport> reportMap = new HashMap<>();
        List<Long> reportIds = scans.stream().map(PlQrScan::getReportId)
                .filter(Objects::nonNull).distinct().toList();
        if (!reportIds.isEmpty()) {
            for (PrReport r : reportMapper.selectBatchIds(reportIds)) {
                reportMap.put(r.getId(), r);
            }
        }
        List<QrCodeDetail.ScanView> views = new ArrayList<>();
        for (PlQrScan s : scans) {
            QrCodeDetail.ScanView v = new QrCodeDetail.ScanView();
            v.setScanId(s.getId());
            v.setQrProcessId(s.getQrProcessId());
            v.setProcessName(nameMap.get(s.getQrProcessId()));
            v.setStaffId(s.getStaffId());
            v.setStaffName(s.getStaffName());
            v.setWorkDate(s.getWorkDate());
            v.setQty(s.getQty());
            v.setPackNo(s.getPackNo());
            v.setSource(s.getSource());
            v.setSourceName(Objects.equals(s.getSource(), 2) ? "手动扣减" : "扫码");
            v.setStatus(s.getStatus());
            v.setStatusName(Objects.equals(s.getStatus(), 2) ? "已撤销" : "有效");
            v.setReportId(s.getReportId());
            PrReport report = s.getReportId() == null ? null : reportMap.get(s.getReportId());
            if (report != null) {
                v.setReportStatus(report.getStatus());
                v.setReportStatusName(reportStatusName(report.getStatus()));
            }
            v.setRevokedAt(format(s.getRevokedAt()));
            v.setRemark(s.getRemark());
            v.setCreatedAt(format(s.getCreatedAt()));
            views.add(v);
        }
        return views;
    }

    private void refreshQrStatus(PlQrCode qr) {
        if (qr == null || Objects.equals(qr.getStatus(), STATUS_VOID)) {
            return;
        }
        List<PlQrProcess> processes = listProcesses(qr.getId());
        boolean allDone = !processes.isEmpty();
        boolean anyDone = false;
        for (PlQrProcess p : processes) {
            if (!Objects.equals(p.getStatus(), 2)) {
                allDone = false;
            }
            if (nonNull(p.getQtyDone()).signum() > 0) {
                anyDone = true;
            }
        }
        int newStatus = allDone ? STATUS_DONE : (anyDone ? STATUS_PRODUCING : STATUS_NOT_STARTED);
        if (!Objects.equals(qr.getStatus(), newStatus)) {
            qr.setStatus(newStatus);
            qrCodeMapper.updateById(qr);
        }
    }

    private Integer processStatus(PlQrProcess process, BigDecimal done) {
        BigDecimal plan = nonNull(process.getQtyPlan());
        if (plan.signum() > 0 && done.compareTo(plan) >= 0) {
            return 2;
        }
        return done.signum() > 0 ? 1 : 0;
    }

    private long countPendingSamples(Long orderId) {
        List<SmSample> samples = sampleMapper.selectList(new QueryWrapper<SmSample>()
                .eq("order_id", orderId).eq("is_del", 0).ne("status", SAMPLE_STATUS_VOID));
        long pending = 0;
        for (SmSample s : samples) {
            boolean confirmed = Objects.equals(s.getStatus(), SAMPLE_STATUS_PASSED)
                    && Objects.equals(s.getConfirmResult(), 1);
            if (!confirmed) {
                pending++;
            }
        }
        return pending;
    }

    private List<SysStyleProcess> activeStyleProcesses(Long styleId) {
        List<SysStyleProcess> all = styleProcessMapper.listByStyle(styleId);
        List<SysStyleProcess> list = new ArrayList<>();
        if (all != null) {
            for (SysStyleProcess sp : all) {
                if (sp.getStatus() == null || Objects.equals(sp.getStatus(), 1)) {
                    list.add(sp);
                }
            }
        }
        list.sort(Comparator.comparing((SysStyleProcess p) -> p.getSeqNo() == null ? 0 : p.getSeqNo())
                .thenComparing(p -> p.getId() == null ? 0L : p.getId()));
        return list;
    }

    /** 工序实际计件单价 = 款式工序件价 × 难度系数（与报工现有取价口径一致）。 */
    private BigDecimal effectivePrice(SysStyleProcess sp) {
        BigDecimal base = nonNull(sp.getPiecePrice());
        BigDecimal rate = sp.getDifficultyRate() == null || sp.getDifficultyRate().signum() <= 0
                ? BigDecimal.ONE : sp.getDifficultyRate();
        return base.multiply(rate).setScale(4, RoundingMode.HALF_UP);
    }

    private String normalizeQrNo(String raw) {
        if (!StringUtils.hasText(raw)) {
            throw new BusinessValidationException("二维码内容为空");
        }
        String value = raw.trim();
        int idx = value.indexOf("/m/qr/");
        String no = idx >= 0 ? value.substring(idx + "/m/qr/".length()) : value;
        int query = no.indexOf('?');
        if (query > 0) {
            no = no.substring(0, query);
        }
        int slash = no.indexOf('/');
        if (slash > 0) {
            no = no.substring(0, slash);
        }
        return no.trim();
    }

    private String qrBaseUrl() {
        String value = reportScopeService.configValue(CONFIG_QR_BASE, DEFAULT_QR_BASE);
        if (!StringUtils.hasText(value)) {
            value = DEFAULT_QR_BASE;
        }
        String base = value.trim();
        return base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    private String statusName(Integer status) {
        if (status == null) {
            return "—";
        }
        return switch (status) {
            case STATUS_NOT_STARTED -> "未开始";
            case STATUS_PRODUCING -> "生产中";
            case STATUS_DONE -> "已完成";
            case STATUS_VOID -> "已作废";
            default -> "—";
        };
    }

    private String processStatusName(Integer status) {
        if (status == null) {
            return "未开始";
        }
        return switch (status) {
            case 1 -> "进行中";
            case 2 -> "已完成";
            default -> "未开始";
        };
    }

    private String reportStatusName(Integer status) {
        if (status == null) {
            return "—";
        }
        return switch (status) {
            case 1 -> "待确认";
            case 2 -> "已确认";
            case 3 -> "已结算";
            case 4 -> "已退回";
            default -> "—";
        };
    }

    private String stageName(Integer stage) {
        if (stage == null) {
            return "—";
        }
        return switch (stage) {
            case 1 -> "裁剪";
            case 2 -> "缝制";
            case 3 -> "剪线";
            case 4 -> "整烫";
            case 5 -> "包装";
            case 6 -> "质检";
            default -> "工序" + stage;
        };
    }

    private String orderStatusName(Integer status) {
        if (status == null) {
            return "—";
        }
        return switch (status) {
            case 10 -> "初始";
            case 15 -> "待复议";
            case 20 -> "已审核";
            case 30 -> "样衣生成中";
            case 40 -> "样衣已完成";
            case 50 -> "待生产";
            case 60 -> "生产中";
            case 70 -> "生产完成";
            case 80 -> "已关闭";
            case 85 -> "暂停";
            case 90 -> "部分交付";
            case 95 -> "已完成";
            case 96 -> "延期";
            default -> "状态" + status;
        };
    }

    private String format(LocalDateTime time) {
        return time == null ? null : time.format(DATE_TIME_FMT);
    }

    private String appendRemark(String origin, String append) {
        if (!StringUtils.hasText(origin)) {
            return append == null || append.length() <= 200 ? append : append.substring(0, 200);
        }
        String merged = origin + "；" + append;
        return merged.length() > 200 ? merged.substring(0, 200) : merged;
    }

    private static BigDecimal nonNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static String plain(BigDecimal value) {
        return value == null ? "0" : value.stripTrailingZeros().toPlainString();
    }
}