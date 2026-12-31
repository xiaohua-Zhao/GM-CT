<template>
  <section class="order-flow-page" v-loading="loading">
    <div class="page-heading">
      <div>
        <p class="order-breadcrumb">订单管理 / {{ pageTitle }}</p>
        <h1 class="page-title">{{ pageTitle }}</h1>
        <p class="page-desc">订单录入、评审流转、计划维护与财务进度展示；实际收款只能由财务模块操作，本页只读回显。</p>
      </div>
    </div>

    <!-- 操作栏吸顶：页面下滑时保存等按钮仍可见 -->
    <div class="sticky-action-bar">
      <el-button @click="router.push('/orders')">返回订单列表</el-button>
      <el-button v-if="formEditable" type="primary" :loading="saving" @click="save">保存订单</el-button>
      <el-button v-if="canAudit" type="warning" @click="openAudit">{{ form.status === ORDER_STATUS.REAUDIT ? '重新评审' : '评审' }}</el-button>
      <el-button v-if="canMakeSamples" type="primary" @click="openCreateSamples">制作样衣</el-button>
      <el-button v-if="canMarkSampleCompleted" type="success" plain @click="doMarkSampleCompleted">标记样衣已完成</el-button>
      <el-button v-if="canCreatePlan" type="primary" @click="openPlanManage">新增生产计划</el-button>
      <el-button v-if="canClose" type="danger" plain @click="openClose">关闭</el-button>
      <el-button v-if="canDelete" type="danger" @click="doDeleteOrder">删除</el-button>
    </div>

    <section class="content-panel flow-panel">
      <el-alert v-if="form.status === ORDER_STATUS.CLOSED" title="订单已关闭，全链路锁定" :description="form.closeReason || '订单已关闭'" type="error" show-icon :closable="false" />
      <el-steps v-else :active="activeStep" finish-status="success" align-center>
        <el-step v-for="node in progress" :key="node.name" :title="node.name" :description="progressText(node.state)" />
      </el-steps>
    </section>

    <el-tabs v-model="activeTab" class="order-tabs">
      <el-tab-pane label="订单信息" name="order">
    <el-form ref="formRef" :model="form" label-position="left" label-width="112px" :disabled="!formEditable">
      <section class="content-panel detail-section">
        <div class="detail-section-title"><span>01</span><div><strong>订单信息</strong><small>客户、归属、交期与金额控制合并展示</small></div></div>
        <div class="detail-grid-3">
          <el-form-item label="订单号"><el-input :model-value="form.orderNo || (mode === 'create' ? '由系统自动生成' : '')" disabled /></el-form-item>
          <el-form-item label="订单状态"><el-tag :type="statusType(form.status)">{{ optionText(statusOptions, form.status) }}</el-tag></el-form-item>
          <el-form-item label="客户单位" required>
            <el-input :model-value="customerLabel" readonly placeholder="点击选择客户" @click="openCustomerPicker">
              <template #append><el-button :disabled="!formEditable" @click="openCustomerPicker">选择</el-button></template>
            </el-input>
          </el-form-item>
          <el-form-item label="客户电话"><el-input :model-value="form.customerPhone || '—'" readonly /></el-form-item>
          <el-form-item label="客户名称"><el-input :model-value="form.customerName || '—'" readonly /></el-form-item>
          <el-form-item label="所属公司" :required="isCreate">
            <el-select v-model="form.companyId" :disabled="!canPickCompany" filterable placeholder="请选择所属公司" style="width:100%" @change="handleCompanyChange">
              <el-option v-for="item in companyOptions" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="所属部门" :required="isCreate">
            <el-select v-model="form.deptId" :disabled="!form.companyId" filterable placeholder="请选择所属部门" style="width:100%">
              <el-option v-for="item in filteredDeptOptions" :key="item.id" :label="item.deptName" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="跟单员">
            <el-select v-model="form.salesmanId" filterable clearable style="width:100%"><el-option v-for="item in staffOptions" :key="item.id" :label="item.staffName + '（' + item.staffCode + '）'" :value="item.id" /></el-select>
          </el-form-item>
          <el-form-item label="订单类型">
            <el-select v-model="form.orderType" style="width:100%"><el-option v-for="item in orderTypeOptions" :key="item.value" :label="item.label" :value="item.value" /></el-select>
          </el-form-item>
          <el-form-item label="下单日期" required><el-date-picker v-model="form.orderDate" type="date" value-format="YYYY-MM-DD" style="width:100%" disabled /></el-form-item>
          <el-form-item label="预计开始日期"><el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="预计交期" required><el-date-picker v-model="form.deliveryDatePlan" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="实际交期"><el-date-picker v-model="form.deliveryDateAct" type="date" value-format="YYYY-MM-DD" style="width:100%" disabled /></el-form-item>
          <el-form-item label="预计首款"><el-input :model-value="moneyOrBlank(firstPayAmount)" disabled /></el-form-item>
          <el-form-item label="是否逾期"><el-tag :type="isOverdue ? 'danger' : 'success'">{{ isOverdue ? '是' : '否' }}</el-tag></el-form-item>
          <el-form-item v-if="isOverdue" label="逾期天数"><el-input :model-value="overdueDays + ' 天'" readonly /></el-form-item>
          <el-form-item label="税率(%)">
            <el-select v-model="taxRatePercent" style="width:100%" placeholder="请选择税率">
              <el-option v-for="p in taxRateOptions" :key="p" :label="p + '%'" :value="p" />
            </el-select>
          </el-form-item>
          <el-form-item label="预计成本"><el-input :model-value="moneyOrBlank(form.costPlan)" disabled /></el-form-item>
          <el-form-item label="物料成本"><el-input :model-value="moneyOrBlank(form.materialCost)" disabled /></el-form-item>
          <el-form-item label="用工成本"><el-input :model-value="moneyOrBlank(form.laborCost)" disabled /></el-form-item>
          <el-form-item label="订单数量"><el-input v-model="form.qtyTotal" inputmode="decimal" placeholder="请输入订单数量" @blur="normalizeOrderTotal('qtyTotal')" /></el-form-item>
          <el-form-item label="订单金额"><el-input v-model="form.amountTotal" inputmode="decimal" placeholder="请输入订单金额" @blur="normalizeOrderTotal('amountTotal')" /></el-form-item>
          <el-form-item label="价税合计"><el-input :model-value="moneyOrBlank(form.amountTax)" disabled /></el-form-item>
          <el-form-item label="实际成本"><el-input :model-value="moneyOrBlank(form.costAct)" readonly /></el-form-item>
          <el-form-item label="已收定金"><el-input :model-value="moneyOrBlank(form.depositAmount)" disabled /></el-form-item>
          <el-form-item label="评审时间"><el-input :model-value="form.reviewTime || '—'" readonly /></el-form-item>
          <el-form-item label="放行时间"><el-input :model-value="form.releaseTime || '—'" readonly /></el-form-item>
          <el-form-item label="审核/评审结论"><el-tag :type="reviewType(form.reviewResult)">{{ optionText(reviewOptions, form.reviewResult) }}</el-tag></el-form-item>
          <el-form-item label="毛利率"><el-input :model-value="percent(grossMarginRate)" readonly :class="profitClass(grossProfit)" /></el-form-item>
          <el-form-item v-if="form.status === ORDER_STATUS.CLOSED" label="关闭原因类型"><el-input :model-value="optionText(closeTypeOptions, form.closeReasonType)" readonly /></el-form-item>
          <el-form-item v-if="form.status === ORDER_STATUS.CLOSED" label="关闭原因" class="detail-wide"><el-input :model-value="form.closeReason || '—'" type="textarea" :rows="2" readonly /></el-form-item>
          <el-form-item label="备注" class="detail-wide"><el-input v-model="form.remark" type="textarea" :rows="3" maxlength="300" show-word-limit /></el-form-item>
        </div>
      </section>
    </el-form>

      <section class="content-panel detail-section">
        <div class="detail-section-heading">
          <div class="detail-section-title compact"><span>03</span><div><strong>订单明细</strong><small>明细变化自动汇总，订单数量与金额可手动调整</small></div></div>
          <div v-if="itemEditable" class="detail-actions">
            <el-button v-if="!isCreate" type="primary" :loading="itemsSaving" @click="saveAllItems">保存明细</el-button>
            <el-button type="primary" plain @click="openStylePicker()">选择款式</el-button>
            <el-button type="primary" plain @click="addItem">添加一行</el-button>
          </div>
        </div>
        <el-table :data="items" border stripe row-key="_key" :row-class-name="newRowClass" empty-text="订单至少需要一条明细">
          <el-table-column label="行号" width="96">
            <template #default="{ $index, row }">
              <div class="row-index">
                <span>{{ row.itemNo || $index + 1 }}</span>
                <el-tag v-if="row._isNew" type="warning" size="small" effect="dark">未保存</el-tag>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="款式" min-width="200">
            <template #header><span class="required-mark">*</span>款式</template>
            <template #default="{ row }">
              <el-input v-if="itemEditable" :model-value="styleText(row.styleId)" readonly placeholder="点击选择款式" @click="openStylePicker(row)">
                <template #append><el-button @click.stop="openStylePicker(row)">选择</el-button></template>
              </el-input>
              <span v-else>{{ styleText(row.styleId) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="款号" width="120"><template #header><span class="required-mark">*</span>款号</template><template #default="{ row }"><el-input v-model="row.styleCode" readonly /></template></el-table-column>
          <el-table-column label="颜色" width="110">
            <template #default="{ row }"><el-select v-model="row.color" filterable allow-create clearable :disabled="!itemEditable" style="width:100%"><el-option v-for="item in colorOptions" :key="item.dictCode" :label="item.dictName" :value="item.dictName" /></el-select></template>
          </el-table-column>
          <el-table-column label="尺码" width="110">
            <template #header><span class="required-mark">*</span>尺码</template>
            <template #default="{ row }"><el-select v-model="row.size" filterable allow-create clearable :disabled="!itemEditable" placeholder="请选择尺码" style="width:100%"><el-option v-for="item in sizeOptions" :key="item.dictCode" :label="item.dictName" :value="item.dictName" /></el-select></template>
          </el-table-column>
          <el-table-column label="数量" width="125"><template #header><span class="required-mark">*</span>数量</template><template #default="{ row }"><el-input v-model="row.qty" inputmode="decimal" :disabled="!itemEditable" placeholder="必填" @input="syncItemAmount(row)" @blur="normalizeItemNumber(row, 'qty')" /></template></el-table-column>
          <el-table-column label="单价" width="130"><template #header><span class="required-mark">*</span>单价</template><template #default="{ row }"><el-input v-model="row.unitPrice" inputmode="decimal" :disabled="!itemEditable" placeholder="必填" @input="syncItemAmount(row)" @blur="normalizeItemNumber(row, 'unitPrice')" /></template></el-table-column>
          <el-table-column label="金额" width="115"><template #header><span class="required-mark">*</span>金额</template><template #default="{ row }">{{ moneyOrBlank(row.amount) }}</template></el-table-column>
          <el-table-column label="预计成本" width="130">
            <template #default="{ row }"><span class="plan-cost">{{ moneyOrBlank(itemPlanCost(row)) }}</span></template>
          </el-table-column>
          <el-table-column label="行税率" width="155"><template #default="{ row }"><el-input v-model="row.taxRate" inputmode="decimal" :disabled="!itemEditable" @blur="normalizeItemNumber(row, 'taxRate')" /></template></el-table-column>
          <el-table-column label="行交期" width="145"><template #default="{ row }"><el-date-picker v-model="row.deliveryDatePlan" type="date" value-format="YYYY-MM-DD" :disabled="!itemEditable" style="width:100%" /></template></el-table-column>
          <el-table-column label="分期交期" width="180">
            <template #default="{ row }">
              <el-button link type="primary" :disabled="!itemEditable" @click="openDeliveryDialog(row)">{{ deliverySummary(row) }}</el-button>
            </template>
          </el-table-column>
          <el-table-column prop="qtyShipped" label="已发" width="85" />
          <el-table-column label="工艺说明" min-width="160"><template #default="{ row }"><el-input v-model="row.techDesc" maxlength="300" :disabled="!itemEditable" /></template></el-table-column>
          <el-table-column label="备注" min-width="130"><template #default="{ row }"><el-input v-model="row.remark" maxlength="200" :disabled="!itemEditable" /></template></el-table-column>
          <el-table-column v-if="itemEditable || canEditStyleDetail" label="操作" width="250" fixed="right">
            <template #default="{ row }">
              <el-button v-if="canEditStyleDetail && row.styleId" link type="primary" @click="openStyleDetailDialog(row)">修改款式明细</el-button>
              <template v-if="itemEditable">
                <el-button v-if="!isCreate" link type="primary" :loading="isItemSaving(row)" @click="saveItemRow(row)">保存</el-button>
                <el-button link type="danger" :disabled="Number(row.qtyShipped || 0) > 0" @click="removeItem(row)">删除</el-button>
              </template>
            </template>
          </el-table-column>
        </el-table>
      </section>

      <section class="content-panel detail-section">
        <div class="detail-section-title">
          <span>04</span>
          <div><strong>收款计划</strong><small>计划只维护定金、中间款、尾款等安排，不代表已经发生收款</small></div>
          <div v-if="canManageReceiptPlans" class="detail-actions" style="margin-left:auto">
            <el-button type="primary" :loading="plansSaving" @click="saveAllReceiptPlans">保存收款计划</el-button>
            <el-button v-if="canCreateReceiptPlan" type="primary" plain @click="openReceiptPlanCreate">新增收款计划</el-button>
          </div>
        </div>
        <el-alert title="收款计划与实际收款相互独立；实际收款进度以财务模块的应收和收款流水为准。" type="info" show-icon :closable="false" style="margin-bottom:12px" />
        <el-table :data="plans" border stripe empty-text="暂无收款计划">
          <el-table-column prop="planNo" label="收款编码" width="155"><template #default="{ row }">{{ row.planNo || '保存后生成' }}</template></el-table-column>
          <el-table-column label="收款类型" width="130">
            <template #header><span class="required-mark">*</span>收款类型</template>
            <template #default="{ row }">
              <el-select v-model="row.nodeType" :disabled="!canManageReceiptPlans" placeholder="请选择收款类型" style="width:100%">
                <el-option v-for="item in nodeTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="收款日期" width="145">
            <template #default="{ row }">
              <el-date-picker v-model="row.planDate" type="date" value-format="YYYY-MM-DD" :disabled="!canManageReceiptPlans" style="width:100%" />
            </template>
          </el-table-column>
          <el-table-column label="收款金额" width="135">
            <template #header><span class="required-mark">*</span>收款金额</template>
            <template #default="{ row }">
              <el-input v-model="row.planAmount" inputmode="decimal" placeholder="必填" :disabled="!canManageReceiptPlans" @blur="normalizePlanAmount(row)" />
            </template>
          </el-table-column>
          <el-table-column label="客户单位" width="120"><template #default="{ row }">{{ row.partnerCode || '—' }}</template></el-table-column>
          <el-table-column label="客户名称" min-width="150"><template #default="{ row }">{{ row.partnerName || '—' }}</template></el-table-column>
          <el-table-column label="客户联系方式" width="145"><template #default="{ row }">{{ row.partnerPhone || '—' }}</template></el-table-column>
          <el-table-column label="备注" min-width="180">
            <template #default="{ row }"><el-input v-model="row.remark" :disabled="!canManageReceiptPlans" maxlength="200" /></template>
          </el-table-column>
          <el-table-column v-if="canManageReceiptPlans" label="操作" width="90" align="center" fixed="right">
            <template #default="{ row }">
              <el-button v-if="canDeleteReceiptPlan" link type="danger" @click="removeReceiptPlan(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </section>

      <section class="content-panel detail-section">
        <div class="detail-section-title">
          <span>05</span>
          <div><strong>财务应收</strong><small>财务模块生成并维护，订单详情只读展示</small></div>
        </div>
        <el-table :data="financeProgress.claimFlows || []" border stripe empty-text="暂无财务应收数据">
          <el-table-column prop="flowNo" label="应收单号" width="155" />
          <el-table-column prop="bizDate" label="业务日期" width="115" />
          <el-table-column prop="dueDate" label="到期日期" width="115" />
          <el-table-column prop="sourceNo" label="来源单号" width="150" />
          <el-table-column label="应收金额" width="120"><template #default="{ row }">{{ money(row.amount) }}</template></el-table-column>
          <el-table-column label="已收金额" width="120"><template #default="{ row }">{{ money(row.settledAmount) }}</template></el-table-column>
          <el-table-column label="未收金额" width="120"><template #default="{ row }">{{ money(Number(row.amount || 0) - Number(row.settledAmount || 0)) }}</template></el-table-column>
          <el-table-column label="结清状态" width="105"><template #default="{ row }"><el-tag :type="planStatusType(row.settleStatus)">{{ optionText(planStatusOptions, row.settleStatus) }}</el-tag></template></el-table-column>
          <el-table-column label="审核状态" width="100"><template #default="{ row }"><el-tag :type="flowStatusType(row.status)">{{ optionText(flowStatusOptions, row.status) }}</el-tag></template></el-table-column>
        </el-table>
      </section>
      </el-tab-pane>
      <el-tab-pane label="样衣记录" name="samples">
        <section class="content-panel detail-section">
          <div class="detail-section-title"><span>06</span><div><strong>样衣记录</strong><small>样衣确认通过后自动放行订单</small></div></div>
          <el-table :data="samples" border stripe empty-text="暂无样衣记录">
            <el-table-column prop="sampleNo" label="样衣编号" width="155" />
            <el-table-column label="款式" min-width="180"><template #default="{ row }">{{ styleText(row.styleId) }}</template></el-table-column>
            <el-table-column prop="roundNo" label="轮次" width="75" />
            <el-table-column label="状态" width="120"><template #default="{ row }"><el-tag :type="sampleStatusType(row.status)">{{ sampleStatusText(row.status) }}</el-tag></template></el-table-column>
            <el-table-column label="确认结果" width="100"><template #default="{ row }">{{ sampleConfirmText(row.confirmResult) }}</template></el-table-column>
            <el-table-column prop="sendDate" label="寄出日期" width="115" />
            <el-table-column prop="confirmDate" label="确认日期" width="115" />
            <el-table-column label="操作" width="140"><template #default="{ row }"><el-button v-if="canConfirmSample && (row.status === SAMPLE_STATUS.SENT || row.status === SAMPLE_STATUS.CONFIRMING)" link type="success" @click="openSampleConfirm(row)">客户确认</el-button><el-button link @click="goSamples">查看全部</el-button></template></el-table-column>
          </el-table>
        </section>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="auditVisible" title="订单审核 / 可做性评审" width="560px" destroy-on-close>
      <el-alert title="审核通过后订单进入已审核；审核不通过进入待复议。成本和毛利仍会重新核算用于经营分析，但不会自动关闭订单。" type="info" show-icon :closable="false" style="margin-bottom:14px" />
      <el-descriptions :column="2" border size="small" style="margin-bottom:14px">
        <el-descriptions-item label="订单金额">{{ money(form.amountTotal) }}</el-descriptions-item>
        <el-descriptions-item label="预计成本">{{ money(form.costPlan) }}</el-descriptions-item>
        <el-descriptions-item label="预计毛利">{{ money(form.grossProfit) }}</el-descriptions-item>
        <el-descriptions-item label="预计毛利率">{{ percent(form.grossMarginRate) }}</el-descriptions-item>
      </el-descriptions>
      <el-form label-width="100px">
          <el-form-item label="审核结果"><el-radio-group v-model="auditForm.auditResult"><el-radio :value="AUDIT_RESULT.PASS">通过</el-radio><el-radio :value="AUDIT_RESULT.REJECT">不通过，待复议</el-radio></el-radio-group></el-form-item>
        <el-form-item label="审核备注"><el-input v-model="auditForm.auditRemark" type="textarea" :rows="4" maxlength="200" show-word-limit /></el-form-item>
      </el-form>
      <template #footer><el-button @click="auditVisible=false">取消</el-button><el-button type="primary" :loading="saving" @click="submitAudit">提交审核/评审</el-button></template>
    </el-dialog>

    <el-dialog v-model="createSamplesVisible" title="生成样衣" width="820px" destroy-on-close>
      <el-alert title="勾选一条或多条订单明细，每勾选一条生成一条样衣记录" type="info" show-icon :closable="false" style="margin-bottom:14px" />
      <el-checkbox-group v-model="selectedItemIds">
        <el-table :data="items" border stripe>
          <el-table-column width="55"><template #default="{ row }"><el-checkbox :value="row.id" /></template></el-table-column>
          <el-table-column prop="itemNo" label="订单明细序号" width="120" />
          <el-table-column label="款式名称" min-width="160"><template #default="{ row }">{{ itemStyleName(row) }}</template></el-table-column>
          <el-table-column label="款号" width="130"><template #default="{ row }">{{ itemStyleCode(row) }}</template></el-table-column>
          <el-table-column prop="color" label="颜色" width="100" />
          <el-table-column prop="size" label="尺码" width="80" />
          <el-table-column prop="qty" label="订单数量" width="100" />
        </el-table>
      </el-checkbox-group>
      <template #footer><el-button @click="createSamplesVisible=false">取消</el-button><el-button type="primary" :loading="saving" @click="submitCreateSamples">确认生成</el-button></template>
    </el-dialog>

    <el-dialog v-model="sampleConfirmVisible" title="样衣客户确认" width="520px" destroy-on-close>
      <el-form label-width="100px">
        <el-form-item label="确认结果"><el-radio-group v-model="sampleConfirmForm.confirmResult"><el-radio :value="1">通过</el-radio><el-radio :value="2">不通过</el-radio></el-radio-group></el-form-item>
        <el-form-item label="确认日期"><el-date-picker v-model="sampleConfirmForm.confirmDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
        <el-form-item label="客户意见"><el-input v-model="sampleConfirmForm.remark" type="textarea" :rows="3" maxlength="200" show-word-limit /></el-form-item>
      </el-form>
      <template #footer><el-button @click="sampleConfirmVisible=false">取消</el-button><el-button type="primary" :loading="saving" @click="submitSampleConfirm">确认</el-button></template>
    </el-dialog>

    <el-dialog v-model="planManageVisible" title="生产计划" width="860px" destroy-on-close>
      <div class="detail-section-heading"><div><strong>订单生产计划</strong><small>计划下达后订单进入生产中</small></div><el-button v-if="canCreatePlan" type="primary" plain @click="openPlanCreate">新增生产计划</el-button></div>
      <el-table :data="productionPlans" border stripe empty-text="暂无生产计划">
        <el-table-column prop="prodPlanNo" label="计划单号" width="160" />
        <el-table-column prop="prodQty" label="计划数量" width="110" />
        <el-table-column prop="startDate" label="开工日期" width="120" />
        <el-table-column prop="endDate" label="完工日期" width="120" />
        <el-table-column label="状态" width="110"><template #default="{ row }">{{ prodPlanStatusText(row.status) }}</template></el-table-column>
      </el-table>
    </el-dialog>

    <el-dialog v-model="planFormVisible" title="新增生产计划" width="540px" destroy-on-close>
      <el-form label-width="100px">
        <el-form-item label="工序" required><el-select v-model="planForm.processId" filterable style="width:100%"><el-option v-for="item in processOptions" :key="item.id" :label="item.processCode + ' ' + item.processName" :value="item.id" /></el-select></el-form-item>
        <el-form-item label="计划数量" required><el-input v-model="planForm.planQty" inputmode="decimal" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="planFormVisible=false">取消</el-button><el-button type="primary" :loading="saving" @click="submitPlan">保存计划</el-button></template>
    </el-dialog>

    <el-dialog v-model="customerVisible" title="选择客户" width="820px" destroy-on-close>
      <el-input v-model="customerKeyword" clearable placeholder="按客户编码 / 客户名称模糊查询" style="margin-bottom:12px" />
      <el-table :data="filteredCustomers" border stripe height="380" highlight-current-row empty-text="没有匹配的客户" @row-click="pickCustomer">
        <el-table-column prop="unitCode" label="客户编码" width="140" />
        <el-table-column prop="unitName" label="客户名称" min-width="200" />
        <el-table-column prop="phone" label="客户电话" width="150" />
      </el-table>
      <template #footer><el-button @click="customerVisible = false">取消</el-button></template>
    </el-dialog>

    <el-dialog v-model="stylePickerVisible" :title="stylePickerTargetRow ? '选择款式' : '勾选款式（可多选）'" width="860px" append-to-body destroy-on-close>
      <div class="style-picker-toolbar">
        <el-input v-model="stylePickerKeyword" clearable placeholder="按款号 / 款式名称模糊查询" style="width:300px" />
        <span class="style-picker-tip">{{ stylePickerTargetRow ? '点一行即可替换当前明细的款式' : '勾选多个款式后一次加入明细，新增行放在最上面' }}</span>
      </div>
      <el-table :data="filteredStyles" border stripe height="380" highlight-current-row empty-text="没有匹配的款式" @row-click="onStyleRowClick" @selection-change="onStyleSelectionChange">
        <el-table-column v-if="!stylePickerTargetRow" type="selection" width="46" />
        <el-table-column prop="styleCode" label="款号" width="140" />
        <el-table-column prop="styleName" label="款式名称" min-width="200" />
        <el-table-column prop="season" label="季节" width="110" />
        <el-table-column label="报价" width="120"><template #default="{ row }">{{ money(row.quotePrice) }}</template></el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="stylePickerVisible = false">取消</el-button>
        <el-button v-if="!stylePickerTargetRow" type="primary" :disabled="!stylePickerSelected.length" @click="confirmStylePicker">加入明细</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="closeVisible" title="关闭订单" width="540px" destroy-on-close>
      <el-form label-width="100px">
        <el-form-item label="关闭原因"><el-select v-model="closeForm.closeReasonType" style="width:100%"><el-option v-for="item in closeTypeOptions" :key="item.value" :label="item.label" :value="item.value" /></el-select></el-form-item>
        <el-form-item label="原因说明"><el-input v-model="closeForm.closeReason" type="textarea" :rows="4" maxlength="200" show-word-limit /></el-form-item>
      </el-form>
      <template #footer><el-button @click="closeVisible=false">取消</el-button><el-button type="danger" :loading="saving" @click="doClose">确认关闭</el-button></template>
    </el-dialog>

    <el-dialog v-model="receiptPlanVisible" :title="receiptPlanEditingId ? '修改收款计划' : '新增收款计划'" width="620px" destroy-on-close>
      <el-form :model="receiptPlanForm" label-width="110px">
        <el-form-item label="收款编码"><el-input v-model="receiptPlanForm.planNo" disabled :placeholder="receiptPlanEditingId ? '' : '保存后由系统自动生成'" /></el-form-item>
        <el-form-item label="收款类型" required>
          <el-select v-model="receiptPlanForm.nodeType" style="width:100%">
            <el-option v-for="item in nodeTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="收款日期" required><el-date-picker v-model="receiptPlanForm.planDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
        <el-form-item label="收款金额" required><el-input-number v-model="receiptPlanForm.planAmount" :min="0" :precision="2" :step="0.01" :value-on-clear="null" placeholder="请输入收款金额" controls-position="right" style="width:100%" /></el-form-item>
        <el-form-item label="客户单位"><el-input :model-value="receiptPlanForm.customerCode || currentCustomerCode" disabled /></el-form-item>
        <el-form-item label="客户名称"><el-input :model-value="receiptPlanForm.customerName || form.customerName" disabled /></el-form-item>
        <el-form-item label="客户联系方式"><el-input :model-value="receiptPlanForm.customerPhone || form.customerPhone" disabled /></el-form-item>
        <el-form-item label="备注"><el-input v-model="receiptPlanForm.remark" type="textarea" :rows="3" maxlength="200" show-word-limit /></el-form-item>
      </el-form>
      <template #footer><el-button @click="receiptPlanVisible=false">取消</el-button><el-button type="primary" :loading="receiptPlanSaving" @click="saveReceiptPlan">保存</el-button></template>
    </el-dialog>

    <el-dialog v-model="deliveryVisible" title="设置明细交期" width="560px" destroy-on-close>
      <el-form :model="deliveryForm" label-width="110px">
        <el-form-item label="交期数量">
          <el-select v-model="deliveryForm.phaseCount" style="width:100%" @change="onDeliveryPhaseCountChange">
            <el-option label="1 个交期" :value="1" />
            <el-option label="2 个交期" :value="2" />
            <el-option label="3 个交期" :value="3" />
          </el-select>
        </el-form-item>
        <template v-if="deliveryForm.phaseCount >= 1">
          <el-form-item label="一交期日期"><el-date-picker v-model="deliveryForm.deliveryDate1" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="一交期数量"><el-input-number v-model="deliveryForm.deliveryQty1" :min="0" :precision="2" style="width:100%" /></el-form-item>
        </template>
        <template v-if="deliveryForm.phaseCount >= 2">
          <el-form-item label="二交期日期"><el-date-picker v-model="deliveryForm.deliveryDate2" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="二交期数量"><el-input-number v-model="deliveryForm.deliveryQty2" :min="0" :precision="2" style="width:100%" /></el-form-item>
        </template>
        <template v-if="deliveryForm.phaseCount >= 3">
          <el-form-item label="三交期日期"><el-date-picker v-model="deliveryForm.deliveryDate3" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="三交期数量"><el-input-number v-model="deliveryForm.deliveryQty3" :min="0" :precision="2" style="width:100%" /></el-form-item>
        </template>
      </el-form>
      <template #footer><el-button @click="deliveryVisible=false">取消</el-button><el-button type="primary" @click="saveDeliveryDialog">确定</el-button></template>
    </el-dialog>

    <!-- 修改款式明细：查看当前款式工价列表和物料列表，维护工序工价、标准工时 -->
    <el-dialog v-model="styleDetailVisible" :title="styleDetailTitle" width="1080px" append-to-body destroy-on-close :close-on-click-modal="false">
      <div v-loading="styleDetailLoading">
<!--        <el-alert type="warning" :closable="false" show-icon style="margin-bottom:12px"
          title="可随时调整当前款式的工序、工序说明、标准工时和计件工价（支持新增、移除及调整顺序）。工序维护在款式维度，保存后所有使用该款式的订单都会按新标准计算用工成本。" />-->
        <div class="style-detail-meta">
          <div><span>款号</span><strong>{{ styleDetail.styleCode || '—' }}</strong></div>
          <div><span>款式名称</span><strong>{{ styleDetail.styleName || '—' }}</strong></div>
          <div><span>工序数量</span><strong>{{ styleDetail.processes.length }} 道</strong></div>
          <div><span>物料数量</span><strong>{{ styleDetail.materials.length }} 项</strong></div>
          <div><span>单件用工成本</span><strong class="style-detail-cost">{{ money(styleDetailLaborTotal) }}</strong></div>
        </div>
        <el-tabs v-model="styleDetailTab">
          <el-tab-pane :label="'工价列表（' + styleDetail.processes.length + '）'" name="process">
            <div class="style-process-toolbar">
              <span>可新增或移除工序，调整后按当前行顺序保存</span>
              <el-button type="primary" plain size="small" @click="addStyleProcessRow">添加工序</el-button>
            </div>
            <el-table :data="styleDetail.processes" border stripe size="small" max-height="380" empty-text="当前款式还没有维护工序，请点击「添加工序」">
              <el-table-column label="#" width="52" align="center"><template #default="{ $index }">{{ $index + 1 }}</template></el-table-column>
              <el-table-column label="工序名称" min-width="170">
                <template #default="{ row }">
                  <el-select v-if="!row.id" v-model="row.processId" filterable size="small" placeholder="选择工序" style="width:100%" @change="onPickStyleProcess(row)">
                    <el-option v-for="item in processOptions" :key="item.id" :label="(item.processCode ? item.processCode + ' ' : '') + item.processName" :value="item.id" />
                  </el-select>
                  <span v-else>{{ row.processName || '—' }}</span>
                </template>
              </el-table-column>
              <el-table-column label="类别" width="78" align="center">
                <template #default="{ row }"><el-tag type="info" effect="plain" size="small">{{ styleStageLabel(row.processStage || row.processType) }}</el-tag></template>
              </el-table-column>
              <el-table-column prop="processDesc" label="工序说明" min-width="170" show-overflow-tooltip>
                <template #default="{ row }">{{ row.processDesc || '—' }}</template>
              </el-table-column>
              <el-table-column label="标准工时(分)" width="135">
                <template #default="{ row }"><el-input-number v-model="row.stdMinute" :min="0" :precision="2" :step="0.5" controls-position="right" size="small" style="width:100%" /></template>
              </el-table-column>
              <el-table-column label="计件工价(元)" width="135">
                <template #default="{ row }"><el-input-number v-model="row.piecePrice" :min="0" :precision="2" :step="0.1" controls-position="right" size="small" style="width:100%" /></template>
              </el-table-column>
              <el-table-column label="难度系数" width="115" align="center">
                <template #default="{ row }"><el-input-number v-model="row.difficultyRate" :min="0" :precision="2" :step="0.05" controls-position="right" size="small" style="width:100%" /></template>
              </el-table-column>
              <el-table-column label="用工成本(元/件)" width="120" align="right">
                <template #default="{ row }">{{ money(styleProcessLaborCost(row)) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="76" align="center" fixed="right">
                <template #default="{ $index }"><el-button link type="danger" size="small" @click="removeStyleProcessRow($index)">移除</el-button></template>
              </el-table-column>
            </el-table>
          </el-tab-pane>
          <el-tab-pane :label="'物料列表（' + styleDetail.materials.length + '）'" name="material">
            <el-table :data="styleDetail.materials" border stripe size="small" max-height="380" empty-text="当前款式还没有维护对应物料">
              <el-table-column label="#" width="52" align="center"><template #default="{ $index }">{{ $index + 1 }}</template></el-table-column>
              <el-table-column label="主辅料" width="72" align="center">
                <template #default="{ row }"><el-tag :type="Number(row.isMain) === 1 ? 'danger' : 'info'" effect="light" size="small">{{ Number(row.isMain) === 1 ? '主料' : '辅料' }}</el-tag></template>
              </el-table-column>
              <el-table-column prop="materialCode" label="物料编码" width="115" show-overflow-tooltip />
              <el-table-column prop="materialName" label="物料名称" min-width="140" show-overflow-tooltip />
              <el-table-column prop="spec" label="规格" min-width="110" show-overflow-tooltip><template #default="{ row }">{{ row.spec || '—' }}</template></el-table-column>
              <el-table-column prop="color" label="颜色" width="75" show-overflow-tooltip><template #default="{ row }">{{ row.color || '—' }}</template></el-table-column>
              <el-table-column prop="part" label="部位" width="80" show-overflow-tooltip><template #default="{ row }">{{ row.part || '—' }}</template></el-table-column>
              <el-table-column prop="unit" label="单位" width="62" align="center"><template #default="{ row }">{{ row.unit || '—' }}</template></el-table-column>
              <el-table-column label="单耗" width="78" align="right"><template #default="{ row }">{{ numberText(row.unitConsume) }}</template></el-table-column>
              <el-table-column label="损耗率" width="82" align="right"><template #default="{ row }">{{ percent(styleMaterialLossRate(row)) }}</template></el-table-column>
              <el-table-column label="标准价" width="92" align="right"><template #default="{ row }">{{ money(row.stdPrice) }}</template></el-table-column>
              <el-table-column label="单件成本" width="100" align="right"><template #default="{ row }">{{ money(styleMaterialRowCost(row)) }}</template></el-table-column>
              <el-table-column label="使用工序" width="80" align="center"><template #default="{ row }">{{ styleStageLabel(row.processStage) }}</template></el-table-column>
            </el-table>
          </el-tab-pane>
        </el-tabs>
      </div>
      <template #footer>
        <div class="style-detail-footer">
          <span class="style-detail-editing">正在修改第 {{ styleDetailRow?.itemNo || '—' }} 行订单明细对应的款式</span>
          <div>
            <el-button @click="styleDetailVisible = false">取消</el-button>
            <el-button type="primary" :loading="styleDetailSaving" :disabled="styleDetailLoading" @click="saveStyleDetail">保存工序和工价</el-button>
          </div>
        </div>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onActivated, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { auditOrder, closeOrderFlow, createOrderFlow, createOrderItem, createOrderProductionPlan, createOrderSamples, createPlan as createReceiptPlan, deleteOrder, deletePlan as deleteReceiptPlan, getOrderFinanceProgress, getOrderFlow, getOrderItemStyleDetail, markSampleCompleted, pauseOrderFlow, previewOrderCost, resumeOrderFlow, saveOrderItemStyleProcesses, updateOrderFlow, updateOrderItem, updatePlan as updateReceiptPlan } from '../api/orderDetail'
import { confirmSample } from '../api/samples'
import { loadLookupData } from '../api/lookups'
import { dictOptions, enumOptions } from '../utils/options'
import { hasPermission, getStoredUser } from '../utils/auth'
import { getSelectableCompanies, getSelectedCompanyId } from '../utils/company'
import { AUDIT_RESULT, FIN_FLOW_STATUS, ORDER_STATUS, PERMISSION_ACTION, SAMPLE_STATUS } from '../constants/business'

const props = defineProps({
  mode: { type: String, default: 'detail' },
  orderId: { type: Number, default: null }
})
const router = useRouter()
const loading = ref(false)
const saving = ref(false)
const itemsSaving = ref(false)
const items = ref([])
const plans = ref([])
const financeProgress = ref(emptyFinanceProgress())
const progress = ref([])
const samples = ref([])
const productionPlans = ref([])
const activeTab = ref('order')
const auditVisible = ref(false)
const createSamplesVisible = ref(false)
const sampleConfirmVisible = ref(false)
const planManageVisible = ref(false)
const planFormVisible = ref(false)
const receiptPlanVisible = ref(false)
const receiptPlanSaving = ref(false)
const plansSaving = ref(false)
const receiptPlanEditingId = ref(null)
const selectedItemIds = ref([])
const itemSavingKeys = reactive({})
const deliveryVisible = ref(false)
const deliveryRow = ref(null)
const deliveryForm = reactive({ phaseCount: 1, deliveryDate1: '', deliveryQty1: 0, deliveryDate2: '', deliveryQty2: 0, deliveryDate3: '', deliveryQty3: 0 })
const activeSample = ref(null)
const auditForm = reactive({ auditResult: AUDIT_RESULT.PASS, auditRemark: '', closeReasonType: 1, closeReason: '' })
const sampleConfirmForm = reactive({ confirmResult: 1, confirmDate: '', remark: '' })
const planForm = reactive({ processId: null, planQty: 0 })
const receiptPlanForm = reactive({
  planNo: '', nodeType: 1, planDate: '', planAmount: null,
  remark: '', seqNo: 1, customerCode: '', customerName: '', customerPhone: ''
})
const metrics = ref({ viable: false, grossProfit: 0, grossMarginRate: 0, costCompareBase: 0, minGrossMargin: 0 })
const unitOptions = ref([])
const staffOptions = ref([])
const deptOptions = ref([])
const companyOptions = ref([])
const contextSelectedCompanyId = ref(null)
const styleOptions = ref([])
const processOptions = ref([])
const commonOptions = ref([])
const closeVisible = ref(false)
const closeForm = reactive({ closeReasonType: 3, closeReason: '' })
const customerVisible = ref(false)
const customerKeyword = ref('')
const stylePickerVisible = ref(false)
const stylePickerKeyword = ref('')
const stylePickerSelected = ref([])
const stylePickerTargetRow = ref(null)
// 按款式缓存的单件成本 { styleId: { material, labor, total } }，供明细“预计成本”列使用。
const styleUnitCost = ref({})
// 修改款式明细弹框：当前订单明细对应款式的工序工价和物料列表。
const styleDetailVisible = ref(false)
const styleDetailLoading = ref(false)
const styleDetailSaving = ref(false)
const styleDetailRow = ref(null)
const styleDetailTab = ref('process')
const styleDetail = reactive({
  itemId: null, orderId: null, styleId: null, styleCode: '', styleName: '',
  quotePrice: 0, materialLossRate: null, laborLossRate: 0, processes: [], materials: []
})
const form = reactive({})
let keySeed = 1

// 下拉选项统一来自业务枚举与公共信息管理字典。
const orderTypeOptions = computed(() => dictOptions('ORDER_TYPE'))
const statusOptions = computed(() => enumOptions('ORDER_STATUS'))
const reviewOptions = computed(() => enumOptions('ORDER_REVIEW'))
const closeTypeOptions = computed(() => dictOptions('ORDER_CLOSE_REASON'))
const nodeTypeOptions = computed(() => dictOptions('FIN_PLAN_NODE'))
const planStatusOptions = computed(() => enumOptions('FIN_PLAN_STATUS'))
const flowStatusOptions = computed(() => enumOptions('FIN_FLOW_STATUS'))

const isCreate = computed(() => props.mode === 'create')
// 仅跨公司用户切到「全部公司」时（contextSelectedCompanyId=0）才允许在订单表单里手选所属公司；
// 顶栏选定具体公司或非跨公司用户，所属公司固定为当前公司，不可随意改到别的公司。
const canPickCompany = computed(() => isCreate.value && contextSelectedCompanyId.value === 0)
// 所属部门只能从所选公司下面的部门里选（含公司根节点本身，作为未细分部门时的默认归属）。
const filteredDeptOptions = computed(() => {
  const companyId = Number(form.companyId || 0)
  if (!companyId) return []
  return deptOptions.value
    .filter(item => Number(item.companyId) === companyId)
    .slice()
    .sort((a, b) => (Number(a.deptLevel || 0) - Number(b.deptLevel || 0)) || (Number(a.sortNo || 0) - Number(b.sortNo || 0)) || (Number(a.id) - Number(b.id)))
})
const pageTitle = computed(() => isCreate.value ? '新增订单' : props.mode === 'edit' ? '编辑订单' : '订单详情')
const canAddOrder = computed(() => hasPermission('/orders', PERMISSION_ACTION.ADD))
const canEditOrder = computed(() => hasPermission('/orders', PERMISSION_ACTION.EDIT))
const canDeleteOrder = computed(() => hasPermission('/orders', PERMISSION_ACTION.DELETE))
const canApproveOrder = computed(() => hasPermission('/orders', PERMISSION_ACTION.APPROVE))
const canConfirmSample = computed(() => hasPermission('/samples', PERMISSION_ACTION.APPROVE))
const canCreateReceiptPlan = computed(() => hasPermission('/finance?tab=finance-plans', PERMISSION_ACTION.ADD))
const canDeleteReceiptPlan = computed(() => hasPermission('/finance?tab=finance-plans', PERMISSION_ACTION.DELETE))
const formEditable = computed(() => isCreate.value ? canAddOrder.value : (form.editable === true && canEditOrder.value))
// 订单详情页只要当前状态允许编辑，就直接开放编辑和保存，不再需要先点「编辑订单」。
const itemEditable = computed(() => formEditable.value)
const canAudit = computed(() => !isCreate.value && canApproveOrder.value && [ORDER_STATUS.INITIAL, ORDER_STATUS.REAUDIT].includes(form.status))
const canMakeSamples = computed(() => !isCreate.value && canEditOrder.value && form.status === ORDER_STATUS.AUDITED)
// 一个订单按裁剪、缝制、剪线、整烫、包装、质检分别建计划，首条计划建完订单进入待生产/生产中后仍可继续新增。
const canCreatePlan = computed(() => !isCreate.value && canEditOrder.value
  && [ORDER_STATUS.SAMPLE_COMPLETED, ORDER_STATUS.WAIT_PRODUCING, ORDER_STATUS.PRODUCING].includes(form.status))
// 订单详情也可以直接维护明细对应款式的工价、工时，但已关闭订单不再开放。
const canEditStyleDetail = computed(() => !isCreate.value && !!props.orderId && canEditOrder.value)
const styleDetailTitle = computed(() => {
  const name = [styleDetail.styleCode, styleDetail.styleName].filter(Boolean).join(' ')
  return name ? `修改款式明细 - ${name}` : '修改款式明细'
})
const styleDetailLaborTotal = computed(() => Number(styleDetail.processes.reduce((sum, row) =>
  sum + Number(row.piecePrice || 0) * Number(row.difficultyRate ?? 1) * (1 + Number(styleDetail.laborLossRate || 0)), 0).toFixed(2)))
const canMarkSampleCompleted = computed(() => !isCreate.value && canEditOrder.value && [ORDER_STATUS.AUDITED, ORDER_STATUS.SAMPLE_GENERATING].includes(form.status))
const canDelete = computed(() => !isCreate.value && canDeleteOrder.value && [ORDER_STATUS.INITIAL, ORDER_STATUS.REAUDIT, ORDER_STATUS.CLOSED].includes(form.status))
const canManageReceiptPlans = computed(() => !isCreate.value && !!props.orderId && hasPermission('/finance?tab=finance-plans', PERMISSION_ACTION.EDIT)
  && [ORDER_STATUS.INITIAL, ORDER_STATUS.AUDITED, ORDER_STATUS.SAMPLE_GENERATING, ORDER_STATUS.SAMPLE_COMPLETED, ORDER_STATUS.WAIT_PRODUCING, ORDER_STATUS.PRODUCING, ORDER_STATUS.PRODUCTION_COMPLETED].includes(form.status))
const currentCustomerCode = computed(() => unitOptions.value.find(item => Number(item.id) === Number(form.unitId))?.unitCode || '')
const canClose = computed(() => !isCreate.value && canApproveOrder.value && [ORDER_STATUS.INITIAL, ORDER_STATUS.REAUDIT].includes(form.status))
// 主表税率下拉可选值（百分比）；form.taxRate 与明细行 taxRate 均按小数存储（13% => 0.13）。
const taxRateOptions = [1, 3, 7, 9, 11, 13, 14]
const taxRatePercent = computed({
  get: () => Number(((form.taxRate ?? 0.13) * 100).toFixed(2)),
  set: value => {
    form.taxRate = Number(value || 0) / 100
    form.amountTax = Number((Number(form.amountTotal || 0) * (1 + Number(form.taxRate || 0))).toFixed(2))
    // 行税率跟随主项税率：主表切换后，所有明细行税率同步为同一小数税率。
    items.value.forEach(item => { item.taxRate = form.taxRate })
  }
})
const grossProfit = computed(() => Number(form.amountTotal || 0) - Number(form.costPlan || 0))
const grossMarginRate = computed(() => Number(form.amountTotal || 0) === 0 ? 0 : grossProfit.value / Number(form.amountTotal))
const activeStep = computed(() => progress.value.filter(node => node.state === 'done').length)
const colorOptions = computed(() => commonOptions.value.filter(item => String(item.dictType).toUpperCase() === 'COLOR'))
const sizeOptions = computed(() => commonOptions.value.filter(item => String(item.dictType).toUpperCase() === 'SIZE'))

// 客户弹框列表：按客户编码 / 客户名称本地模糊过滤（下拉数据已一次性加载全量客户）。
const filteredCustomers = computed(() => {
  const keyword = customerKeyword.value.trim().toLowerCase()
  if (!keyword) return unitOptions.value
  return unitOptions.value.filter(item =>
    String(item.unitCode || '').toLowerCase().includes(keyword) || String(item.unitName || '').toLowerCase().includes(keyword))
})
// 款式弹框列表：按款号 / 款式名称双向模糊查询。
const filteredStyles = computed(() => {
  const keyword = stylePickerKeyword.value.trim().toLowerCase()
  if (!keyword) return styleOptions.value
  return styleOptions.value.filter(item =>
    String(item.styleCode || '').toLowerCase().includes(keyword) || String(item.styleName || '').toLowerCase().includes(keyword))
})
// 客户单位输入框只读展示"编码 + 名称"，真正的值仍是 form.unitId。
const customerLabel = computed(() => {
  const unit = unitOptions.value.find(item => Number(item.id) === Number(form.unitId))
  return unit ? [unit.unitCode, unit.unitName].filter(Boolean).join(' ') : ''
})
// 预计首款：取收款计划里首个节点（定金/预付）的计划金额，没有节点时取第一条，均无则为 0。
const firstPayAmount = computed(() => {
  const firstNode = plans.value.find(row => Number(row.nodeType) === 1) || plans.value[0]
  return Number(firstNode?.planAmount || 0)
})
// 是否逾期：每次渲染都用当天日期与预计交期比较，不依赖库里的 delay_days 旧值。
const isOverdue = computed(() => Boolean(form.deliveryDatePlan) && form.deliveryDatePlan < today())
// 逾期天数：仅在判定为逾期时计算，避免出现负数。
const overdueDays = computed(() => {
  if (!isOverdue.value) return 0
  const planned = new Date(form.deliveryDatePlan + 'T00:00:00')
  const now = new Date()
  now.setHours(0, 0, 0, 0)
  return Math.max(0, Math.round((now.getTime() - planned.getTime()) / 86400000))
})

// 打开客户选择弹框。
function openCustomerPicker() {
  if (!formEditable.value) return
  customerKeyword.value = ''
  customerVisible.value = true
}
// 选中客户后回填客户单位及只读的客户名称、电话。
function pickCustomer(row) {
  form.unitId = row.id
  syncCustomer(row)
  customerVisible.value = false
}
// 按客户档案同步只读展示字段（不提交后端，仅用于页面展示）。
function syncCustomer(row) {
  form.customerName = row?.unitName || ''
  form.customerPhone = row?.phone || ''
  form.customerSettleType = row?.settleType || ''
}

// 打开款式弹框：传 row 表示替换当前明细行的款式，不传表示勾选多个款式批量生成明细行。
// 款式选项每次打开时重新拉取，避免 keep-alive 页面停留在旧数据或后端重启前加载失败的空列表。
async function openStylePicker(row = null) {
  if (!itemEditable.value) return
  try {
    styleOptions.value = await loadLookupData('styles')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载款式列表失败')
    return
  }
  if (!styleOptions.value.length) {
    ElMessage.warning('暂无可用款式，请先到款式管理维护款式')
    return
  }
  stylePickerTargetRow.value = row || null
  stylePickerKeyword.value = ''
  stylePickerSelected.value = []
  stylePickerVisible.value = true
}
// 行点击：替换模式下点一行直接回填当前明细，批量模式下交给勾选框处理。
function onStyleRowClick(row) {
  if (!stylePickerTargetRow.value) return
  applyStyleToRow(stylePickerTargetRow.value, row)
  stylePickerVisible.value = false
}
function onStyleSelectionChange(rows) {
  stylePickerSelected.value = rows || []
}
// 回填款式到明细行，同时清空款号缓存并按新款式取单件成本。
// 定价默认取款式不含税报价 quotePrice：选/换款式即带出，用户仍可手动修改。
function applyStyleToRow(row, style) {
  row.styleId = style?.id ?? null
  row.styleCode = style?.styleCode || ''
  // 单价按款式详情报价回填，工艺说明按款式主档自动汇总的工艺说明回填。
  row.unitPrice = Number(style?.quotePrice ?? 0)
  row.techDesc = style?.techDesc || ''
  syncItemAmount(row)
  ensureStyleUnitCost([row.styleId])
}
// 批量加入：每个勾选的款式生成一行明细，整批插到最上面，并打“未保存”标记。
function confirmStylePicker() {
  const selected = stylePickerSelected.value || []
  if (!selected.length) return ElMessage.warning('请先勾选款式')
  const rows = selected.map(style => {
    const row = createBlankItem(1, true)
    row.styleId = style.id
    row.styleCode = style.styleCode || ''
    // 批量加入时同样回填款式报价和工艺说明；数量留空待填。
    row.unitPrice = Number(style.quotePrice ?? 0)
    row.techDesc = style.techDesc || ''
    return row
  })
  items.value = [...rows, ...items.value]
  renumberItems()
  stylePickerVisible.value = false
  ensureStyleUnitCost(rows.map(row => row.styleId))
  ElMessage.success(`已加入 ${rows.length} 行明细，保存后按行号排列`)
}

// 单件成本 = 款式 BOM 物料成本 + 工序工价；按款式缓存，避免同一款式重复请求。
async function ensureStyleUnitCost(styleIds = [], force = false) {
  const ids = [...new Set(styleIds.map(Number).filter(id => id > 0))]
  // force=true（从款式详情等页面返回）时忽略缓存重新拉取，保证损耗率/工序改动后明细列同步；否则只补未缓存的款式。
  const missing = force ? ids : ids.filter(id => !styleUnitCost.value[id])
  if (!missing.length) return
  try {
    const results = await Promise.all(missing.map(async id => {
      const response = await previewOrderCost([{ styleId: id, qty: 1 }])
      const data = response.data?.code === 0 ? response.data.data : null
      return [id, { material: Number(data?.materialCost || 0), labor: Number(data?.laborCost || 0), total: Number(data?.totalCost || 0) }]
    }))
    results.forEach(([id, cost]) => { styleUnitCost.value[id] = cost })
  } catch (error) { /* 成本只是展示提示，取不到时按 0 显示，不阻断页面操作 */ }
}
// 明细行预计成本 = 单件成本 × 行数量。
function itemPlanCost(row) {
  const unit = styleUnitCost.value[Number(row.styleId)] || null
  return Number(((unit?.total || 0) * Number(row.qty || 0)).toFixed(2))
}

// 工序阶段中文名（与款式详情页一致：1裁剪 2缝制 3剪线 4整烫 5包装 6质检）。
function styleStageLabel(value) {
  return { 1: '裁剪', 2: '缝制', 3: '剪线', 4: '整烫', 5: '包装', 6: '质检' }[Number(value)] || '未分类'
}
// 单道工序用工成本 = 计件工价 × 难度系数 × (1 + 款式用工损耗率)，与订单预计成本口径一致。
function styleProcessLaborCost(row) {
  return Number((Number(row.piecePrice || 0) * Number(row.difficultyRate ?? 1) * (1 + Number(styleDetail.laborLossRate || 0))).toFixed(2))
}
// 物料损耗率口径：款式级损耗率优先，款式未维护时才取用料行损耗率，最后兜底 5%。
function styleMaterialLossRate(row) {
  const styleRate = styleDetail.materialLossRate
  if (styleRate !== null && styleRate !== undefined && styleRate !== '') return Number(styleRate)
  const rowRate = row?.lossRate
  return rowRate === null || rowRate === undefined || rowRate === '' ? 0.05 : Number(rowRate)
}
// 单件物料成本 = 单件用量 × (1 + 损耗率) × 物料标准价，与后端成本核算 SQL 口径一致。
function styleMaterialRowCost(row) {
  return Number((Number(row.unitConsume || 0) * (1 + styleMaterialLossRate(row)) * Number(row.stdPrice || 0)).toFixed(2))
}
function resetStyleDetail() {
  Object.assign(styleDetail, {
    itemId: null, orderId: null, styleId: null, styleCode: '', styleName: '',
    quotePrice: 0, materialLossRate: null, laborLossRate: 0, processes: [], materials: []
  })
}
function applyStyleDetail(data) {
  const processes = (data?.processes || []).map(row => ({
    ...row,
    processStage: Number(row.processStage || row.processType || 2),
    stdMinute: Number(row.stdMinute || 0),
    piecePrice: Number(row.piecePrice || 0),
    difficultyRate: row.difficultyRate === null || row.difficultyRate === undefined ? 1 : Number(row.difficultyRate)
  }))
  const materialLossRate = data?.materialLossRate === null || data?.materialLossRate === undefined || data?.materialLossRate === ''
    ? null : Number(data.materialLossRate)
  Object.assign(styleDetail, {
    itemId: data?.itemId ?? null,
    orderId: data?.orderId ?? null,
    styleId: data?.styleId ?? null,
    styleCode: data?.styleCode || '',
    styleName: data?.styleName || '',
    quotePrice: Number(data?.quotePrice || 0),
    materialLossRate,
    laborLossRate: Number(data?.laborLossRate || 0),
    processes,
    materials: data?.materials || []
  })
}
// 打开“修改款式明细”弹框：必须使用已经保存的明细，避免用未保存的款式去改错另一个款式的工价。
async function openStyleDetailDialog(row) {
  if (!canEditStyleDetail.value) return ElMessage.warning('当前订单不允许修改款式明细')
  if (!row?.styleId || !row?.styleCode) return ElMessage.warning('请先为该明细选择款式')
  if (!row.id || row._isNew) return ElMessage.warning('请先保存该行订单明细，再修改款式明细')
  if (row._savedStyleId !== undefined && row._savedStyleId !== null && Number(row._savedStyleId) !== Number(row.styleId)) {
    return ElMessage.warning('该行款式已更换，请先保存明细后再修改款式明细')
  }
  styleDetailRow.value = row
  styleDetailTab.value = 'process'
  resetStyleDetail()
  styleDetailVisible.value = true
  styleDetailLoading.value = true
  try {
    const response = await getOrderItemStyleDetail(row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载款式明细失败')
    applyStyleDetail(response.data.data || {})
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载款式明细失败')
    styleDetailVisible.value = false
  } finally {
    styleDetailLoading.value = false
  }
}
// 添加工序行：从工序主数据选择后回填名称、类别、说明、默认工时和基础工价。
function addStyleProcessRow() {
  styleDetail.processes.push({
    id: null, _isNew: true, processId: null, processName: '', processStage: 2, processDesc: '',
    stdMinute: 0, piecePrice: 0, difficultyRate: 1
  })
}
function onPickStyleProcess(row) {
  const process = processOptions.value.find(item => Number(item.id) === Number(row.processId))
  if (!process) return
  row.processName = process.processName || ''
  row.processStage = Number(process.processStage || process.processType || 2)
  row.processType = Number(process.processType || process.processStage || 2)
  row.processDesc = process.processDesc || ''
  row.stdMinute = Number(process.stdMinute || 0)
  row.piecePrice = Number(process.basePrice ?? process.piecePrice ?? 0)
  row.difficultyRate = process.difficultyRate === null || process.difficultyRate === undefined ? 1 : Number(process.difficultyRate)
}
function removeStyleProcessRow(index) {
  styleDetail.processes.splice(index, 1)
}
// 保存弹框内维护的工序清单、工价和标准工时；保存后刷新本款式单件成本缓存和订单成本汇总。
async function saveStyleDetail() {
  if (!styleDetail.itemId) return
  if (!styleDetail.processes.length) return ElMessage.warning('当前款式至少需要保留一道工序')
  for (let i = 0; i < styleDetail.processes.length; i += 1) {
    const row = styleDetail.processes[i]
    if (!row.id && !row.processId) return ElMessage.warning(`第 ${i + 1} 行请选择工序`)
    if (row.id) {
      const duplicate = styleDetail.processes.some((other, j) => j < i && other.id && Number(other.processId) === Number(row.processId))
      if (duplicate) return ElMessage.warning(`第 ${i + 1} 行工序「${row.processName || '工序'}」重复`)
    }
    const stdMinute = Number(row.stdMinute)
    const piecePrice = Number(row.piecePrice)
    if (!Number.isFinite(stdMinute) || stdMinute < 0) return ElMessage.warning(`第 ${i + 1} 行「${row.processName || '工序'}」标准工时不能小于 0`)
    if (!Number.isFinite(piecePrice) || piecePrice < 0) return ElMessage.warning(`第 ${i + 1} 行「${row.processName || '工序'}」计件工价不能小于 0`)
  }
  styleDetailSaving.value = true
  try {
    const rows = styleDetail.processes.map(row => ({
      id: row.id || null,
      processId: row.processId,
      processName: row.processName || '',
      processStage: Number(row.processStage || row.processType || 2),
      processDesc: row.processDesc || '',
      stdMinute: Number(row.stdMinute || 0),
      piecePrice: Number(row.piecePrice || 0),
      difficultyRate: Number(row.difficultyRate ?? 1)
    }))
    const response = await saveOrderItemStyleProcesses(styleDetail.itemId, rows)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存款式明细失败')
    if (response.data?.data) applyStyleDetail(response.data.data)
    const styleId = Number(styleDetail.styleId || 0)
    ElMessage.success('款式工序、工价和工时已保存')
    styleDetailVisible.value = false
    if (styleId > 0) await ensureStyleUnitCost([styleId], true)
    await refreshCostPreview()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存款式明细失败')
  } finally {
    styleDetailSaving.value = false
  }
}

// 初始化空白订单：跟单员、下单日期按当前操作人自动带出；所属公司按顶栏上下文带出（全部公司时留空必选），
// 所属部门等下拉选项加载后再按“当前人在该公司下的部门，否则公司根部门”兜底。
function resetForm() {
  Object.keys(form).forEach(key => delete form[key])
  const user = getStoredUser() || {}
  const selectedCompanyId = getSelectedCompanyId(user)
  contextSelectedCompanyId.value = selectedCompanyId
  companyOptions.value = getSelectableCompanies(user)
  const initialCompanyId = selectedCompanyId === null
    ? (Number(user.companyId) > 0 ? Number(user.companyId) : null)
    : (selectedCompanyId > 0 ? selectedCompanyId : null)
  Object.assign(form, { orderNo: '', unitId: null, customerName: '', customerPhone: '', customerSettleType: '', orderType: 1, companyId: initialCompanyId, deptId: null, salesmanId: user.id ?? null, orderDate: today(), startDate: '', deliveryDatePlan: '', deliveryDateAct: '', payDatePlan: '', qtyTotal: null, amountTotal: null, taxRate: 0.13, amountTax: null, costPlan: null, materialCost: null, laborCost: null, costAct: null, depositAmount: null, isProducible: 0, releaseTime: '', status: ORDER_STATUS.INITIAL, delayDays: 0, reviewResult: 0, closeReasonType: null, closeReason: '', remark: '', editable: true })
  items.value = [createBlankItem(1)]
  plans.value = []
  progress.value = [{ name: '订单创建', state: 'current' }, { name: '审核/评审', state: 'pending' }, { name: '样衣确认 / 放行', state: 'pending' }, { name: '生产与交付', state: 'pending' }, { name: '订单完成', state: 'pending' }]
}
// 创建一行空白明细；isNew=true 表示本次新加、尚未保存的行。
function createBlankItem(itemNo, isNew = false) {
  return { _key: 'item-' + keySeed++, id: null, itemNo, styleId: null, styleCode: '', color: '', size: '', qty: null, unitPrice: null, amount: 0, taxRate: form.taxRate ?? 0.13, deliveryDatePlan: form.deliveryDatePlan || '', deliveryDate1: form.deliveryDatePlan || '', deliveryQty1: 1, deliveryDate2: '', deliveryQty2: 0, deliveryDate3: '', deliveryQty3: 0, qtyShipped: 0, techDesc: '', remark: '', _isNew: isNew }
}
// 新增明细插到最上面，并重排行号；新行带“未保存”标记，和已有明细区分开。
function addItem() { if (!itemEditable.value) return; items.value.unshift(createBlankItem(1, true)); renumberItems(); scheduleCostPreview() }
function removeItem(row) { if (!itemEditable.value) return ElMessage.warning('当前订单状态不允许修改明细'); if (Number(row.qtyShipped || 0) > 0) return ElMessage.warning('已发货明细不能删除'); const index = items.value.indexOf(row); if (index < 0) return; items.value.splice(index, 1); renumberItems(); recalcTotals(); scheduleCostPreview() }
// 重新生成页面行号；保存时按这个顺序落库，保存后表格再按行号排列。
function renumberItems() { items.value.forEach((item, index) => { item.itemNo = index + 1 }) }
// 未保存的新行整行浅黄底 + 行号列“未保存”标签，避免新增后找不到是哪一行。
function newRowClass({ row }) { return row?._isNew ? 'is-new-row' : '' }
// 输入失焦后把数量、单价、税率规范为合法数字。
function normalizeItemNumber(row, field) {
  const raw = row[field]
  // 数量、单价留空（null/空串）时保持空白，不回填 0；保存前由 validateItemRow 拦截必填项。
  if (raw === null || raw === undefined || String(raw).trim() === '') {
    if (field === 'qty' || field === 'unitPrice') {
      row[field] = null
      syncItemAmount(row)
      return
    }
    // 行税率清空时回退跟随主表税率，避免出现空税率。
    if (field === 'taxRate') {
      row.taxRate = form.taxRate ?? 0.13
      return
    }
  }
  let value = Number(raw)
  if (!Number.isFinite(value)) value = 0
  if (field === 'qty') value = Math.max(0, value)
  if (field === 'unitPrice') value = Math.max(0, value)
  if (field === 'taxRate') value = Math.min(1, Math.max(0, value))
  row[field] = value
  if (field === 'qty' || field === 'unitPrice') syncItemAmount(row)
}
// 按数量和单价重新计算行金额与订单汇总。
function syncItemAmount(row) { row.amount = Number((Number(row.qty || 0) * Number(row.unitPrice || 0)).toFixed(2)); recalcTotals(); scheduleCostPreview() }
// 重新计算订单数量、金额和价税合计。
let costTimer = null
// 延迟调用后端成本规则，避免连续输入时重复请求。
function scheduleCostPreview() { clearTimeout(costTimer); costTimer = setTimeout(refreshCostPreview, 300) }
// 调用后端按款式 BOM 和工序工价计算预计成本。
async function refreshCostPreview() {
  const payload = items.value.filter(item => item.styleId).map(item => ({ styleId: item.styleId, qty: item.qty }))
  try {
    const response = await previewOrderCost(payload)
    if (response.data?.code === 0) {
      form.materialCost = Number(response.data.data.materialCost || 0)
      form.laborCost = Number(response.data.data.laborCost || 0)
      form.costPlan = Number(response.data.data.totalCost || 0)
    }
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '成本核算失败') }
}
// 重新计算订单数量、金额和价税合计。
function recalcTotals() {
  const qty = items.value.reduce((sum, item) => sum + Number(item.qty || 0), 0)
  const amount = items.value.reduce((sum, item) => sum + Number(item.amount || 0), 0)
  // 合计为 0（无明细）时留空，避免数量/金额框默认显示 0 需要手动删除。
  form.qtyTotal = qty > 0 ? Number(qty.toFixed(2)) : null
  form.amountTotal = amount > 0 ? Number(amount.toFixed(2)) : null
  form.amountTax = amount > 0 ? Number((amount * (1 + Number(form.taxRate || 0))).toFixed(2)) : null
}
// 订单数量、金额允许手工调整；金额变化后仍自动重算价税合计。
function normalizeOrderTotal(field) {
  const raw = form[field]
  // 清空或输入 0/负数时统一归为空（null），界面不保留 0 占位；保存时再按 0 提交。
  if (raw === null || raw === undefined || String(raw).trim() === '') { form[field] = null }
  else { const value = Number(raw); form[field] = Number.isFinite(value) && value > 0 ? Number(value.toFixed(2)) : null }
  if (field === 'amountTotal') {
    form.amountTax = Number((Number(form.amountTotal || 0) * (1 + Number(form.taxRate || 0))).toFixed(2))
  }
}
// 并行加载客户、部门、业务员、款式和颜色尺码字典。
async function loadOptions() {
  const [units, staffs, depts, styles, processes, commons] = await Promise.all([loadLookupData('units'), loadLookupData('staffs'), loadLookupData('depts'), loadLookupData('styles'), loadLookupData('processes'), loadLookupData('commons')])
  unitOptions.value = units; staffOptions.value = staffs; deptOptions.value = depts; styleOptions.value = styles; processOptions.value = processes; commonOptions.value = commons
}
// 根据所属公司带出默认所属部门：操作人部门属于该公司则用之，否则用公司根部门。
function defaultDeptForCompany(companyId) {
  const id = Number(companyId || 0)
  if (!id) return null
  const user = getStoredUser() || {}
  const userDeptId = Number(user.deptId || 0)
  if (userDeptId && deptOptions.value.some(item => Number(item.id) === userDeptId && Number(item.companyId) === id)) return userDeptId
  return id
}
// 切换所属公司后重置所属部门，避免残留其他公司的部门。
function handleCompanyChange(companyId) {
  form.companyId = companyId ? Number(companyId) : null
  form.deptId = defaultDeptForCompany(form.companyId)
}
// 详情接口返回的公司若不在下拉选项中（例如历史公司），补一条兜底选项避免只显示数字 ID。
function ensureCompanyOption(companyId, companyName) {
  const id = Number(companyId || 0)
  if (!id || companyOptions.value.some(item => Number(item.id) === id)) return
  companyOptions.value = [...companyOptions.value, { id, name: companyName || `公司 #${id}` }]
}
// 加载订单聚合详情；保存后可直接传入刚拿到的订单 id，避免等父组件 props 更新。
async function loadDetail(orderId = props.orderId) {
  if (!orderId) return
  const [response, progressResponse] = await Promise.all([getOrderFlow(orderId), getOrderFinanceProgress(orderId)])
  if (response.data?.code !== 0) throw new Error(response.data?.message || '加载订单失败')
  if (progressResponse.data?.code !== 0) throw new Error(progressResponse.data?.message || '加载收款进度失败')
  const data = response.data.data
  Object.keys(form).forEach(key => delete form[key])
  Object.assign(form, data.order || {})
  ensureCompanyOption(form.companyId, form.companyName)
  if (form.companyId && (!form.deptId || !filteredDeptOptions.value.some(item => Number(item.id) === Number(form.deptId)))) {
    form.deptId = defaultDeptForCompany(form.companyId)
  }
  // 数量/金额为 0 时按“未填写”展示为空，避免输入框残留 0 需要手动删除；保存时仍按 0 提交。
  form.qtyTotal = Number(form.qtyTotal || 0) > 0 ? Number(form.qtyTotal) : null
  form.amountTotal = Number(form.amountTotal || 0) > 0 ? Number(form.amountTotal) : null
  // 明细按库里的行号（item_no）排列，保存后新增行就回到它自己的位置；“未保存”标记重新加载即清除。
  items.value = (data.items || [])
    .map(item => ({ ...item, _key: item.id ? 'saved-' + item.id : 'new-' + keySeed++, _isNew: false, _savedItemNo: item.itemNo, _savedStyleId: item.styleId }))
    .sort((a, b) => Number(a.itemNo || 0) - Number(b.itemNo || 0))
  plans.value = data.plans || []
  financeProgress.value = progressResponse.data?.data || emptyFinanceProgress()
  samples.value = data.samples || []
  productionPlans.value = data.productionPlans || []
  metrics.value = data.metrics || metrics.value
  progress.value = data.progress || []
  renumberItems()
  // 客户名称/电话不回库，按客户档案实时带出。
  syncCustomer(unitOptions.value.find(item => Number(item.id) === Number(form.unitId)))
  // 按明细里的款式补齐单件成本，供“预计成本”列展示。
  ensureStyleUnitCost(items.value.map(item => item.styleId))
}
// 新增收款计划：计划编码由后端自动生成，客户信息按订单主档回填。
function openReceiptPlanCreate() {
  receiptPlanEditingId.value = null
  Object.assign(receiptPlanForm, {
    planNo: '', nodeType: nodeTypeOptions.value[0]?.value ?? 1, planDate: today(), planAmount: null,
    remark: '', seqNo: Math.max(0, ...plans.value.map(row => Number(row.seqNo || 0))) + 1,
    customerCode: currentCustomerCode.value, customerName: form.customerName || '', customerPhone: form.customerPhone || ''
  })
  receiptPlanVisible.value = true
}
// 收款金额输入完成后规范为两位小数；空值保持为空、非数字保留原样，交给保存校验提示必填/格式错误。
function normalizePlanAmount(row) {
  const raw = row.planAmount
  if (raw === null || raw === undefined || String(raw).trim() === '') { row.planAmount = ''; return }
  const value = Number(String(raw).trim())
  if (!Number.isFinite(value)) return
  row.planAmount = Number(value.toFixed(2))
}
// 收款金额校验：必填、必须是数字、大于0且最多两位小数，返回错误文案（通过返回空串）。
function receiptPlanAmountError(raw) {
  if (raw === null || raw === undefined || String(raw).trim() === '') return '请输入收款金额'
  const text = String(raw).trim()
  const value = Number(text)
  if (!Number.isFinite(value)) return '收款金额格式不正确'
  if (value <= 0) return '收款金额必须大于 0'
  if (!/^\d+(\.\d{1,2})?$/.test(text)) return '收款金额最多保留两位小数'
  return ''
}
// 收款计划行校验：收款类型、收款日期、收款金额必填。
function validateReceiptPlanRow(row) {
  if (!row?.nodeType) return '请选择收款类型'
  if (!row?.planDate) return '请选择收款日期'
  return receiptPlanAmountError(row?.planAmount)
}
// 收款计划区单独保存：保存当前列表里全部计划行，保存后自动重新加载最新数据。
async function saveAllReceiptPlans() {
  if (!canManageReceiptPlans.value) return ElMessage.warning('当前订单状态不允许维护收款计划')
  if (!plans.value.length) return ElMessage.warning('暂无收款计划可保存')
  for (let index = 0; index < plans.value.length; index += 1) {
    const errorText = validateReceiptPlanRow(plans.value[index])
    if (errorText) return ElMessage.warning(`第 ${index + 1} 行收款计划：${errorText}`)
  }
  plansSaving.value = true
  try {
    let failed = 0
    for (const row of plans.value) {
      const payload = {
        sourceType: 1,
        sourceId: props.orderId,
        sourceNo: form.orderNo,
        deptId: form.deptId,
        direction: 1,
        seqNo: Number(row.seqNo || 1),
        nodeType: Number(row.nodeType),
        planDate: row.planDate,
        planAmount: Number(String(row.planAmount).trim()),
        remark: row.remark || ''
      }
      try {
        const response = await updateReceiptPlan(row.id, payload)
        if (response.data?.code !== 0) throw new Error(response.data?.message || '保存收款计划失败')
      } catch (error) {
        failed += 1
      }
    }
    await loadDetail()
    if (failed) ElMessage.warning(`收款计划保存完成：成功 ${plans.value.length - failed} 条，失败 ${failed} 条`)
    else ElMessage.success('收款计划已保存')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存收款计划失败')
  } finally {
    plansSaving.value = false
  }
}
// 修改收款计划。
function openReceiptPlanEdit(row) {
  receiptPlanEditingId.value = row.id
  Object.assign(receiptPlanForm, {
    planNo: row.planNo || '', nodeType: Number(row.nodeType || 1), planDate: row.planDate || '',
    planAmount: Number(row.planAmount || 0), remark: row.remark || '',
    seqNo: Number(row.seqNo || 1), customerCode: row.partnerCode || currentCustomerCode.value,
    customerName: row.partnerName || form.customerName || '', customerPhone: row.partnerPhone || form.customerPhone || ''
  })
  receiptPlanVisible.value = true
}
// 保存收款计划；客户ID、编码、名称和联系方式由后端按订单主档再次回填。
async function saveReceiptPlan() {
  if (!receiptPlanForm.nodeType) return ElMessage.warning('请选择收款类型')
  if (!receiptPlanForm.planDate) return ElMessage.warning('请选择收款日期')
  const amountError = receiptPlanAmountError(receiptPlanForm.planAmount)
  if (amountError) return ElMessage.warning(amountError)
  receiptPlanSaving.value = true
  try {
    const payload = {
      sourceType: 1,
      sourceId: props.orderId,
      sourceNo: form.orderNo,
      deptId: form.deptId,
      direction: 1,
      seqNo: Number(receiptPlanForm.seqNo || 1),
      nodeType: Number(receiptPlanForm.nodeType),
      planDate: receiptPlanForm.planDate,
      planAmount: Number(String(receiptPlanForm.planAmount).trim()),
      remark: receiptPlanForm.remark || ''
    }
    const response = receiptPlanEditingId.value
      ? await updateReceiptPlan(receiptPlanEditingId.value, payload)
      : await createReceiptPlan(payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存收款计划失败')
    ElMessage.success(receiptPlanEditingId.value ? '收款计划已修改' : '收款计划已新增')
    receiptPlanVisible.value = false
    await loadDetail()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存收款计划失败')
  } finally {
    receiptPlanSaving.value = false
  }
}
// 删除收款计划。
async function removeReceiptPlan(row) {
  try {
    await ElMessageBox.confirm(`确认删除收款计划 ${row.planNo || ''} 吗？`, '删除收款计划', { type: 'warning' })
    const response = await deleteReceiptPlan(row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '删除收款计划失败')
    ElMessage.success('收款计划已删除')
    await loadDetail()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.response?.data?.message || error.message || '删除收款计划失败')
    }
  }
}

// 财务结清状态标签颜色。
function planStatusType(status) { return ({ 0: 'info', 1: 'warning', 2: 'success', 3: 'danger' })[Number(status)] || 'info' }
// 财务审核状态标签颜色。
function flowStatusType(status) { return Number(status) === FIN_FLOW_STATUS.AUDITED ? 'success' : Number(status) === FIN_FLOW_STATUS.VOID ? 'info' : 'warning' }
// 财务进度空数据默认值，保证接口无数据时页面稳定显示 0。
function emptyFinanceProgress() { return { claimFlows: [] } }

function isItemSaving(row) { return Boolean(itemSavingKeys[row?._key]) }

function deliverySummary(row) {
  const parts = []
  if (Number(row.deliveryQty1 || 0) > 0 || row.deliveryDate1) parts.push(`一 ${row.deliveryDate1 || '未定'}/${Number(row.deliveryQty1 || 0)}`)
  if (Number(row.deliveryQty2 || 0) > 0 || row.deliveryDate2) parts.push(`二 ${row.deliveryDate2 || '未定'}/${Number(row.deliveryQty2 || 0)}`)
  if (Number(row.deliveryQty3 || 0) > 0 || row.deliveryDate3) parts.push(`三 ${row.deliveryDate3 || '未定'}/${Number(row.deliveryQty3 || 0)}`)
  return parts.length ? parts.join('；') : '设置交期'
}

function openDeliveryDialog(row) {
  if (!itemEditable.value) return
  deliveryRow.value = row
  const count = Number(row.deliveryQty3 || 0) > 0 || row.deliveryDate3 ? 3 : Number(row.deliveryQty2 || 0) > 0 || row.deliveryDate2 ? 2 : 1
  Object.assign(deliveryForm, {
    phaseCount: count,
    deliveryDate1: row.deliveryDate1 || row.deliveryDatePlan || '',
    deliveryQty1: Number(row.deliveryQty1 ?? row.qty ?? 0),
    deliveryDate2: row.deliveryDate2 || '',
    deliveryQty2: Number(row.deliveryQty2 || 0),
    deliveryDate3: row.deliveryDate3 || '',
    deliveryQty3: Number(row.deliveryQty3 || 0)
  })
  deliveryVisible.value = true
}

function onDeliveryPhaseCountChange(count) {
  if (Number(count) < 2) { deliveryForm.deliveryDate2 = ''; deliveryForm.deliveryQty2 = 0 }
  if (Number(count) < 3) { deliveryForm.deliveryDate3 = ''; deliveryForm.deliveryQty3 = 0 }
}

// 交期数量和日期由业务手工维护，本期不做合计与顺序校验。
function saveDeliveryDialog() {
  const row = deliveryRow.value
  if (!row) return
  Object.assign(row, {
    deliveryDate1: deliveryForm.deliveryDate1 || null,
    deliveryQty1: Number(deliveryForm.deliveryQty1 || 0),
    deliveryDate2: deliveryForm.phaseCount >= 2 ? deliveryForm.deliveryDate2 || null : null,
    deliveryQty2: deliveryForm.phaseCount >= 2 ? Number(deliveryForm.deliveryQty2 || 0) : 0,
    deliveryDate3: deliveryForm.phaseCount >= 3 ? deliveryForm.deliveryDate3 || null : null,
    deliveryQty3: deliveryForm.phaseCount >= 3 ? Number(deliveryForm.deliveryQty3 || 0) : 0
  })
  row.deliveryDatePlan = [row.deliveryDate3, row.deliveryDate2, row.deliveryDate1].find(Boolean) || null
  deliveryVisible.value = false
}

// 新明细使用已保存行号之后的新行号，避免与数据库已有行冲突。
function nextSavedItemNo() {
  const savedNos = items.value
    .filter(item => item.id)
    .map(item => Number(item._savedItemNo ?? item.itemNo ?? 0))
    .filter(Number.isFinite)
  return Math.max(0, ...savedNos) + 1
}

// 订单明细必填校验：款式、款号、尺码、数量、单价、金额均必填，返回错误文案（通过返回空串）。
function validateItemRow(row) {
  if (!row) return '明细不存在'
  if (!row.styleId || !row.styleCode) return '请选择款式'
  if (!String(row.size ?? '').trim()) return '请选择尺码'
  if (row.qty === null || row.qty === undefined || String(row.qty).trim() === '') return '请填写数量'
  if (Number(row.qty) <= 0) return '数量必须大于0'
  if (row.unitPrice === null || row.unitPrice === undefined || String(row.unitPrice).trim() === '') return '请填写单价'
  if (Number(row.unitPrice) <= 0) return '单价必须大于0'
  if (row.amount === null || row.amount === undefined || String(row.amount).trim() === '' || Number(row.amount) <= 0) return '金额必须大于0'
  return ''
}
// 带行号的明细校验提示，方便多行时定位到具体哪一行。
function itemRowErrorText(row, index) {
  const message = validateItemRow(row)
  if (!message) return ''
  return `第 ${row?.itemNo || index + 1} 行明细：${message}`
}

// 独立保存单条订单明细；不重载整页，避免丢弃其他尚未保存的修改。
async function saveItemRow(row, silent = false) {
  if (isCreate.value) { if (!silent) ElMessage.warning('请先保存订单主单后再保存明细'); return false }
  if (!itemEditable.value) { if (!silent) ElMessage.warning('当前订单状态不允许修改明细'); return false }
  normalizeItemNumber(row, 'qty')
  normalizeItemNumber(row, 'unitPrice')
  normalizeItemNumber(row, 'taxRate')
  syncItemAmount(row)
  const rowError = validateItemRow(row)
  if (rowError) { if (!silent) ElMessage.warning(`第 ${row.itemNo || 1} 行明细：${rowError}`); return false }

  const key = row._key
  itemSavingKeys[key] = true
  try {
    const itemNo = row.id ? Number(row._savedItemNo ?? row.itemNo ?? 1) : nextSavedItemNo()
    const payload = {
      orderId: props.orderId,
      deptId: row.deptId ?? form.deptId,
      itemNo,
      styleId: row.styleId,
      styleCode: row.styleCode,
      color: row.color || '',
      size: row.size || '',
      qty: Number(row.qty || 0),
      unitPrice: Number(row.unitPrice || 0),
      amount: Number(row.amount || 0),
      taxRate: Number(row.taxRate ?? form.taxRate ?? 0.13),
      deliveryDatePlan: row.deliveryDatePlan || '',
      deliveryDate1: row.deliveryDate1 || null,
      deliveryQty1: Number(row.deliveryQty1 || 0),
      deliveryDate2: row.deliveryDate2 || null,
      deliveryQty2: Number(row.deliveryQty2 || 0),
      deliveryDate3: row.deliveryDate3 || null,
      deliveryQty3: Number(row.deliveryQty3 || 0),
      techDesc: row.techDesc || '',
      remark: row.remark || ''
    }
    const response = row.id ? await updateOrderItem(row.id, payload) : await createOrderItem(payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存订单明细失败')
    const saved = response.data.data || { ...row, itemNo }
    Object.assign(row, saved, { _key: key, _isNew: false, _savedItemNo: Number(saved.itemNo ?? itemNo), _savedStyleId: saved.styleId ?? row.styleId })
    recalcTotals()
    await refreshCostPreview()
    if (!silent) ElMessage.success('订单明细已保存')
    return true
  } catch (error) {
    if (!silent) ElMessage.error(error?.response?.data?.message || error.message || '保存订单明细失败')
    return false
  } finally {
    delete itemSavingKeys[key]
  }
}

// 订单明细区单独保存：逐行保存当前全部明细，不保存主单其他改动。
async function saveAllItems() {
  if (isCreate.value) return ElMessage.warning('请先保存订单主单后再保存明细')
  if (!itemEditable.value) return ElMessage.warning('当前订单状态不允许修改明细')
  if (!items.value.length) return ElMessage.warning('订单至少需要一条明细')
  items.value.forEach(item => syncItemAmount(item))
  const invalid = items.value.map((item, index) => itemRowErrorText(item, index)).find(Boolean)
  if (invalid) return ElMessage.warning(invalid)
  itemsSaving.value = true
  try {
    let failed = 0
    for (const row of items.value) {
      const ok = await saveItemRow(row, true)
      if (!ok) failed += 1
    }
    recalcTotals()
    await refreshCostPreview()
    if (failed) ElMessage.warning(`明细保存完成：成功 ${items.value.length - failed} 条，失败 ${failed} 条`)
    else ElMessage.success(`订单明细已保存（共 ${items.value.length} 条）`)
  } finally {
    itemsSaving.value = false
  }
}

// 保存订单头和全部明细。
async function save() {
  if (!form.unitId) return ElMessage.warning('请选择客户单位')
  if (!form.companyId) return ElMessage.warning('请选择所属公司')
  if (!form.deptId) return ElMessage.warning('请选择所属部门')
  if (!form.orderDate || !form.deliveryDatePlan) return ElMessage.warning('请选择下单日期和预计交期')
  if (!items.value.length) return ElMessage.warning('订单至少需要一条明细')
  items.value.forEach(item => syncItemAmount(item))
  const invalid = items.value.map((item, index) => itemRowErrorText(item, index)).find(Boolean)
  if (invalid) return ElMessage.warning(invalid)
  saving.value = true
  try {
    normalizeOrderTotal('qtyTotal'); normalizeOrderTotal('amountTotal'); renumberItems()
    // 币种、预计首款日期与客户展示字段不在页面维护，提交时剔除，避免覆盖库里的历史值。
    const payload = { ...form }
    const transientKeys = ['currency', 'payDatePlan', 'delayDays', 'customerName', 'customerPhone', 'customerSettleType']
    transientKeys.forEach(key => delete payload[key])
    // 界面上的空值（null）提交前统一转回 0，避免后端 BigDecimal 字段收到 null。
    payload.qtyTotal = Number(form.qtyTotal || 0)
    payload.amountTotal = Number(form.amountTotal || 0)
    payload.amountTax = Number(form.amountTax || 0)
    payload.costPlan = Number(form.costPlan || 0)
    payload.materialCost = Number(form.materialCost || 0)
    payload.laborCost = Number(form.laborCost || 0)
    payload.costAct = Number(form.costAct || 0)
    payload.depositAmount = Number(form.depositAmount || 0)
    payload.items = items.value.map(({ _key, _isNew, _savedItemNo, grossProfit, grossMarginRate, ...item }) => ({ ...item, qty: Number(item.qty || 0), unitPrice: Number(item.unitPrice || 0), amount: Number(item.amount || 0), taxRate: Number(item.taxRate ?? form.taxRate ?? 0) }))
    const response = isCreate.value ? await createOrderFlow(payload) : await updateOrderFlow(props.orderId, payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存订单失败')
    ElMessage.success('订单保存成功')
    const savedId = response.data.data?.id || props.orderId
    if (response.data.data?.id) await router.replace('/orders/' + response.data.data.id)
    // 保存后直接重新拉取详情，订单信息、明细和收款计划列表全部刷新为最新数据。
    if (savedId) await loadDetail(savedId)
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '保存订单失败') }
  finally { saving.value = false }
}
// 打开订单审核对话框。
function openAudit() { Object.assign(auditForm, { auditResult: AUDIT_RESULT.PASS, auditRemark: '', closeReasonType: 1, closeReason: '' }); auditVisible.value = true }
// 提交订单审核。
async function submitAudit() { saving.value = true; try { const r = await auditOrder(props.orderId, auditForm); if (r.data?.code !== 0) throw new Error(r.data?.message || '审核失败'); if (Number(r.data?.data?.status) === ORDER_STATUS.REAUDIT) ElMessage.warning(r.data?.message || '审核不通过，订单待复议'); else ElMessage.success(r.data?.message || '审核通过，订单进入已审核'); auditVisible.value = false; await loadDetail() } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '审核失败') } finally { saving.value = false } }
// 打开制作样衣对话框。
function openCreateSamples() { if (!items.value.length) return ElMessage.warning('该订单暂无订单明细，无法生成样衣'); selectedItemIds.value = []; createSamplesVisible.value = true }
// 按勾选明细生成样衣。
async function submitCreateSamples() { if (!selectedItemIds.value.length) return ElMessage.warning('请选择需要生成样衣的订单明细'); saving.value = true; try { const r = await createOrderSamples(props.orderId, { selectedItemIds: selectedItemIds.value }); if (r.data?.code !== 0) throw new Error(r.data?.message || '生成样衣失败'); ElMessage.success('样衣记录生成成功，订单状态已更新为样衣生成中'); createSamplesVisible.value = false; activeTab.value = 'samples'; await loadDetail() } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '生成样衣失败') } finally { saving.value = false } }
// 打开样衣客户确认。
function openSampleConfirm(row) { activeSample.value = row; sampleConfirmForm.confirmResult = 1; sampleConfirmForm.confirmDate = today(); sampleConfirmForm.remark = ''; sampleConfirmVisible.value = true }
// 提交样衣客户确认。
async function submitSampleConfirm() { saving.value = true; try { const r = await confirmSample(activeSample.value.id, sampleConfirmForm); if (r.data?.code !== 0) throw new Error(r.data?.message || '确认失败'); ElMessage.success('样衣确认已提交'); sampleConfirmVisible.value = false; await loadDetail(); activeTab.value = 'samples' } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '确认失败') } finally { saving.value = false } }
// 打开生产计划管理。
function openPlanManage() { planManageVisible.value = true }
// 打开新增生产计划表单。
function openPlanCreate() { planForm.processId = null; planForm.planQty = Number(form.qtyTotal || 0); planFormVisible.value = true }
// 创建生产计划并推进订单状态。
async function submitPlan() { if (!planForm.processId) return ElMessage.warning('请选择工序'); saving.value = true; try { const r = await createOrderProductionPlan(props.orderId, { processId: planForm.processId, planQty: Number(planForm.planQty || 0) }); if (r.data?.code !== 0) throw new Error(r.data?.message || '创建生产计划失败'); ElMessage.success('生产计划创建成功'); planFormVisible.value = false; planManageVisible.value = false; await loadDetail() } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '创建生产计划失败') } finally { saving.value = false } }
// 手工标记样衣已完成，用于无需打样或样衣记录已删除等特殊情况。
async function doMarkSampleCompleted() {
  try {
    await ElMessageBox.confirm('确认将订单标记为样衣已完成吗？标记后订单进入待排产阶段。', '标记样衣已完成', { type: 'warning' })
    const response = await markSampleCompleted(props.orderId)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '标记失败')
    ElMessage.success('订单已标记为样衣已完成')
    await loadDetail()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '标记失败')
  }
}
// 删除初始/待复议/已关闭订单。
async function doDeleteOrder() {
  try {
    await ElMessageBox.confirm(`确认删除订单 ${form.orderNo || ''} 吗？`, '删除订单', { type: 'warning' })
    const response = await deleteOrder(props.orderId)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '删除失败')
    ElMessage.success('订单已删除')
    router.push('/orders')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '删除失败')
  }
}
// 暂停订单。
async function pause() { try { await ElMessageBox.confirm('确认暂停当前订单吗？', '暂停订单', { type: 'warning' }); const r = await pauseOrderFlow(props.orderId); if (r.data?.code !== 0) throw new Error(r.data?.message); ElMessage.success('订单已暂停'); await loadDetail() } catch (error) { if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '暂停失败') } }
// 恢复订单到暂停前状态。
async function resume() { try { const r = await resumeOrderFlow(props.orderId); if (r.data?.code !== 0) throw new Error(r.data?.message); ElMessage.success('订单已恢复'); await loadDetail() } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '恢复失败') } }
// 打开关闭订单对话框。
function openClose() { closeForm.closeReasonType = 3; closeForm.closeReason = ''; closeVisible.value = true }
// 关闭订单。
async function doClose() {
  if (!closeForm.closeReason.trim()) return ElMessage.warning('请填写关闭原因')
  saving.value = true
  try { const response = await closeOrderFlow(props.orderId, closeForm); if (response.data?.code !== 0) throw new Error(response.data?.message || '关闭失败'); ElMessage.success('订单已关闭'); closeVisible.value = false; await loadDetail() }
  catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '关闭失败') }
  finally { saving.value = false }
}
// 返回今天的 YYYY-MM-DD。
function today() { return new Date().toLocaleDateString('sv-SE') }
// 将枚举值转换为中文。
function optionText(options, value) { return options.find(item => item.value === value)?.label || '—' }
// 格式化金额。
function money(value) { return '¥' + Number(value || 0).toFixed(2) }
// 金额为空或 0 时不显示占位，避免新增/无数据时满屏 ¥0.00；有真实金额时仍按 ¥0.00 展示。
function moneyOrBlank(value) { const n = Number(value); return value === null || value === undefined || value === '' || !Number.isFinite(n) || n === 0 ? '' : money(value) }
// 格式化百分比。
function percent(value) { return (Number(value || 0) * 100).toFixed(2) + '%' }
// 格式化数量。
function numberText(value) { return Number(value || 0).toFixed(2) }
// 返回毛利颜色样式。
function profitClass(value) { return Number(value || 0) < 0 ? 'profit-loss' : Number(value || 0) === 0 ? 'profit-even' : 'profit-good' }
// 返回订单状态标签颜色。
function statusType(status) { return ({ 10: 'info', 15: 'warning', 20: 'warning', 30: 'primary', 40: 'success', 50: 'warning', 60: 'primary', 70: 'success', 80: 'danger', 85: 'warning', 90: 'warning', 95: 'success', 96: 'danger' })[status] || 'info' }
// 返回评审标签颜色。
function reviewType(result) { return result === 1 ? 'success' : result === 2 ? 'danger' : 'info' }
// 返回款式显示文本。
function styleText(styleId) { const style = styleOptions.value.find(item => Number(item.id) === Number(styleId)); return style ? style.styleCode + ' ' + style.styleName : '—' }
function itemStyleName(row) { return styleOptions.value.find(item => Number(item.id) === Number(row?.styleId))?.styleName || '—' }
function itemStyleCode(row) { return row?.styleCode || styleOptions.value.find(item => Number(item.id) === Number(row?.styleId))?.styleCode || '—' }
// 返回进度节点说明。
function progressText(state) { return ({ done: '已完成', current: '进行中', pending: '待处理', closed: '已关闭' })[state] || '' }
// 返回样衣状态颜色。
function sampleStatusType(status) { return ({ 1: 'primary', 2: 'warning', 3: 'warning', 4: 'success', 5: 'danger', 6: 'info' })[status] || 'info' }
// 返回样衣状态文本。
function sampleStatusText(status) { return ({ 1: '待制作', 2: '待确认', 3: '客户确认中', 4: '客户已确认', 5: '待修正', 6: '作废' })[status] || '—' }
// 返回样衣确认结果文本。
function sampleConfirmText(result) { return ({ 0: '待确认', 1: '通过', 2: '不通过' })[result] || '—' }
// 返回生产计划状态文本。
function prodPlanStatusText(status) { return ({ 1: '待下达', 2: '已下达', 3: '生产中', 4: '已完工', 5: '暂停', 6: '取消' })[status] || '—' }
// 跳转到样衣管理页面。
function goSamples() { router.push('/samples') }

