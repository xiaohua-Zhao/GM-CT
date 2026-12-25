package com.chengtai.fashionmgmt.module.fin.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.module.auth.security.DataScopeFilter;
import com.chengtai.fashionmgmt.module.fin.dto.FinAccountFlowPage;
import com.chengtai.fashionmgmt.module.fin.dto.FinFlowQuery;
import com.chengtai.fashionmgmt.module.fin.dto.FinFlowSummary;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 资金流水持久层。 */
@Mapper
public interface FinFlowMapper extends BaseMapper<FinFlow> {
    /**
     * 按幂等业务键取已生成的流水，使用自定义 SQL。
     */
    FinFlow findByBusinessKey(@Param("businessKey") String businessKey);

    /** 按业务来源查询应收或应付流水。 */
    List<FinFlow> listClaimFlows(@Param("flowType") Integer flowType,
                                 @Param("sourceType") Integer sourceType,
                                 @Param("sourceId") Long sourceId);

    /** 按业务来源查询已关联到应收或应付的真实收款/付款流水。 */
    List<FinFlow> listActualFlows(@Param("actualFlowType") Integer actualFlowType,
                                  @Param("claimFlowType") Integer claimFlowType,
                                  @Param("sourceType") Integer sourceType,
                                  @Param("sourceId") Long sourceId);

    /** 汇总订单下已审核应收流水的已核销金额（含税），用于回填订单已收定金。 */
    java.math.BigDecimal sumOrderReceivableSettled(@Param("orderId") Long orderId);

    /** 按被核销的应收/应付流水 ID 查询收款/付款核销记录（明细弹窗用，兼容多单据分摊关联表）。 */
    List<FinFlow> listActualFlowsBySourceFlowId(@Param("sourceFlowId") Long sourceFlowId,
                                                @Param("actualFlowType") Integer actualFlowType);

    /** 应收应付账龄分页查询。 */
    IPage<FinFlow> pageLedger(Page<FinFlow> page,
                              @Param("query") FinFlowQuery query,
                              @Param("scope") DataScopeFilter scope,
                              @Param("auditedStatus") Integer auditedStatus,
                              @Param("settledStatus") Integer settledStatus,
                              @Param("withLedgerFields") boolean withLedgerFields);

    /** 应收应付汇总查询。 */
    FinFlowSummary summarizeLedger(@Param("query") FinFlowQuery query,
                                   @Param("scope") DataScopeFilter scope,
                                   @Param("auditedStatus") Integer auditedStatus,
                                   @Param("settledStatus") Integer settledStatus,
                                   @Param("withLedgerFields") boolean withLedgerFields);

    /** 当前数据库是否已执行应收应付扩展字段迁移。 */
    Integer countLedgerColumns();

    /** 自动应收应付写入时，按数据库字段是否就绪选择是否写扩展列。 */
    int insertLedgerFlow(@Param("flow") FinFlow flow,
                         @Param("withLedgerFields") boolean withLedgerFields);

    /** 公司内部账户流水分页查询（按业务日期倒序），公共账户流水不受业务数据权限过滤。 */
    @InterceptorIgnore(dataPermission = "true")
    IPage<FinFlow> pageAccountFlows(Page<FinFlow> page,
                                    @Param("accountId") Long accountId,
                                    @Param("month") String month,
                                    @Param("direction") String direction,
                                    @Param("flowType") Integer flowType,
                                    @Param("status") Integer status,
                                    @Param("keyword") String keyword);

    /** 公司内部账户流水筛选条件下的收入/支出/调度合计。 */
    @InterceptorIgnore(dataPermission = "true")
    FinAccountFlowPage sumAccountFlows(@Param("accountId") Long accountId,
                                       @Param("month") String month,
                                       @Param("direction") String direction,
                                       @Param("flowType") Integer flowType,
                                       @Param("status") Integer status,
                                       @Param("keyword") String keyword);
}
