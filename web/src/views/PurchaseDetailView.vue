<template>
  <section class="purchase-detail-page" v-loading="loading">
    <div class="page-heading">
      <div><p class="page-breadcrumb">采购管理 / 采购订单详情</p>
        <h1 class="page-title">{{ order.poNo || '采购订单详情' }}
          <el-tag v-if="order.status != null" :type="statusTagType(order.status)" size="small" style="margin-left:10px">{{ optionText(purchaseStatusOptions, order.status) }}</el-tag>
        </h1>
        <p class="page-desc">维护采购主单、采购明细和付款计划；评审通过后可登记到货，自动生成到货记录与待确认入库单。</p></div>
      <div class="page-actions">
        <el-button @click="router.push('/purchases')">返回采购列表</el-button>
        <el-button @click="loadAll">刷新</el-button>
        <el-button v-if="isReviewStage && !order.reviewerId && canApprovePurchase" type="primary" plain @click="openReviewSubmit">提交评审</el-button>
        <el-button v-if="canSelfApprove" type="success" @click="selfApprove">本人评审通过</el-button>
        <el-button v-if="isReviewerMe && canApprovePurchase" type="success" @click="reviewPass">评审通过</el-button>
        <el-button v-if="isReviewerMe && canApprovePurchase" type="danger" @click="openReviewReject">评审不通过</el-button>
        <el-button v-if="canWithdraw" @click="withdrawReview">撤回评审</el-button>
        <el-button v-if="canArrive" type="success" @click="openArrive">到货</el-button>
        <el-button v-if="canFinishArrival" type="primary" plain @click="finishArrival">确认到货完成</el-button>
        <el-button v-if="canClose" type="danger" plain @click="closeOrder">关闭采购单</el-button>
        <el-button type="primary" :loading="saving" :disabled="!canSaveOrder" @click="saveOrder">保存采购订单</el-button>
      </div>
    </div>

    <el-alert v-if="Number(order.status) === PURCHASE_STATUS.RE_AUDIT && order.reviewReason" type="warning" show-icon :closable="false" style="margin-bottom:14px"
              :title="`评审未通过（${optionText(purchaseStatusOptions, order.status)}）：${order.reviewReason}`" description="请修改采购单数据后重新提交评审，或直接关闭采购单。" />

    <el-form ref="formRef" :model="order" :rules="rules" label-position="left" label-width="106px">
      <section class="content-panel detail-section">
        <div class="detail-title"><span>01</span>
          <div><strong>采购基础信息</strong><small>供应商、关联订单和日期</small></div>
        </div>
        <div class="grid3">
          <el-form-item label="采购单号" prop="poNo">
            <el-input v-model="order.poNo" disabled class="auto-code-input" placeholder="由系统自动生成" />
          </el-form-item>
          <el-form-item label="供应商" prop="supplierId">
            <div class="picker-field">
              <el-input :model-value="supplierDisplay" disabled placeholder="请选择启用供应商" />
              <el-button @click="openLookup('supplier')">选择</el-button>
            </div>
          </el-form-item>
          <el-form-item label="供应商联系人"><el-input :model-value="supplierContact || '—'" disabled /></el-form-item>
          <el-form-item label="供应商电话"><el-input :model-value="supplierPhone || '—'" disabled /></el-form-item>
          <el-form-item label="供应商地址" class="wide"><el-input :model-value="supplierAddress || '—'" disabled /></el-form-item>
          <el-form-item label="需求来源" required>
            <el-select v-model="order.sourceType" style="width:100%" @change="onSourceTypeChange">
              <el-option v-for="item in purchaseSourceOptions" :key="item.value" :label="item.label" :value="item.value"/>
            </el-select>
          </el-form-item>
          <el-form-item v-if="order.sourceType === 1" label="关联订单" required>
            <div class="picker-field">
              <el-input :model-value="orderDisplay" disabled placeholder="请选择可做的未投产订单" />
              <el-button @click="openLookup('order')">选择</el-button>
            </div>
          </el-form-item>
          <el-form-item v-if="order.sourceType === 2" label="关联计划" required>
            <div class="picker-field">
              <el-input :model-value="planDisplay" disabled placeholder="请选择生产计划" />
              <el-button @click="openLookup('plan')">选择</el-button>
            </div>
          </el-form-item>
          <el-form-item label="归属部门">
            <div class="picker-field">
              <el-input :model-value="deptDisplay" disabled placeholder="请选择部门" />
              <el-button @click="openLookup('dept')">选择</el-button>
            </div>
          </el-form-item>
          <el-form-item label="采购类型">
            <el-select v-model="order.poType" style="width:100%">
              <el-option v-for="item in purchaseTypeOptions" :key="item.value" :label="item.label" :value="item.value"/>
            </el-select>
          </el-form-item>
          <el-form-item label="采购员">
            <div class="picker-field">
              <el-input :model-value="buyerDisplay" disabled placeholder="请选择采购员" />
              <el-button @click="openLookup('staff')">选择</el-button>
            </div>
          </el-form-item>
          <el-form-item label="采购日期" prop="poDate">
            <el-date-picker v-model="order.poDate" type="date" value-format="YYYY-MM-DD" style="width:100%"/>
          </el-form-item>
          <el-form-item label="预计到货">
            <el-date-picker v-model="order.expectArriveDate" type="date" value-format="YYYY-MM-DD" style="width:100%"/>
          </el-form-item>
          <el-form-item label="汇总入库单号">
            <el-input v-model="order.stockInNo" disabled />
          </el-form-item>
        </div>
      </section>
      <section class="content-panel detail-section">
        <div class="detail-title"><span>02</span>
          <div><strong>金额与到货控制</strong><small>采购金额、到货数量、差异数量和评审信息</small></div>
        </div>
        <div class="grid3">
          <el-form-item label="采购数量">
            <el-input-number v-model="order.qtyTotal" :min="0" :precision="2" disabled style="width:100%"/>
          </el-form-item>
          <el-form-item label="采购金额">
            <el-input-number v-model="order.amount" :min="0" :precision="2" disabled style="width:100%"/>
          </el-form-item>
          <el-form-item label="税率(%)">
            <el-select v-model="purchaseTaxRatePercent" filterable allow-create default-first-option placeholder="请选择税率" style="width:100%">
              <el-option v-for="rate in taxRatePercentOptions" :key="rate" :label="rate + '%'" :value="rate" />
            </el-select>
          </el-form-item>
          <el-form-item label="价税合计">
            <el-input-number v-model="order.amountTax" :min="0" :precision="2" disabled style="width:100%"/>
          </el-form-item>
          <el-form-item label="已到货数量">
            <div class="picker-field">
              <el-input-number v-model="order.qtyReceived" :min="0" :precision="2" disabled style="width:100%"/>
              <span class="picker-tip">{{ receivedProgress }}</span>
            </div>
          </el-form-item>
          <el-form-item label="差异数量">
            <div class="picker-field">
              <el-input :model-value="diffQtyText" disabled />
              <span class="picker-tip">{{ diffQtyTip }}</span>
            </div>
          </el-form-item>
          <el-form-item label="到货完成">
            <el-input :model-value="arriveFinishText" disabled />
          </el-form-item>
          <el-form-item label="采购状态">
            <el-select v-model="order.status" disabled style="width:100%">
              <el-option v-for="item in purchaseStatusOptions" :key="item.value" :label="item.label"
                         :value="item.value"/>
            </el-select>
          </el-form-item>
          <el-form-item label="评审方式">
            <el-input :model-value="reviewModeText" disabled />
          </el-form-item>
          <el-form-item label="评审人"><el-input :model-value="reviewerDisplay || '—'" disabled /></el-form-item>
          <el-form-item label="提交评审时间"><el-input :model-value="order.reviewSubmitTime || '—'" disabled /></el-form-item>
          <el-form-item label="评审时间"><el-input :model-value="order.auditTime || '—'" disabled /></el-form-item>
          <el-form-item v-if="order.reviewReason" label="未通过原因" class="wide">
            <el-input :model-value="order.reviewReason" type="textarea" :rows="2" disabled />
          </el-form-item>
          <el-form-item label="备注" class="wide">
            <el-input v-model="order.remark" type="textarea" :rows="3"/>
          </el-form-item>
        </div>
      </section>
    </el-form>

    <section class="content-panel detail-section">
      <div class="section-heading">
        <div class="detail-title compact"><span>03</span>
          <div><strong>采购明细</strong><small>维护物料、数量、价格和到货信息</small></div>
        </div>
        <el-button type="primary" plain :disabled="!canCreateItem" @click="openItemCreate">新增采购明细</el-button>
      </div>
      <el-table :data="items" border empty-text="暂无采购明细">
        <el-table-column label="材料编码" width="130"><template #default="{row}">{{ row.materialCode || materialCodeOf(row.materialId) }}</template></el-table-column>
        <el-table-column label="材料名称" min-width="150"><template #default="{row}">{{ row.materialName || materialNameOf(row.materialId) }}</template></el-table-column>
        <el-table-column prop="spec" label="规格" width="105"/>
        <el-table-column prop="color" label="颜色" width="90"/>
        <el-table-column prop="part" label="部位" width="85"/>
        <el-table-column prop="unit" label="单位" width="70"/>
        <el-table-column prop="qty" label="数量" width="85"/>
        <el-table-column label="单价" width="95"><template #default="{row}">{{ money(row.price) }}</template></el-table-column>
        <el-table-column label="金额" width="105"><template #default="{row}">{{ money(row.amount) }}</template></el-table-column>
        <el-table-column label="税率" width="80"><template #default="{row}">{{ percent(row.taxRate ?? order.taxRate) }}</template></el-table-column>
        <el-table-column prop="qtyReceived" label="已到货" width="85"/>
        <el-table-column label="差异数量" width="100"><template #default="{row}"><span :class="{ 'diff-num': itemDiffQty(row) > 0 }">{{ itemDiffText(row) }}</span></template></el-table-column>
        <el-table-column prop="batchNo" label="批次/缸号" width="110"/>
        <el-table-column prop="arriveDate" label="行交期" width="105"/>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{row}">
            <el-button link type="primary" :disabled="!canUpdateItem" @click="openItemEdit(row)">编辑</el-button>
            <el-button link type="danger" :disabled="!canRemoveItem || Number(row.qtyReceived || 0) > 0" @click="removeItem(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <section class="content-panel detail-section">
      <div class="section-heading">
        <div class="detail-title compact"><span>04</span>
          <div><strong>到货记录</strong><small>每次到货生成一条到货记录，并同步生成待入库确认单与入库流水</small></div>
        </div>
      </div>
      <el-table :data="receipts" border empty-text="暂无到货记录">
        <el-table-column prop="receiptNo" label="到货单号" width="155"/>
        <el-table-column prop="receiptDate" label="到货日期" width="110"/>
        <el-table-column label="入库仓库" width="130"><template #default="{row}">{{ warehouseNameOf(row.warehouseId) }}</template></el-table-column>
        <el-table-column label="验收人" width="110"><template #default="{row}">{{ staffNameOf(row.inspectorId) }}</template></el-table-column>
        <el-table-column label="状态" width="105"><template #default="{row}"><el-tag :type="receiptStatusType(row.status)" size="small">{{ optionText(receiptStatusOptions, row.status) }}</el-tag></template></el-table-column>
        <el-table-column label="确认方式" width="95"><template #default="{row}">{{ Number(row.confirmMode) === 2 ? '系统自动' : '手工确认' }}</template></el-table-column>
        <el-table-column prop="stockInNo" label="库存流水号" width="160"/>
        <el-table-column prop="autoConfirmDeadline" label="自动入库截止" width="165"/>
        <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip/>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{row}">
            <el-button link type="primary" @click="openReceiptDetail(row)">查看明细</el-button>
            <el-button v-if="Number(row.status) === RECEIPT_STATUS.WAIT_CHECK" link type="success" :disabled="!canConfirmReceipt" @click="confirmReceiptRow(row)">确认入库</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <section class="content-panel detail-section">
      <div class="section-heading">
        <div class="detail-title compact"><span>05</span>
          <div><strong>付款计划</strong><small>计划只安排预付款、中间款、尾款等节点，不代表已经发生付款</small></div>
        </div>
        <el-button type="primary" plain :disabled="!canCreatePlan" @click="openPlanCreate">新增付款计划</el-button>
      </div>
      <el-alert title="付款计划与实际付款相互独立；实际付款进度以财务模块的应付和付款流水为准。" type="info" show-icon :closable="false" style="margin-bottom:12px" />
      <el-table :data="plans" border empty-text="暂无付款计划">
        <el-table-column prop="planNo" label="计划单号" width="150"/>
        <el-table-column prop="seqNo" label="节点" width="70"/>
        <el-table-column label="节点类型" width="120">
          <template #default="{row}">{{ optionText(planNodeOptions, row.nodeType) }}</template>
        </el-table-column>
        <el-table-column prop="planDate" label="计划日期" width="110"/>
        <el-table-column label="计划金额" width="115">
          <template #default="{row}">{{ money(row.planAmount) }}</template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="150" show-overflow-tooltip />
        <el-table-column label="操作" width="130">
          <template #default="{row}">
            <el-button link type="primary" :disabled="!canUpdatePlan" @click="openPlanEdit(row)">编辑</el-button>
            <el-button link type="danger" :disabled="!canRemovePlan" @click="removePlan(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <section class="content-panel detail-section">
      <div class="detail-title"><span>06</span>
        <div><strong>财务应付</strong><small>财务模块生成并维护，采购详情只读展示</small></div>
      </div>
      <el-table :data="financeProgress.claimFlows || []" border empty-text="暂无财务应付数据">
        <el-table-column prop="flowNo" label="应付单号" width="155"/>
        <el-table-column prop="bizDate" label="业务日期" width="110"/>
        <el-table-column prop="dueDate" label="到期日期" width="110"/>
        <el-table-column prop="sourceNo" label="来源单号" width="150"/>
        <el-table-column label="应付金额" width="115"><template #default="{row}">{{ money(row.amount) }}</template></el-table-column>
        <el-table-column label="已付金额" width="115"><template #default="{row}">{{ money(row.settledAmount) }}</template></el-table-column>
        <el-table-column label="未付金额" width="115"><template #default="{row}">{{ money(Number(row.amount || 0) - Number(row.settledAmount || 0)) }}</template></el-table-column>
        <el-table-column label="结清状态" width="100"><template #default="{row}"><el-tag :type="planStatusType(row.settleStatus)">{{ optionText(planStatusOptions, row.settleStatus) }}</el-tag></template></el-table-column>
        <el-table-column label="审核状态" width="100"><template #default="{row}"><el-tag :type="flowStatusType(row.status)">{{ optionText(flowStatusOptions, row.status) }}</el-tag></template></el-table-column>
      </el-table>
    </section>

    <section class="content-panel detail-section">
      <div class="detail-title"><span>07</span>
        <div><strong>关联进项发票</strong><small>展示财务录入并关联到本采购单的发票</small></div>
      </div>
      <el-table :data="invoices" border empty-text="暂无关联发票">
        <el-table-column prop="invoiceNo" label="发票号码" width="150"/>
        <el-table-column label="类型" width="100">
          <template #default="{row}">{{ optionText(invoiceTypeOptions, row.invoiceType) }}</template>
        </el-table-column>
        <el-table-column prop="invoiceTitle" label="发票抬头" min-width="180"/>
        <el-table-column label="不含税金额" width="115">
          <template #default="{row}">{{ money(row.amount) }}</template>
        </el-table-column>
        <el-table-column label="税额" width="100">
          <template #default="{row}">{{ money(row.taxAmount) }}</template>
        </el-table-column>
        <el-table-column label="价税合计" width="115">
          <template #default="{row}">{{ money(row.totalAmount) }}</template>
        </el-table-column>
        <el-table-column prop="invoiceDate" label="开票日期" width="110"/>
        <el-table-column label="状态" width="100">
          <template #default="{row}">{{ optionText(invoiceStatusOptions, row.status) }}</template>
        </el-table-column>
      </el-table>
    </section>

    <LookupPickerDialog v-model="lookupDialog" :title="lookupConfig.title" :rows="lookupConfig.rows"
                        :columns="lookupConfig.columns" :filters="lookupConfig.filters"
                        :selected-key="lookupConfig.selectedKey" @confirm="confirmLookup" />

    <!-- 到货登记弹框：表头 + 采购明细逐行填写本次到货/合格/不合格 -->
    <el-dialog v-model="arriveDialog" title="采购到货登记" width="1120px" destroy-on-close>
      <el-form label-position="top">
        <div class="arrive-head">
          <el-form-item label="采购单号"><el-input :model-value="order.poNo" disabled /></el-form-item>
          <el-form-item label="供应商"><el-input :model-value="supplierDisplay" disabled /></el-form-item>
          <el-form-item label="到货日期" required><el-date-picker v-model="arriveForm.receiptDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="入库仓库" required>
            <el-select v-model="arriveForm.warehouseId" filterable placeholder="请选择入库仓库" style="width:100%">
              <el-option v-for="wh in warehouseOptions" :key="wh.id" :label="[wh.whCode, wh.whName].filter(Boolean).join(' · ')" :value="wh.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="验收人">
            <el-select v-model="arriveForm.inspectorId" clearable filterable placeholder="默认当前登录人" style="width:100%">
              <el-option v-for="s in staffOptions" :key="s.id" :label="s.staffName + (s.staffCode ? '（' + s.staffCode + '）' : '')" :value="s.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="备注"><el-input v-model="arriveForm.remark" placeholder="选填" /></el-form-item>
        </div>
      </el-form>
      <el-table :data="arriveRows" border stripe empty-text="没有可到货的采购明细">
        <el-table-column label="物料" min-width="165">
          <template #default="{row}">{{ row.materialCode || materialCodeOf(row.materialId) }} {{ row.materialName || materialNameOf(row.materialId) }}</template>
        </el-table-column>
        <el-table-column prop="spec" label="规格" width="85" />
        <el-table-column prop="unit" label="单位" width="60" />
        <el-table-column prop="qty" label="采购数" width="80" />
        <el-table-column prop="qtyReceived" label="已到货" width="80" />
        <el-table-column label="剩余可到货" width="95"><template #default="{row}">{{ remainingOf(row) }}</template></el-table-column>
        <el-table-column label="本次到货" width="135">
          <template #default="{row}">
            <el-input-number v-model="row.arriveQty" :min="0" :max="remainingOf(row)" :precision="2" :disabled="remainingOf(row) <= 0" style="width:100%" @change="onArriveQtyChange(row)" />
          </template>
        </el-table-column>
        <el-table-column label="合格数" width="135">
          <template #default="{row}">
            <el-input-number v-model="row.qtyPass" :min="0" :max="Number(row.arriveQty || 0)" :precision="2" :disabled="Number(row.arriveQty || 0) <= 0" style="width:100%" @change="onPassChange(row)" />
          </template>
        </el-table-column>
        <el-table-column label="不合格数" width="90"><template #default="{row}"><span :class="{ 'reject-num': rejectOf(row) > 0 }">{{ rejectOf(row) }}</span></template></el-table-column>
        <el-table-column label="单价" width="115"><template #default="{row}"><el-input-number v-model="row.price" :min="0" :precision="4" style="width:100%" /></template></el-table-column>
        <el-table-column label="批次" width="125"><template #default="{row}"><el-input v-model="row.batchNo" placeholder="批次/缸号" /></template></el-table-column>
      </el-table>
      <div class="arrive-summary">
        本次到货合计 <b>{{ arriveTotals.qty }}</b>，其中合格 <b>{{ arriveTotals.pass }}</b>，不合格 <b :class="{ 'reject-num': arriveTotals.reject > 0 }">{{ arriveTotals.reject }}</b>
        <span class="picker-tip">　进入数量后自动带出合格数，可手工修改合格数，不合格数自动计算。</span>
      </div>
      <template #footer>
        <el-button @click="arriveDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitArrival">确认到货</el-button>
      </template>
    </el-dialog>

    <!-- 提交评审（流程 A：指定评审人） -->
    <el-dialog v-model="reviewSubmitDialog" title="提交评审" width="480px" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="评审人" required>
          <el-select v-model="reviewSubmitForm.reviewerId" filterable placeholder="请选择评审人" style="width:100%">
            <el-option v-for="s in reviewerOptions" :key="s.id" :label="s.staffName + (s.staffCode ? '（' + s.staffCode + '）' : '')" :value="s.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <p class="dialog-tip">提交后由指定评审人审核：通过 → 采购中(20)；不通过 → 待重新评审(15) 并填写原因，可修改后再次评审或关闭。</p>
      <template #footer>
        <el-button @click="reviewSubmitDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitReviewConfirm">提交评审</el-button>
      </template>
    </el-dialog>

    <!-- 评审不通过（必填原因） -->
    <el-dialog v-model="reviewRejectDialog" title="评审不通过" width="500px" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="未通过原因（必填）" required>
          <el-input v-model="reviewRejectForm.reason" type="textarea" :rows="4" maxlength="255" show-word-limit placeholder="请写明不通过原因，便于采购员修改后重新提交评审" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewRejectDialog = false">取消</el-button>
        <el-button type="danger" :loading="saving" @click="submitReviewReject">确认不通过</el-button>
      </template>
    </el-dialog>

    <!-- 到货单详情（到货单信息 / 到货明细 / 入库流水） -->
    <ReceiptDetailDialog v-model="receiptDetailVisible" :receipt-id="receiptDetailId" @confirmed="loadAll" />

    <el-dialog v-model="itemDialog" :title="itemEditingId?'编辑采购明细':'新增采购明细'" width="760px" destroy-on-close>
      <el-form :model="itemForm" label-position="left" label-width="100px">
        <div class="grid2">
          <el-form-item label="物料">
            <div class="picker-field">
              <el-input :model-value="materialDisplay" disabled placeholder="请选择启用材料" />
              <el-button @click="openLookup('material')">选择</el-button>
            </div>
          </el-form-item>
          <el-form-item label="材料编码"><el-input v-model="itemForm.materialCode" disabled /></el-form-item>
          <el-form-item label="材料名称"><el-input v-model="itemForm.materialName" disabled /></el-form-item>
          <el-form-item label="规格"><el-input v-model="itemForm.spec" disabled /></el-form-item>
          <el-form-item label="颜色"><el-input v-model="itemForm.color" disabled /></el-form-item>
          <el-form-item label="单位"><el-input v-model="itemForm.unit" disabled /></el-form-item>
          <el-form-item label="部位"><el-input v-model="itemForm.part" placeholder="整件/前片/后片/领/袖/口袋" /></el-form-item>
          <el-form-item label="数量" required><el-input-number v-model="itemForm.qty" :min="0.01" :precision="2" :controls="false" placeholder="请输入数量" style="width:100%" @change="syncItemAmount" /></el-form-item>
          <el-form-item label="单价"><el-input-number v-model="itemForm.price" :min="0" :precision="4" :controls="false" placeholder="请输入单价" style="width:100%" @change="syncItemAmount" /></el-form-item>
          <el-form-item label="金额"><el-input-number v-model="itemForm.amount" :min="0" :precision="2" :controls="false" disabled style="width:100%"/></el-form-item>
          <el-form-item label="行税率(%)">
            <el-input :model-value="percent(order.taxRate)" disabled />
          </el-form-item>
          <el-form-item label="行交期"><el-date-picker v-model="itemForm.arriveDate" type="date" value-format="YYYY-MM-DD" style="width:100%"/></el-form-item>
          <el-form-item label="已到货"><el-input-number v-model="itemForm.qtyReceived" :min="0" :precision="2" disabled style="width:100%"/></el-form-item>
          <el-form-item label="批次/缸号"><el-input v-model="itemForm.batchNo" disabled /></el-form-item>
          <el-form-item label="备注" class="wide"><el-input v-model="itemForm.remark" type="textarea" :rows="2"/></el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="itemDialog=false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveItem">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="planDialog" :title="planEditingId?'编辑付款计划':'新增付款计划'" width="720px" destroy-on-close>
      <el-form :model="planForm" label-position="left" label-width="110px">
        <div class="grid2">
          <el-form-item label="计划单号">
            <el-input v-model="planForm.planNo" disabled placeholder="由系统自动生成，无需填写" />
          </el-form-item>
          <el-form-item label="节点序号">
            <el-input-number v-model="planForm.seqNo" :min="1" style="width:100%"/>
          </el-form-item>
          <el-form-item label="节点类型">
            <el-select v-model="planForm.nodeType" style="width:100%">
              <el-option v-for="item in planNodeOptions" :key="item.value" :label="item.label" :value="item.value"/>
            </el-select>
          </el-form-item>
          <el-form-item label="计划日期">
            <el-date-picker v-model="planForm.planDate" type="date" value-format="YYYY-MM-DD" style="width:100%"/>
          </el-form-item>
          <el-form-item label="计划金额">
            <el-input-number v-model="planForm.planAmount" :min="0" :precision="2" style="width:100%"/>
          </el-form-item>
          <el-form-item label="备注" class="wide">
            <el-input v-model="planForm.remark" type="textarea" :rows="2"/>
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="planDialog=false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="savePlan">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import {computed, onMounted, reactive, ref} from 'vue'
import {useRoute, useRouter} from 'vue-router'
import {ElMessage, ElMessageBox} from 'element-plus'
import {loadLookupData, lookupDefinitions} from '../api/lookups'
import {dictOptions, enumOptions} from '../utils/options'
import {FIN_FLOW_STATUS, PERMISSION_ACTION, PURCHASE_ARRIVE_FINISH_MODE, PURCHASE_REVIEW_MODE, PURCHASE_STATUS, RECEIPT_STATUS} from '../constants/business'
import {getStoredUser, hasPermission} from '../utils/auth'
import LookupPickerDialog from '../components/LookupPickerDialog.vue'
import ReceiptDetailDialog from '../components/ReceiptDetailDialog.vue'
import {
  getPurchaseOrder,
  getPurchaseFinanceProgress,
  getEligiblePurchaseOrders,
  getPurchaseRelatedOrder,
  getEnabledSuppliers,
  getSupplier,
  updatePurchaseOrder,
  getPurchaseItems,
  createPurchaseItem,
  updatePurchaseItem,
  deletePurchaseItem,
  getPurchasePlans,
  createPurchasePlan,
  updatePurchasePlan,
  deletePurchasePlan,
  getPurchaseInvoices,
  submitPurchaseReview,
  selfApprovePurchase,
  reviewPurchaseOrder,
  withdrawPurchaseReview,
  closePurchaseOrder,
  finishPurchaseArrival,
  getPurchaseReceiptsByPo,
  createPurchaseArrival,
  confirmPurchaseReceipt
} from '../api/purchaseDetail'

