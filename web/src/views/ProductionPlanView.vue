<template>
  <section class="production-plan-page">
    <div class="page-heading">
      <div>
        <p class="order-breadcrumb">生产管理 / 生产计划</p>
        <h1 class="page-title">生产计划</h1>
      </div>
      <el-button v-if="canAddPlan" type="primary" @click="openCreate">新增生产计划</el-button>
    </div>

    <section class="content-panel filter-panel plan-filter-panel">
      <div class="filter-grid">
        <div class="filter-item">
          <span class="filter-label">计划单号</span>
          <el-input v-model="filters.keyword" clearable placeholder="生产计划单号" @keyup.enter="search" />
        </div>
        <div class="filter-item">
          <span class="filter-label">生产工序</span>
          <el-select v-model="filters.stage" clearable placeholder="请选择">
            <el-option v-for="item in processStageOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </div>
        <div class="filter-item">
          <span class="filter-label">订单号</span>
          <el-input v-model="filters.orderNo" clearable placeholder="订单号模糊查询" @keyup.enter="search" />
        </div>
        <div class="filter-item">
          <span class="filter-label">客户</span>
          <el-input :model-value="filters.unitName" readonly clearable placeholder="请选择客户"
                    @clear="clearCustomer" @click="onCustomerInputClick">
            <template #append><el-button @click.stop="openCustomerPicker">选择</el-button></template>
          </el-input>
        </div>
        <div class="filter-item">
          <span class="filter-label">归属部门</span>
          <el-select v-model="filters.deptId" clearable filterable placeholder="请选择归属部门">
            <el-option v-for="item in productionDeptOptions" :key="item.id" :label="item.deptName" :value="item.id" />
          </el-select>
        </div>
        <div class="filter-item">
          <span class="filter-label">季度</span>
          <el-select v-model="filters.quarter" clearable placeholder="请选择季度">
            <el-option v-for="item in quarterOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </div>
        <div class="filter-item">
          <span class="filter-label">计划开工</span>
          <el-date-picker v-model="filters.startDateRange" type="daterange" value-format="YYYY-MM-DD"
                          start-placeholder="开始" end-placeholder="结束" />
        </div>
        <div class="filter-item">
          <span class="filter-label">计划完工</span>
          <el-date-picker v-model="filters.endDateRange" type="daterange" value-format="YYYY-MM-DD"
                          start-placeholder="开始" end-placeholder="结束" />
        </div>
        <div class="filter-item">
          <span class="filter-label">状态</span>
          <el-select v-model="filters.status" clearable placeholder="请选择状态">
            <el-option v-for="item in planStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </div>
        <div class="filter-item">
          <span class="filter-label">下发人</span>
          <el-select v-model="filters.releaseBy" clearable filterable placeholder="请选择下发人">
            <el-option v-for="item in staffOptions" :key="item.id"
                       :label="item.staffName + (item.staffCode ? '（' + item.staffCode + '）' : '')" :value="item.id" />
          </el-select>
        </div>
        <div class="filter-item">
          <span class="filter-label">下发时间</span>
          <el-date-picker v-model="filters.releaseTimeRange" type="daterange" value-format="YYYY-MM-DD"
                          start-placeholder="开始" end-placeholder="结束" />
        </div>
        <div class="filter-actions-cell">
          <el-button type="primary" plain @click="search">查询</el-button>
          <el-button @click="resetFilters">重置</el-button>
        </div>
      </div>
    </section>

    <section class="content-panel table-panel">
      <el-table v-loading="loading" :data="rows" border stripe row-key="id" show-summary :summary-method="planSummary">
        <el-table-column prop="prodPlanNo" label="生产计划单号" width="165" />
        <el-table-column label="订单号" width="150"><template #default="{ row }">{{ orderNoMap[row.orderId] || row.orderId || '—' }}</template></el-table-column>
        <el-table-column label="计划状态" width="110"><template #default="{ row }"><StatusTag flow="PLAN" :value="row.status" /></template></el-table-column>
        <el-table-column label="客户" min-width="160"><template #default="{ row }">{{ customerName(row.orderId) }}</template></el-table-column>
        <el-table-column label="归属部门" width="135"><template #default="{ row }">{{ deptName(row.deptId) }}</template></el-table-column>
        <el-table-column label="季度" width="90"><template #default="{ row }">{{ row.quarter ? optionText(quarterOptions, row.quarter) : '—' }}</template></el-table-column>
        <el-table-column prop="prodQty" label="生产数量" width="100" align="right" />
        <el-table-column label="已生产数量" width="110" align="right">
          <template #default="{ row }">{{ numText(productionDoneQty(row)) }}</template>
        </el-table-column>
        <el-table-column label="生产工序" width="105">
          <template #default="{ row }">
            <el-tag v-if="row.prodProcess" type="info">{{ optionText(processStageOptions, row.prodProcess) }}</el-tag>
            <span v-else style="color:#f56c6c">未指定</span>
          </template>
        </el-table-column>
        <el-table-column label="生产进度" width="300">
          <template #default="{ row }">
            <div v-if="progressMap[row.id]" :class="['plan-progress', planProgressTone(row)]">
              <el-progress :percentage="planProgressRate(row)" :stroke-width="12" />
            </div>
            <span v-else style="color: #94a3b8">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="startDate" label="计划开工" width="115" />
        <el-table-column prop="endDate" label="计划完工" width="115" />
        <el-table-column label="计划人" width="125"><template #default="{ row }">{{ staffName(row.plannerId) }}</template></el-table-column>
        <el-table-column label="下达时间" width="165"><template #default="{ row }">{{ row.releaseTime || '—' }}</template></el-table-column>
        <el-table-column label="操作" fixed="right" width="390" align="center">
          <template #default="{ row }">
            <!-- 显示条件由 config/flowRules.js 的 PLAN 规则决定 -->
            <el-button
              v-for="action in rowActions(row)"
              :key="action.key"
              link
              :type="action.btn"
              :disabled="action.disabled"
              @click="handlers[action.key]?.(row)"
            >{{ action.text }}</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="current" v-model:page-size="size" class="pager" background layout="total, sizes, prev, pager, next, jumper" :page-sizes="[10,20,50,100]" :total="total" @current-change="load" @size-change="search" />
    </section>

    <!-- 新增 / 编辑生产计划：计划、工序、领料单在同一弹框内完成 -->
    <el-dialog v-model="planVisible" :title="editingId ? '编辑生产计划' : '新增生产计划'" width="1180px" destroy-on-close>
      <el-form :model="form" label-position="left" label-width="110px">
        <div class="plan-form-grid">
          <el-form-item label="生产计划号"><el-input v-model="form.prodPlanNo" disabled :placeholder="editingId ? '' : '由系统自动生成，无需填写'" /></el-form-item>
          <el-form-item label="订单" required>
            <el-input :model-value="selectedOrderLabel" readonly placeholder="请从弹框选择订单">
              <template #append><el-button :disabled="!!editingId" @click="openOrderPicker">选择订单</el-button></template>
            </el-input>
          </el-form-item>
          <el-form-item v-if="!editingId" label="订单款式" class="plan-wide">
            <el-select v-model="selectedOrderItemIds" multiple filterable clearable
                       placeholder="不选默认全部款式" style="width:100%" @change="onOrderItemSelectionChange">
              <el-option v-for="item in orderItemOptions" :key="item.id" :label="orderItemLabel(item)" :value="item.id" />
            </el-select>
            <div class="plan-process-tip">{{ orderItemSelectionHint }}</div>
          </el-form-item>
          <el-form-item label="生产工序" required>
            <el-select v-model="form.prodProcess" placeholder="该计划执行的工序" style="width:100%" @change="onProcessStageChange">
              <el-option v-for="item in processStageOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="季度">
            <el-select v-model="form.quarter" clearable placeholder="请选择季度" style="width:100%">
              <el-option v-for="item in quarterOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="归属部门"><div class="dept-picker"><el-input :model-value="deptDisplay" readonly placeholder="请选择生产组/部门" /><el-button @click="deptDialog=true">选择</el-button></div></el-form-item>
          <el-form-item label="计划人"><el-input :model-value="plannerLabel" disabled :placeholder="form.deptId ? '该部门未设置负责人' : '选归属部门后自动带出'" /></el-form-item>
          <el-form-item label="生产数量" required><el-input v-model="form.prodQty" inputmode="numeric" @input="onIntegerInput('prodQty')" @blur="normalizeNumber('prodQty')" /></el-form-item>
          <el-form-item label="计划状态"><el-select v-model="form.status" disabled style="width:100%"><el-option v-for="item in planStatusOptions" :key="item.value" :label="item.label" :value="item.value" /></el-select></el-form-item>
          <el-form-item label="计划开工" required><el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="计划完工" required><el-date-picker v-model="form.endDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="备注" class="plan-wide"><el-input v-model="form.remark" type="textarea" :rows="2" maxlength="200" show-word-limit /></el-form-item>
        </div>
      </el-form>

      <el-tabs v-model="planDetailTab" class="plan-detail-tabs">
        <el-tab-pane :label="'工序清单 (' + processRows.length + ')'" name="processes">
          <div class="plan-process-head">
            <span>计划工序（报工只能选这些工序，可修改）</span>
            <div>
              <el-button v-if="!editingId" size="small" :loading="draftLoading" :disabled="!form.orderId" @click="rebuildDraftRows">按款式重新生成</el-button>
            </div>
          </div>
          <el-table :data="processRows" size="small" border max-height="330px" empty-text="暂无工序：选择订单款式和生产工序后自动生成，也可手动添加">
            <el-table-column label="#" type="index" width="46" />
            <el-table-column label="款式" min-width="120">
              <template #default="{ row }"><span>{{ processStyleLabel(row) }}</span></template>
            </el-table-column>
            <el-table-column label="工序名称" min-width="190">
              <template #default="{ row }"><span>{{ row.processName || '—' }}</span></template>
            </el-table-column>
            <el-table-column label="工序说明" min-width="210"><template #default="{ row }"><span class="process-desc">{{ row.processDesc || '—' }}</span></template></el-table-column>
            <el-table-column label="计划件数" width="140">
              <template #default="{ row }"><span>{{ numText(row.qtyPlan) }}</span></template>
            </el-table-column>
            <el-table-column label="单价（元/件）" width="150">
              <template #default="{ row }"><span>{{ money(row.price) }}</span></template>
            </el-table-column>
            <el-table-column label="已报件数" width="100" align="right">
              <template #default="{ row }">{{ numText(row.qtyDone) }}</template>
            </el-table-column>
          </el-table>
          <div v-if="!editingId" class="plan-process-tip">按所选订单明细中已维护的款式工序生成；切换订单款式或生产工序会重新生成，生成后可直接修改。</div>
        </el-tab-pane>

        <el-tab-pane :label="'领料单 (' + planMaterialRows.length + ')'" name="materials">
          <div class="plan-process-head">
            <span>领料单（随计划一起保存，可修改）</span>
          </div>
          <el-input v-model="planMaterialRemark" maxlength="200" show-word-limit placeholder="领料单备注" style="margin-bottom:10px" />
          <el-table :data="planMaterialRows" size="small" border max-height="360px" empty-text="暂无领料明细：选择订单款式后按款式用料自动生成，也可手动添加">
            <el-table-column label="主/辅" width="105">
              <template #default="{ row }">
                <el-select v-model="row.itemType" style="width:100%">
                  <el-option v-for="t in reqTypeOptions" :key="t.value" :label="t.label" :value="t.value" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="款式" width="120">
              <template #default="{ row }"><el-input v-model="row.styleCode" placeholder="款式" /></template>
            </el-table-column>
            <el-table-column label="工序类型" width="105"><template #default="{ row }"><el-tag type="info" effect="plain">{{ optionText(processStageOptions, row.processStage) }}</el-tag></template></el-table-column>
            <el-table-column label="物料" min-width="235">
              <template #default="{ row }">
                <el-select v-model="row.materialId" filterable placeholder="选择物料" style="width:100%" @change="onPlanMaterialChange(row)">
                  <el-option v-for="m in materialOptions" :key="m.id" :label="[m.matCode, m.matName].filter(Boolean).join(' ')" :value="m.id" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="部位" width="95"><template #default="{ row }"><el-input v-model="row.part" /></template></el-table-column>
            <el-table-column label="颜色" width="105"><template #default="{ row }"><el-input v-model="row.color" /></template></el-table-column>
            <el-table-column label="单位" width="78"><template #default="{ row }"><el-input v-model="row.unit" /></template></el-table-column>
            <el-table-column label="申请数量" width="120">
              <template #default="{ row }"><el-input-number v-model="row.qtyReq" :min="0" :precision="2" controls-position="right" style="width:100%" /></template>
            </el-table-column>
            <el-table-column label="单价" width="115">
              <template #default="{ row }"><el-input-number v-model="row.price" :min="0" :precision="4" controls-position="right" style="width:100%" /></template>
            </el-table-column>
            <el-table-column label="发料仓库" width="175">
              <template #default="{ row }">
                <el-select v-model="row.warehouseId" filterable placeholder="必选" style="width:100%">
                  <el-option v-for="w in warehouseOptions" :key="w.id" :label="[w.whCode, w.whName].filter(Boolean).join(' ')" :value="w.id" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="70" align="center">
              <template #default="{ $index }"><el-button link type="danger" @click="removePlanMaterialRow($index)">删除</el-button></template>
            </el-table-column>
          </el-table>
          <div class="plan-process-tip">{{ planMaterialReqNo ? '当前编辑领料单：' + planMaterialReqNo + '。' : '保存后自动生成领料单。' }}申请数量 = 款式单耗 × 订单明细数量 × (1 + 损耗率)，可新增、删除或修改物料。</div>
        </el-tab-pane>
      </el-tabs>

      <template #footer><el-button @click="planVisible=false">取消</el-button><el-button type="primary" :loading="saving" @click="savePlan">保存计划、工序和领料单</el-button></template>
    </el-dialog>

    <!-- 查看生产计划：只读弹框，下发生产后也可查看工序说明和领料明细 -->
    <el-dialog v-model="viewVisible" :title="'查看生产计划' + (viewRow?.prodPlanNo ? ' - ' + viewRow.prodPlanNo : '')" width="1180px" destroy-on-close>
      <div v-loading="viewLoading">
        <el-descriptions v-if="viewRow" :column="3" border size="small">
          <el-descriptions-item label="生产计划号">{{ viewRow.prodPlanNo || '—' }}</el-descriptions-item>
          <el-descriptions-item label="订单号">{{ viewRow.orderNo || orderNoMap[viewRow.orderId] || '—' }}</el-descriptions-item>
          <el-descriptions-item label="客户">{{ customerName(viewRow.orderId) }}</el-descriptions-item>
          <el-descriptions-item label="生产工序">{{ optionText(processStageOptions, viewRow.prodProcess) }}</el-descriptions-item>
          <el-descriptions-item label="计划状态"><StatusTag flow="PLAN" :value="viewRow.status" /></el-descriptions-item>
          <el-descriptions-item label="归属部门">{{ deptName(viewRow.deptId) }}</el-descriptions-item>
          <el-descriptions-item label="生产数量">{{ numText(viewRow.prodQty) }}</el-descriptions-item>
          <el-descriptions-item label="已生产数量">{{ numText(productionDoneQty(viewRow)) }}</el-descriptions-item>
          <el-descriptions-item label="计划人">{{ staffName(viewRow.plannerId) }}</el-descriptions-item>
          <el-descriptions-item label="计划开工">{{ viewRow.startDate || '—' }}</el-descriptions-item>
          <el-descriptions-item label="计划完工">{{ viewRow.endDate || '—' }}</el-descriptions-item>
          <el-descriptions-item label="下达时间">{{ viewRow.releaseTime || '—' }}</el-descriptions-item>
          <el-descriptions-item label="备注" :span="3">{{ viewRow.remark || '—' }}</el-descriptions-item>
        </el-descriptions>

        <el-tabs v-model="viewTab" style="margin-top:14px">
          <el-tab-pane :label="'工序清单 (' + viewProcesses.length + ')'" name="processes">
            <el-table :data="viewProcesses" size="small" border max-height="380px" empty-text="暂无工序清单">
              <el-table-column label="#" type="index" width="46" />
              <el-table-column label="款式" width="120">
                <template #default="{ row }">{{ row.styleCode || '—' }}</template>
              </el-table-column>
              <el-table-column prop="processName" label="工序名称" min-width="160" />
              <el-table-column label="工序说明" min-width="260">
                <template #default="{ row }"><span class="process-desc">{{ row.processDesc || '—' }}</span></template>
              </el-table-column>
              <el-table-column label="计划件数" width="110" align="right">
                <template #default="{ row }">{{ numText(row.qtyPlan) }}</template>
              </el-table-column>
              <el-table-column label="已报件数" width="100" align="right">
                <template #default="{ row }">{{ numText(row.qtyDone) }}</template>
              </el-table-column>
              <el-table-column label="单价（元/件）" width="130" align="right">
                <template #default="{ row }">{{ money(row.price) }}</template>
              </el-table-column>
            </el-table>
          </el-tab-pane>
          <el-tab-pane :label="'领料单 (' + viewMaterials.length + ')'" name="materials">
            <el-table :data="viewMaterials" size="small" border max-height="380px" empty-text="暂无领料明细">
              <el-table-column prop="reqNo" label="领料单号" width="155" />
              <el-table-column label="主/辅" width="85">
                <template #default="{ row }">{{ optionText(reqTypeOptions, row.itemType) }}</template>
              </el-table-column>
              <el-table-column prop="styleCode" label="款式" width="110" />
              <el-table-column label="工序类型" width="95">
                <template #default="{ row }">{{ optionText(processStageOptions, row.processStage) }}</template>
              </el-table-column>
              <el-table-column label="物料" min-width="190">
                <template #default="{ row }">{{ [row.materialCode, row.materialName].filter(Boolean).join(' ') || '—' }}</template>
              </el-table-column>
              <el-table-column prop="part" label="部位" width="85" />
              <el-table-column prop="color" label="颜色" width="90" />
              <el-table-column prop="unit" label="单位" width="70" />
              <el-table-column label="申请数量" width="100" align="right">
                <template #default="{ row }">{{ num(row.qtyReq) }}</template>
              </el-table-column>
              <el-table-column label="单价" width="95" align="right">
                <template #default="{ row }">{{ money(row.price) }}</template>
              </el-table-column>
              <el-table-column label="发料仓库" min-width="150">
                <template #default="{ row }">{{ warehouseName(row.warehouseId) }}</template>
              </el-table-column>
            </el-table>
          </el-tab-pane>
        </el-tabs>
      </div>
      <template #footer><el-button @click="viewVisible=false">关闭</el-button></template>
    </el-dialog>

    <!-- 查看工序：按款式分组卡片展示工序说明，便于车间直接阅读 -->
    <ProcessReadingDialog
      v-model="processViewVisible"
      :title="'查看工序' + (processViewRow?.prodPlanNo ? ' - ' + processViewRow.prodPlanNo : '')"
      :subtitle="processViewSubtitle"
      :rows="processViewRows"
      :loading="processViewLoading"
      empty-text="该生产计划暂无工序清单"
    />

    <!-- 选择可生产订单 -->
    <el-dialog v-model="orderPickerVisible" title="选择可生产订单" width="1100px" destroy-on-close>
      <el-alert type="info" :closable="false" show-icon style="margin-bottom:10px"
        title="这里列出评审通过、样衣确认放行且未关闭的订单。已下发数量和未下发数量按上方所选生产工序统计；同一工序可分批建计划，各款式累计下发数量不能超过订单数量。" />
      <div class="picker-filters">
        <el-select v-model="orderPickerProcess" placeholder="生产工序（统计已下发）" style="width:190px" @change="searchEligibleOrders">
          <el-option v-for="item in processStageOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-input v-model="orderFilters.keyword" clearable placeholder="订单号 / 客户名称" style="width:210px" @keyup.enter="searchEligibleOrders" />
        <el-select v-model="orderFilters.unitId" clearable filterable placeholder="客户单位" style="width:180px"><el-option v-for="item in unitOptions" :key="item.id" :label="item.unitName" :value="item.id" /></el-select>
        <el-date-picker v-model="orderFilters.orderDateStart" type="date" value-format="YYYY-MM-DD" placeholder="下单开始" style="width:140px" />
        <el-date-picker v-model="orderFilters.orderDateEnd" type="date" value-format="YYYY-MM-DD" placeholder="下单结束" style="width:140px" />
        <el-date-picker v-model="orderFilters.deliveryDateStart" type="date" value-format="YYYY-MM-DD" placeholder="交期开始" style="width:140px" />
        <el-date-picker v-model="orderFilters.deliveryDateEnd" type="date" value-format="YYYY-MM-DD" placeholder="交期结束" style="width:140px" />
        <el-button type="primary" plain @click="searchEligibleOrders">查询</el-button>
        <el-button @click="resetEligibleOrderFilters">重置</el-button>
      </div>
      <el-table v-loading="orderLoading" :data="eligibleRows" border stripe highlight-current-row row-key="id" height="360px" @current-change="selectOrder" :empty-text="eligibleEmptyText">
        <el-table-column width="48"><template #default="{ row }"><el-radio :model-value="selectedOrder?.id" :value="row.id" @change="selectedOrder = row">&nbsp;</el-radio></template></el-table-column>
        <el-table-column prop="orderNo" label="订单号" width="155" />
        <el-table-column label="客户" min-width="170"><template #default="{ row }">{{ row.unitName || unitName(row.unitId) }}</template></el-table-column>
        <el-table-column prop="orderDate" label="下单日期" width="110" />
        <el-table-column prop="deliveryDatePlan" label="预计交期" width="110" />
        <el-table-column prop="qtyTotal" label="订单数量" width="95" align="right" />
        <el-table-column label="已下发数量" width="105" align="right">
          <template #default="{ row }">{{ row.issuedQty != null ? numText(row.issuedQty) : '—' }}</template>
        </el-table-column>
        <el-table-column label="未下发数量" width="105" align="right">
          <template #default="{ row }">
            <span :class="{ 'quota-zero': row.remainingQty != null && Number(row.remainingQty) <= 0 }">
              {{ row.remainingQty != null ? numText(row.remainingQty) : '—' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="金额" width="115"><template #default="{ row }">{{ money(row.amountTotal) }}</template></el-table-column>
        <el-table-column label="状态" width="115"><template #default="{ row }">{{ optionText(orderStatusOptions, row.status) }}</template></el-table-column>
      </el-table>
      <el-pagination v-model:current-page="orderCurrent" v-model:page-size="orderSize" class="pager" background layout="total, prev, pager, next" :total="orderTotal" @current-change="loadEligibleOrders" />
      <template #footer><el-button @click="orderPickerVisible=false">取消</el-button><el-button type="primary" :disabled="!selectedOrder" @click="confirmOrder">确定选择</el-button></template>
    </el-dialog>

    <!-- 领料管理：一张领料单 = 同一单号下的多行明细，库里落在 t_pl_material_req 单表 -->
    <el-dialog v-model="reqVisible" title="领料管理" width="1150px" destroy-on-close @close="resetRequisition">
      <div v-loading="reqLoading">
        <div class="req-query">
          <el-input v-model="reqSearchNo" clearable placeholder="输入领料单号模糊查询，回车确认" style="width:400px"
                    @input="onReqSearchInput" @keyup.enter="applyReqSearch">
            <template #append><el-button @click="applyReqSearch">查询</el-button></template>
          </el-input>
          <span class="req-search-hint">{{ reqSearchHint }}</span>
        </div>
        <div class="req-toolbar">
          <el-button type="primary" plain :disabled="!planEditable" @click="newRequisition">新增领料单</el-button>
          <StatusTag v-if="reqActive" flow="MATERIAL_REQ" :value="reqActive.status" style="margin-left:auto" />
          <el-tag v-else type="info" style="margin-left:auto">新建中</el-tag>
        </div>
        <el-alert v-if="!planEditable" type="info" :closable="false" show-icon style="margin-bottom:10px"
          title="该计划已完工/取消/驳回，领料单和欠料只能查看，不能修改或领料。" />
        <div class="req-meta">
          <span>领料单号：<b>{{ isDraft ? (reqDraft.reqNo || '保存后自动生成') : (reqActive?.reqNo || '—') }}</b></span>
          <span v-if="!isDraft" style="margin-left:18px;color:#909399">申请日期：{{ reqActive?.reqDate || '—' }}　申请人：{{ staffName(reqActive?.applicantId) }}</span>
          <span v-if="!isDraft && reqActive?.orderSource === 2" style="margin-left:18px;color:#b45309">继续领料（来源：{{ reqActive.sourceReqNo || '—' }}）</span>
          <span v-if="!isDraft && reqActive?.orderSource !== 2 && reqActive" style="margin-left:18px;color:#909399">工序物料自动生成</span>
          <el-form inline>
            <el-form-item v-if="!isDraft" label="领料类型" style="margin:0 0 0 18px">
              <el-select v-model="reqDraft.reqType" disabled style="width:140px">
                <el-option v-for="t in reqTypeOptions" :key="t.value" :label="t.label" :value="t.value" />
              </el-select>
            </el-form-item>
            <span v-else style="margin-left:18px;color:#909399">每行单独选主料/辅料；单据类型取首行</span>
          </el-form>
        </div>
        <el-table :data="isDraft ? reqDraft.items : (reqActive?.items || [])" border max-height="430px">
          <el-table-column label="#" width="50" type="index" />
          <el-table-column label="主料/辅料" width="125">
            <template #default="{ row }">
              <el-select v-if="isDraft" v-model="row.itemType" style="width:100%">
                <el-option v-for="t in reqTypeOptions" :key="t.value" :label="t.label" :value="t.value" />
              </el-select>
              <span v-else>{{ reqTypeText(row.itemType) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="物料" min-width="240">
            <template #default="{ row, $index }">
              <template v-if="isDraft">
                <el-input v-model="row.materialText" placeholder="输物料编码或名称，回车/失焦自动匹配"
                          @input="onMaterialTextInput(row)" @keyup.enter="matchMaterialByText(row)" @blur="matchMaterialByText(row)">
                  <template #append><el-button @click="openMaterialPicker($index)">选择</el-button></template>
                </el-input>
              </template>
              <span v-else>{{ [row.materialCode, row.materialName].filter(Boolean).join(' ') || '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="部位" width="95">
            <template #default="{ row }">
              <el-input v-if="isDraft" v-model="row.part" placeholder="整件" />
              <span v-else>{{ row.part || '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="颜色" width="110">
            <template #default="{ row }">
              <el-input v-if="isDraft" v-model="row.color" placeholder="如 藏青" />
              <span v-else>{{ row.color || '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="unit" label="单位" width="70" />
          <el-table-column label="需求数量" width="105">
            <template #default="{ row }">
              <el-input v-if="isDraft" v-model="row.qtyReq" @input="onDecimalInput(row,'qtyReq')" />
              <span v-else>{{ num(row.qtyReq) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="单价" width="95">
            <template #default="{ row }">
              <el-input v-if="isDraft" v-model="row.price" @input="onDecimalInput(row,'price')" />
              <span v-else>{{ num(row.price) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="金额" width="105"><template #default="{ row }">{{ money(row.amount) }}</template></el-table-column>
          <el-table-column v-if="!isDraft" label="累计已领" width="95"><template #default="{ row }">{{ num(row.qtyIssued) }}</template></el-table-column>
          <el-table-column v-if="!isDraft" label="累计退料" width="95"><template #default="{ row }">{{ num(row.qtyReturned) }}</template></el-table-column>
          <el-table-column v-if="!isDraft" label="欠料待处理" width="105">
            <template #default="{ row }">
              <span :style="{ color: pendingShortageOf(row) > 0 ? '#f56c6c' : '#909399' }">{{ numText(pendingShortageOf(row)) }}</span>
            </template>
          </el-table-column>
          <el-table-column v-if="!isDraft" label="欠料状态" width="105">
            <template #default="{ row }">
              <el-tag v-if="pendingShortageOf(row) > 0" type="danger" size="small">欠料中</el-tag>
              <el-tag v-else-if="Number(row.shortageStatus) === 4" type="info" size="small">已核销</el-tag>
              <el-tag v-else-if="Number(row.shortageStatus) === 3" type="success" size="small">已结清</el-tag>
              <span v-else style="color:#909399">—</span>
            </template>
          </el-table-column>
          <el-table-column label="发料仓库" width="160">
            <template #default="{ row }">
              <el-select v-if="isDraft" v-model="row.warehouseId" filterable placeholder="必选" style="width:100%">
                <el-option v-for="w in warehouseOptions" :key="w.id" :label="[w.whCode, w.whName].filter(Boolean).join(' ')" :value="w.id" />
              </el-select>
              <span v-else>{{ warehouseName(row.warehouseId) }}</span>
            </template>
          </el-table-column>
          <el-table-column v-if="isDraft" label="操作" width="80" fixed="right">
            <template #default="{ $index }">
              <el-button link type="danger" @click="removeReqRow($index)">删除</el-button>
            </template>
          </el-table-column>
          <el-table-column v-if="!isDraft" label="操作" width="220" fixed="right">
            <template #default="{ row }">
              <template v-if="planEditable">
                <el-button v-if="pendingShortageOf(row) > 0" link type="primary" @click="issueShortageReq(row)">补发欠料</el-button>
                <el-button v-if="pendingShortageOf(row) > 0" link type="warning" @click="closeShortageReq(row)">核销欠料</el-button>
                <el-button v-if="returnableOf(row) > 0" link type="success" @click="returnReqRow(row)">退料</el-button>
              </template>
              <span v-if="!planEditable || (pendingShortageOf(row) <= 0 && returnableOf(row) <= 0)" style="color:#909399">—</span>
            </template>
          </el-table-column>
        </el-table>
        <div v-if="reqActive?.stockOutNo" class="req-tip">
          最近出库单号：{{ reqActive.stockOutNo }}　状态：{{ reqStatusText(reqActive.status) }}　发料日期：{{ reqActive.issueDate || '—' }}
        </div>
      </div>
      <template #footer>
        <el-button @click="reqVisible=false">关闭</el-button>
        <template v-if="isDraft">
          <el-button type="primary" :loading="reqSaving" :disabled="!planEditable || !canSaveReq" @click="saveReqDraft">保存领料单</el-button>
        </template>
        <template v-else-if="reqActive">
          <!-- 领料单动作由 config/flowRules.js 的 MATERIAL_REQ 规则决定 -->
          <el-button
            v-for="action in reqActions"
            :key="action.key"
            :link="action.link"
            :type="action.btn"
            :disabled="action.disabled"
            @click="reqHandlers[action.key]?.(reqActive)"
          >{{ action.text }}</el-button>
        </template>
      </template>
    </el-dialog>

    <!-- 选择物料：直接勾选物料页面里的数据 -->
    <el-dialog v-model="materialPickerVisible" title="选择物料" width="900px" append-to-body destroy-on-close>
      <el-input v-model="materialKeyword" clearable placeholder="按物料编码或名称搜索" style="width:300px;margin-bottom:10px" />
      <el-table :data="filteredMaterials" height="380" border highlight-current-row
                @current-change="onMaterialRowPick">
        <el-table-column width="50" align="center">
          <template #default="{ row }">
            <el-radio :model-value="materialPicked?.id" :value="row.id" @change="materialPicked = row">&nbsp;</el-radio>
          </template>
        </el-table-column>
        <el-table-column prop="matCode" label="物料编码" width="160" />
        <el-table-column prop="matName" label="物料名称" min-width="200" />
        <el-table-column prop="unit" label="单位" width="80" />
        <el-table-column label="标准价" width="110" align="right">
          <template #default="{ row }">{{ numText(row.stdPrice) }}</template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="materialPickerVisible = false">取消</el-button>
        <el-button type="primary" :disabled="!materialPicked" @click="confirmMaterialPick">确定</el-button>
      </template>
    </el-dialog>

    <!-- 选择客户 -->
    <el-dialog v-model="customerPickerVisible" title="选择客户" width="760px" append-to-body destroy-on-close>
      <div class="picker-filters">
        <el-input v-model="customerKeyword" clearable placeholder="客户名称模糊查询" style="width:260px" @keyup.enter="searchCustomers" />
        <el-button type="primary" plain @click="searchCustomers">查询</el-button>
        <el-button @click="resetCustomerSearch">重置</el-button>
      </div>
      <el-table :data="filteredCustomerRows" height="360" border highlight-current-row row-key="id"
                empty-text="没有匹配的客户" @current-change="onCustomerRowPick">
        <el-table-column width="48" align="center">
          <template #default="{ row }">
            <el-radio :model-value="customerPicked?.id" :value="row.id" @change="customerPicked = row">&nbsp;</el-radio>
          </template>
        </el-table-column>
        <el-table-column prop="unitCode" label="客户编码" width="150" />
        <el-table-column prop="unitName" label="客户名称" min-width="260" />
      </el-table>
      <template #footer>
        <el-button @click="customerPickerVisible = false">取消</el-button>
        <el-button type="primary" :disabled="!customerPicked" @click="confirmCustomer">确定选择</el-button>
      </template>
    </el-dialog>

    <LookupPickerDialog v-model="deptDialog" title="选择归属部门" :rows="deptPickerRows" :columns="deptColumns" :filters="deptFilters" :selected-key="form.deptId" @confirm="confirmDept" />
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import { getPlanPage, getEligibleOrders, getEligibleOrderDetail, getPlanDeptOptions, createPlan, updatePlan, deletePlan, releasePlan,
  getPlanProcesses, savePlanProcesses,
  getMaterialReqs, getMaterialReqTemplate, saveMaterialReq, confirmPickMaterialReq, voidMaterialReq,
  continueMaterialReq, issueMaterialShortage, closeMaterialShortage, returnMaterialReq,
  getPlanProgressBatch } from '../api/productionPlans'
import { listStyleMaterials, listStyleProcesses } from '../api/styles'
import { loadLookupData } from '../api/lookups'
import { MATERIAL_REQ_STATUS, MATERIAL_REQ_TYPE, PERMISSION_ACTION, PLAN_STATUS, PROCESS_STAGE } from '../constants/business'
import { hasPermission } from '../utils/auth'
import { dictOptions, enumOptions } from '../utils/options'
import StatusTag from '../components/StatusTag.vue'
import LookupPickerDialog from '../components/LookupPickerDialog.vue'
import ProcessReadingDialog from '../components/ProcessReadingDialog.vue'
import { actionsOf } from '../config/flowRules'

const loading = ref(false)
const route = useRoute()
const router = useRouter()
const saving = ref(false)
const processSaving = ref(false)
// 计划工序清单（t_pl_plan_process）：报工只能从这些工序里选。
const processRows = ref([])
const orderLoading = ref(false)
const rows = ref([])
const total = ref(0)
const progressMap = ref({})
const current = ref(1)
const size = ref(10)
const eligibleRows = ref([])
const orderTotal = ref(0)
const orderCurrent = ref(1)
const orderSize = ref(10)
const orderPickerProcess = ref(PROCESS_STAGE.CUTTING)
const planVisible = ref(false)
const viewVisible = ref(false)
const viewLoading = ref(false)
const viewRow = ref(null)
const viewProcesses = ref([])
const viewMaterials = ref([])
const viewTab = ref('processes')
const processViewVisible = ref(false)
const processViewLoading = ref(false)
const processViewRow = ref(null)
const processViewRows = ref([])
const processViewSubtitle = ref('')
const orderPickerVisible = ref(false)
const editingId = ref(null)
const selectedOrder = ref(null)
const orderInfo = ref(null)
const orderItemOptions = ref([])
const selectedOrderItemIds = ref([])
const planDetailTab = ref('processes')
const draftLoading = ref(false)
const planMaterialRows = ref([])
const planMaterialRemark = ref('由订单款式用料自动生成')
const planMaterialReqNo = ref(null)
const unitOptions = ref([])
const staffOptions = ref([])
const deptOptions = ref([])
// 生产计划归属部门只取生产部下面的启用子部门，避免选到财务、经营等非生产部门。
const productionDeptOptions = ref([])
const deptDialog = ref(false)
const form = reactive({})
const deptPickerRows = computed(() => {
  const companyId = Number(selectedOrder.value?.companyId || orderInfo.value?.companyId || 0)
  if (!companyId) return productionDeptOptions.value
  const rows = productionDeptOptions.value.filter(item => !item.companyId || Number(item.companyId) === companyId)
  return rows.length ? rows : productionDeptOptions.value
})
const deptDisplay = computed(() => {
  const dept = deptOptions.value.find(item => Number(item.id) === Number(form.deptId))
  return dept ? [dept.deptCode, dept.deptName].filter(Boolean).join(' ') : ''
})
const deptColumns = [
  { prop: 'deptCode', label: '部门编码', width: 140 },
  { prop: 'deptName', label: '部门名称', minWidth: 180 }
]
const deptFilters = [
  { prop: 'deptName', label: '部门名称' },
  { prop: 'deptCode', label: '部门编码' }
]
function confirmDept(row) {
  form.deptId = row.id
  deptDialog.value = false
  syncPlannerByDept(form.deptId)
}
// 按款式缓存工序与用料，订单明细切换时只请求新增款式。
const styleProcessCache = new Map()
const styleMaterialCache = new Map()
let draftGeneration = 0
// 计划人固定取自「归属部门负责人」（t_ct_dept.leader_staff_id），不给手工选。
const plannerLabel = computed(() => {
  const id = form.plannerId
  if (!id) return ''
  const staff = staffOptions.value.find(x => Number(x.id) === Number(id))
  if (!staff) return '#' + id
  return staff.staffCode ? `${staff.staffName}（${staff.staffCode}）` : staff.staffName
})
const filters = reactive({
  keyword: '', stage: null, orderNo: '', unitId: null, unitName: '', deptId: null, quarter: null,
  startDateRange: null, endDateRange: null, status: null, releaseBy: null, releaseTimeRange: null
})
// 客户弹框筛选：按客户名称模糊匹配。
const customerPickerVisible = ref(false)
const customerKeyword = ref('')
const customerPicked = ref(null)
function onCustomerInputClick(event) {
  if (event?.target?.closest?.('.el-input__clear')) return
  openCustomerPicker()
}
const filteredCustomerRows = computed(() => {
  const keyword = customerKeyword.value.trim().toLowerCase()
  if (!keyword) return unitOptions.value
  return unitOptions.value.filter(unit => String(unit.unitName || '').toLowerCase().includes(keyword))
})
function openCustomerPicker() {
  customerKeyword.value = ''
  customerPicked.value = filters.unitId
    ? (unitOptions.value.find(unit => Number(unit.id) === Number(filters.unitId)) || null)
    : null
  customerPickerVisible.value = true
}
function searchCustomers() { /* 由 computed 实时按客户名称过滤 */ }
function resetCustomerSearch() { customerKeyword.value = '' }
function onCustomerRowPick(row) { if (row) customerPicked.value = row }
function confirmCustomer() {
  if (!customerPicked.value) return
  filters.unitId = customerPicked.value.id
  filters.unitName = customerPicked.value.unitName || ''
  customerPickerVisible.value = false
}
function clearCustomer() {
  filters.unitId = null
  filters.unitName = ''
}
const orderFilters = reactive({ keyword: '', unitId: null, orderDateStart: '', orderDateEnd: '', deliveryDateStart: '', deliveryDateEnd: '' })
// 下拉选项统一来自业务枚举与公共信息管理字典。
const planStatusOptions = computed(() => enumOptions('PROD_PLAN_STATUS'))
const processStageOptions = computed(() => enumOptions('PROCESS_STAGE'))
const quarterOptions = computed(() => dictOptions('QUARTER'))
const orderStatusOptions = computed(() => enumOptions('ORDER_STATUS'))
const orderNoMap = ref({})
const orderMap = ref({})
// 未勾选订单明细时默认使用订单全部明细；勾选后只使用勾选行。
const effectiveOrderItems = computed(() => {
  const selected = new Set(selectedOrderItemIds.value.map(Number))
  return selected.size
    ? orderItemOptions.value.filter(item => selected.has(Number(item.id)))
    : orderItemOptions.value
})
const orderItemSelectionHint = computed(() => {
  const total = orderItemOptions.value.length
  if (!total) return '选择订单后加载订单明细'
  const selected = effectiveOrderItems.value
  const qty = selected.reduce((sum, item) => sum + Number(item.remainingQty ?? item.qty ?? 0), 0)
  const base = selectedOrderItemIds.value.length
    ? `已选 ${selected.length} 条明细，当前款式未下发数量共 ${numText(qty)} 件`
    : `未选择时默认全部 ${total} 条明细，当前款式未下发数量共 ${numText(qty)} 件`
  if (selectedOrder.value?.issuedQty != null && selectedOrder.value?.remainingQty != null) {
    return base + `；当前工序已下发 ${numText(selectedOrder.value.issuedQty)} 件，剩余可下发 ${numText(selectedOrder.value.remainingQty)} 件`
  }
  return base
})

// 领料弹窗状态：reqList 为按 req_no 聚合的单头列表，reqActive 为当前查看的单。
const reqVisible = ref(false)
const reqLoading = ref(false)
const reqSaving = ref(false)
const reqList = ref([])
const reqActive = ref(null)
const activeReqNo = ref(null)
const warehouseOptions = ref([])
const materialOptions = ref([])
const defaultMaterialWarehouseId = computed(() => {
  const raw = warehouseOptions.value.find(w => Number(w.whType) === 1)
  return raw?.id || warehouseOptions.value[0]?.id || null
})
const currentPlanRow = ref(null)
const reqDraft = reactive({ reqNo: null, reqType: 1, remark: '', items: [] })
// 领料单查询：手输单号模糊匹配，不做下拉选择。
const reqSearchNo = ref('')
const reqTypeOptions = computed(() => dictOptions('REQ_TYPE'))
const reqStatusOptions = computed(() => enumOptions('MATERIAL_REQ_STATUS'))
const isDraft = computed(() => reqActive.value === null)
// 领料单维护：计划下发后组长/生产主管仍可调整，只有已完工/取消/驳回计划只读。
const planEditable = computed(() => {
  const status = Number(currentPlanRow.value?.status)
  return ![PLAN_STATUS.DONE, PLAN_STATUS.CANCELED, PLAN_STATUS.REJECTED].includes(status)
})

// 动作实现表：key 与 config/flowRules.js 中 PLAN / MATERIAL_REQ 的 actions[].key 对应。
const handlers = { view: openView, viewProcess: openViewProcess, edit: openEdit, req: openRequisition, release: releaseProduction, remove: removePlan }
// 计划行操作按实际接口动作过滤：编辑/领料需修改权限，下发生产需审批权限，删除需删除权限。
const PLAN_ACTION_PERMISSIONS = {
  view: PERMISSION_ACTION.VIEW,
  viewProcess: PERMISSION_ACTION.VIEW,
  edit: PERMISSION_ACTION.EDIT,
  req: PERMISSION_ACTION.EDIT,
  release: PERMISSION_ACTION.APPROVE,
  remove: PERMISSION_ACTION.DELETE
}
const canAddPlan = computed(() => hasPermission('/production', PERMISSION_ACTION.ADD))
const rowActions = row => actionsOf('PLAN', row)
  .filter(action => !PLAN_ACTION_PERMISSIONS[action.key] || hasPermission('/production', PLAN_ACTION_PERMISSIONS[action.key]))
const reqCtx = computed(() => ({ planEditable: planEditable.value }))
// 领料单动作权限口径：保存/确认领料走编辑权限，作废接口以 /void 结尾按审批权限校验。
const REQ_ACTION_PERMISSIONS = {
  edit: PERMISSION_ACTION.EDIT,
  void: PERMISSION_ACTION.EDIT,
  pick: PERMISSION_ACTION.EDIT,
  continue: PERMISSION_ACTION.EDIT
}
const reqActions = computed(() => (reqActive.value
  ? actionsOf('MATERIAL_REQ', reqActive.value, reqCtx.value)
    .filter(action => !REQ_ACTION_PERMISSIONS[action.key] || hasPermission('/production', REQ_ACTION_PERMISSIONS[action.key]))
  : []))
const canSaveReq = computed(() => hasPermission('/production', PERMISSION_ACTION.EDIT))
const reqHandlers = { edit: editReqActive, void: voidReq, confirmOut: hintConfirmOut, pick: confirmPickReq, continue: continueReq }
const materialMap = computed(() => { const m = {}; materialOptions.value.forEach(x => { m[x.id] = x }); return m })
// 物料弹框：从物料列表里勾选一行，写回当前编辑行。
const materialPickerVisible = ref(false)
const materialKeyword = ref('')
const materialPicked = ref(null)
const materialPickerIndex = ref(-1)
const filteredMaterials = computed(() => {
  const key = String(materialKeyword.value || '').trim().toLowerCase()
  if (!key) return materialOptions.value
  return materialOptions.value.filter(m => String(m.matCode || '').toLowerCase().includes(key)
    || String(m.matName || '').toLowerCase().includes(key))
})

// 组装生产计划列表查询参数：区间日期拆成起止字段。
function planQueryParams() {
  const params = {
    keyword: String(filters.keyword || '').trim() || undefined,
    stage: filters.stage || undefined,
    orderNo: String(filters.orderNo || '').trim() || undefined,
    unitId: filters.unitId || undefined,
    deptId: filters.deptId || undefined,
    quarter: filters.quarter || undefined,
    status: filters.status || undefined,
    releaseBy: filters.releaseBy || undefined
  }
  if (Array.isArray(filters.startDateRange) && filters.startDateRange.length === 2) {
    params.startDateStart = filters.startDateRange[0]
    params.startDateEnd = filters.startDateRange[1]
  }
  if (Array.isArray(filters.endDateRange) && filters.endDateRange.length === 2) {
    params.endDateStart = filters.endDateRange[0]
    params.endDateEnd = filters.endDateRange[1]
  }
  if (Array.isArray(filters.releaseTimeRange) && filters.releaseTimeRange.length === 2) {
    params.releaseTimeStart = filters.releaseTimeRange[0]
    params.releaseTimeEnd = filters.releaseTimeRange[1]
  }
  return params
}

async function load() {
  loading.value = true
  try {
    const response = await getPlanPage({ current: current.value, size: size.value, ...planQueryParams() })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '查询失败')
    const records = response.data.data?.records || []
    total.value = response.data.data?.total || 0
    await loadOrderLabels(records)
    await loadProgress(records)
    rows.value = records
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '查询生产计划失败') }
  finally { loading.value = false }
}

// 计划列表：已生产数量取当前页进度汇总，底部汇总行按当前列表页数据实时汇总。
function productionDoneQty(row) {
  const value = Number(progressMap.value[row.id]?.qtyDone || 0)
  return Number.isFinite(value) ? value : 0
}
function planProgressRate(row) {
  const value = Number(progressMap.value[row.id]?.rate || 0)
  return Math.max(0, Math.min(100, Number.isFinite(value) ? value : 0))
}
// 进度条颜色按完成率分档渐变：30%/50%/70% 切换档位。
function planProgressTone(row) {
  const rate = planProgressRate(row)
  if (rate >= 70) return 'tone-70'
  if (rate >= 50) return 'tone-50'
  if (rate >= 30) return 'tone-30'
  return 'tone-low'
}
function planSummary({ columns, data }) {
  const qtyTotal = data.reduce((sum, row) => sum + Number(row.prodQty || 0), 0)
  const doneTotal = data.reduce((sum, row) => sum + productionDoneQty(row), 0)
  return columns.map((column, index) => {
    if (index === 0) return '合计'
    if (column.label === '生产数量') return numText(qtyTotal)
    if (column.label === '已生产数量') return numText(doneTotal)
    return ''
  })
}
// 批量拉取当前页计划的工序进度，进度按件数折算，报工后即刷新。
async function loadProgress(list) {
  const ids = list.map(row => row.id).filter(Boolean)
  if (!ids.length) {
    progressMap.value = {}
    return
  }
  try {
    const response = await getPlanProgressBatch(ids)
    if (response.data?.code !== 0) return
    const map = {}
    ;(response.data.data || []).forEach(item => { map[item.prodPlanId] = item })
    progressMap.value = map
  } catch {}
}
async function loadOrderLabels(list) {
  for (const row of list) {
    if (!row.orderId || orderNoMap.value[row.orderId]) continue
    // 列表接口已关联返回订单号和客户，有值时不再调用订单接口，避免要求订单查看权限。
    if (row.orderNo) {
      orderNoMap.value[row.orderId] = row.orderNo
      orderMap.value[row.orderId] = { id: row.orderId, orderNo: row.orderNo, unitId: row.unitId, unitName: row.unitName }
      continue
    }
    // 列表接口未关联返回订单信息时仅展示原 ID，不再跨模块调用订单详情接口，避免要求订单查看权限。
    orderNoMap.value[row.orderId] = String(row.orderId)
  }
}
function search() { current.value = 1; load() }
function resetFilters() {
  filters.keyword = ''
  filters.stage = null
  filters.orderNo = ''
  filters.unitId = null
  filters.unitName = ''
  filters.deptId = null
  filters.quarter = null
  filters.startDateRange = null
  filters.endDateRange = null
  filters.status = null
  filters.releaseBy = null
  filters.releaseTimeRange = null
  search()
}
async function loadProductionDeptOptions(companyId) {
  try {
    const response = await getPlanDeptOptions(companyId)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载生产部门失败')
    productionDeptOptions.value = response.data?.data || []
  } catch {
    if (!companyId) productionDeptOptions.value = []
  }
}
async function loadOptions() {
  // 各个下拉独立降级：某个基础资料无权限时不能拖垮客户、部门、员工等其他下拉。
  const results = await Promise.allSettled([
    loadLookupData('units'), loadLookupData('staffs'), loadLookupData('depts'),
    loadLookupData('warehouses'), loadLookupData('materials'), getPlanDeptOptions()
  ])
  const pick = (index) => results[index].status === 'fulfilled' && Array.isArray(results[index].value)
    ? results[index].value : []
  unitOptions.value = pick(0)
  staffOptions.value = pick(1)
  deptOptions.value = pick(2)
  warehouseOptions.value = pick(3)
  materialOptions.value = pick(4)
  const deptResult = results[5]
  productionDeptOptions.value = deptResult.status === 'fulfilled' && deptResult.value.data?.code === 0
    ? (deptResult.value.data.data || []) : []
}
// 计划人 = 归属部门负责人；部门没维护负责人时才保留原值。
function syncPlannerByDept(deptId) {
  if (!deptId) return false
  const dept = deptOptions.value.find(d => Number(d.id) === Number(deptId))
  const leader = dept && dept.leaderStaffId ? Number(dept.leaderStaffId) : null
  if (!leader) return false
  form.plannerId = leader
  return true
}
watch(() => form.deptId, (value) => {
  if (!value) return
  if (!syncPlannerByDept(value)) ElMessage.warning('该部门未设置负责人，请先在「部门管理」维护负责人')
})
function applyDefaultProductionDept(preferredDeptId) {
  const preferred = Number(preferredDeptId || 0)
  const matched = preferred
    ? productionDeptOptions.value.find(dept => Number(dept.id) === preferred)
    : null
  if (matched) {
    form.deptId = matched.id
    syncPlannerByDept(form.deptId)
  } else {
    form.deptId = null
    form.plannerId = null
  }
}
function openCreate() {
  editingId.value = null
  selectedOrder.value = null
  orderInfo.value = null
  orderItemOptions.value = []
  selectedOrderItemIds.value = []
  processRows.value = []
  planMaterialRows.value = []
  planMaterialReqNo.value = null
  planDetailTab.value = 'processes'
  planMaterialRemark.value = '由订单款式用料自动生成'
  styleProcessCache.clear()
  styleMaterialCache.clear()
  resetForm()
  planVisible.value = true
}

/** 订单列表“下发计划”入口：打开本页同一套新增计划弹框，并预填订单。 */
async function openCreateFromOrder(orderId) {
  openCreate()
  try {
    const response = await getEligibleOrderDetail(orderId)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载订单失败')
    const detail = response.data?.data || {}
    const order = detail.order
    if (!order) throw new Error('订单不存在或无权查看')
    selectedOrder.value = { ...order }
    orderInfo.value = order
    orderItemOptions.value = detail.items || []
    selectedOrderItemIds.value = orderItemOptions.value.map(item => item.id).filter(id => id != null)
    form.orderId = order.id
    form.orderNo = order.orderNo
    await loadProductionDeptOptions(order.companyId)
    applyDefaultProductionDept(order.deptId)
    syncProductionQtyFromSelectedItems()
    form.startDate = order.startDate || form.startDate
    form.endDate = order.deliveryDatePlan || form.endDate
    await regenerateDraftRows()
  } catch (error) {
    planVisible.value = false
    ElMessage.error(error?.response?.data?.message || error.message || '加载订单失败')
  } finally {
    await router.replace({ path: route.path })
  }
}
async function openViewProcess(row) {
  processViewRow.value = row
  processViewRows.value = []
  processViewSubtitle.value = [
    '订单：' + (row.orderNo || orderNoMap.value[row.orderId] || row.orderId || '—'),
    '生产工序：' + (optionText(processStageOptions.value, row.prodProcess) || '—'),
    '生产数量：' + numText(row.prodQty) + ' 件'
  ].join(' · ')
  processViewVisible.value = true
  processViewLoading.value = true
  try {
    const response = await getPlanProcesses(row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载工序清单失败')
    processViewRows.value = (response.data?.data || []).map(item => ({
      styleCode: item.styleCode || styleCodeByOrderItem(item.orderItemId) || '',
      name: item.processName || '',
      desc: item.processDesc || '',
      qtyPlan: item.qtyPlan,
      qtyDone: item.qtyDone,
      price: item.price
    }))
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载工序清单失败')
    processViewVisible.value = false
  } finally {
    processViewLoading.value = false
  }
}
async function openView(row) {
  viewRow.value = row
  viewTab.value = 'processes'
  viewProcesses.value = []
  viewMaterials.value = []
  viewVisible.value = true
  viewLoading.value = true
  try {
    const [processResp, reqResp] = await Promise.all([
      getPlanProcesses(row.id),
      getMaterialReqs(row.id)
    ])
    if (processResp.data?.code !== 0) throw new Error(processResp.data?.message || '加载计划工序失败')
    viewProcesses.value = (processResp.data?.data || []).map(item => ({
      ...item,
      styleCode: item.styleCode || styleCodeByOrderItem(item.orderItemId) || ''
    }))
    if (reqResp.data?.code === 0) {
      const activeReqs = (reqResp.data?.data || []).filter(req => Number(req.status) !== MATERIAL_REQ_STATUS.VOID)
      const rows = []
      for (const req of activeReqs) {
        for (const item of (req.items || [])) {
          rows.push({ ...item, reqNo: req.reqNo, itemType: item.itemType || req.reqType })
        }
      }
      viewMaterials.value = rows
    }
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载生产计划详情失败')
  } finally {
    viewLoading.value = false
  }
}
async function openEdit(row) {
  editingId.value = row.id
  Object.keys(form).forEach(key => delete form[key])
  Object.assign(form, row)
  syncPlannerByDept(row.deptId)
  selectedOrder.value = { id: row.orderId, orderNo: orderNoMap.value[row.orderId] || String(row.orderId) }
  try {
    const r = await getEligibleOrderDetail(row.orderId, row.prodProcess)
    orderInfo.value = r.data?.data?.order || null
    selectedOrder.value = { ...selectedOrder.value, ...orderInfo.value }
    orderItemOptions.value = r.data?.data?.items || []
  } catch { orderItemOptions.value = [] }
  selectedOrderItemIds.value = []
  planMaterialRows.value = []
  planMaterialReqNo.value = null
  planMaterialRemark.value = ''
  planDetailTab.value = 'processes'
  await Promise.all([loadProcesses(row.id), loadPlanMaterialDraft(row.id)])
  planVisible.value = true
}

// 编辑计划时把已有领料单加载到同一个物料页签；同一计划存在多张时优先编辑第一张有效单。
async function loadPlanMaterialDraft(prodPlanId) {
  if (!prodPlanId) return
  try {
    const response = await getMaterialReqs(prodPlanId)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载领料单失败')
    const activeReqs = (response.data?.data || []).filter(req => Number(req.status) !== MATERIAL_REQ_STATUS.VOID)
    const req = activeReqs[0]
    if (!req) return
    planMaterialReqNo.value = req.reqNo || null
    planMaterialRemark.value = req.remark || ''
    planMaterialRows.value = (req.items || []).map(buildDraftRowFromSaved)
    if (activeReqs.length > 1) {
      ElMessage.info(`该计划有 ${activeReqs.length} 张有效领料单，当前编辑 ${req.reqNo || '第一张'}`)
    }
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载领料单失败')
  }
}

// ===== 计划工序清单 =====
async function loadProcesses(prodPlanId) {
  processRows.value = []
  if (!prodPlanId) return
  try {
    const r = await getPlanProcesses(prodPlanId)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '加载计划工序失败')
    processRows.value = (r.data?.data || []).map(row => ({
      orderItemId: row.orderItemId || null,
      styleCode: styleCodeByOrderItem(row.orderItemId),
      processId: row.processId || null,
      styleProcessId: row.styleProcessId || null,
      processStage: Number(row.processStage || currentPlanRow.value?.prodProcess || form.prodProcess || 0),
      processName: row.processName,
      processDesc: row.processDesc || '',
      qtyPlan: Number(row.qtyPlan || 0),
      price: Number(row.price || 0),
      qtyDone: Number(row.qtyDone || 0)
    }))
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '加载计划工序失败') }
}
function addProcessRow() {
  processRows.value.push({ styleCode: '', processName: '', qtyPlan: Number(form.prodQty || 0), price: 0, qtyDone: 0 })
}
function removeProcessRow(index) {
  processRows.value.splice(index, 1)
}
// 计划必填校验：总保存与「保存工序」共用，避免落出残缺计划。
function validatePlanBeforeSave() {
  if (!form.orderId) { ElMessage.warning('请通过弹框选择订单'); return false }
  if (!form.prodProcess) { ElMessage.warning('请选择生产工序'); return false }
  if (!form.startDate || !form.endDate) { ElMessage.warning('请选择计划开工和完工日期'); return false }
  if (form.endDate < form.startDate) { ElMessage.warning('计划完工日不能早于开工日'); return false }
  normalizeNumber('prodQty')
  if (!form.prodQty || Number(form.prodQty) <= 0) { ElMessage.warning('生产数量必须大于 0'); return false }
  return true
}
// 新建计划并取回后端实体（含主键与自动生成的计划号）。
async function createPlanAndGetId() {
  const response = await createPlan(form)
  if (response.data?.code !== 0) throw new Error(response.data?.message || '保存生产计划失败')
  const created = response.data?.data
  if (!created?.id) throw new Error('计划已创建但未返回主键，请刷新后重试')
  return created
}
async function saveProcesses() {
  if (!form.prodProcess) return ElMessage.warning('请先选择生产工序')
  const rows = processRows.value
  if (!rows.length) return ElMessage.warning('请至少录入一条工序')
  if (rows.some(row => !String(row.processName || '').trim())) return ElMessage.warning('工序名称不能为空')
  if (rows.some(row => Number(row.qtyPlan || 0) <= 0)) return ElMessage.warning('工序计划件数必须大于 0')
  // 计划还没保存时，这里顺带把计划落库，保证「保存工序」单独点也能入库。
  const needCreate = !editingId.value
  if (needCreate && !validatePlanBeforeSave()) return
  processSaving.value = true
  try {
    if (needCreate) {
      const created = await createPlanAndGetId()
      editingId.value = created.id
      Object.assign(form, created)
      selectedOrder.value = { id: created.orderId, orderNo: orderNoMap.value[created.orderId] || String(created.orderId) }
    }
    const r = await savePlanProcesses(editingId.value, rows)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '保存工序失败')
    ElMessage.success(needCreate ? `计划 ${form.prodPlanNo || ''} 已保存，工序已入库` : '工序已保存')
    await loadProcesses(editingId.value)
    await load()
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '保存工序失败') }
  finally { processSaving.value = false }
}
function resetForm() {
  Object.keys(form).forEach(key => delete form[key])
  Object.assign(form, { prodPlanNo: '', orderId: null, prodProcess: null, quarter: null, deptId: null, prodQty: 0, startDate: '', endDate: '', status: 1, plannerId: null, remark: '' })
}
function openOrderPicker() {
  orderFilters.keyword = ''; orderFilters.unitId = null; orderFilters.orderDateStart = ''; orderFilters.orderDateEnd = ''; orderFilters.deliveryDateStart = ''; orderFilters.deliveryDateEnd = ''
  orderPickerProcess.value = form.prodProcess || PROCESS_STAGE.CUTTING
  orderCurrent.value = 1; selectedOrder.value = null; orderPickerVisible.value = true; loadEligibleOrders()
}
async function loadEligibleOrders() {
  orderLoading.value = true
  try {
    const response = await getEligibleOrders({
      current: orderCurrent.value, size: orderSize.value,
      prodProcess: orderPickerProcess.value || undefined, ...orderFilters
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '查询可生产订单失败')
    eligibleRows.value = response.data.data?.records || []
    orderTotal.value = response.data.data?.total || 0
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '查询可生产订单失败') }
  finally { orderLoading.value = false }
}
function searchEligibleOrders() { orderCurrent.value = 1; loadEligibleOrders() }
function resetEligibleOrderFilters() {
  Object.assign(orderFilters, { keyword: '', unitId: null, orderDateStart: '', orderDateEnd: '', deliveryDateStart: '', deliveryDateEnd: '' })
  searchEligibleOrders()
}
const eligibleEmptyText = computed(() => (String(orderFilters.keyword || '').trim() || orderFilters.unitId != null
  || orderFilters.orderDateStart || orderFilters.orderDateEnd || orderFilters.deliveryDateStart || orderFilters.deliveryDateEnd)
  ? '没有符合条件的订单，可以调整筛选条件或点「重置」'
  : '暂无可排产订单：需要订单评审通过、样衣客户确认通过且未关闭；同一工序可分批建计划，累计下发数量不能超过订单数量')
function selectOrder(row) { if (row) selectedOrder.value = row }
async function confirmOrder() {
  if (!selectedOrder.value) return ElMessage.warning('请选择订单')
  const order = selectedOrder.value
  const stage = orderPickerProcess.value || form.prodProcess || null
  let detail
  try {
    const response = await getEligibleOrderDetail(order.id, stage)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载订单明细失败')
    detail = response.data?.data || {}
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载订单明细失败')
    return
  }
  form.orderId = order.id
  form.orderNo = order.orderNo
  if (stage) form.prodProcess = stage
  orderInfo.value = detail.order || null
  selectedOrder.value = { ...order, ...(detail.order || {}) }
  await loadProductionDeptOptions(selectedOrder.value.companyId || order.companyId)
  applyDefaultProductionDept(order.deptId)
  orderItemOptions.value = detail.items || []
  // 默认选中全部有剩余可下发数量的订单款式，生产数量按剩余未下发数量汇总。
  selectedOrderItemIds.value = orderItemOptions.value
    .filter(item => item.remainingQty == null || Number(item.remainingQty) > 0)
    .map(item => item.id).filter(id => id != null)
  syncProductionQtyFromSelectedItems()
  form.startDate = selectedOrder.value.startDate || form.startDate
  form.endDate = selectedOrder.value.deliveryDatePlan || form.endDate
  orderPickerVisible.value = false
  await regenerateDraftRows()
}
function onIntegerInput(field) { form[field] = String(form[field] ?? '').replace(/\D/g, '') }
function normalizeNumber(field) { const value = Number(form[field]); form[field] = Number.isFinite(value) && value >= 0 ? Math.floor(value) : 0 }

// 订单款式下拉显示：款号 + 颜色/尺码 + 订单数量 + 当前工序剩余可下发数量。
function orderItemLabel(item) {
  const style = item.styleCode || ('明细#' + (item.itemNo ?? item.id))
  const spec = [item.color, item.size].filter(Boolean).join('/')
  const remain = item.remainingQty != null ? ` · 可下发 ${numText(item.remainingQty)} 件` : ''
  return `${style}${spec ? ' · ' + spec : ''} · 订单 ${numText(item.qty)} 件${remain}`
}
function styleCodeByOrderItem(orderItemId) {
  if (orderItemId == null) return ''
  const item = orderItemOptions.value.find(it => Number(it.id) === Number(orderItemId))
  return item?.styleCode || ''
}
function processStyleLabel(row) {
  return row.styleCode || styleCodeByOrderItem(row.orderItemId) || '—'
}
// 生产数量默认跟随所选订单款式：按款式汇总，优先取当前工序剩余未下发数量；
// 没有剩余数量字段时退回订单明细数量。
function selectedStyleGroups(items) {
  const groups = new Map()
  for (const item of items) {
    const key = item.styleId != null ? `s:${item.styleId}` : `i:${item.id}`
    const group = groups.get(key) || { qty: 0, remaining: null }
    group.qty += Number(item.qty || 0)
    if (group.remaining == null && item.remainingQty != null) group.remaining = Number(item.remainingQty)
    groups.set(key, group)
  }
  return groups
}
function syncProductionQtyFromSelectedItems() {
  const items = effectiveOrderItems.value
  if (items.length) {
    let sum = 0
    for (const group of selectedStyleGroups(items).values()) {
      const effective = group.remaining == null ? group.qty : Math.min(group.qty, Math.max(0, group.remaining))
      sum += effective
    }
    if (Number.isFinite(sum)) {
      form.prodQty = Math.max(0, Math.trunc(sum))
      return
    }
  }
  const fallback = selectedOrder.value?.qtyTotal ?? orderInfo.value?.qtyTotal
  if (fallback != null) form.prodQty = Math.trunc(Number(fallback))
}
async function onOrderItemSelectionChange() {
  syncProductionQtyFromSelectedItems()
  await regenerateDraftRows()
}
async function onProcessStageChange() {
  await refreshSelectedOrderQuota()
  await regenerateDraftRows()
}
// 切换生产工序后刷新当前订单该工序的已下发/剩余数量，避免继续沿用上一个工序的额度。
async function refreshSelectedOrderQuota() {
  if (editingId.value || !form.orderId || !form.prodProcess) return
  try {
    const r = await getEligibleOrderDetail(form.orderId, form.prodProcess)
    if (r.data?.code !== 0) return
    const detail = r.data?.data || {}
    if (detail.order) {
      selectedOrder.value = { ...(selectedOrder.value || {}), ...detail.order }
      orderInfo.value = { ...(orderInfo.value || {}), ...detail.order }
    }
    if (Array.isArray(detail.items)) {
      orderItemOptions.value = detail.items
      const validIds = new Set(detail.items.map(item => item.id))
      selectedOrderItemIds.value = selectedOrderItemIds.value.filter(id => validIds.has(id))
    }
    syncProductionQtyFromSelectedItems()
  } catch {}
}

async function styleProcessesForDraft(styleId) {
  const key = Number(styleId)
  if (styleProcessCache.has(key)) return styleProcessCache.get(key)
  const response = await listStyleProcesses(key)
  if (response.data?.code !== 0) throw new Error(response.data?.message || '加载款式工序失败')
  const rows = (response.data?.data || []).filter(row => Number(row.status ?? 1) === 1)
  styleProcessCache.set(key, rows)
  return rows
}
async function styleMaterialsForDraft(styleId) {
  const key = Number(styleId)
  if (styleMaterialCache.has(key)) return styleMaterialCache.get(key)
  const response = await listStyleMaterials(key)
  if (response.data?.code !== 0) throw new Error(response.data?.message || '加载款式用料失败')
  const rows = response.data?.data || []
  styleMaterialCache.set(key, rows)
  return rows
}
// 款式工序与生产工序的归类规则和后端 matchStage 保持一致。
function styleProcessMatchesStage(row, stage) {
  const target = Number(stage)
  if (row.processStage != null && Number(row.processStage) === target) return true
  const mapped = ({ 1: 1, 2: 2, 3: 2, 4: 4, 5: 5, 6: 6 })[Number(row.processType)] || 0
  if (mapped === target) return true
  const name = String(row.processName || '').replace(/\s/g, '')
  if (target === PROCESS_STAGE.CUTTING) return name.includes('裁剪') || name.includes('裁床')
  if (target === PROCESS_STAGE.SEWING) return name.includes('缝') || name.includes('锁边')
  if (target === PROCESS_STAGE.THREAD) return name.includes('剪线') || name.includes('修线')
  if (target === PROCESS_STAGE.IRONING) return name.includes('烫')
  if (target === PROCESS_STAGE.PACKING) return name.includes('包装')
  if (target === PROCESS_STAGE.QC) return name.includes('质检') || name.includes('检验')
  return false
}
function round4(value) {
  return Math.round(Number(value || 0) * 10000) / 10000
}

// 按当前选中的订单明细重新生成工序和领料单；生成结果仍可手工修改。
async function regenerateDraftRows(confirmOverwrite = false) {
  if (editingId.value || !form.orderId) return
  if (confirmOverwrite && (processRows.value.length || planMaterialRows.value.length)) {
    try { await ElMessageBox.confirm('重新生成会覆盖当前已修改的工序和领料明细，确认继续？', '重新生成', { type: 'warning' }) }
    catch { return }
  }
  const items = effectiveOrderItems.value
  if (!items.length) {
    processRows.value = []
    planMaterialRows.value = []
    return
  }
  const styleIds = [...new Set(items.map(item => Number(item.styleId)).filter(Boolean))]
  const token = ++draftGeneration
  draftLoading.value = true
  try {
    const [processEntries, materialEntries] = await Promise.all([
      Promise.all(styleIds.map(async styleId => [styleId, await styleProcessesForDraft(styleId)])),
      Promise.all(styleIds.map(async styleId => [styleId, await styleMaterialsForDraft(styleId)]))
    ])
    if (token !== draftGeneration) return
    const processByStyle = new Map(processEntries)
    const materialByStyle = new Map(materialEntries)

    // 工序按主档 ID（缺失时按名称）去重，多个明细属于同一款式时不会重复生成。
    const generatedProcesses = []
    const seenProcess = new Set()
    const styleQty = new Map()
    const styleRatio = new Map()
    for (const [key, group] of selectedStyleGroups(items)) {
      const styleId = key.startsWith('s:') ? Number(key.slice(2)) : null
      const effective = group.remaining == null ? group.qty : Math.min(group.qty, Math.max(0, group.remaining))
      if (styleId != null) {
        styleQty.set(styleId, effective)
        styleRatio.set(styleId, group.qty > 0 ? effective / group.qty : 1)
      }
    }
    if (form.prodProcess) {
      for (const styleId of styleIds) {
        for (const row of (processByStyle.get(styleId) || [])) {
          if (!styleProcessMatchesStage(row, form.prodProcess)) continue
          const key = styleId + ':' + (row.processId ? 'p:' + row.processId : 'n:' + String(row.processName || '').replace(/\s/g, ''))
          if (seenProcess.has(key)) continue
          seenProcess.add(key)
          const firstItem = items.find(item => Number(item.styleId) === Number(styleId))
          generatedProcesses.push({
            orderItemId: firstItem?.id || null,
            styleId,
            styleCode: firstItem?.styleCode || ('款式#' + styleId),
            processId: row.processId || null,
            styleProcessId: row.id || null,
            processStage: Number(form.prodProcess),
            processName: row.processName || '',
            processDesc: row.processDesc || '',
            qtyPlan: Number(styleQty.get(Number(styleId)) || 0),
            price: round4(Number(row.piecePrice || 0) * Number(row.difficultyRate ?? 1)),
            qtyDone: 0
          })
        }
      }
    }
    processRows.value = generatedProcesses

    // 领料按 材料 + 部位 + 颜色 + 单位 聚合，颜色取订单明细，否则库存无法按行匹配。
    const generatedMaterials = new Map()
    for (const item of items) {
      for (const bom of (materialByStyle.get(Number(item.styleId)) || [])) {
        if (Number(bom.processStage) !== Number(form.prodProcess)) continue
        const material = materialMap.value[bom.materialId]
        const unit = bom.unit || material?.unit || '米'
        const part = bom.part || '整件'
        const color = item.color || ''
        const ratio = item.styleId != null ? (styleRatio.get(Number(item.styleId)) ?? 1) : 1
        const qty = round4(Number(bom.unitConsume || 0) * Number(item.qty || 0) * ratio * (1 + Number(bom.lossRate || 0)))
        const key = [item.id, bom.materialId, part, color, unit].join('|')
        const existing = generatedMaterials.get(key)
        if (existing) {
          existing.qtyReq = round4(Number(existing.qtyReq) + qty)
        } else {
          generatedMaterials.set(key, {
            orderItemId: item.id,
            styleCode: item.styleCode || '',
            processStage: Number(bom.processStage),
            materialId: bom.materialId,
            materialCode: material?.matCode || '',
            materialName: material?.matName || '',
            itemType: Number(bom.isMain) === 1 ? MATERIAL_REQ_TYPE.MAIN : MATERIAL_REQ_TYPE.AUXILIARY,
            part,
            color,
            unit,
            qtyReq: qty,
            price: Number(material?.stdPrice || 0),
            warehouseId: defaultMaterialWarehouseId.value,
            remark: `款式 ${item.styleCode || item.styleId} 自动生成`
          })
        }
      }
    }
    planMaterialRows.value = [...generatedMaterials.values()]
    if (!planMaterialRemark.value) planMaterialRemark.value = '由订单款式用料自动生成'
  } catch (error) {
    if (token === draftGeneration) ElMessage.error(error?.response?.data?.message || error.message || '生成工序和领料单失败')
  } finally {
    if (token === draftGeneration) draftLoading.value = false
  }
}
function rebuildDraftRows() { return regenerateDraftRows(true) }

function buildPlanMaterialRow() {
  return {
    orderItemId: null, styleCode: '', processStage: form.prodProcess || null,
    materialId: null, materialCode: '', materialName: '',
    itemType: MATERIAL_REQ_TYPE.MAIN, part: '整件', color: '', unit: '米',
    qtyReq: 0, price: 0, warehouseId: defaultMaterialWarehouseId.value, remark: ''
  }
}
function addPlanMaterialRow() { planMaterialRows.value.push(buildPlanMaterialRow()) }
function removePlanMaterialRow(index) { planMaterialRows.value.splice(index, 1) }
function onPlanMaterialChange(row) {
  const material = materialMap.value[row.materialId]
  if (!material) return
  row.materialCode = material.matCode || ''
  row.materialName = material.matName || ''
  row.unit = material.unit || row.unit || '米'
  row.price = Number(material.stdPrice || 0)
}
function validateDraftBeforeSave() {
  if (!processRows.value.length) { ElMessage.warning('请至少保留一道计划工序'); return false }
  if (processRows.value.some(row => !String(row.processName || '').trim())) { ElMessage.warning('工序名称不能为空'); return false }
  if (processRows.value.some(row => Number(row.qtyPlan || 0) <= 0)) { ElMessage.warning('工序计划件数必须大于 0'); return false }
  if (!planMaterialRows.value.length) { ElMessage.warning('请至少保留一条领料明细'); return false }
  for (let i = 0; i < planMaterialRows.value.length; i++) {
    const row = planMaterialRows.value[i]
    if (!row.materialId) { ElMessage.warning(`领料第 ${i + 1} 行未选择物料`); return false }
    if (Number(row.qtyReq || 0) <= 0) { ElMessage.warning(`领料第 ${i + 1} 行申请数量必须大于 0`); return false }
    if (!row.warehouseId) { ElMessage.warning(`领料第 ${i + 1} 行未选择发料仓库`); return false }
  }
  return true
}

function planProcessPayload() {
  return processRows.value.map(row => ({
    orderItemId: row.orderItemId || null,
    processId: row.processId || null,
    styleProcessId: row.styleProcessId || null,
    processStage: Number(row.processStage || form.prodProcess || 0),
    processName: String(row.processName || '').trim(),
    processDesc: row.processDesc || '',
    qtyPlan: Number(row.qtyPlan || 0),
    price: Number(row.price || 0)
  }))
}
function planMaterialReqPayload() {
  return {
    reqNo: planMaterialReqNo.value,
    reqType: Number(planMaterialRows.value[0]?.itemType || MATERIAL_REQ_TYPE.MAIN),
    remark: planMaterialRemark.value,
    items: planMaterialRows.value.map(row => ({
      orderItemId: row.orderItemId || null,
      styleCode: row.styleCode || '',
      processStage: Number(row.processStage || form.prodProcess || 0),
      materialId: row.materialId,
      itemType: Number(row.itemType || MATERIAL_REQ_TYPE.MAIN),
      part: row.part || '整件',
      color: row.color || '',
      unit: row.unit || '',
      qtyReq: Number(row.qtyReq || 0),
      price: Number(row.price || 0),
      warehouseId: row.warehouseId,
      remark: row.remark || ''
    }))
  }
}
async function savePlan() {
  if (!validatePlanBeforeSave()) return
  if (!validateDraftBeforeSave()) return
  saving.value = true
  try {
    const payload = {
      ...form,
      orderItemIds: selectedOrderItemIds.value.map(Number),
      processRows: planProcessPayload(),
      materialReq: planMaterialReqPayload()
    }
    const response = editingId.value
      ? await updatePlan(editingId.value, payload)
      : await createPlan(payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存生产计划失败')
    ElMessage.success('生产计划、工序和领料单已保存')
    planVisible.value = false
    await load()
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '保存生产计划失败') }
  finally { saving.value = false }
}
async function removePlan(row) {
  try { await ElMessageBox.confirm('确认取消该生产计划吗？', '删除确认', { type: 'warning' }); const r = await deletePlan(row.id); if (r.data?.code !== 0) throw new Error(r.data?.message); ElMessage.success('取消成功'); await load() }
  catch (error) { if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '删除失败') }
}
async function releaseProduction(row) {  try {
    await ElMessageBox.confirm(`下发后只生成工序任务，并按工序上填写的物料信息自动生成领料单，不生成出库单、不扣库存。确认下发「${optionText(processStageOptions.value, row.prodProcess)}」工序任务？`, '下发生产确认', { type: 'warning' })
  } catch { return }
  saving.value = true
  try {
    const r = await releasePlan(row.id)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '下发生产失败')
    ElMessage.success('下发成功，已生成工序任务和领料单，请组长调整领料单后再确认领料')
    await load()
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '下发生产失败') }
  finally { saving.value = false }
}
// ===== 领料弹窗（单表 t_pl_material_req，按 req_no 聚合成一张单） =====
function openRequisition(row) { currentPlanRow.value = row; reqVisible.value = true; loadRequisitions() }
async function loadRequisitions() {
  reqLoading.value = true
  try {
    const keepReqNo = activeReqNo.value
    const r = await getMaterialReqs(currentPlanRow.value.id)
    reqList.value = r.data?.data || []
    if (reqList.value.length) {
      const target = reqList.value.find(x => x.reqNo === keepReqNo) || reqList.value[reqList.value.length - 1]
      selectReq(target)
    } else { startDraft() }
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '加载领料单失败') }
  finally { reqLoading.value = false }
}
function selectReq(req) { reqActive.value = JSON.parse(JSON.stringify(req)); activeReqNo.value = req.reqNo }
// 领料单查询：按输入的单号做模糊匹配，唯一命中即切换，多个只提示候选，不放下拉列表。
function matchedReqs() {
  const key = String(reqSearchNo.value || '').trim().toLowerCase()
  if (!key) return reqList.value
  return reqList.value.filter(r => String(r.reqNo || '').toLowerCase().includes(key))
}
const reqSearchHint = computed(() => {
  if (!reqList.value.length) return '该计划暂无领料单，点「新增领料单」开始录入'
  const key = String(reqSearchNo.value || '').trim()
  if (!key) return `共 ${reqList.value.length} 张领料单`
  const hits = matchedReqs()
  if (!hits.length) return '没有匹配的领料单'
  const names = hits.slice(0, 4).map(r => r.reqNo).join('、')
  return `匹配 ${hits.length} 张：${names}${hits.length > 4 ? ' 等' : ''}`
})
function onReqSearchInput() { /* 输入过程只刷新提示，不自动切换当前单据 */ }
function applyReqSearch() {
  const hits = matchedReqs()
  if (!hits.length) { ElMessage.warning('没有匹配的领料单'); return }
  if (hits.length > 1) {
    ElMessage.info(`匹配 ${hits.length} 张，请输入更完整的单号：` + hits.slice(0, 3).map(r => r.reqNo).join('、'))
    return
  }
  selectReq(hits[0]); reqSearchNo.value = hits[0].reqNo
}
function startDraft() {
  if (!planEditable.value) return
  reqActive.value = null; activeReqNo.value = null
  reqDraft.reqNo = null; reqDraft.reqType = 1; reqDraft.remark = ''; reqDraft.items = []
  // 直接落一行空白明细：主料/辅料、物料、数量、仓库都在行里填，最后统一点保存。
  addReqRow()
}
// 新增领料单：已展示的明细一律保留，新行插到列表第一行。
function newRequisition() {
  if (!planEditable.value) { ElMessage.warning('当前生产计划已完工、取消或驳回，不能再新增领料单'); return }
  if (reqActive.value) adoptActiveAsDraft()
  // 整张草稿都还是空行时不再叠加，避免连点堆出一排空白行。
  if (reqDraft.items.length && reqDraft.items.every(isBlankReqRow)) {
    ElMessage.info('列表第一行已经是空白行，直接填写即可')
    return
  }
  reqDraft.items.unshift(buildBlankReqRow(reqDraft.items[0]))
}
// 判断某行是否还是未录入的空白行。
function isBlankReqRow(row) {
  return !row.materialId && !Number(row.qtyReq || 0) && !String(row.color || '').trim()
}
// 把当前查看的单据整体拉进草稿：单据号沿用原值，保存时按行复用原主键与原行号。
function adoptActiveAsDraft() {
  if (!reqActive.value) return
  reqDraft.reqNo = reqActive.value.reqNo
  reqDraft.reqType = reqActive.value.reqType
  reqDraft.remark = reqActive.value.remark || ''
  reqDraft.items = (reqActive.value.items || []).map(buildDraftRowFromSaved)
  reqActive.value = null; activeReqNo.value = null
}
function editReqActive() { adoptActiveAsDraft() }
// 已保存行转草稿行：物料编码/名称优先用库里的快照，缺失时按物料主数据补齐。
function buildDraftRowFromSaved(it) {
  const material = it.materialId ? materialMap.value[it.materialId] : null
  const code = it.materialCode || material?.matCode || ''
  const name = it.materialName || material?.matName || ''
  return {
    id: it.id || null,
    materialId: it.materialId, materialCode: code, materialName: name,
    orderItemId: it.orderItemId || null, styleCode: it.styleCode || '', processStage: it.processStage || currentPlanRow.value?.prodProcess || null,
    materialText: [code, name].filter(Boolean).join(' '),
    itemType: it.itemType || it.reqType || 1,
    part: it.part || '整件', color: it.color || '', unit: it.unit || '',
    qtyReq: Number(it.qtyReq || 0), price: Number(it.price || 0),
    qtyIssued: Number(it.qtyIssued || 0), qtyReturned: Number(it.qtyReturned || 0),
    qtyShortage: Number(it.qtyShortage || 0), qtyShortageIssued: Number(it.qtyShortageIssued || 0), qtyShortageClosed: Number(it.qtyShortageClosed || 0),
    warehouseId: it.warehouseId, remark: it.remark || ''
  }
}
// 空白行：类型/单位/仓库沿用参考行，减少重复录入。
function buildBlankReqRow(base) {
  return {
    materialId: null, materialCode: '', materialName: '', materialText: '',
    itemType: base?.itemType || reqDraft.reqType || 1,
    part: '整件', color: '', unit: base?.unit || '米', qtyReq: 0, price: 0,
    warehouseId: base?.warehouseId || null, remark: ''
  }
}
function addReqRow() {
  const last = reqDraft.items[reqDraft.items.length - 1]
  reqDraft.items.push(buildBlankReqRow(last))
}
function removeReqRow(index) { reqDraft.items.splice(index, 1) }
function openMaterialPicker(index) {
  materialPickerIndex.value = index
  materialKeyword.value = ''
  const row = reqDraft.items[index]
  materialPicked.value = row && row.materialId ? (materialMap.value[row.materialId] || null) : null
  materialPickerVisible.value = true
}
function onMaterialRowPick(row) { if (row) materialPicked.value = row }
// 把物料主数据写回行：同步编码/名称/显示文本，单位与单价缺省时才带出。
function applyMaterialToRow(row, material) {
  if (!row || !material) return
  row.materialId = material.id
  row.materialCode = material.matCode || ''
  row.materialName = material.matName || ''
  row.materialText = [row.materialCode, row.materialName].filter(Boolean).join(' ')
  if (!row.unit) row.unit = material.unit || '米'
  if ((!row.price || Number(row.price) === 0) && material.stdPrice) row.price = Number(material.stdPrice)
}
function confirmMaterialPick() {
  const row = reqDraft.items[materialPickerIndex.value]
  if (!row || !materialPicked.value) return
  applyMaterialToRow(row, materialPicked.value)
  materialPickerVisible.value = false
}
// 手输物料：先按编码精确匹配，再按"编码 名称"模糊匹配；唯一命中即回填，多个只提示候选。
function matchMaterialByText(row) {
  const text = String(row.materialText || '').trim()
  if (!text) { row.materialId = null; row.materialCode = ''; row.materialName = ''; return }
  const lower = text.toLowerCase()
  const byCode = materialOptions.value.find(m => String(m.matCode || '').toLowerCase() === lower)
  if (byCode) { applyMaterialToRow(row, byCode); return }
  const hits = materialOptions.value.filter(m => `${m.matCode || ''} ${m.matName || ''}`.toLowerCase().includes(lower))
  if (!hits.length) {
    row.materialId = null
    ElMessage.warning(`未找到匹配「${text}」的物料，可点右侧「选择」从清单里挑`)
    return
  }
  if (hits.length === 1) { applyMaterialToRow(row, hits[0]); return }
  row.materialId = null
  const names = hits.slice(0, 3).map(m => [m.matCode, m.matName].filter(Boolean).join(' ')).join('、')
  ElMessage.warning(`匹配到 ${hits.length} 条，请输入更完整的编码或名称：${names}${hits.length > 3 ? ' 等' : ''}`)
}
// 改动物料文本即作废已选物料，避免文本与落库物料不一致。
function onMaterialTextInput(row) { row.materialId = null; row.materialCode = ''; row.materialName = '' }
function onDecimalInput(row, field) { const v = Number(String(row[field] ?? '').replace(/[^\d.]/g, '')); row[field] = Number.isFinite(v) ? v : 0 }
async function saveReqDraft() {
  if (!reqDraft.items.length) return ElMessage.warning('请至少添加一条领料明细')
  for (let i = 0; i < reqDraft.items.length; i++) {
    const it = reqDraft.items[i]
    if (!it.itemType) return ElMessage.warning(`第 ${i + 1} 行请选择主料或辅料`)
    if (!it.materialId) return ElMessage.warning(`第 ${i + 1} 行未选择物料`)
    if (!it.qtyReq || Number(it.qtyReq) <= 0) return ElMessage.warning(`第 ${i + 1} 行申请数量必须大于 0`)
    if (!it.warehouseId) return ElMessage.warning(`第 ${i + 1} 行未选择发料仓库`)
  }
  reqSaving.value = true
  try {
    const payload = {
      reqNo: reqDraft.reqNo,
      // 单据级类型取首行，行级类型才是真正落库的口径。
      reqType: Number(reqDraft.items[0]?.itemType || reqDraft.reqType || 1),
      remark: reqDraft.remark,
      items: reqDraft.items.map(it => ({
        id: it.id || null,
        materialId: it.materialId, itemType: it.itemType, part: it.part, color: it.color, unit: it.unit,
        orderItemId: it.orderItemId || null, styleCode: it.styleCode || '', processStage: it.processStage || currentPlanRow.value?.prodProcess || null,
        qtyReq: Number(it.qtyReq || 0), price: Number(it.price || 0),
        warehouseId: it.warehouseId, remark: it.remark
      }))
    }
    const r = await saveMaterialReq(currentPlanRow.value.id, payload)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '保存领料单失败')
    const savedReqNo = r.data?.data?.reqNo
    ElMessage.success('领料单已保存')
    await loadRequisitions()
    const target = reqList.value.find(x => x.reqNo === savedReqNo)
    if (target) selectReq(target)
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '保存领料单失败') }
  finally { reqSaving.value = false }
}
// 待出库：兼容旧流程。
function hintConfirmOut(req) {
  ElMessage.info(`出库单 ${req.stockOutNo} 已生成，请到「出入库流水」页面确认出库。`)
}
function pendingShortageOf(row) {
  return Math.max(0, num(row.qtyShortage) - num(row.qtyShortageIssued) - num(row.qtyShortageClosed))
}
function returnableOf(row) {
  return Math.max(0, num(row.qtyIssued) - num(row.qtyReturned))
}
// 组长/生产主管确认领料：按领料单生成领料出库单并扣库存；库存不足可选择修改领料单或登记欠料。
async function confirmPickReq(req) {
  try {
    await ElMessageBox.confirm(`确认领料单 ${req.reqNo}？将按当前数量生成领料出库单并扣减库存。`, '确认领料', { type: 'warning' })
  } catch { return }
  try {
    let r = await confirmPickMaterialReq(currentPlanRow.value.id, req.reqNo, false)
    if (r.data?.code !== 0) {
      const msg = r.data?.message || '确认领料失败'
      if (String(msg).includes('库存不足')) {
        try {
          await ElMessageBox.confirm(msg + ' 是否按可用库存生成出库单，并把不足部分登记为欠料？', '库存不足',
            { type: 'warning', confirmButtonText: '按可用库存领料并登记欠料', cancelButtonText: '去修改领料单' })
        } catch {
          editReqActive()
          return
        }
        r = await confirmPickMaterialReq(currentPlanRow.value.id, req.reqNo, true)
        if (r.data?.code !== 0) throw new Error(r.data?.message || '确认领料失败')
        ElMessage.success('已按可用库存领料，差额已登记欠料')
        await loadRequisitions()
        return
      }
      throw new Error(msg)
    }
    ElMessage.success('已确认领料并生成领料出库单')
    await loadRequisitions()
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '确认领料失败') }
}
// 继续领料：复制当前领料单物料生成新单，需求数量由操作人填写。
async function continueReq(req) {
  try {
    await ElMessageBox.confirm(`根据领料单 ${req.reqNo} 复制生成一张新领料单，物料明细沿用，数量由你填写。确认继续？`, '继续领料', { type: 'warning' })
  } catch { return }
  try {
    const r = await continueMaterialReq(currentPlanRow.value.id, req.reqNo)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '继续领料失败')
    const created = r.data?.data
    await loadRequisitions()
    const target = created?.reqNo ? reqList.value.find(x => x.reqNo === created.reqNo) : null
    if (target) {
      selectReq(target)
      editReqActive()
      ElMessage.success(`已生成新领料单 ${target.reqNo}，请填写数量并保存`)
    } else {
      ElMessage.success('已生成新领料单')
    }
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '继续领料失败') }
}
async function issueShortageReq(row) {
  const pending = pendingShortageOf(row)
  if (pending <= 0) return ElMessage.info('该行没有待处理欠料')
  try {
    const { value } = await ElMessageBox.prompt(`待处理欠料 ${numText(pending)}，请输入本次补发数量`, '补发欠料', {
      inputValue: String(pending),
      inputValidator: v => {
        const n = Number(v)
        if (!Number.isFinite(n) || n <= 0) return '请输入大于 0 的数量'
        if (n > pending) return `补发数量不能超过待处理欠料 ${numText(pending)}`
        return true
      }
    })
    const r = await issueMaterialShortage(currentPlanRow.value.id, row.id, Number(value))
    if (r.data?.code !== 0) throw new Error(r.data?.message || '补发欠料失败')
    ElMessage.success('欠料已补发出库')
    await loadRequisitions()
  } catch (error) { if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '补发欠料失败') }
}
async function closeShortageReq(row) {
  if (pendingShortageOf(row) <= 0) return ElMessage.info('该行没有待处理欠料')
  try {
    const { value } = await ElMessageBox.prompt(`确认核销该行待处理欠料 ${numText(pendingShortageOf(row))}？请输入核销原因`, '核销欠料', {
      inputPlaceholder: '如：不再需要补料 / 现场已处理', inputValidator: v => String(v || '').trim() ? true : '请填写核销原因'
    })
    const r = await closeMaterialShortage(currentPlanRow.value.id, row.id, value)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '核销欠料失败')
    ElMessage.success('欠料已核销')
    await loadRequisitions()
  } catch (error) { if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '核销欠料失败') }
}
async function returnReqRow(row) {
  const canReturn = returnableOf(row)
  if (canReturn <= 0) return ElMessage.info('该行没有可退数量')
  try {
    const { value } = await ElMessageBox.prompt(`当前可退数量 ${numText(canReturn)}，请输入本次退料数量`, '生产退料', {
      inputValue: String(canReturn),
      inputValidator: v => {
        const n = Number(v)
        if (!Number.isFinite(n) || n <= 0) return '请输入大于 0 的数量'
        if (n > canReturn) return `退料数量不能超过可退数量 ${numText(canReturn)}`
        return true
      }
    })
    const r = await returnMaterialReq(currentPlanRow.value.id, row.id, Number(value), '生产退料')
    if (r.data?.code !== 0) throw new Error(r.data?.message || '退料失败')
    ElMessage.success('退料成功，库存已回加')
    await loadRequisitions()
  } catch (error) { if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '退料失败') }
}
async function voidReq(req) {
  try {
    await ElMessageBox.confirm(`确认作废领料单 ${req.reqNo} 吗？`, '作废确认', { type: 'warning' })
    const r = await voidMaterialReq(currentPlanRow.value.id, req.reqNo)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '作废失败')
    ElMessage.success('已作废'); await loadRequisitions()
  } catch (error) { if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '作废失败') }
}
function resetRequisition() { reqList.value = []; reqActive.value = null; activeReqNo.value = null; reqSearchNo.value = ''; reqDraft.reqNo = null; reqDraft.items = [] }