onMounted(async () => {
  loading.value = true
  try {
    resetForm(); await loadOptions(); if (!isCreate.value) await loadDetail(); else { form.deptId = defaultDeptForCompany(form.companyId); recalcTotals() }
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '加载订单页面失败') }
  finally { loading.value = false }
})

// 订单页被 keep-alive 缓存：从款式详情改完损耗率/工序返回时 onMounted 不再触发，
// 这里强制重拉明细列单件成本并刷新主表预览，避免明细“预计成本”停留在选款式那一刻的旧单件。
let firstActivate = true
onActivated(() => {
  if (firstActivate) { firstActivate = false; return }
  // 后端重启或首次加载失败时页面可能被 keep-alive 缓存为空下拉，重新进入时补拉一次。
  if (!unitOptions.value.length || !staffOptions.value.length || !deptOptions.value.length || !styleOptions.value.length || !processOptions.value.length) {
    loadOptions().catch(() => {})
  }
  const ids = items.value.map(item => item.styleId).filter(Boolean)
  if (ids.length) ensureStyleUnitCost(ids, true)
  if (items.value.some(item => item.styleId)) refreshCostPreview()
})
</script>

<style scoped>
.sticky-action-bar{position:sticky;top:0;z-index:30;display:flex;justify-content:flex-end;align-items:center;gap:8px;flex-wrap:wrap;margin:0 0 12px;padding:10px 14px;border:1px solid #e4e7ed;border-radius:10px;background:rgba(255,255,255,.97);box-shadow:0 2px 10px rgba(31,58,95,.08)}
.order-breadcrumb{margin:0 0 7px;color:#2b6cb0;font-size:12px}.flow-panel{margin-bottom:14px;padding:20px}.detail-section{margin-bottom:14px}.detail-section-title{display:flex;align-items:center;gap:12px;margin-bottom:16px;padding-bottom:12px;border-bottom:1px solid #edf0f4}.detail-section-title>span{width:32px;height:32px;display:grid;place-items:center;border-radius:50%;background:#eaf2fb;color:#2b6cb0;font-size:11px;font-weight:700}.detail-section-title strong{display:block;color:#1f3a5f;font-size:15px}.detail-section-title small{display:block;margin-top:3px;color:#98a2b3;font-size:11px}.detail-section-title.compact{margin:0;padding:0;border:0}.detail-section-heading{display:flex;justify-content:space-between;align-items:center;margin-bottom:14px}.detail-grid-3{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:0 18px}.detail-wide{grid-column:1/-1}.detail-grid-3 :deep(.el-form-item__label){justify-content:flex-start}.profit-good :deep(.el-input__inner){color:#1d8a55;font-weight:700}.profit-even :deep(.el-input__inner){color:#b7791f;font-weight:700}.profit-loss :deep(.el-input__inner){color:#c53030;font-weight:700}
.detail-actions{display:flex;gap:8px;flex:0 0 auto}
.row-index{display:flex;align-items:center;justify-content:center;gap:6px}
.row-index>span{color:#98a2b3;min-width:14px;text-align:right}
.plan-cost{color:#1f3a5f;font-weight:600}
/* 必填列表头星号 */
.required-mark{color:#f56c6c;margin-right:3px}
/* 未保存的新行：整行浅黄底，配合行号列“未保存”标签，新增后一眼能找到是哪一行。 */
:deep(.el-table__row.is-new-row>td.el-table__cell){background:#fff7e0!important}
.style-picker-toolbar{display:flex;align-items:center;gap:12px;margin-bottom:10px;flex-wrap:wrap}
.style-picker-tip{color:#909399;font-size:12px}
.style-detail-meta{display:grid;grid-template-columns:repeat(5,minmax(0,1fr));gap:10px;margin-bottom:12px;padding:12px 14px;border:1px solid #e4e7ed;border-radius:8px;background:#f8fafc}
.style-detail-meta>div{display:flex;flex-direction:column;gap:4px;min-width:0}
.style-detail-meta span{color:#8b95a7;font-size:12px}
.style-detail-meta strong{color:#1f3a5f;font-size:14px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.style-detail-meta .style-detail-cost{color:#1d8a55}
.style-process-toolbar{display:flex;align-items:center;justify-content:space-between;gap:12px;margin-bottom:8px;color:#8b95a7;font-size:12px}
.style-detail-footer{display:flex;align-items:center;justify-content:space-between;gap:12px;flex-wrap:wrap}
.style-detail-editing{color:#8b95a7;font-size:12px}
@media(max-width:1050px){.detail-grid-3{grid-template-columns:repeat(2,minmax(0,1fr))}.style-detail-meta{grid-template-columns:repeat(3,minmax(0,1fr))}}@media(max-width:680px){.detail-grid-3,.style-detail-meta{grid-template-columns:1fr}}
</style>