const route = useRoute(), router = useRouter(), loading = ref(false), saving = ref(false), formRef = ref(null)
const order = reactive({}), items = ref([]), plans = ref([]), invoices = ref([]), financeProgress = ref(emptyFinanceProgress()), supplierOptions = ref([]),
    staffOptions = ref([]), deptOptions = ref([]), unitOptions = ref([]), materialOptions = ref([]), warehouseOptions = ref([])
const receipts = ref([])
const currentUser = ref(getStoredUser() || {})
const currentSupplier = ref(null)
const currentOrder = ref(null), orderLoading = ref(false), eligibleOrders = ref([])
const lookupDialog = ref(false), lookupType = ref(''), lookupPicked = ref(null)
const prodPlanOptions = ref([]), allOrders = ref([])
const itemDialog = ref(false), planDialog = ref(false), itemEditingId = ref(null), planEditingId = ref(null),
    itemForm = reactive({}), planForm = reactive({})
// 到货登记弹框、评审弹框、到货单详情弹框状态
const arriveDialog = ref(false)
const arriveForm = reactive({receiptDate: '', warehouseId: null, inspectorId: null, remark: ''})
const arriveRows = ref([])
const reviewSubmitDialog = ref(false), reviewRejectDialog = ref(false)
const reviewSubmitForm = reactive({reviewerId: null}), reviewRejectForm = reactive({reason: ''})
const receiptDetailVisible = ref(false), receiptDetailId = ref(null)