// 展示辅助。
function unitName(id) { return unitOptions.value.find(item => Number(item.id) === Number(id))?.unitName || '—' }
function deptName(id) { return deptOptions.value.find(item => Number(item.id) === Number(id))?.deptName || '—' }
function staffName(id) { const item = staffOptions.value.find(x => Number(x.id) === Number(id)); return item ? item.staffName : '—' }
function customerName(orderId) {
  const order = orderMap.value[orderId]
  if (!order) return '—'
  return order.unitName || unitName(order.unitId)
}
function warehouseName(id) { const w = warehouseOptions.value.find(x => Number(x.id) === Number(id)); return w ? [w.whCode, w.whName].filter(Boolean).join(' ') : '—' }
function optionText(options, value) { return options.find(x => x.value === value)?.label || '—' }
function reqTypeText(v) { return optionText(reqTypeOptions.value, v) }
function reqStatusText(v) { return optionText(reqStatusOptions.value, v) }
function numText(value) { const n = Number(value || 0); return Number.isFinite(n) ? (Number.isInteger(n) ? n : n.toFixed(2)) : 0 }
function money(value) { return '¥' + Number(value || 0).toFixed(2) }
function num(value) { const n = Number(value || 0); return Number.isFinite(n) ? n : 0 }
const selectedOrderLabel = ref('')
function updateSelectedOrderLabel() { selectedOrderLabel.value = selectedOrder.value ? ((selectedOrder.value.orderNo || '') + (selectedOrder.value.unitId ? ' · ' + unitName(selectedOrder.value.unitId) : '')) : '' }
watch(selectedOrder, updateSelectedOrderLabel, { immediate: true })

