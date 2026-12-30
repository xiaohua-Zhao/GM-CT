package com.chengtai.fashionmgmt.module.qc.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.ForbiddenException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.auth.security.DataScopeService;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.entity.OdOrderItem;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderItemMapper;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.pl.entity.PlProdPlan;
import com.chengtai.fashionmgmt.module.pl.entity.PlTask;
import com.chengtai.fashionmgmt.module.pl.mapper.PlProdPlanMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlTaskMapper;
import com.chengtai.fashionmgmt.module.qc.dto.QcInspectionRequest;
import com.chengtai.fashionmgmt.module.qc.dto.QcRepairRequest;
import com.chengtai.fashionmgmt.module.qc.entity.QcDefect;
import com.chengtai.fashionmgmt.module.qc.entity.QcRecord;
import com.chengtai.fashionmgmt.module.qc.entity.QcRepair;
import com.chengtai.fashionmgmt.module.qc.mapper.QcDefectMapper;
import com.chengtai.fashionmgmt.module.qc.mapper.QcRecordMapper;
import com.chengtai.fashionmgmt.module.qc.mapper.QcRepairMapper;
import com.chengtai.fashionmgmt.module.st.entity.StFlow;
import com.chengtai.fashionmgmt.module.st.entity.StWarehouse;
import com.chengtai.fashionmgmt.module.st.mapper.StFlowMapper;
import com.chengtai.fashionmgmt.module.st.mapper.StWarehouseMapper;
import com.chengtai.fashionmgmt.module.st.service.StFlowService;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** 生产质检、缺陷记录、返修处理和成品入库。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QcService extends AbstractBaseService<QcRecordMapper, QcRecord> {
    private final QcRecordMapper recordMapper;
    private final QcRepairMapper repairMapper;
    private final QcDefectMapper defectMapper;
    private final PlTaskMapper taskMapper;
    private final PlProdPlanMapper planMapper;
    private final OdOrderMapper orderMapper;
    private final OdOrderItemMapper orderItemMapper;
    private final StFlowMapper flowMapper;
    private final StWarehouseMapper warehouseMapper;
    private final StFlowService flowService;
    private final CodeGeneratorService codeGeneratorService;
    private final DataScopeService dataScopeService;

    /** 质检分页补充订单号与工序任务号，避免列表直接展示原始 ID。 */
    @Override
    public IPage<QcRecord> page(long current, long size, String keyword, String keywordColumn) {
        return fillDisplay(super.page(current, size, keyword, keywordColumn));
    }

    /** 带筛选条件分页时同样补充订单号与工序任务号。 */
    @Override
    public IPage<QcRecord> pageWithFilters(long current, long size, String keyword, String keywordColumn, Map<String, Object> filters) {
        return fillDisplay(super.pageWithFilters(current, size, keyword, keywordColumn, filters));
    }

    private IPage<QcRecord> fillDisplay(IPage<QcRecord> page) {
        for (QcRecord record : page.getRecords()) {
            if (record.getOrderId() != null) {
                OdOrder order = orderMapper.selectById(record.getOrderId());
                if (order != null) record.setOrderNo(order.getOrderNo());
            }
            if (record.getTaskId() != null) {
                PlTask task = taskMapper.selectById(record.getTaskId());
                if (task != null) record.setTaskNo(task.getTaskNo());
            }
        }
        return page;
    }

    public List<QcDefect> defects() {
        return defectMapper.listEnabled();
    }

    public List<QcRepair> repairs(Long recordId) {
        return repairMapper.listByRecordId(recordId);
    }

    public List<PlTask> eligibleTasks() {
        return taskMapper.listEligibleTasks(dataScopeService.filter(PlTask.class, "t"));
    }

    @Transactional
    public QcRecord inspect(QcInspectionRequest request) {
        if (request == null || request.getTaskId() == null) throw new BusinessValidationException("请选择生产任务");
        PlTask task = taskMapper.selectById(request.getTaskId());
        if (task == null) throw new BusinessValidationException("生产任务不存在");
        if (!dataScopeService.canAccess(task)) throw new ForbiddenException("无权质检该任务");
        if (!BizEnums.EnableStatus.ENABLED.matches(task.getQcNeed())) throw new BusinessValidationException("该任务不需要质检");
        BigDecimal sample = value(request.getQtySample());
        BigDecimal pass = value(request.getQtyPass());
        BigDecimal reject = value(request.getQtyReject());
        if (sample.signum() <= 0) throw new BusinessValidationException("抽检数量必须大于0");
        if (pass.signum() < 0 || reject.signum() < 0 || pass.add(reject).compareTo(sample) != 0) {
            throw new BusinessValidationException("合格数量与不合格数量合计必须等于抽检数量");
        }
        int result = request.getResult() == null || request.getResult() == 0
                ? (reject.signum() > 0 ? BizEnums.QcInspectionResult.FAILED.getCode() : BizEnums.QcInspectionResult.PASSED.getCode())
                : request.getResult();
        if (BizEnums.QcInspectionResult.PASSED.matches(result) && reject.signum() > 0) {
            throw new BusinessValidationException("存在不合格数量时不能判定质检合格");
        }

        PlProdPlan plan = planMapper.selectById(task.getProdPlanId());
        if (plan == null) throw new BusinessValidationException("生产计划不存在");
        OdOrder order = orderMapper.selectById(plan.getOrderId());
        if (order == null) throw new BusinessValidationException("订单不存在");
        List<OdOrderItem> items = orderItemMapper.listByOrderId(order.getId());
        OdOrderItem firstItem = items.isEmpty() ? null : items.get(0);

        QcRecord record = new QcRecord();
        record.setCompanyId(order.getCompanyId());
        record.setDeptId(task.getDeptId());
        record.setQcNo(codeGeneratorService.generate("QC_RECORD").getPreviewCode());
        record.setSeqNo(1);
        record.setTaskId(task.getId());
        record.setQcType(request.getQcType() == null ? 2 : request.getQcType());
        record.setOrderId(order.getId());
        record.setProdPlanId(plan.getId());
        record.setProcessStage(task.getProcessStage());
        record.setStyleCode(firstItem == null ? null : firstItem.getStyleCode());
        record.setColor(firstItem == null ? null : firstItem.getColor());
        record.setSize(firstItem == null ? null : firstItem.getSize());
        record.setQtyBatch(task.getQtyDone() == null ? value(task.getQtyPlan()) : task.getQtyDone());
        record.setQtySample(sample);
        record.setQtyPass(pass);
        record.setQtyReject(reject);
        record.setDefectRate(sample.signum() == 0 ? BigDecimal.ZERO : reject.divide(sample, 4, RoundingMode.HALF_UP));
        record.setDefectCode(request.getDefectCode());
        record.setDefectName(request.getDefectName());
        record.setDefectLevel(request.getDefectLevel());
        record.setDefectQty(request.getDefectQty() == null ? reject : value(request.getDefectQty()));
        record.setHandle(request.getHandle() == null ? (BizEnums.QcInspectionResult.PASSED.matches(result) ? 1 : 2) : request.getHandle());
        record.setResult(result);
        record.setInspectorId(currentUserId());
        record.setQcDate(StringUtils.hasText(request.getQcDate()) ? request.getQcDate() : LocalDate.now().toString());
        record.setStatus(BizEnums.QcRecordStatus.SUBMITTED.getCode());
        record.setRemark(request.getRemark());
        recordMapper.insert(record);

        task.setQcStatus(BizEnums.QcInspectionResult.PASSED.matches(result)
                ? BizEnums.QcStatus.PASSED.getCode() : BizEnums.QcStatus.FAILED.getCode());
        task.setQcType(record.getQcType());
        task.setQcQtyCheck(value(task.getQcQtyCheck()).add(sample));
        task.setQcQtyPass(value(task.getQcQtyPass()).add(pass));
        task.setQcQtyReject(value(task.getQcQtyReject()).add(reject));
        task.setQcInspectorId(currentUserId());
        task.setQcLastDate(record.getQcDate());
        taskMapper.updateById(task);

        if (!BizEnums.QcInspectionResult.PASSED.matches(result) && reject.signum() > 0) {
            QcRepair repair = new QcRepair();
            repair.setCompanyId(order.getCompanyId());
            repair.setDeptId(task.getDeptId());
            repair.setRepairNo(codeGeneratorService.generate("QC_REPAIR").getPreviewCode());
            repair.setQcRecordId(record.getId());
            repair.setSourceSeqNo(record.getSeqNo());
            repair.setOrderId(order.getId());
            repair.setProdPlanId(plan.getId());
            repair.setStyleCode(record.getStyleCode());
            repair.setColor(record.getColor());
            repair.setSize(record.getSize());
            repair.setQty(reject);
            repair.setReason(StringUtils.hasText(record.getDefectName()) ? record.getDefectName() : "质检不合格返修");
            repair.setRepairStage(task.getProcessStage());
            repair.setRepairDeptId(task.getDeptId());
            repair.setStatus(BizEnums.RepairStatus.WAIT_REPAIR.getCode());
            repair.setRecheckResult(0);
            repair.setRemark(request.getRemark());
            repairMapper.insert(repair);
        }
        if (BizEnums.QcInspectionResult.PASSED.matches(result) && (task.getProcessStage() != null && task.getProcessStage() >= BizEnums.ProcessStage.PACKING.getCode())) {
            inboundFinishedGoods(record, order, firstItem, request.getWarehouseId());
        }
        return record;
    }

    @Transactional
    public QcRepair processRepair(Long repairId, QcRepairRequest request) {
        QcRepair repair = repairMapper.selectById(repairId);
        if (repair == null) throw new BusinessValidationException("返修单不存在");
        if (!dataScopeService.canAccess(repair)) throw new ForbiddenException("无权处理该返修单");
        if (request == null) throw new BusinessValidationException("返修处理参数不能为空");
        if (request.getWorkerId() != null) repair.setWorkerId(request.getWorkerId());
        if (StringUtils.hasText(request.getStartDate())) repair.setStartDate(request.getStartDate());
        if (StringUtils.hasText(request.getEndDate())) repair.setEndDate(request.getEndDate());
        if (request.getRecheckResult() != null && request.getRecheckResult() > 0) {
            repair.setRecheckResult(request.getRecheckResult());
            repair.setStatus(BizEnums.QcRecheckResult.PASSED.matches(request.getRecheckResult())
                    ? BizEnums.RepairStatus.DONE.getCode() : BizEnums.RepairStatus.SCRAPPED.getCode());
        } else {
            repair.setStatus(BizEnums.RepairStatus.REPAIRING.getCode());
        }
        if (StringUtils.hasText(request.getRemark())) repair.setRemark(request.getRemark());
        repairMapper.updateById(repair);
        return repair;
    }

    private void inboundFinishedGoods(QcRecord record, OdOrder order, OdOrderItem item, Long warehouseId) {
        if (item == null || item.getStyleId() == null) return;
        Long finalWarehouseId = warehouseId;
        Long companyId = record.getCompanyId() != null ? record.getCompanyId() : order.getCompanyId();
        if (finalWarehouseId != null) {
            StWarehouse chosen = warehouseMapper.selectById(finalWarehouseId);
            if (chosen == null || !java.util.Objects.equals(chosen.getCompanyId(), companyId)) {
                throw new BusinessValidationException("入库仓库必须属于当前公司");
            }
        } else {
            StWarehouse warehouse = companyId == null ? null : warehouseMapper.findFirstEnabledFinishedByCompany(companyId);
            finalWarehouseId = warehouse == null ? null : warehouse.getId();
        }
        if (finalWarehouseId == null) {
            log.warn("[QC][INBOUND_SKIP] no active warehouse orderId={}", order.getId());
            return;
        }
        String flowNo = codeGeneratorService.generate("STOCK_FLOW").getPreviewCode();
        StFlow flow = new StFlow();
        flow.setCompanyId(record.getCompanyId());
        flow.setDeptId(record.getDeptId());
        flow.setFlowNo(flowNo);
        flow.setSeqNo(1);
        flow.setDirection(1);
        flow.setBizType(2);
        flow.setWarehouseId(finalWarehouseId);
        flow.setItemType(2);
        flow.setItemId(item.getStyleId());
        flow.setItemCode(item.getStyleCode());
        flow.setItemName(item.getStyleCode());
        flow.setColor(item.getColor());
        flow.setSize(item.getSize());
        flow.setQty(record.getQtyPass());
        flow.setSourceType(2);
        flow.setSourceNo(record.getQcNo());
        flow.setFlowDate(record.getQcDate());
        flow.setOperatorId(currentUserId());
        flow.setStatus(BizEnums.StockFlowStatus.WAIT_CONFIRM.getCode());
        flow.setRemark("质检合格成品入库");
        flowMapper.insert(flow);
        flowService.confirm(flowNo);
    }

    private BigDecimal value(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount;
    }

    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }
}