const purchaseTypeOptions = computed(() => dictOptions('PURCHASE_TYPE'))
const purchaseStatusOptions = computed(() => enumOptions('PURCHASE_STATUS'))
const receiptStatusOptions = computed(() => enumOptions('RECEIPT_STATUS'))
const planNodeOptions = computed(() => dictOptions('FIN_PLAN_NODE'))
const planStatusOptions = computed(() => enumOptions('FIN_PLAN_STATUS'))
const flowStatusOptions = computed(() => enumOptions('FIN_FLOW_STATUS'))
const invoiceTypeOptions = computed(() => dictOptions('INVOICE_TYPE'))
const invoiceStatusOptions = computed(() => enumOptions('FIN_INVOICE_STATUS'))
const purchaseSourceOptions = computed(() => enumOptions('PURCHASE_SOURCE_TYPE'))
// 税率下拉：常用增值税率，允许手工输入其他税率。
const taxRatePercentOptions = [0, 1, 3, 5, 6, 9, 13]
const purchaseTaxRatePercent = computed({
  get: () => Number(((order.taxRate ?? 0.13) * 100).toFixed(2)),
  set: value => {
    order.taxRate = Number(value || 0) / 100
    order.amountTax = Number((Number(order.amount || 0) * (1 + Number(order.taxRate || 0))).toFixed(2))
  }
})
const receivedProgress = computed(() => {
  const total = Number(order.qtyTotal || 0)
  const received = Number(order.qtyReceived || 0)
  return total > 0 ? (received / total * 100).toFixed(1) + '%' : '0.0%'
})
// 差异数量只在「确认到货完成」后展示：全部入库且数量对不上时才显示差额（只读，不落库）。
const arrivalFinished = computed(() => !!order.arriveFinishMode
  || (Number(order.qtyTotal || 0) > 0 && Number(order.qtyReceived || 0) >= Number(order.qtyTotal || 0)))
