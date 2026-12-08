package com.chengtai.fashionmgmt.module.sys.service.impl;

import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.BusinessValueUtils;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyleProcess;
import com.chengtai.fashionmgmt.module.sys.mapper.SysStyleMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysStyleProcessMapper;
import com.chengtai.fashionmgmt.module.sys.service.SysStyleProcessService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 款式工序服务实现，通过 Mapper 操作 t_sys_style_process。
 * 保存、修改或删除工序后，自动把本款全部工序说明按类别汇总回款式主档。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysStyleProcessServiceImpl extends AbstractBaseService<SysStyleProcessMapper, SysStyleProcess>
        implements SysStyleProcessService {
    private static final Map<Integer, String> STAGE_LABELS = Map.of(
            1, "裁剪",
            2, "缝制",
            3, "剪线",
            4, "整烫",
            5, "包装",
            6, "质检"
    );

    private final SysStyleMapper styleMapper;

    /** 按款式查询有效工序行，先按工序顺序、再按主键保证展示稳定。 */
    @Override
    public List<SysStyleProcess> listByStyle(Long styleId) {
        return baseMapper.listByStyle(styleId);
    }

    /** 新增款式工序并同步主档工艺说明。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean create(SysStyleProcess request) {
        log.info("[STYLE_PROCESS][CREATE][IN] styleId={} processId={} processName={} processDesc={}",
                request.getStyleId(), request.getProcessId(), request.getProcessName(), request.getProcessDesc());
        request.setId(null);
        normalize(request);
        validate(request);
        int affected = baseMapper.insertBusiness(request);
        if (affected == 1) syncStyleTechDesc(request.getStyleId());
        log.info("[STYLE_PROCESS][CREATE][OUT] affected={} processId={} styleId={}", affected, request.getId(), request.getStyleId());
        return affected == 1;
    }

    /** 修改款式工序并同步主档工艺说明。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean update(SysStyleProcess request) {
        log.info("[STYLE_PROCESS][UPDATE][IN] id={} styleId={} processId={} processDesc={}",
                request.getId(), request.getStyleId(), request.getProcessId(), request.getProcessDesc());
        if (request.getId() == null) throw new BusinessValidationException("款式工序主键不能为空");
        SysStyleProcess existing = baseMapper.selectById(request.getId());
        if (existing == null) throw new BusinessValidationException("款式工序不存在");
        Long originalStyleId = existing.getStyleId();
        BusinessValueUtils.copyNonNullProperties(request, existing);
        existing.setId(request.getId());
        existing.setStyleId(originalStyleId);
        normalize(existing);
        validate(existing);
        int affected = baseMapper.updateBusiness(existing);
        if (affected == 1) syncStyleTechDesc(existing.getStyleId());
        log.info("[STYLE_PROCESS][UPDATE][OUT] affected={} processId={} styleId={}", affected, existing.getId(), existing.getStyleId());
        return affected == 1;
    }

    /** 逻辑删除款式工序并同步主档工艺说明。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long id) {
        log.info("[STYLE_PROCESS][DELETE][IN] id={}", id);
        SysStyleProcess existing = baseMapper.selectById(id);
        if (existing == null) return false;
        int affected = baseMapper.deleteBusiness(id, existing.getStyleId());
        if (affected == 1) syncStyleTechDesc(existing.getStyleId());
        log.info("[STYLE_PROCESS][DELETE][OUT] affected={} processId={} styleId={}", affected, id, existing.getStyleId());
        return affected == 1;
    }

    /** 补齐默认值并规范金额字段。 */
    private void normalize(SysStyleProcess entity) {
        if (entity.getProcessStage() == null) entity.setProcessStage(2);
        if (entity.getSeqNo() == null || entity.getSeqNo() < 1) entity.setSeqNo(1);
        entity.setStdMinute(BusinessValueUtils.money(entity.getStdMinute()));
        entity.setPiecePrice(BusinessValueUtils.money(entity.getPiecePrice()));
        if (entity.getDifficultyRate() == null || entity.getDifficultyRate().signum() <= 0) {
            entity.setDifficultyRate(BigDecimal.ONE);
        }
        if (entity.getIsOutsource() == null) entity.setIsOutsource(0);
        if (entity.getStatus() == null) entity.setStatus(1);
        if (!StringUtils.hasText(entity.getEffDate())) entity.setEffDate(LocalDate.now().toString());
        if (entity.getProcessDesc() != null) entity.setProcessDesc(entity.getProcessDesc().trim());
    }

    /** 校验工序关联和金额范围。 */
    private void validate(SysStyleProcess entity) {
        if (entity.getStyleId() == null) throw new BusinessValidationException("款式ID不能为空");
        if (entity.getProcessId() == null) throw new BusinessValidationException("请选择工序");
        if (!StringUtils.hasText(entity.getProcessName())) throw new BusinessValidationException("工序名称不能为空");
        if (entity.getStdMinute().signum() < 0) throw new BusinessValidationException("标准工时不能小于0");
        if (entity.getPiecePrice().signum() < 0) throw new BusinessValidationException("计件单价不能小于0");
    }

    /**
     * 汇总本款全部非空工序说明。每个类别一行；同类存在多条时按工序顺序编号。
     * 示例：缝制：1、拉线头：内容，2、印花：内容
     */
    private void syncStyleTechDesc(Long styleId) {
        List<SysStyleProcess> rows = baseMapper.listByStyle(styleId);
        Map<Integer, List<SysStyleProcess>> groups = new TreeMap<>();
        for (SysStyleProcess row : rows) {
            String desc = normalizeDescription(row.getProcessDesc());
            if (!StringUtils.hasText(desc)) continue;
            Integer category = row.getProcessType() != null ? row.getProcessType() : row.getProcessStage();
            groups.computeIfAbsent(category == null ? 0 : category, key -> new ArrayList<>()).add(row);
        }
        List<String> lines = new ArrayList<>();
        for (Map.Entry<Integer, List<SysStyleProcess>> entry : groups.entrySet()) {
            String category = STAGE_LABELS.getOrDefault(entry.getKey(), "未分类");
            List<SysStyleProcess> items = entry.getValue();
            if (items.size() == 1) {
                SysStyleProcess row = items.get(0);
                lines.add(category + "：" + normalizeDescription(row.getProcessDesc()));
                continue;
            }
            StringBuilder line = new StringBuilder(category).append("：");
            for (int i = 0; i < items.size(); i++) {
                SysStyleProcess row = items.get(i);
                if (i > 0) line.append('，');
                String processName = StringUtils.hasText(row.getProcessName()) ? row.getProcessName().trim() : "工序";
                line.append(i + 1).append('、').append(processName).append('：')
                        .append(normalizeDescription(row.getProcessDesc()));
            }
            lines.add(line.toString());
        }
        String summary = String.join("\n", lines);
        styleMapper.updateTechDesc(styleId, summary.isBlank() ? null : summary);
        log.info("[STYLE_PROCESS][SYNC_TECH_DESC] styleId={} categoryCount={} summaryLength={}",
                styleId, lines.size(), summary.length());
    }

    /** 工序说明按单行文本汇总，避免弹框中的换行破坏主档一行一个类别。 */
    private String normalizeDescription(String desc) {
        return desc == null ? "" : desc.replaceAll("\\s+", " ").trim();
    }
}