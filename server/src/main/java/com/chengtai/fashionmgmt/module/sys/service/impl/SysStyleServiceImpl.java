package com.chengtai.fashionmgmt.module.sys.service.impl;

import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyle;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyleMaterial;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyleProcess;
import com.chengtai.fashionmgmt.module.sys.mapper.SysStyleMapper;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import com.chengtai.fashionmgmt.module.sys.service.SysStyleMaterialService;
import com.chengtai.fashionmgmt.module.sys.service.SysStyleProcessService;
import com.chengtai.fashionmgmt.module.sys.service.SysStyleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 款式管理服务实现，通过 Mapper 操作 t_sys_style。 */
@Service
@RequiredArgsConstructor
public class SysStyleServiceImpl extends AbstractBaseService<SysStyleMapper, SysStyle> implements SysStyleService {
    private final SysStyleProcessService processService;
    private final SysStyleMaterialService materialService;
    private final CodeGeneratorService codeGeneratorService;
    private final CtStaffMapper staffMapper;

    /**
     * 复制款式：新建主档 + 复制工序 + 复制所需物料，整体在一个事务里完成。
     * 主档只复制业务内容，主键、款号、创建人、创建部门都不沿用源记录。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysStyle copyStyles(Long sourceId) {
        SysStyle source = getById(sourceId);
        if (source == null) {
            throw new BusinessValidationException("源款式不存在，无法复制");
        }
        SysStyle target = new SysStyle();
        target.setDeptId(currentDeptId());
        target.setStyleCode(codeGeneratorService.generate("STYLE").getPreviewCode());
        target.setStyleName(source.getStyleName());
        target.setCustStyleCode(source.getCustStyleCode());
        target.setCategory(source.getCategory());
        target.setSeason(source.getSeason());
        target.setYear(source.getYear());
        target.setGender(source.getGender());
        target.setTechDesc(source.getTechDesc());
        target.setQuotePrice(source.getQuotePrice());
        target.setMaterialLossRate(source.getMaterialLossRate());
        target.setLaborLossRate(source.getLaborLossRate());
        target.setImgUrl(source.getImgUrl());
        target.setStatus(source.getStatus());
        target.setRemark(source.getRemark());
        save(target);
        copyProcesses(sourceId, target.getId());
        copyMaterials(sourceId, target.getId());
        return target;
    }

    /**
     * 逐条复制款式工序，工艺参数原样保留，只把归属款式换成新款式。
     */
    private void copyProcesses(Long sourceId, Long targetId) {
        List<SysStyleProcess> rows = processService.listByStyle(sourceId);
        for (SysStyleProcess row : rows) {
            SysStyleProcess copy = new SysStyleProcess();
            copy.setStyleId(targetId);
            copy.setProcessId(row.getProcessId());
            copy.setProcessName(row.getProcessName());
            copy.setProcessStage(row.getProcessStage());
            copy.setProcessDesc(row.getProcessDesc());
            copy.setSeqNo(row.getSeqNo());
            copy.setStdMinute(row.getStdMinute());
            copy.setPiecePrice(row.getPiecePrice());
            copy.setDifficultyRate(row.getDifficultyRate());
            copy.setIsOutsource(row.getIsOutsource());
            copy.setEffDate(row.getEffDate());
            copy.setStatus(row.getStatus());
            copy.setRemark(row.getRemark());
            processService.create(copy);
        }
    }

    /**
     * 逐条复制款式所需物料，单耗、损耗率、部位等原样保留，只换归属款式。
     */
    private void copyMaterials(Long sourceId, Long targetId) {
        List<SysStyleMaterial> rows = materialService.listByStyle(sourceId);
        for (SysStyleMaterial row : rows) {
            SysStyleMaterial copy = new SysStyleMaterial();
            copy.setStyleId(targetId);
            copy.setMaterialId(row.getMaterialId());
            copy.setPart(row.getPart());
            copy.setUnit(row.getUnit());
            copy.setUnitConsume(row.getUnitConsume());
            copy.setLossRate(row.getLossRate());
            copy.setIsMain(row.getIsMain());
            copy.setProcessStage(row.getProcessStage());
            copy.setSeqNo(row.getSeqNo());
            copy.setRemark(row.getRemark());
            materialService.create(copy);
        }
    }

    /**
     * 取当前登录账号所属部门；未登录或人员无部门时返回 null，由数据范围兜底。
     */
    private Long currentDeptId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        if (user == null || user.id() == null) return null;
        CtStaff staff = staffMapper.selectById(user.id());
        return staff == null ? null : staff.getDeptId();
    }
}