const diffQtyText = computed(() => {
  if (!arrivalFinished.value) return '—'
  const diff = Number((Number(order.qtyTotal || 0) - Number(order.qtyReceived || 0)).toFixed(2))
  return diff === 0 ? '已对齐' : String(diff)
})
const diffQtyTip = computed(() => {
  if (!arrivalFinished.value) return '到货完成后校验'
  return Number((Number(order.qtyTotal || 0) - Number(order.qtyReceived || 0)).toFixed(2)) === 0 ? '采购数 = 已到货' : '采购数 − 已到货'
})
const arriveFinishText = computed(() => {
  if (!order.arriveFinishMode) return '未完成'
  const text = Number(order.arriveFinishMode) === PURCHASE_ARRIVE_FINISH_MODE.MANUAL_CONFIRM ? '手动确认完成' : '足额自动完成'
  return order.arriveFinishTime ? `${text} · ${order.arriveFinishTime}` : text
})
const reviewModeText = computed(() => {
  if (Number(order.reviewMode) === PURCHASE_REVIEW_MODE.SELF_APPROVE) return '本人直接评审通过'
  if (Number(order.reviewMode) === PURCHASE_REVIEW_MODE.SUBMIT_REVIEW) return '提交评审人评审'
  return '—'
})
const reviewerDisplay = computed(() => staffTextOf(order.reviewerId))
// 流程按钮显示条件。
const isReviewStage = computed(() => [PURCHASE_STATUS.WAIT_AUDIT, PURCHASE_STATUS.RE_AUDIT].includes(Number(order.status)))
const isReviewerMe = computed(() => Number(order.status) === PURCHASE_STATUS.WAIT_AUDIT && order.reviewerId != null && Number(order.reviewerId) === Number(currentUser.value.id))
const isOwner = computed(() => Number(currentUser.value.id) === Number(order.buyerId) || Number(currentUser.value.id) === Number(order.createdBy))
const canSelfApprove = computed(() => isReviewStage.value && !order.reviewerId && isOwner.value && canApprovePurchase.value)
const canWithdraw = computed(() => Number(order.status) === PURCHASE_STATUS.WAIT_AUDIT && order.reviewerId != null && isOwner.value && canApprovePurchase.value)
const canArrive = computed(() => [PURCHASE_STATUS.AUDITED, PURCHASE_STATUS.PART_ARRIVED].includes(Number(order.status)) && !order.arriveFinishMode && canCreateReceipt.value)
const canFinishArrival = computed(() => Number(order.status) === PURCHASE_STATUS.PART_ARRIVED && !receipts.value.some(r => Number(r.status) === RECEIPT_STATUS.WAIT_CHECK) && canApprovePurchase.value)
const canClose = computed(() => [PURCHASE_STATUS.WAIT_AUDIT, PURCHASE_STATUS.RE_AUDIT, PURCHASE_STATUS.AUDITED].includes(Number(order.status)) && receipts.value.length === 0 && canApprovePurchase.value)
const canEditItems = computed(() => [PURCHASE_STATUS.WAIT_AUDIT, PURCHASE_STATUS.RE_AUDIT, PURCHASE_STATUS.AUDITED].includes(Number(order.status)))
const canSaveOrder = computed(() => ![PURCHASE_STATUS.STORED, PURCHASE_STATUS.CLOSED].includes(Number(order.status)) && canEditPurchase.value)
// 操作按钮权限：与后端接口权限口径对齐，避免按钮可点但保存/提交时 403。
const canEditPurchase = computed(() => hasPermission('/purchases', PERMISSION_ACTION.EDIT))
const canApprovePurchase = computed(() => hasPermission('/purchases', PERMISSION_ACTION.APPROVE))
const canCreateReceipt = computed(() => hasPermission('/purchases?tab=purchase-receipts', PERMISSION_ACTION.ADD))
const canConfirmReceipt = computed(() => hasPermission('/purchases?tab=purchase-receipts', PERMISSION_ACTION.APPROVE))
const canCreateItem = computed(() => canEditItems.value && hasPermission('/purchases', PERMISSION_ACTION.ADD))
const canUpdateItem = computed(() => canEditItems.value && canEditPurchase.value)
const canRemoveItem = computed(() => canEditItems.value && hasPermission('/purchases', PERMISSION_ACTION.DELETE))
// 付款计划由财务模块维护，权限跟随财务侧付款计划页签。
const canCreatePlan = computed(() => hasPermission('/finance?tab=finance-plans', PERMISSION_ACTION.ADD))
const canUpdatePlan = computed(() => hasPermission('/finance?tab=finance-plans', PERMISSION_ACTION.EDIT))
const canRemovePlan = computed(() => hasPermission('/finance?tab=finance-plans', PERMISSION_ACTION.DELETE))
const reviewerOptions = computed(() => staffOptions.value.filter(s => Number(s.id) !== Number(currentUser.value.id)))
const auditByText = computed(() => staffTextOf(order.auditBy))

