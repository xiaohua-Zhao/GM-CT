package com.chengtai.fashionmgmt.module.sm.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessLogJson;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.BusinessValueUtils;
import com.chengtai.fashionmgmt.common.ColumnNames;
import com.chengtai.fashionmgmt.common.Constants;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.ct.service.CompanyService;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.entity.OdOrderItem;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderItemMapper;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.sm.dto.SmSampleConfirmRequest;
import com.chengtai.fashionmgmt.module.sm.entity.SmSample;
import com.chengtai.fashionmgmt.module.sm.entity.SmSampleLog;
import com.chengtai.fashionmgmt.module.sm.dto.SmSampleMadeRequest;
import com.chengtai.fashionmgmt.module.sm.dto.SmSampleAttachmentRequest;
import com.chengtai.fashionmgmt.module.sys.entity.SysAttach;
import com.chengtai.fashionmgmt.module.sys.entity.SysUnit;
import com.chengtai.fashionmgmt.module.sys.mapper.SysUnitMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysAttachMapper;
import com.chengtai.fashionmgmt.module.sm.mapper.SmSampleLogMapper;
import com.chengtai.fashionmgmt.module.sm.mapper.SmSampleMapper;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
/** 样衣业务服务：样衣登记、寄出、客户确认和订单放行。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SmSampleService extends AbstractBaseService<SmSampleMapper, SmSample> {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final SmSampleMapper mapper;
    private final SmSampleLogMapper logMapper;
    private final SysAttachMapper attachMapper;
    private final SysUnitMapper unitMapper;
    private final OdOrderMapper orderMapper;
    private final OdOrderItemMapper orderItemMapper;
    private final CodeGeneratorService codeGeneratorService;
    private final CompanyService companyService;
    private final BusinessLogJson logJson;

    /** 新增样衣并校验订单评审状态和款式关联。 */
    @Override
    @Transactional
    public boolean create(SmSample request) {
        log.info("[SM_SAMPLE][CREATE][IN] request={}", logJson.toJson(request));
        request.setId(null);
        normalize(request);
        syncFromOrder(request);
        validate(request);
        // 样衣编号一律后台生成，忽略客户端传入值。
        request.setSampleNo(codeGeneratorService.generate("SAMPLE").getPreviewCode());
        if (mapper.countBySampleNo(request.getSampleNo(), null) > 0) {
            throw new BusinessValidationException("样衣编号已存在：" + request.getSampleNo());
        }
        boolean success = save(request);
        if (success) writeLog(request, 5, "创建样衣 " + request.getSampleNo());
        return success;
    }

    /** 修改样衣，客户确认后不允许再编辑。 */
    @Override
    @Transactional
    public boolean update(SmSample request) {
        SmSample existing = getById(request.getId());
        if (existing == null) throw new BusinessValidationException("样衣不存在");
        if (Objects.equals(existing.getStatus(), 4) || Objects.equals(existing.getStatus(), 6)) {
            throw new BusinessValidationException("已确认或作废样衣不能修改");
        }
        String sampleNo = existing.getSampleNo();
        Long orderId = existing.getOrderId();
        Long originalCompanyId = existing.getCompanyId();
        BusinessValueUtils.copyNonNullProperties(request, existing);
        existing.setSampleNo(sampleNo);
        existing.setOrderId(orderId);
        existing.setCompanyId(originalCompanyId);
        normalize(existing);
        syncFromOrder(existing);
        validate(existing);
        boolean success = updateById(existing);
        if (success) ensureOrderSampleGenerating(existing.getOrderId());
        return success;
    }

    /** 删除样衣：只要上传过样衣文件（附件），无论附件是否已删除，样衣记录都不允许删除。 */
    @Override
    @Transactional
    public boolean delete(Long id) {
        SmSample sample = getById(id);
        if (sample == null) throw new BusinessValidationException("样衣不存在");
        if (attachMapper.findLatestVersion(Constants.BizType.SAMPLE, id) != null) {
            throw new BusinessValidationException("该样衣已上传样衣文件，不能删除");
        }
        return super.delete(id);
    }

    /** 查询允许创建样衣的订单：评审通过、未关闭。 */
    public List<OdOrder> eligibleOrders(String keyword) {
        return orderMapper.listEligibleForSample(StringUtils.hasText(keyword) ? keyword.trim() : null);
    }

    /** 样衣选中订单后加载订单与明细款式，权限跟随样衣管理页面，不要求订单页面权限。 */
    public Map<String, Object> orderDetail(Long orderId) {
        OdOrder order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessValidationException("订单不存在或无权访问");
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order", order);
        result.put("items", orderItemMapper.listByOrderId(orderId));
        return result;
    }

    /** 分页查询样衣并补充订单和客户信息。 */
    @Override
    public IPage<SmSample> page(long current, long size, String keyword, String keywordColumn) {
        return page(current, size, keyword, keywordColumn, null);
    }

    /** 分页查询样衣，支持按状态筛选。 */
    public IPage<SmSample> page(long current, long size, String keyword, String keywordColumn, Integer status) {
        return page(current, size, keyword, keywordColumn, status, null, null);
    }

    /** 分页查询样衣，支持状态、关联订单和客户确认结果筛选。 */
    public IPage<SmSample> page(long current, long size, String keyword, String keywordColumn, Integer status,
                                Long orderId, Integer confirmResult) {
        IPage<SmSample> page = mapper.pageSamples(new Page<>(current, size),
                StringUtils.hasText(keyword) ? keyword.trim() : null, ColumnNames.check(keywordColumn), status,
                orderId, confirmResult);
        page.getRecords().forEach(this::fillCustomerInfo);
        return page;
    }

    /** 查询样衣已上传的附件。 */
    public List<SysAttach> attachments(Long sampleId) {
        return attachMapper.listByBiz(Constants.BizType.SAMPLE, sampleId);
    }

    /** 删除样衣附件，采用逻辑删除并保留版本历史。 */
    @Transactional
    public boolean deleteAttachment(Long sampleId, Long attachId) {
        SmSample sample = getById(sampleId);
        if (sample == null) throw new BusinessValidationException("样衣不存在");
        int affected = attachMapper.logicalDelete(attachId, Constants.BizType.SAMPLE, sampleId);
        if (affected == 0) throw new BusinessValidationException("附件不存在或已删除");
        writeLog(sample, 5, "删除样衣附件 #" + attachId);
        return true;
    }

    /** 批量保存样衣附件。 */
    @Transactional
    public List<SysAttach> attachFiles(Long sampleId, List<SmSampleAttachmentRequest> requests) {
        SmSample sample = getById(sampleId);
        if (sample == null) throw new BusinessValidationException("样衣不存在");
        if (requests == null || requests.isEmpty()) throw new BusinessValidationException("请至少上传一个附件");
        List<SmSampleAttachmentRequest> validRequests = requests.stream()
                .filter(Objects::nonNull)
                .filter(request -> StringUtils.hasText(request.getFileUrl()))
                .toList();
        if (validRequests.isEmpty()) throw new BusinessValidationException("附件地址不能为空");
        // 版本号基于全部历史记录（含已删除附件）递增，确保删除附件后版本号不会回退或被复用。
        SysAttach latest = attachMapper.findLatestVersion(Constants.BizType.SAMPLE, sampleId);
        int versionNo = latest == null || latest.getVersionNo() == null ? 1 : latest.getVersionNo() + 1;
        for (SmSampleAttachmentRequest request : validRequests) {
            SysAttach attach = new SysAttach();
            attach.setDeptId(sample.getDeptId());
            attach.setBizType(Constants.BizType.SAMPLE);
            attach.setBizId(sampleId);
            attach.setCategory(Constants.AttachmentCategory.SAMPLE);
            attach.setFileName(StringUtils.hasText(request.getFileName()) ? request.getFileName() : "未命名附件");
            attach.setFileSize(request.getFileSize() == null ? 0L : request.getFileSize());
            attach.setMimeType(request.getMimeType());
            attach.setFileUrl(request.getFileUrl());
            attach.setUploaderId(currentUserId());
            attach.setUploadTime(LocalDateTime.now().format(DATE_TIME_FORMATTER));
            attach.setVersionNo(versionNo);
            attach.setStatus(BizEnums.EnableStatus.ENABLED.getCode());
            attachMapper.insert(attach);
        }
        writeLog(sample, 5, "上传样衣附件 " + validRequests.size() + " 个", validRequests.get(0).getFileUrl());
        return attachments(sampleId);
    }

    /** 上传制作附件后标记样衣已制作，状态进入待确认。 */
    @Transactional
    public SmSample markMade(Long sampleId, SmSampleMadeRequest request) {
        SmSample sample = getById(sampleId);
        if (sample == null) throw new BusinessValidationException("样衣不存在");
        if (!Objects.equals(sample.getStatus(), 1) && !Objects.equals(sample.getStatus(), 5)) {
            throw new BusinessValidationException("只有待制作或待修正样衣可以标记已制作");
        }
        int existing = attachMapper.countByBiz(Constants.BizType.SAMPLE, sampleId);
        if (existing == 0 && (request == null || !StringUtils.hasText(request.getFileUrl()))) {
            throw new BusinessValidationException("请先上传样衣附件");
        }
        if (existing == 0 && request != null && StringUtils.hasText(request.getFileUrl())) {
            SmSampleAttachmentRequest attachment = new SmSampleAttachmentRequest();
            attachment.setFileName(request.getFileName()); attachment.setFileUrl(request.getFileUrl());
            attachment.setFileSize(request.getFileSize()); attachment.setMimeType(request.getMimeType());
            attachFiles(sampleId, List.of(attachment));
        }
        sample.setStatus(BizEnums.SampleStatus.SENT.getCode());
        mapper.updateById(sample);
        writeLog(sample, 5, request != null && StringUtils.hasText(request.getRemark()) ? request.getRemark() : "样衣已制作并上传附件", request == null ? null : request.getFileUrl());
        return getById(sampleId);
    }

    /** 将样衣寄出并进入客户确认中。 */
    @Transactional
    public SmSample send(Long sampleId) {
        SmSample sample = getById(sampleId);
        if (sample == null) throw new BusinessValidationException("样衣不存在");
        if (!Objects.equals(sample.getStatus(), 1) && !Objects.equals(sample.getStatus(), 2)) {
            throw new BusinessValidationException("当前样衣状态不能提交客户确认");
        }
        sample.setStatus(BizEnums.SampleStatus.SENT.getCode());
        if (!StringUtils.hasText(sample.getSendDate())) sample.setSendDate(LocalDate.now().toString());
        mapper.updateById(sample);
        writeLog(sample, 1, "样衣已寄出，等待客户确认");
        return getById(sampleId);
    }

    /** 客户确认样衣；通过后自动将订单置为可生产并写放行时间。 */
    @Transactional
    public SmSample confirm(Long sampleId, SmSampleConfirmRequest request) {
        SmSample sample = getById(sampleId);
        if (sample == null) throw new BusinessValidationException("样衣不存在");
        if (!BizEnums.SampleStatus.SENT.matches(sample.getStatus()) && !BizEnums.SampleStatus.CONFIRMING.matches(sample.getStatus())) {
            throw new BusinessValidationException("只有已寄出或待确认样衣可以确认");
        }
        if (!BizEnums.SampleConfirmResult.PASSED.matches(request.getConfirmResult())
                && !BizEnums.SampleConfirmResult.REJECTED.matches(request.getConfirmResult())) {
            throw new BusinessValidationException("确认结果只能为通过或不通过");
        }
        String confirmDate = StringUtils.hasText(request.getConfirmDate()) ? request.getConfirmDate() : LocalDate.now().toString();
        sample.setConfirmResult(request.getConfirmResult());
        sample.setConfirmDate(confirmDate);
        sample.setBackDate(confirmDate);
        sample.setConfirmBy(currentUserId());
        sample.setStatus(Integer.valueOf(BizEnums.SampleConfirmResult.PASSED.getCode()).equals(request.getConfirmResult())
                ? BizEnums.SampleStatus.PASSED.getCode() : BizEnums.SampleStatus.REJECTED.getCode());
        mapper.updateById(sample);
        if (BizEnums.SampleConfirmResult.PASSED.matches(request.getConfirmResult())) {
            if (allSamplesConfirmed(sample.getOrderId())) {
                OdOrder order = orderMapper.selectActiveById(sample.getOrderId());
                boolean canComplete = order != null
                        && (BizEnums.OrderStatus.AUDITED.matches(order.getStatus())
                        || BizEnums.OrderStatus.SAMPLE_GENERATING.matches(order.getStatus())
                        || BizEnums.OrderStatus.SAMPLE_COMPLETED.matches(order.getStatus()));
                if (canComplete) {
                    orderMapper.releaseForProduction(sample.getOrderId(), LocalDateTime.now().format(DATE_TIME_FORMATTER));
                    if (!BizEnums.OrderStatus.SAMPLE_COMPLETED.matches(order.getStatus())) {
                        orderMapper.updateStatus(sample.getOrderId(), BizEnums.OrderStatus.SAMPLE_COMPLETED.getCode());
                        orderMapper.insertStatusLog(sample.getOrderId(), order.getDeptId(), order.getStatus(),
                                BizEnums.OrderStatus.SAMPLE_COMPLETED.getCode(), currentUserId(),
                                "全部样衣客户确认通过，订单转为样衣已完成");
                    }
                }
                writeLog(sample, 4, canComplete
                        ? (StringUtils.hasText(request.getRemark()) ? request.getRemark() : "全部样衣确认通过，订单已转为样衣已完成")
                        : "全部样衣确认通过，但订单当前状态不允许流转为样衣已完成");
            } else {
                writeLog(sample, 4, "当前样衣确认通过，仍有其他样衣待客户确认");
            }
        } else {
            // 未通过时订单继续保持样衣生成中，允许在样衣管理中返修后重新确认。
            writeLog(sample, 2, StringUtils.hasText(request.getRemark())
                    ? request.getRemark() : "客户确认不通过，需要返修或重新打样");
        }
        return getById(sampleId);
    }

    /** 当前订单下所有未作废样衣是否都已由客户确认通过。 */
    private boolean allSamplesConfirmed(Long orderId) {
        List<SmSample> samples = mapper.listByOrderId(orderId);
        List<SmSample> active = samples.stream()
                .filter(item -> !BizEnums.SampleStatus.VOID.matches(item.getStatus()))
                .toList();
        return !active.isEmpty() && active.stream().allMatch(item ->
                BizEnums.SampleStatus.PASSED.matches(item.getStatus())
                        && BizEnums.SampleConfirmResult.PASSED.matches(item.getConfirmResult()));
    }

    /** 修改样衣信息时，订单保持/回到样衣生成中，避免样衣已完成后信息变更仍显示可排产。 */
    private void ensureOrderSampleGenerating(Long orderId) {
        OdOrder order = orderMapper.selectActiveById(orderId);
        if (order == null) return;
        if (BizEnums.OrderStatus.AUDITED.matches(order.getStatus())
                || BizEnums.OrderStatus.SAMPLE_COMPLETED.matches(order.getStatus())) {
            orderMapper.updateStatus(orderId, BizEnums.OrderStatus.SAMPLE_GENERATING.getCode());
            orderMapper.insertStatusLog(orderId, order.getDeptId(), order.getStatus(),
                    BizEnums.OrderStatus.SAMPLE_GENERATING.getCode(), currentUserId(),
                    "样衣信息修改，订单保持样衣生成中");
        }
    }

    public List<SmSampleLog> logs(Long sampleId) {
        return logMapper.listBySampleId(sampleId);
    }

    /** 样衣继承订单的所属公司与部门，避免无 company_id 或归属到登录人集团部门。 */
    private void syncFromOrder(SmSample sample) {
        if (sample == null || sample.getOrderId() == null) return;
        OdOrder order = orderMapper.selectById(sample.getOrderId());
        if (order == null) return;
        Long companyId = order.getCompanyId() != null && order.getCompanyId() > 0
                ? order.getCompanyId() : sample.getCompanyId();
        if (companyId == null || companyId <= 0) {
            companyId = companyService.resolveCreateCompanyId(sample.getCompanyId());
        }
        sample.setCompanyId(companyId);
        sample.setDeptId(companyService.resolveDeptForCompany(null, order.getDeptId(), companyId));
    }

    /** 补齐样衣默认值。 */
    private void normalize(SmSample sample) {
        if (sample.getSampleType() == null) sample.setSampleType(1);
        if (sample.getRoundNo() == null || sample.getRoundNo() < 1) sample.setRoundNo(1);
        if (sample.getQty() == null || sample.getQty() < 1) sample.setQty(1);
        if (sample.getConfirmResult() == null) sample.setConfirmResult(0);
        if (sample.getFee() == null) sample.setFee(BigDecimal.ZERO);
        if (sample.getStatus() == null) sample.setStatus(BizEnums.SampleStatus.MAKING.getCode());
    }

    /** 补充样衣关联订单与客户单位信息。 */
    private void fillCustomerInfo(SmSample sample) {
        OdOrder order = orderMapper.selectById(sample.getOrderId());
        if (order == null) return;
        sample.setOrderNo(order.getOrderNo());
        sample.setUnitId(order.getUnitId());
        SysUnit unit = order.getUnitId() == null ? null : unitMapper.selectById(order.getUnitId());
        if (unit != null) {
            sample.setCustomerName(unit.getUnitName());
            sample.setContactName(unit.getContact());
            sample.setContactPhone(unit.getPhone());
        }
    }

    /** 校验样衣关联订单已评审且订单明细包含所选款式。 */
    private void validate(SmSample sample) {
        if (sample.getOrderId() == null) throw new BusinessValidationException("请选择订单");
        if (sample.getStyleId() == null) throw new BusinessValidationException("请选择款式");
        OdOrder order = orderMapper.selectById(sample.getOrderId());
        if (order == null || !Objects.equals(order.getReviewResult(), 1)) {
            throw new BusinessValidationException("订单不存在或尚未评审通过");
        }
        if (!BizEnums.OrderStatus.AUDITED.matches(order.getStatus())
                && !BizEnums.OrderStatus.SAMPLE_GENERATING.matches(order.getStatus())
                && !BizEnums.OrderStatus.SAMPLE_COMPLETED.matches(order.getStatus())) {
            throw new BusinessValidationException("订单当前状态不能维护样衣");
        }
        int count = orderItemMapper.countByOrderAndStyle(sample.getOrderId(), sample.getStyleId());
        if (count == 0) throw new BusinessValidationException("所选款式不属于该订单明细");
    }

    /** 写样衣跟单记录。 */
    private void writeLog(SmSample sample, int actionType, String content) {
        writeLog(sample, actionType, content, null);
    }

    /** 写样衣跟单记录并保留附件地址。 */
    private void writeLog(SmSample sample, int actionType, String content, String attachUrl) {
        SmSampleLog entry = new SmSampleLog();
        entry.setDeptId(sample.getDeptId());
        entry.setSampleId(sample.getId());
        entry.setLogTime(LocalDateTime.now().format(DATE_TIME_FORMATTER));
        entry.setActionType(actionType);
        entry.setContent(content);
        entry.setAttachUrl(attachUrl);
        entry.setOperatorId(currentUserId());
        logMapper.insert(entry);
    }

    /** 获取当前登录用户 ID。 */
    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }
}
