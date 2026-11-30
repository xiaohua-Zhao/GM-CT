package com.chengtai.fashionmgmt.module.st.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.module.pl.entity.PlMaterialReq;
import com.chengtai.fashionmgmt.module.pl.mapper.PlMaterialReqMapper;
import com.chengtai.fashionmgmt.module.st.entity.StFlow;
import com.chengtai.fashionmgmt.module.st.entity.StStock;
import com.chengtai.fashionmgmt.module.st.mapper.StFlowMapper;
import com.chengtai.fashionmgmt.module.st.mapper.StStockMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 出入库流水业务服务。
 * <p>
 * 流水即"出库单/入库单"载体：同一 flow_no 的多行组成一张单。
 * 单据生成后为"待确认"，在流水页面确认时才校验库存（出库）或增加库存（入库）并记账。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StFlowService extends AbstractBaseService<StFlowMapper, StFlow> {

    /** 记账状态：待确认（单据已生成，尚未过账，不影响库存）。 */
    public static final int STATUS_WAIT = 0;
    /** 记账状态：已记账（出库已扣库存 / 入库已加库存）。 */
    public static final int STATUS_POSTED = 1;
    /** 记账状态：作废。 */
    public static final int STATUS_VOID = 2;

    /** 方向：入库。 */
    private static final int DIRECTION_IN = 1;
    /** 方向：出库。 */
    private static final int DIRECTION_OUT = 2;
    /** 来源类型：领料单。 */
    private static final int SOURCE_TYPE_REQUISITION = 4;

    private final StFlowMapper flowMapper;
    private final StStockMapper stockMapper;
    private final PlMaterialReqMapper materialReqMapper;

    /**
     * 确认一张出入库单（同一 flow_no 的全部明细行整体过账）。
     * <p>
     * 出库：按 仓库+物品+颜色 汇总需求，可用量不足则整单拒绝（一张单不允许半出）；
     * 入库：库存行存在则加现存，不存在则新建库存行。
     */
    @Transactional
    public void confirm(String flowNo) {
        if (!StringUtils.hasText(flowNo)) {
            throw new BusinessValidationException("出入库单号不能为空");
        }
        String no = flowNo.trim();
        List<StFlow> rows = flowMapper.selectList(new LambdaQueryWrapper<StFlow>()
                .eq(StFlow::getFlowNo, no)
                .orderByAsc(StFlow::getSeqNo));
        if (rows.isEmpty()) {
            throw new BusinessValidationException("出入库单不存在：" + no);
        }
        for (StFlow row : rows) {
            if (!Integer.valueOf(STATUS_WAIT).equals(row.getStatus())) {
                throw new BusinessValidationException("出入库单 " + no + " 已确认或已作废，不能重复操作");
            }
        }
        Integer direction = rows.get(0).getDirection();
        if (Integer.valueOf(DIRECTION_OUT).equals(direction)) {
            confirmOut(rows);
        } else if (Integer.valueOf(DIRECTION_IN).equals(direction)) {
            confirmIn(rows);
        } else {
            throw new BusinessValidationException("出入库单方向异常，无法确认");
        }
        for (StFlow row : rows) {
            row.setStatus(STATUS_POSTED);
            flowMapper.updateById(row);
        }
        if (Integer.valueOf(DIRECTION_OUT).equals(direction)) {
            markRequisitionOut(rows);
        }
        log.info("[ST_FLOW][CONFIRM] flowNo={} direction={} lines={}", no, direction, rows.size());
    }

    /** 出库确认：整单校验库存，任何一行不足即整单拒绝；通过后逐行扣减。 */
    private void confirmOut(List<StFlow> rows) {
        Map<String, StStock> stocks = new LinkedHashMap<>();
        Map<String, BigDecimal> needed = new LinkedHashMap<>();
        Map<String, String> labels = new LinkedHashMap<>();
        List<String> problems = new ArrayList<>();
        for (StFlow row : rows) {
            String key = stockKey(row);
            needed.merge(key, zero(row.getQty()), BigDecimal::add);
            labels.putIfAbsent(key, flowLabel(row));
            if (!stocks.containsKey(key)) {
                StStock stock = stockMapper.selectByWarehouseItem(
                        row.getWarehouseId(), row.getItemType(), row.getItemId(), row.getColor());
                stocks.put(key, stock);
                if (stock == null) {
                    problems.add(labels.get(key) + " 在该仓库没有库存记录");
                }
            }
        }
        for (Map.Entry<String, BigDecimal> entry : needed.entrySet()) {
            StStock stock = stocks.get(entry.getKey());
            if (stock == null) {
                continue;
            }
            BigDecimal available = zero(stock.getQtyOnHand()).subtract(zero(stock.getLockedQty()));
            if (available.compareTo(entry.getValue()) < 0) {
                problems.add(labels.get(entry.getKey())
                        + " 需用 " + entry.getValue().stripTrailingZeros().toPlainString()
                        + "，可用 " + available.stripTrailingZeros().toPlainString());
            }
        }
        if (!problems.isEmpty()) {
            throw new BusinessValidationException("库存不足，整单不能出库：" + String.join("；", problems));
        }
        for (StFlow row : rows) {
            StStock stock = stocks.get(stockKey(row));
            int affected = stockMapper.deductOnHand(stock.getId(), zero(row.getQty()));
            if (affected != 1) {
                throw new BusinessValidationException("库存不足，出库失败：" + flowLabel(row)
                        + "（可能已被其他单据占用），请刷新后重试");
            }
        }
    }

    /** 入库确认：库存行存在则增加现存，不存在则新建一行库存。 */
    private void confirmIn(List<StFlow> rows) {
        String today = LocalDate.now().toString();
        for (StFlow row : rows) {
            StStock stock = stockMapper.selectByWarehouseItem(
                    row.getWarehouseId(), row.getItemType(), row.getItemId(), row.getColor());
            if (stock == null) {
                StStock created = new StStock();
                created.setDeptId(row.getDeptId());
                created.setWarehouseId(row.getWarehouseId());
                created.setItemType(row.getItemType());
                created.setItemId(row.getItemId());
                created.setItemCode(row.getItemCode());
                created.setItemName(row.getItemName());
                created.setColor(row.getColor());
                created.setSize(row.getSize());
                created.setUnit(row.getUnit());
                created.setQtyOnHand(zero(row.getQty()));
                created.setLockedQty(BigDecimal.ZERO);
                created.setAvgPrice(zero(row.getPrice()));
                created.setSafetyQty(BigDecimal.ZERO);
                created.setLastInDate(today);
                created.setStatus(1);
                stockMapper.insert(created);
            } else {
                stockMapper.increaseOnHand(stock.getId(), zero(row.getQty()));
            }
        }
    }

    /** 出库确认后回写来源领料单：实发数量与金额、已出库状态、发料日期。 */
    private void markRequisitionOut(List<StFlow> rows) {
        String today = LocalDate.now().toString();
        List<String> reqNos = new ArrayList<>();
        for (StFlow row : rows) {
            if (Objects.equals(row.getSourceType(), SOURCE_TYPE_REQUISITION)
                    && StringUtils.hasText(row.getSourceNo())
                    && !reqNos.contains(row.getSourceNo())) {
                reqNos.add(row.getSourceNo());
            }
        }
        for (String reqNo : reqNos) {
            List<PlMaterialReq> reqRows = materialReqMapper.listByReqNo(reqNo);
            if (reqRows.isEmpty()) {
                continue;
            }
            for (PlMaterialReq req : reqRows) {
                BigDecimal qty = zero(req.getQtyReq());
                req.setQtyIssued(qty);
                req.setAmount(qty.multiply(zero(req.getPrice())).setScale(2, RoundingMode.HALF_UP));
                materialReqMapper.updateIssueItem(req);
            }
            materialReqMapper.markOutDone(reqRows.get(0).getProdPlanId(), reqNo, today);
            log.info("[ST_FLOW][CONFIRM][REQ] reqNo={} lines={}", reqNo, reqRows.size());
        }
    }

    /** 库存聚合键：仓库 + 物品类型 + 物品ID + 颜色。 */
    private String stockKey(StFlow row) {
        return row.getWarehouseId() + "|" + row.getItemType() + "|" + row.getItemId()
                + "|" + (row.getColor() == null ? "" : row.getColor());
    }

    /** 流水行展示名：优先名称，其次编码，最后按 ID 兜底。 */
    private String flowLabel(StFlow row) {
        String name = StringUtils.hasText(row.getItemName()) ? row.getItemName() : "物品#" + row.getItemId();
        String color = StringUtils.hasText(row.getColor()) ? "（" + row.getColor() + "）" : "";
        return StringUtils.hasText(row.getItemCode()) ? row.getItemCode() + " " + name + color : name + color;
    }

    /** 空值安全的 BigDecimal 归一化。 */
    private BigDecimal zero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