const itemTaxRatePercent = computed({
  get: () => Number(((itemForm.taxRate ?? order.taxRate ?? 0.13) * 100).toFixed(2)),
  set: value => { itemForm.taxRate = Number(value || 0) / 100 }
})
const orderStatusOptions = computed(() => enumOptions('ORDER_STATUS'))
const orderReviewOptions = computed(() => enumOptions('ORDER_REVIEW'))
const supplierDisplay = computed(() => {
  const item = currentSupplier.value || supplierOptions.value.find(row => Number(row.id) === Number(order.supplierId))
  return item ? [item.supCode, item.supName].filter(Boolean).join(' ') : ''
})
const supplierContact = computed(() => currentSupplier.value?.contact || '')
const supplierPhone = computed(() => currentSupplier.value?.phone || '')
const supplierAddress = computed(() => currentSupplier.value?.address || '')
const orderDisplay = computed(() => {
  if (!currentOrder.value) return order.orderId ? '订单 #' + order.orderId : ''
  return [currentOrder.value.orderNo, orderCustomer(currentOrder.value)].filter(Boolean).join(' · ')
})
const deptDisplay = computed(() => {
  const dept = deptOptions.value.find(item => Number(item.id) === Number(order.deptId))
  return dept ? [dept.deptCode, dept.deptName].filter(Boolean).join(' ') : ''
})
const buyerDisplay = computed(() => staffTextOf(order.buyerId))
const planDisplay = computed(() => {
  const plan = prodPlanOptions.value.find(item => Number(item.id) === Number(order.prodPlanId))
  const orderNo = plan ? allOrders.value.find(item => Number(item.id) === Number(plan.orderId))?.orderNo : ''
  return plan ? [plan.prodPlanNo, orderNo].filter(Boolean).join(' · ') : ''
})
const enabledMaterials = computed(() => materialOptions.value.filter(item => Number(item.status ?? 1) === 1))
const materialDisplay = computed(() => {
  const material = materialOptions.value.find(item => Number(item.id) === Number(itemForm.materialId))
  return material ? [material.matCode, material.matName].filter(Boolean).join(' ') : ''
})
const lookupConfig = computed(() => {
  const common = (title, rows, columns, filters, selectedKey) => ({title, rows, columns, filters, selectedKey})
  if (lookupType.value === 'supplier') {
    return common('选择供应商', supplierOptions.value, [
      {prop:'supCode', label:'供应商编码', width:135}, {prop:'supName', label:'供应商名称', minWidth:180},
      {prop:'contact', label:'联系人', width:120}, {prop:'phone', label:'联系电话', width:145},
      {prop:'address', label:'地址', minWidth:200}
    ], [{prop:'supName', label:'供应商名称'}, {prop:'supCode', label:'供应商编码'}], order.supplierId)
  }
  if (lookupType.value === 'order') {
    return common('选择关联订单', eligibleOrders.value, [
      {prop:'orderNo', label:'订单编码', width:150}, {prop:'orderName', label:'订单名称（款号）', minWidth:170},
      {prop:'unitName', label:'客户名称', minWidth:160},
      {prop:'reviewResult', label:'评审', width:85, render: row => optionText(orderReviewOptions.value, row.reviewResult)},
      {prop:'status', label:'订单状态', width:110, render: row => optionText(orderStatusOptions.value, row.status)},
      {prop:'orderDate', label:'下单日期', width:110}
    ], [{prop:'unitName', label:'客户名称'}, {prop:'orderNo', label:'订单编码'}, {prop:'orderName', label:'订单名称（款号）'}], order.orderId)
  }
  if (lookupType.value === 'dept') {
    return common('选择归属部门', deptOptions.value, [
      {prop:'deptCode', label:'部门编码', width:140}, {prop:'deptName', label:'部门名称', minWidth:180}
    ], [{prop:'deptName', label:'部门名称'}, {prop:'deptCode', label:'部门编码'}], order.deptId)
  }
  if (lookupType.value === 'staff') {
    return common('选择采购员', staffOptions.value, [
      {prop:'staffCode', label:'工号', width:130}, {prop:'staffName', label:'姓名', width:130}, {prop:'phone', label:'电话', minWidth:150}
    ], [{prop:'staffName', label:'人员姓名'}, {prop:'staffCode', label:'工号'}], order.buyerId)
  }
  if (lookupType.value === 'material') {
    return common('选择物料', enabledMaterials.value, [
      {prop:'matCode', label:'材料编码', width:140}, {prop:'matName', label:'材料名称', minWidth:180},
      {prop:'spec', label:'规格', width:130}, {prop:'color', label:'颜色', width:100},
      {prop:'unit', label:'单位', width:70}, {prop:'stdPrice', label:'标准价', width:100},
      {prop:'taxRate', label:'税率', width:90}
    ], [{prop:'matName', label:'材料名称'}, {prop:'matCode', label:'材料编码'}, {prop:'spec', label:'规格'}], itemForm.materialId)
  }
  if (lookupType.value === 'plan') {
    const rows = prodPlanOptions.value.map(plan => ({
      ...plan,
      orderNoText: allOrders.value.find(item => Number(item.id) === Number(plan.orderId))?.orderNo || ''
    }))
    return common('选择关联生产计划', rows, [
      {prop:'prodPlanNo', label:'计划单号', width:160}, {prop:'orderNoText', label:'订单号', width:150},
      {prop:'prodQty', label:'计划数量', width:100}, {prop:'startDate', label:'开工日期', width:120},
      {prop:'endDate', label:'完工日期', width:120}
    ], [{prop:'prodPlanNo', label:'计划单号'}, {prop:'orderNoText', label:'订单号'}], order.prodPlanId)
  }
  return common('选择数据', [], [], [], null)
})
const staffTextOf = id => {
  const staff = staffOptions.value.find(item => Number(item.id) === Number(id))
  return staff ? [staff.staffCode, staff.staffName].filter(Boolean).join(' ') : ''
}
const staffNameOf = id => staffOptions.value.find(item => Number(item.id) === Number(id))?.staffName || '—'
const warehouseNameOf = id => {
  const wh = warehouseOptions.value.find(item => Number(item.id) === Number(id))
  return wh ? wh.whName || '—' : '—'
}
async function openLookup(type) {
  lookupType.value = type
  lookupPicked.value = null
  if (type === 'order') await loadEligibleOrders()
  lookupDialog.value = true
}
function confirmLookup(row) {
  if (!row) return
  if (lookupType.value === 'supplier') { order.supplierId = row.id; currentSupplier.value = row }
  if (lookupType.value === 'order') { order.orderId = row.id; currentOrder.value = row }
  if (lookupType.value === 'dept') order.deptId = row.id
  if (lookupType.value === 'staff') order.buyerId = row.id
  if (lookupType.value === 'plan') order.prodPlanId = row.id
  if (lookupType.value === 'material') applyMaterialToItem(row)
  lookupDialog.value = false
}
function applyMaterialToItem(material) {
  itemForm.materialId = material.id
  itemForm.materialCode = material.matCode || ''
  itemForm.materialName = material.matName || ''
  itemForm.spec = material.spec || ''
  itemForm.color = material.color || ''
  itemForm.unit = material.unit || '米'
  itemForm.price = Number(material.stdPrice || 0)
  itemForm.taxRate = Number(material.taxRate ?? order.taxRate ?? 0.13)
  syncItemAmount()
}
const rules = {
  poNo: [{required: true, message: '请输入采购单号', trigger: 'blur'}],
  supplierId: [{required: true, message: '请选择供应商', trigger: 'change'}],
  poDate: [{required: true, message: '请选择采购日期', trigger: 'change'}]
}
// 页面显示辅助函数：统一处理关联选项、枚举文本、金额格式和状态标签。
const optionLabel = (k, i) => lookupDefinitions[k].label(i),
    optionText = (options, value) => (Array.isArray(options) ? options : (options?.value || [])).find(item => Number(item.value) === Number(value))?.label || value,
    money = v => v == null ? '—' : '¥' + Number(v).toFixed(2),
    planStatusType = v => ({0: 'info', 1: 'warning', 2: 'success', 3: 'danger'}[v] || 'info'),
    flowStatusType = v => Number(v) === FIN_FLOW_STATUS.AUDITED ? 'success' : Number(v) === FIN_FLOW_STATUS.VOID ? 'info' : 'warning',
    statusTagType = v => ({10: 'info', 15: 'danger', 20: 'primary', 30: 'warning', 40: 'warning', 50: 'success', 90: 'info'}[Number(v)] || 'info'),
    receiptStatusType = v => ({10: 'warning', 20: 'warning', 30: 'success', 90: 'info'}[Number(v)] || 'info')