onMounted(async () => {
  await loadOptions()
  await load()
  const orderId = Number(route.query.orderId)
  if (route.query.create === '1' && Number.isFinite(orderId) && orderId > 0) {
    await openCreateFromOrder(orderId)
  }
})
</script>

<style scoped>
.order-breadcrumb{margin:0 0 7px;color:#2b6cb0;font-size:12px}.filter-panel,.picker-filters{display:flex;flex-wrap:wrap;gap:10px}.filter-panel{margin-bottom:14px}.picker-filters{margin-bottom:14px}.table-panel{padding:0}.pager{margin:16px}.plan-form-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:0 18px}.plan-wide{grid-column:1/-1}@media(max-width:800px){.plan-form-grid{grid-template-columns:1fr}.plan-wide{grid-column:auto}}
.plan-filter-panel{padding:16px 18px}.filter-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:14px 20px;align-items:center;width:100%}.filter-item{display:flex;align-items:center;gap:8px;min-width:0}.filter-label{flex:0 0 64px;font-size:13px;color:#606266;white-space:nowrap;text-align:right}.filter-item :deep(.el-input),.filter-item :deep(.el-select),.filter-item :deep(.el-date-editor){flex:1;width:100%!important;min-width:0}.filter-actions-cell{display:flex;justify-content:flex-end;align-items:center;gap:10px;min-width:0}@media(max-width:1400px){.filter-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}
.req-toolbar{display:flex;align-items:center;gap:10px;margin-bottom:12px;flex-wrap:wrap}
.req-query{display:flex;align-items:center;gap:10px;margin-bottom:10px;flex-wrap:wrap}
.req-search-hint{font-size:12px;color:#909399}.req-meta{display:flex;align-items:center;margin-bottom:10px}.req-tip{margin-top:8px;color:#909399;font-size:12px}
.plan-detail-tabs{margin-top:8px;border-top:1px dashed #dcdfe6;padding-top:10px}.plan-process-block{margin-top:6px;border-top:1px dashed #dcdfe6;padding-top:12px}
.plan-process-head{display:flex;align-items:center;justify-content:space-between;margin-bottom:8px;font-size:13px;font-weight:600;color:#303133}
.plan-process-tip{margin-top:8px;color:#909399;font-size:12px;line-height:1.6}
.dept-picker{display:flex;gap:8px;width:100%}.dept-picker .el-input{flex:1}.process-desc{color:#65758a;font-size:12px;line-height:1.5;white-space:normal}
.plan-progress :deep(.el-progress-bar__inner){background:linear-gradient(90deg,#f87171,#fb923c)}
.plan-progress.tone-30 :deep(.el-progress-bar__inner){background:linear-gradient(90deg,#f59e0b,#facc15)}
.plan-progress.tone-50 :deep(.el-progress-bar__inner){background:linear-gradient(90deg,#38bdf8,#2563eb)}
.plan-progress.tone-70 :deep(.el-progress-bar__inner){background:linear-gradient(90deg,#34d399,#16a34a)}
.plan-progress.tone-low :deep(.el-progress__text){color:#ef4444}
.plan-progress.tone-30 :deep(.el-progress__text){color:#d97706}
.plan-progress.tone-50 :deep(.el-progress__text){color:#2563eb}
.plan-progress.tone-70 :deep(.el-progress__text){color:#16a34a}
.table-panel :deep(.el-table__footer td){font-weight:600;background:#f8fafc!important;color:#303133}
.quota-zero{color:#f56c6c;font-weight:600}
</style>
