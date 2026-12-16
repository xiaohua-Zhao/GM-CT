package com.chengtai.fashionmgmt.module.fin.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.fin.entity.FinSettle;
import com.chengtai.fashionmgmt.module.fin.entity.FinSettleItem;
import com.chengtai.fashionmgmt.module.fin.mapper.FinSettleItemMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinSettleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** 结算管理业务服务。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FinSettleService extends AbstractBaseService<FinSettleMapper, FinSettle> {
    private final FinSettleItemMapper itemMapper;

    /** 确认结算单：待确认 -> 已确认，记录确认人和确认时间。 */
    @Transactional
    public FinSettle confirm(Long id) {
        log.info("[FIN][SETTLE][CONFIRM][IN] settleId={}", id);
        FinSettle settle = id == null ? null : getById(id);
        if (settle == null) throw new BusinessValidationException("结算单不存在");
        if (!BizEnums.FinSettleStatus.WAIT_CONFIRM.matches(settle.getStatus())) {
            throw new BusinessValidationException("只有待确认的结算单可以确认");
        }
        settle.setStatus(BizEnums.FinSettleStatus.CONFIRMED.getCode());
        LoginUserContext.LoginUser user = LoginUserContext.get();
        if (user != null) settle.setConfirmBy(user.id());
        settle.setConfirmTime(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        updateById(settle);
        log.info("[FIN][SETTLE][CONFIRM][OUT] settleId={} settleNo={} status={} confirmBy={}",
                id, settle.getSettleNo(), settle.getStatus(), settle.getConfirmBy());
        return getById(id);
    }

    /** 作废结算单：已发生收付的结算单不能直接作废，避免账目对不上。 */
    @Transactional
    public FinSettle voidSettle(Long id) {
        log.info("[FIN][SETTLE][VOID][IN] settleId={}", id);
        FinSettle settle = id == null ? null : getById(id);
        if (settle == null) throw new BusinessValidationException("结算单不存在");
        if (BizEnums.FinSettleStatus.VOID.matches(settle.getStatus())) {
            throw new BusinessValidationException("结算单已作废");
        }
        BigDecimal paid = settle.getPaidAmount() == null ? BigDecimal.ZERO : settle.getPaidAmount();
        if (paid.signum() > 0) {
            throw new BusinessValidationException("结算单已收付 " + paid + " 元，请先处理收付款后再作废");
        }
        settle.setStatus(BizEnums.FinSettleStatus.VOID.getCode());
        updateById(settle);
        log.info("[FIN][SETTLE][VOID][OUT] settleId={} settleNo={} status={}", id, settle.getSettleNo(), settle.getStatus());
        return getById(id);
    }

    /** 查询结算单明细，按行号升序返回。 */
    public List<FinSettleItem> items(Long id) {
        log.info("[FIN][SETTLE][ITEMS][IN] settleId={}", id);
        List<FinSettleItem> items = itemMapper.selectList(new QueryWrapper<FinSettleItem>()
                .eq("fin_settle_id", id).eq("is_del", 0).orderByAsc("seq_no", "item_id"));
        log.info("[FIN][SETTLE][ITEMS][OUT] settleId={} count={}", id, items.size());
        return items;
    }
}