// 财务进度空数据默认值。
function emptyFinanceProgress() { return { claimFlows: [] } }
const materialCodeOf = id => materialOptions.value.find(i => Number(i.id) === Number(id))?.matCode || '—'
const materialNameOf = id => materialOptions.value.find(i => Number(i.id) === Number(id))?.matName || '—'
const percent = value => (Number(value || 0) * 100).toFixed(2) + '%'
// 单行剩余可到货数量 = 采购数量 − 已到货数量（不小于 0）。
const itemRemaining = row => Math.max(0, Number((Number(row.qty || 0) - Number(row.qtyReceived || 0)).toFixed(2)))
// 明细差异数量：确认到货完成后才显示，全部入库且数量不符时给出差额。
const itemDiffQty = row => Number((Number(row.qty || 0) - Number(row.qtyReceived || 0)).toFixed(2))
const itemDiffText = row => {
  if (!arrivalFinished.value) return '—'
  const diff = itemDiffQty(row)
  return diff === 0 ? '已对齐' : String(diff)
}
// 明细数量×单价自动计算行金额。
function syncItemAmount() {
  itemForm.amount = Number((Number(itemForm.qty || 0) * Number(itemForm.price || 0)).toFixed(2))
}
// 格式化供应商下拉选项显示文本。
const supplierLabel = id => {
  const x = supplierOptions.value.find(i => Number(i.id) === Number(id));
  return x ? optionLabel('suppliers', x) : ''
}

// 并行加载采购订单、明细、到货记录、付款计划、发票和关联基础数据。
async function loadAll() {
  loading.value = true;
  try {
    const id = route.params.id;
    // 主单据失败才中断；明细、付款计划、财务进度、发票等关联数据并行加载失败时降级展示，
    // 避免因单个跨模块接口无权限导致整页空白。
    const [orderRes, itemRes, planRes, progressRes, invoiceRes, supRes, staffRes, deptRes, unitRes, matRes, prodPlanRes, allOrderRes, warehouseRes] = await Promise.allSettled([
      getPurchaseOrder(id), getPurchaseItems(id), getPurchasePlans(id), getPurchaseFinanceProgress(id), getPurchaseInvoices(id),
      getEnabledSuppliers(), loadLookupData('staffs'), loadLookupData('depts'),
      loadLookupData('units'), loadLookupData('materials'), loadLookupData('prodPlans'), loadLookupData('orders'),
      loadLookupData('warehouses')
    ]);
    if (orderRes.status === 'rejected') throw orderRes.reason;
    const fulfilled = res => res.status === 'fulfilled' ? res.value : null;
    const o = orderRes.value, i = fulfilled(itemRes), p = fulfilled(planRes), fp = fulfilled(progressRes), v = fulfilled(invoiceRes), supResponse = fulfilled(supRes);
    if ([itemRes, planRes, progressRes, invoiceRes].some(res => res.status === 'rejected')) {
      ElMessage.warning('部分关联数据加载失败，已按可访问范围展示');
    }
    Object.keys(order).forEach(k => delete order[k]);
    Object.assign(order, o.data.data || {});
    items.value = i?.data?.data || [];
    plans.value = p?.data?.data || [];
    financeProgress.value = fp?.data?.data || emptyFinanceProgress();
    invoices.value = v?.data?.data || [];
    supplierOptions.value = supResponse?.data?.data || [];
    staffOptions.value = fulfilled(staffRes) || [];
    deptOptions.value = fulfilled(deptRes) || [];
    unitOptions.value = fulfilled(unitRes) || [];
    materialOptions.value = fulfilled(matRes) || [];
    prodPlanOptions.value = fulfilled(prodPlanRes) || [];
    allOrders.value = fulfilled(allOrderRes) || [];
    warehouseOptions.value = fulfilled(warehouseRes) || [];
    // 到货记录与订单基础信息并行加载，用于区块展示和按钮状态判断。
    try {
      const rr = await getPurchaseReceiptsByPo(id)
      receipts.value = rr.data?.data || []
    } catch { receipts.value = [] }

    const user = getStoredUser() || {};
    currentUser.value = user;
    if (!order.deptId) order.deptId = user.deptId ?? null;
    if (!order.buyerId) order.buyerId = user.id ?? null;

    currentSupplier.value = supplierOptions.value.find(item => Number(item.id) === Number(order.supplierId)) || null;
    if (order.supplierId && !currentSupplier.value) {
      try { currentSupplier.value = (await getSupplier(order.supplierId)).data?.data || null } catch {}
    }
    await loadEligibleOrders();
    currentOrder.value = eligibleOrders.value.find(item => Number(item.id) === Number(order.orderId)) || null;
    if (order.orderId && !currentOrder.value) {
      try {
        const response = await getPurchaseRelatedOrder(order.orderId)
        const found = response.data?.data
        if (found) {
          currentOrder.value = {
            ...found,
            unitCode: unitOptions.value.find(unit => Number(unit.id) === Number(found.unitId))?.unitCode || '',
            unitName: unitOptions.value.find(unit => Number(unit.id) === Number(found.unitId))?.unitName || ''
          }
        }
      } catch {}
    }
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e?.message || '加载采购详情失败')
  } finally {
    loading.value = false
  }
}

// 需求来源变化时清理不相关的关联单据。
function onSourceTypeChange(value) {
  if (value !== 1) { order.orderId = null; currentOrder.value = null }
  if (value !== 2) { order.prodPlanId = null }
}

// 关联订单弹框：评审可做且状态在生产中之前。
async function loadEligibleOrders() {
  orderLoading.value = true
  try {
    const response = await getEligiblePurchaseOrders()
    if (response.data?.code !== 0) throw new Error(response.data?.message || '查询可关联订单失败')
    eligibleOrders.value = response.data?.data || []
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e?.message || '查询可关联订单失败')
  } finally {
    orderLoading.value = false
  }
}
function orderCustomer(row) {
  return row?.unitName || unitOptions.value.find(unit => Number(unit.id) === Number(row?.unitId))?.unitName || '—'
}

// 校验并保存当前采购订单基础信息。
async function saveOrder() {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  saving.value = true;
  try {
    await updatePurchaseOrder(order.id, order);
    ElMessage.success('采购订单已保存');
    await loadAll()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

// ===== 评审流程 =====
function openReviewSubmit() {
  reviewSubmitForm.reviewerId = null
  reviewSubmitDialog.value = true
}
async function submitReviewConfirm() {
  if (!reviewSubmitForm.reviewerId) return ElMessage.warning('请选择评审人')
  saving.value = true
  try {
    const r = await submitPurchaseReview(order.id, reviewSubmitForm.reviewerId)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '提交评审失败')
    ElMessage.success('已提交评审，等待评审人审核')
    reviewSubmitDialog.value = false
    await loadAll()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '提交评审失败')
  } finally { saving.value = false }
}
async function selfApprove() {
  try { await ElMessageBox.confirm('确认本人直接评审通过？通过后采购单进入采购中(20)，将再也不能指定评审人。', '本人评审通过', {type: 'warning'}) } catch { return }
  saving.value = true
  try {
    const r = await selfApprovePurchase(order.id)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '评审通过失败')
    ElMessage.success('评审通过，已进入采购中')
    await loadAll()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '评审通过失败')
  } finally { saving.value = false }
}
async function reviewPass() {
  try { await ElMessageBox.confirm('确认评审通过？通过后采购单进入采购中(20)，可开始登记到货。', '评审通过', {type: 'warning'}) } catch { return }
  saving.value = true
  try {
    const r = await reviewPurchaseOrder(order.id, {result: 1})
    if (r.data?.code !== 0) throw new Error(r.data?.message || '评审失败')
    ElMessage.success('评审通过，已进入采购中')
    await loadAll()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '评审失败')
  } finally { saving.value = false }
}
function openReviewReject() {
  reviewRejectForm.reason = ''
  reviewRejectDialog.value = true
}
async function submitReviewReject() {
  const reason = (reviewRejectForm.reason || '').trim()
  if (!reason) return ElMessage.warning('评审不通过必须填写原因')
  saving.value = true
  try {
    const r = await reviewPurchaseOrder(order.id, {result: 2, reason})
    if (r.data?.code !== 0) throw new Error(r.data?.message || '评审失败')
    ElMessage.success('评审不通过，已退回待重新评审(15)')
    reviewRejectDialog.value = false
    await loadAll()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '评审失败')
  } finally { saving.value = false }
}
async function withdrawReview() {
  try { await ElMessageBox.confirm('确认撤回评审？撤回后清空指定评审人，可重新提交评审或本人直接通过。', '撤回评审', {type: 'warning'}) } catch { return }
  saving.value = true
  try {
    const r = await withdrawPurchaseReview(order.id)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '撤回失败')
    ElMessage.success('已撤回评审')
    await loadAll()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '撤回失败')
  } finally { saving.value = false }
}
async function closeOrder() {
  try { await ElMessageBox.confirm('确认关闭该采购单？关闭后状态为已关闭(90)，不可恢复。', '关闭采购单', {type: 'warning'}) } catch { return }
  saving.value = true
  try {
    const r = await closePurchaseOrder(order.id)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '关闭失败')
    ElMessage.success('采购单已关闭')
    await loadAll()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '关闭失败')
  } finally { saving.value = false }
}

// ===== 到货登记 =====
const remainingOf = row => itemRemaining(row)
const rejectOf = row => Math.max(0, Number((Number(row.arriveQty || 0) - Number(row.qtyPass || 0)).toFixed(2)))
// 本次到货变化时，合格数默认等于本次到货（不合格=0），可再手工调整。
function onArriveQtyChange(row) {
  const qty = Number(row.arriveQty || 0)
  if (qty < 0) row.arriveQty = 0
  if (qty > remainingOf(row)) row.arriveQty = remainingOf(row)
  row.qtyPass = Number(row.arriveQty || 0)
}
function onPassChange(row) {
  const qty = Number(row.arriveQty || 0)
  if (Number(row.qtyPass || 0) > qty) row.qtyPass = qty
  if (Number(row.qtyPass || 0) < 0) row.qtyPass = 0
}
const arriveTotals = computed(() => arriveRows.value.reduce((acc, row) => {
  acc.qty += Number(row.arriveQty || 0)
  acc.pass += Number(row.qtyPass || 0)
  acc.reject += rejectOf(row)
  return acc
}, {qty: 0, pass: 0, reject: 0}))

function openArrive() {
  const today = new Date().toLocaleDateString('sv-SE')
  const defaultWh = warehouseOptions.value.find(wh => Number(wh.isDefault) === 1) || warehouseOptions.value[0] || null
  Object.assign(arriveForm, {
    receiptDate: today,
    warehouseId: defaultWh ? defaultWh.id : null,
    inspectorId: currentUser.value.id ?? null,
    remark: ''
  })
  arriveRows.value = items.value.map(item => ({
    ...item,
    arriveQty: 0,
    qtyPass: 0,
    price: Number(item.price || 0),
    batchNo: ''
  }))
  if (!arriveRows.value.some(row => remainingOf(row) > 0)) {
    return ElMessage.warning('所有采购明细均已到货足额，无需再登记到货')
  }
  arriveDialog.value = true
}

async function submitArrival() {
  const picked = arriveRows.value.filter(row => Number(row.arriveQty || 0) > 0)
  if (!picked.length) return ElMessage.warning('请至少填写一行本次到货数量')
  if (!arriveForm.receiptDate) return ElMessage.warning('请选择到货日期')
  if (!arriveForm.warehouseId) return ElMessage.warning('请选择入库仓库')
  for (const row of picked) {
    const name = row.materialName || materialNameOf(row.materialId)
    if (Number(row.arriveQty) > remainingOf(row)) return ElMessage.warning(`【${name}】本次到货不能超过剩余可到货数量 ${remainingOf(row)}`)
    const pass = Number(row.qtyPass || 0)
    if (pass < 0 || pass > Number(row.arriveQty)) return ElMessage.warning(`【${name}】合格数必须在 0 ~ 本次到货数之间`)
  }
  saving.value = true
  try {
    const body = {
      poId: order.id,
      warehouseId: arriveForm.warehouseId,
      receiptDate: arriveForm.receiptDate,
      inspectorId: arriveForm.inspectorId,
      remark: arriveForm.remark,
      items: picked.map(row => ({
        poItemId: row.id,
        qty: row.arriveQty,
        qtyPass: Number(row.qtyPass || 0),
        qtyReject: rejectOf(row),
        price: row.price,
        batchNo: row.batchNo
      }))
    }
    const r = await createPurchaseArrival(body)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '到货登记失败')
    ElMessage.success('到货登记成功，已生成到货记录和待入库确认单')
    arriveDialog.value = false
    await loadAll()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '到货登记失败')
  } finally { saving.value = false }
}

// 手动确认到货完成：仅在部分到货且无待入库确认的到货单时可用。
async function finishArrival() {
  try { await ElMessageBox.confirm('确认到货完成？确认后采购单将结束到货（差异数量视为不再到货）并进入已入库(50)，后续不能再登记到货。', '确认到货完成', {type: 'warning'}) } catch { return }
  saving.value = true
  try {
    const r = await finishPurchaseArrival(order.id)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '确认到货完成失败')
    ElMessage.success('已确认到货完成')
    await loadAll()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '确认到货完成失败')
  } finally { saving.value = false }
}

// ===== 到货记录 =====
function openReceiptDetail(row) {
  receiptDetailId.value = row.id
  receiptDetailVisible.value = true
}
async function confirmReceiptRow(row) {
  try { await ElMessageBox.confirm(`确认到货单 ${row.receiptNo} 入库？将记账库存流水并生成财务应付。`, '确认入库', {type: 'warning'}) } catch { return }
  saving.value = true
  try {
    const r = await confirmPurchaseReceipt(row.id)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '确认入库失败')
    ElMessage.success('采购入库成功，库存与应付已生成')
    await loadAll()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '确认入库失败')
  } finally { saving.value = false }
}

// 打开新增订单明细对话框并初始化空白表单。
function openItemCreate() {
  itemEditingId.value = null;
  Object.keys(itemForm).forEach(k => delete itemForm[k]);
  Object.assign(itemForm, {
    poId: order.id,
    deptId: order.deptId,
    materialId: null, materialCode: '', materialName: '', spec: '', color: '',
    // 数量、单价不预置默认值，避免误提交 0.01 等占位数据。
    part: '整件', unit: '米', qty: null, price: null, amount: 0, taxRate: order.taxRate ?? 0.13,
    qtyReceived: 0, arriveDate: '', batchNo: '', remark: ''
  });
  itemDialog.value = true
}

// 打开明细编辑对话框并回填当前行数据；行税率始终跟随采购主单税率。
function openItemEdit(row) {
  itemEditingId.value = row.id;
  Object.keys(itemForm).forEach(k => delete itemForm[k]);
  Object.assign(itemForm, { batchNo: '', ...row, taxRate: order.taxRate ?? 0.13 });
  itemDialog.value = true
}

// 新增或修改采购明细并刷新明细列表。
async function saveItem() {
  if (!itemForm.materialId) return ElMessage.warning('请选择物料')
  if (Number(itemForm.qty || 0) <= 0) return ElMessage.warning('采购数量必须大于0')
  if (Number(itemForm.qty || 0) < Number(itemForm.qtyReceived || 0)) return ElMessage.warning('采购数量不能小于已到货数量')
  // 保存时行税率统一取采购主单税率。
  itemForm.taxRate = order.taxRate ?? 0.13
  syncItemAmount()
  saving.value = true;
  try {
    if (itemEditingId.value) await updatePurchaseItem(itemEditingId.value, itemForm); else await createPurchaseItem(itemForm);
    ElMessage.success('采购明细已保存');
    itemDialog.value = false;
    await loadAll()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

// 确认后删除已保存明细并重新加载列表。
async function removeItem(row) {
  try {
    await ElMessageBox.confirm('确认删除该采购明细吗？', '删除确认', {type: 'warning'});
    await deletePurchaseItem(row.id);
    await loadAll()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') ElMessage.error(e?.response?.data?.message || '删除失败')
  }
}

// 打开新增收款计划对话框并初始化空白表单。
function openPlanCreate() {
  planEditingId.value = null;
  Object.keys(planForm).forEach(k => delete planForm[k]);
  Object.assign(planForm, {
    planNo: '',
    deptId: order.deptId,
    direction: 2,
    sourceType: 2,
    sourceId: order.id,
    sourceNo: order.poNo,
    partnerType: 2,
    partnerId: order.supplierId,
    partnerName: supplierLabel(order.supplierId),
    seqNo: plans.value.length + 1,
    nodeType: 1,
    ratio: null,
    planDate: '',
    planAmount: 0,
    remark: ''
  });
  planDialog.value = true
}

// 打开编辑收付款计划对话框并回填当前行。
function openPlanEdit(row) {
  planEditingId.value = row.id;
  Object.keys(planForm).forEach(k => delete planForm[k]);
  Object.assign(planForm, row);
  planDialog.value = true
}

// 新增或修改付款计划并刷新计划列表。
async function savePlan() {
  saving.value = true;
  try {
    if (planEditingId.value) await updatePurchasePlan(planEditingId.value, planForm); else await createPurchasePlan(planForm);
    ElMessage.success('付款计划已保存');
    planDialog.value = false;
    const r = await getPurchasePlans(order.id);
    plans.value = r.data.data || []
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

// 确认后删除已保存收付款计划并重新加载列表。
async function removePlan(row) {
  try {
    await ElMessageBox.confirm('确认删除该付款计划吗？', '删除确认', {type: 'warning'});
    await deletePurchasePlan(row.id);
    const r = await getPurchasePlans(order.id);
    plans.value = r.data.data || []
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') ElMessage.error(e?.response?.data?.message || '删除失败')
  }
}

onMounted(async () => {
  await loadAll()
  // 从采购订单列表点击「到货」跳转而来时，自动打开到货弹框。
  if (route.query.action === 'arrive' && canArrive.value) openArrive()
})
</script>

<style scoped>
.page-breadcrumb {
  margin: 0 0 7px;
  color: #2b6cb0;
  font-size: 12px
}

.page-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: flex-end
}

.detail-section {
  margin-bottom: 14px
}

.detail-title {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid #edf0f4
}

.detail-title > span {
  width: 32px;
  height: 32px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: #eaf2fb;
  color: #2b6cb0;
  font-size: 11px;
  font-weight: 700
}

.detail-title strong {
  display: block;
  color: #1f3a5f;
  font-size: 15px
}

.detail-title small {
  display: block;
  margin-top: 3px;
  color: #98a2b3;
  font-size: 11px
}

.detail-title.compact {
  margin: 0;
  padding: 0;
  border: 0
}

.section-heading {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px
}

.grid3 {
  display: grid;
  grid-template-columns:repeat(3, minmax(0, 1fr));
  gap: 0 18px
}

.grid2 {
  display: grid;
  grid-template-columns:repeat(2, minmax(0, 1fr));
  gap: 0 18px;
  max-height: 60vh;
  overflow-y: auto
}

.wide {
  grid-column: 1/-1
}

.grid3 :deep(.el-form-item__label), .grid2 :deep(.el-form-item__label) {
  justify-content: flex-start
}

.picker-field { display:flex; gap:8px; width:100% }
.picker-field .el-input { flex:1 }
.picker-toolbar { display:flex; align-items:center; gap:10px; flex-wrap:wrap; margin-bottom:12px }
.picker-tip { color:#909399; font-size:12px }

.arrive-head {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 0 16px
}

.arrive-summary {
  margin-top: 12px;
  padding: 10px 14px;
  background: #f5f8fc;
  border-radius: 6px;
  color: #1f3a5f;
  font-size: 13px
}

.dialog-tip {
  margin: 4px 0 0;
  color: #909399;
  font-size: 12px;
  line-height: 1.6
}

.diff-num, .reject-num { color: #f56c6c; font-weight: 600 }

@media (max-width: 1050px) {
  .grid3, .arrive-head {
    grid-template-columns:repeat(2, minmax(0, 1fr))
  }
}

@media (max-width: 680px) {
  .grid3, .grid2, .arrive-head {
    grid-template-columns:1fr
  }
}
</style>