<template>
  <section class="content-panel crud-panel">
    <div class="panel-heading">
      <div>
        <h3>{{ config.title }}</h3>
        <p>{{ config.description }}</p>
      </div>
      <div class="panel-heading-actions">
        <template v-for="btn in config.toolbarActions || []" :key="btn.key">
          <el-button
            v-if="canToolbarAction(btn)"
            :type="btn.btn || 'primary'"
            :plain="btn.plain === true"
            @click="toolbarHandlers[btn.key] && toolbarHandlers[btn.key]()"
          >{{ btn.text }}</el-button>
        </template>
        <el-button v-if="!config.hideAdd && canAction(PERMISSION_ACTION.ADD)" type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon>
          {{ createButtonLabel }}
        </el-button>
      </div>
    </div>

    <div class="table-toolbar" :class="{ 'stage-task-toolbar': isStageTaskPanel }">
      <div v-if="!config.hideKeywordSearch" class="filter-field filter-field-keyword">
        <span v-if="config.keywordLabel" class="filter-label">{{ config.keywordLabel }}</span>
        <el-input
          v-model="keyword"
          class="search-input"
          clearable
          :placeholder="keywordPlaceholder"
          @keyup.enter="search"
          @clear="search"
        />
      </div>
      <template v-for="field in config.filters || []" :key="field.prop">
        <div v-if="field.type === 'select'" class="filter-field">
          <span class="filter-label">{{ field.label }}</span>
          <el-select
            v-model="filterValues[field.prop]"
            class="ledger-filter"
            clearable
            filterable
            :placeholder="field.placeholder || ('请选择' + field.label)"
            @change="search"
          >
            <el-option
              v-for="option in filterOptions(field)"
              :key="option.value"
              :label="option.label"
              :value="option.value"
            />
          </el-select>
        </div>
        <div v-else-if="field.type === 'input'" class="filter-field">
          <span class="filter-label">{{ field.label }}</span>
          <el-input
            v-model="filterValues[field.prop]"
            class="ledger-filter"
            clearable
            :placeholder="field.placeholder || ('请输入' + field.label)"
            @keyup.enter="search"
            @clear="search"
          />
        </div>
        <div v-else-if="field.type === 'daterange'" class="filter-field">
          <span class="filter-label">{{ field.label }}</span>
          <el-date-picker
            v-model="filterValues[field.prop]"
            class="ledger-date-filter"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            unlink-panels
            @change="search"
          />
        </div>
        <el-switch
          v-else-if="field.type === 'switch'"
          v-model="filterValues[field.prop]"
          :active-text="field.label"
          class="ledger-switch"
          @change="search"
        />
      </template>
      <div class="filter-actions">
        <el-button type="primary" plain @click="search">查询</el-button>
        <el-button @click="resetSearch">重置</el-button>
        <div class="table-toolbar-actions">
          <span class="record-count">共 {{ total }} 条</span>
        </div>
      </div>
    </div>

    <div v-if="config.summaryApi" v-loading="summaryLoading" class="ledger-summary">
      <div class="ledger-summary-item">
        <span>含税合计</span>
        <strong>{{ formatMoney(summary?.taxInclusiveTotal) }}</strong>
      </div>
      <div class="ledger-summary-item">
        <span>未税合计</span>
        <strong>{{ formatMoney(summary?.amountTotal) }}</strong>
      </div>
      <div class="ledger-summary-item">
        <span>已收付</span>
        <strong>{{ formatMoney(summary?.settledTotal) }}</strong>
      </div>
      <div class="ledger-summary-item">
        <span>未收付</span>
        <strong>{{ formatMoney(summary?.balanceTotal) }}</strong>
      </div>
      <div class="ledger-summary-item ledger-summary-overdue">
        <span>逾期 {{ summary?.overdueCount || 0 }} 笔</span>
        <strong>{{ formatMoney(summary?.overdueTotal) }}</strong>
      </div>
      <div class="ledger-summary-item">
        <span>30天内到期 {{ summary?.dueSoonCount || 0 }} 笔</span>
        <strong>{{ formatMoney(summary?.dueSoonTotal) }}</strong>
      </div>
    </div>

    <div v-if="isWageReportPanel" v-loading="wageSummaryLoading" class="ledger-summary">
      <div class="ledger-summary-item">
        <span>报工条数</span>
        <strong>{{ wageSummary.count || 0 }}</strong>
      </div>
      <div class="ledger-summary-item">
        <span>合计件数</span>
        <strong>{{ numberText(wageSummary.qty) }}</strong>
      </div>
      <div class="ledger-summary-item">
        <span>合计工资</span>
        <strong>{{ formatMoney(wageSummary.amount) }}</strong>
      </div>
      <div class="ledger-summary-item ledger-summary-overdue">
        <span>涉及小组 {{ wageDeptSummary.length }} 个</span>
        <strong>{{ wageDeptSummary.map(d => d.deptName + ' ' + formatMoney(d.amount)).join(' · ') || '—' }}</strong>
      </div>
    </div>

    <el-table ref="tableRef" v-loading="loading" :data="rows" row-key="id" border :empty-text="emptyText" :row-class-name="rowClassName" @selection-change="onRowSelectionChange">
      <el-table-column v-if="config.selectable" type="selection" width="46" :selectable="rowSelectable" />
      <el-table-column
        v-for="column in visibleColumns"
        :key="column.prop"
        :prop="column.prop"
        :label="column.label"
        :width="column.fixedWidth ? column.width : undefined"
        :min-width="column.minWidth || column.width || 100"
        show-overflow-tooltip
      >
        <template #default="{ row }">
          <span v-if="column.when && !column.when(row)">—</span>
          <el-tag v-else-if="column.type === 'status'" :type="row[column.prop] === 1 ? 'success' : 'info'" effect="light">
            {{ row[column.prop] === 1 ? '启用' : '停用' }}
          </el-tag>
          <el-tag v-else-if="column.type === 'yesNo'" :type="row[column.prop] === 1 ? 'success' : 'info'" effect="light">
            {{ row[column.prop] === 1 ? '是' : '否' }}
          </el-tag>
          <el-tag
            v-else-if="column.type === 'option'"
            :type="column.flowKey ? tagTypeOf(column.flowKey, row[column.prop]) : 'info'"
            :effect="column.flowKey ? 'light' : 'plain'"
            :class="column.flowKey ? 'flow-tag flow-tag-' + String(column.flowKey).toLowerCase() + '-' + row[column.prop] : ''"
          >
            {{ optionLabel(column, row[column.prop]) }}
          </el-tag>
          <span v-else-if="column.type === 'money'">{{ formatMoney(row[column.prop]) }}</span>
          <span v-else-if="column.type === 'fileSize'">{{ formatFileSize(row[column.prop]) }}</span>
          <span v-else-if="column.type === 'datetime'">{{ formatDateTime(row[column.prop]) }}</span>
          <div
            v-else-if="column.type === 'progress'"
            :class="['task-progress', taskProgressTone(row)]"
          >
            <el-progress :percentage="taskProgressRate(row)" :stroke-width="10" />
          </div>
          <span v-else-if="column.type === 'compute'" :class="{ 'count-strong': column.compute === 'deptMemberCount' || column.compute === 'rolePageCount' || column.compute === 'roleStaffCount' }">
            {{ computedCell(column, row) }}
          </span>
          <span v-else-if="lookupKeyForColumn(column, row)">
            {{ cellLookupLabel(column, row) }}
          </span>
          <el-link
            v-else-if="column.type === 'sourceLink' && sourceDetailPath(row)"
            type="primary"
            :underline="false"
            @click="openSourceDetail(row)"
          >{{ display(row[column.prop]) }}</el-link>
          <el-link
            v-else-if="column.type === 'link' && config.detailPath"
            type="primary"
            :underline="false"
            @click="openDetail(row)"
          >{{ display(row[column.prop]) }}</el-link>
          <span v-else>{{ display(row[column.prop]) }}</span>
        </template>
      </el-table-column>

      <el-table-column v-if="!config.hideOperation" label="操作" fixed="right" :width="operationWidth" align="center">
        <template #default="{ row }">
          <div class="operation-group">
            <button
              v-for="action in rowActions(row)"
              :key="action.key"
              type="button"
              class="operation-chip"
              :class="'is-' + (action.btn || 'primary')"
              @click.stop="rowHandlers[action.key] && rowHandlers[action.key](row)"
            >{{ action.text }}</button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="current"
      v-model:page-size="size"
      class="pager"
      background
      layout="total, sizes, prev, pager, next, jumper"
      :page-sizes="[10, 20, 50, 100]"
      :total="total"
      @current-change="load"
      @size-change="search"
    />

    <el-dialog v-model="orderBillVisible" title="按订单生成工资单" width="540px" destroy-on-close>
      <el-alert type="info" :closable="false" show-icon class="order-bill-tip"
                title="只汇总该订单下「已确认」的报工，每人生成一张工资单（草稿），生成后这些报工记为已结算，不会重复计算。" />
      <el-form label-width="80px" style="margin-top: 12px">
        <el-form-item label="订单" required>
          <el-select v-model="orderBillForm.orderId" filterable placeholder="选择已完工的订单" style="width: 100%">
            <el-option v-for="order in finishedOrders" :key="order.id"
                       :label="(order.orderNo || '') + (order.orderName ? ' · ' + order.orderName : '')"
                       :value="order.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="orderBillForm.remark" placeholder="选填" maxlength="100" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="orderBillVisible = false">取消</el-button>
        <el-button type="primary" :loading="orderBillLoading" @click="doGenerateBillsByOrder">生成工资单</el-button>
      </template>
    </el-dialog>
  </section>

  <el-dialog
    v-model="dialogVisible"
    :title="(editingId ? '编辑' : '新增') + entityName"
    :width="supportsOwnerBanks ? '1180px' : (isStageTaskPanel ? '980px' : '760px')"
    destroy-on-close
  >
    <p class="form-hint">带 * 的字段为必填项，关联对象请直接从下拉列表选择。</p>
    <el-form :model="form" label-position="top">
      <div class="form-grid">
        <el-form-item
          v-for="field in visibleFormFields"
          :key="field.prop"
          :label="fieldLabel(field)"
          :required="field.required && !isAutoCodeField(field)"
          :class="{ 'form-item-wide': isWideField(field) }"
        >
          <div v-if="isDeptLeaderField(field)" class="picker-field">
            <el-input
              :model-value="deptLeaderDisplay"
              readonly
              placeholder="点击选择负责人"
              class="picker-trigger"
              @click="deptLeaderPickerVisible = true"
            />
            <el-button v-if="form.leaderStaffId" link type="primary" @click="form.leaderStaffId = null">清空</el-button>
          </div>

          <el-select
            v-else-if="isDeviceFactoryField(field)"
            v-model="form[field.prop]"
            filterable
            :disabled="isFieldDisabled(field) || !isAllCompaniesLogin"
            placeholder="请选择归属分厂"
            style="width: 100%"
            @change="onFieldChange(field, $event)"
          >
            <el-option v-for="item in deviceFactoryOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>

          <el-select
            v-else-if="field.type === 'company'"
            v-model="form[field.prop]"
            filterable
            :disabled="isFieldDisabled(field) || !isAllCompaniesLogin || !!editingId"
            placeholder="请选择所属公司"
            style="width: 100%"
            @change="onFieldChange(field, $event)"
          >
            <el-option v-for="item in formCompanyOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>

          <el-select
            v-else-if="lookupKeyForField(field)"
            v-model="form[field.prop]"
            filterable
            clearable
            :filter-method="onLookupFilter"
            :multiple="!!field.multiple"
            collapse-tags
            collapse-tags-tooltip
            :disabled="isFieldDisabled(field) || (isDeviceDeptField(field) && !form.factoryId)"
            :loading="lookupLoading"
            :placeholder="lookupFieldPlaceholder(field)"
            style="width: 100%"
            @visible-change="visible => { if (!visible) resetLookupQuery() }"
            @change="onFieldChange(field, $event)"
          >
            <el-option
              v-for="item in lookupItems(field)"
              :key="item.id"
              :label="optionLabelForLookup(lookupKeyForField(field), item)"
              :value="item.id"
            />
          </el-select>

          <el-input-number
            v-else-if="field.type === 'number'"
            v-model="form[field.prop]"
            :min="0"
            :disabled="isFieldDisabled(field)"
            :precision="inputPrecision(field)"
            :step="inputStep(field)"
            style="width: 100%"
          />

          <el-select
            v-else-if="field.type === 'select'"
            v-model="form[field.prop]"
            style="width: 100%"
            :disabled="isFieldDisabled(field)"
            clearable
            :multiple="!!field.multiple"
            :filterable="!!field.filterable || !!field.allowCreate"
            :allow-create="!!field.allowCreate"
            :default-first-option="!!field.allowCreate"
          >
            <el-option v-for="option in resolveOptions(field)" :key="option.value" :label="option.label" :value="option.value" />
          </el-select>

          <el-date-picker
            v-else-if="isDateField(field) || field.type === 'year'"
            v-model="form[field.prop]"
            :disabled="isFieldDisabled(field)"
            :type="pickerType(field)"
            :value-format="pickerValueFormat(field)"
            :placeholder="field.type === 'year' ? '请选择年份' : '请选择日期'"
            style="width: 100%"
          />

          <el-input
            v-else-if="isAutoCodeField(field)"
            v-model="form[field.prop]"
            disabled
            class="auto-code-input"
            :placeholder="'由系统自动生成，无需填写'"
          />

          <el-input
            v-else-if="field.type === 'textarea'"
            v-model="form[field.prop]"
            type="textarea"
            :disabled="isFieldDisabled(field)"
            :rows="3"
            :placeholder="'请输入' + fieldLabel(field)"
          />

          <el-input
            v-else
            v-model="form[field.prop]"
            clearable
            :disabled="isFieldDisabled(field)"
            :placeholder="'请输入' + fieldLabel(field)"
            @change="onFieldChange(field, form[field.prop])"
          />
        </el-form-item>
      </div>
    </el-form>
    <!-- 员工档案：角色、部门以独立两行展示，点击弹出勾选框（与列表“角色”操作一致） -->
    <div v-if="config.key === 'staffs' && Number(form.status) === 0" class="staff-unenabled-tip">
      该账号为「未启用」状态，暂时不能授权角色；请先将员工状态改为试用或在职，再绑定部门和角色，保存后员工即可登录。
    </div>
    <div v-if="staffRelationRows.length" class="staff-relation-block">
      <div v-for="field in staffRelationRows" :key="field.prop" class="staff-relation-row">
        <span class="staff-relation-label">{{ field.label }}</span>
        <div class="relation-trigger staff-relation-value" :class="{ 'is-disabled': isFieldDisabled(field) }" @click="openStaffRelationPicker(field)">
          <template v-if="staffRelationSelected(field).length">
            <el-tag
              v-for="item in staffRelationSelected(field)"
              :key="item.id"
              size="small"
              closable
              :disable-transitions="true"
              @close.stop="removeStaffRelation(field, item.id)"
            >{{ item.label }}</el-tag>
          </template>
          <span v-else class="relation-placeholder">点击选择{{ field.label }}</span>
        </div>
        <el-button link type="primary" :disabled="isFieldDisabled(field)" @click="openStaffRelationPicker(field)">选择</el-button>
      </div>
    </div>
    <BankAccountEditor
      v-if="supportsOwnerBanks"
      ref="bankEditorRef"
      v-model="bankRows"
      :loading="bankLoading"
      :saving="bankSaving"
      :save-disabled="!editingId"
      :owner-name="ownerBankName"
      @save="saveOwnerBanks"
    />
    <!-- 工序任务编辑时直接展示该计划工序/小工序及工序说明，并提供领料操作入口 -->
    <div v-if="isStageTaskPanel && editingId" v-loading="taskDetailLoading" class="task-detail-block">
      <div class="task-detail-head">
        <span class="task-detail-title">工序与小工序（含工序说明）</span>
      </div>
      <el-table :data="taskDetailRows" size="small" border max-height="240" empty-text="暂无工序/小工序明细">
        <el-table-column type="index" label="#" width="46" />
        <el-table-column prop="subName" label="工序/小工序" width="130" />
        <el-table-column prop="processDesc" label="工序说明" min-width="260">
          <template #default="{ row }">{{ row.processDesc || '暂无工序说明' }}</template>
        </el-table-column>
        <el-table-column prop="qtyPlan" label="计划数量" width="88" align="right" />
        <el-table-column prop="qtyDone" label="已完成" width="82" align="right" />
        <el-table-column prop="price" label="单价" width="78" align="right" />
        <el-table-column label="状态" width="88" align="center">
          <template #default="{ row }">{{ taskProcessStatusText(row.status) }}</template>
        </el-table-column>
      </el-table>
      <div class="task-detail-head task-detail-head-sub">
        <span class="task-detail-title">领料单</span>
        <el-button size="small" type="warning" @click="openEditMaterial">领料操作</el-button>
      </div>
      <el-table :data="taskEditMaterials" size="small" border max-height="190" empty-text="该计划还没有领料单">
        <el-table-column prop="reqNo" label="领料单号" min-width="150" />
        <el-table-column label="状态" width="92">
          <template #default="{ row }">
            <el-tag :type="reqTagType(row.status)" effect="light" size="small">{{ reqStatusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="明细" width="68" align="center">
          <template #default="{ row }">{{ (row.items || []).length }} 行</template>
        </el-table-column>
        <el-table-column label="申领量" width="90" align="right">
          <template #default="{ row }">{{ numberText(sumQty(row)) }}</template>
        </el-table-column>
        <el-table-column label="出库单号" min-width="140">
          <template #default="{ row }">{{ row.stockOutNo || '—' }}</template>
        </el-table-column>
      </el-table>
    </div>
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </div>
    </template>
  </el-dialog>

  <el-dialog v-model="materialVisible" :title="materialTitle" width="920px" append-to-body destroy-on-close>
    <div class="material-bar">
      <span class="material-hint">
        该计划下的全部领料单。已出库的单默认勾选，点击「确认领料」后状态变为「已领料」；
        同一物料/仓库/颜色在生成出库计划时已自动合并，不会重复生成出库单；未出库的请在出入库流水里先确认出库。
      </span>
      <el-button size="small" @click="refreshMaterials">刷新</el-button>
    </div>
    <el-table
      ref="materialTableRef"
      v-loading="materialLoading"
      :data="materialRows"
      border
      size="small"
      empty-text="该计划还没有领料单"
      @selection-change="onMaterialSelectionChange"
    >
      <el-table-column type="selection" width="46" :selectable="materialSelectable" />
      <el-table-column type="expand">
        <template #default="{ row }">
          <div class="material-items">
            <el-table :data="row.items || []" size="small" border>
              <el-table-column label="#" type="index" width="42" />
              <el-table-column label="物料" min-width="170">
                <template #default="{ row: item }">{{ item.materialCode || '' }} {{ item.materialName || '' }}</template>
              </el-table-column>
              <el-table-column label="类型" width="76">
                <template #default="{ row: item }">{{ itemTypeText(item.itemType || item.reqType) }}</template>
              </el-table-column>
              <el-table-column prop="part" label="部位" width="90" />
              <el-table-column prop="color" label="颜色" width="90" />
              <el-table-column prop="unit" label="单位" width="70" />
              <el-table-column prop="qtyReq" label="申请量" width="90" />
              <el-table-column prop="qtyIssued" label="实发量" width="90" />
              <el-table-column label="金额" width="96">
                <template #default="{ row: item }">{{ money(item.amount) }}</template>
              </el-table-column>
            </el-table>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="reqNo" label="领料单号" min-width="160" />
      <el-table-column label="类型" width="76">
        <template #default="{ row }">{{ itemTypeText(row.reqType) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="96">
        <template #default="{ row }">
          <el-tag :type="reqTagType(row.status)" effect="light">{{ reqStatusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="明细" width="70" align="center">
        <template #default="{ row }">{{ (row.items || []).length }} 行</template>
      </el-table-column>
      <el-table-column label="申领量" width="96" align="right">
        <template #default="{ row }">{{ numberText(sumQty(row)) }}</template>
      </el-table-column>
      <el-table-column label="金额" width="110" align="right">
        <template #default="{ row }">{{ money(sumAmount(row)) }}</template>
      </el-table-column>
      <el-table-column prop="stockOutNo" label="出库单号" min-width="150" />
    </el-table>
    <template #footer>
      <div class="dialog-footer">
        <span class="material-selected">已选 {{ materialSelection.length }} 张</span>
        <el-button @click="materialVisible = false">关闭</el-button>
        <el-button type="primary" :loading="materialConfirming" @click="confirmMaterials">确认领料</el-button>
      </div>
    </template>
  </el-dialog>

  <FinPlanRelationDialog
    v-model="financeRelationVisible"
    :target-type="financeRelationTargetType"
    :target="financeRelationTarget"
    @saved="load"
  />
  <FinSettleActionDialog
    v-model="finSettleActionVisible"
    :mode="finSettleActionMode"
    :target="finSettleActionTarget"
    @saved="load"
  />
  <FinAdjustDialog v-model="finAdjustVisible" :target="finFlowTarget" @saved="load" />
  <FinInvoiceDialog v-model="finInvoiceVisible" :target="finFlowTarget" @saved="load" />
  <FinBatchInvoiceDialog v-model="finBatchInvoiceVisible" :targets="finBatchInvoiceTargets" @saved="afterBatchInvoiceSaved" />
  <FinFlowDetailDialog v-model="finFlowDetailVisible" :target="finFlowTarget" />
  <FinQuickRecordDialog v-model="finQuickVisible" :flow-type="finQuickFlowType" @saved="load" />
  <FinLedgerCreateDialog v-model="finLedgerCreateVisible" :flow-type="finLedgerCreateType" @saved="load" />
  <FinSettleItemsDialog v-model="finSettleItemsVisible" :target="finSettleTarget" />
  <RolePermissionDialog
    v-model="permissionVisible"
    :role="activeRole"
    :pages="lookupRecords('pages')"
    :permissions="lookupRecords('permissions')"
    @saved="afterRelationSaved"
  />
  <RoleStaffAuthDialog
    v-model="roleStaffAuthVisible"
    :role="activeRole"
    @saved="afterRelationSaved"
  />
  <StaffRoleDialog
    v-model="staffRoleVisible"
    :staff="activeStaff"
    :roles="lookupRecords('roles')"
    :staff-roles="lookupRecords('staffRoles')"
    @saved="afterRelationSaved"
  />
  <MultiCheckDialog
    v-model="staffRelationPickerVisible"
    :title="staffRelationPickerTitle"
    :hint="staffRelationPickerHint"
    :search-placeholder="staffRelationPickerPlaceholder"
    :options="staffRelationPickerOptions"
    :selected="staffRelationPickerSelected"
    @confirm="applyStaffRelationPicker"
  />
  <LookupPickerDialog
    v-model="deptLeaderPickerVisible"
    title="选择部门负责人"
    :rows="lookupRecords('staffs')"
    :columns="deptLeaderColumns"
    :filters="deptLeaderFilters"
    :selected-key="form.leaderStaffId"
    @confirm="selectDeptLeader"
  />
  <RowQrDialog
    v-model="qrVisible"
    :title="qrTitle"
    :rows="qrRows"
    :payload="qrPayload"
  />
  <DeviceDispatchDialog v-if="config.key === 'devices'" ref="deviceDispatchDialogRef" @saved="load" />
  <DeviceRepairDialog v-if="config.key === 'devices'" ref="deviceRepairDialogRef" @saved="load" />
  <MatterRelationDialog v-if="config.key === 'misc-orders'" ref="matterRelationDialogRef" @saved="load" />
  <!-- 阶段工序任务查看工序：卡片化展示工序/小工序说明，无需进入编辑明细 -->
  <ProcessReadingDialog
    v-model="processViewVisible"
    :title="'查看工序' + (processViewRow?.taskNo ? ' - ' + processViewRow.taskNo : '')"
    :subtitle="processViewSubtitle"
    :rows="processViewRows"
    :loading="processViewLoading"
    :show-groups="false"
    empty-text="该工序任务暂无工序/小工序明细"
  />
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { createOne, deleteOne, getPage, updateOne } from '../api/crud'
import http from '../api/http'
import { confirmPickBatch, getMaterialReqs, getTaskDetail, pickupTask, startTask, finishTask } from '../api/productionPlans'
import {
  confirmReports, generateBillsByOrder, generateWageBills, getBillEligibleOrders, getReportSummary,
  rejectReports, revokeConfirmReports, submitBillsToFinance
} from '../api/wageReports'
import { copyStyles as copyStyleApi } from '../api/styles'
import { resolveOptions, loadOptions, enumOptions, dictOptions } from '../utils/options'
// 状态颜色统一由 flowRules 维护，页面不再各自维护状态色表。
import { actionsOf as flowActionsOf, tagTypeOf } from '../config/flowRules'
import {
  idLookupMap, loadLookupData, lookupLabel, optionLabel as lookupOptionLabel
} from '../api/lookups'
import RolePermissionDialog from './RolePermissionDialog.vue'
import RoleStaffAuthDialog from './RoleStaffAuthDialog.vue'
import FinPlanRelationDialog from './FinPlanRelationDialog.vue'
import ProcessReadingDialog from './ProcessReadingDialog.vue'
import FinSettleActionDialog from './FinSettleActionDialog.vue'
import FinAdjustDialog from './FinAdjustDialog.vue'
import FinInvoiceDialog from './FinInvoiceDialog.vue'
import FinBatchInvoiceDialog from './FinBatchInvoiceDialog.vue'
import FinFlowDetailDialog from './FinFlowDetailDialog.vue'
import FinQuickRecordDialog from './FinQuickRecordDialog.vue'
import FinLedgerCreateDialog from './FinLedgerCreateDialog.vue'
import FinSettleItemsDialog from './FinSettleItemsDialog.vue'
import StaffRoleDialog from './StaffRoleDialog.vue'
import MultiCheckDialog from './MultiCheckDialog.vue'
import BankAccountEditor from './BankAccountEditor.vue'
import DeviceDispatchDialog from './DeviceDispatchDialog.vue'
import DeviceRepairDialog from './DeviceRepairDialog.vue'
import MatterRelationDialog from './MatterRelationDialog.vue'
import LookupPickerDialog from './LookupPickerDialog.vue'
import RowQrDialog from './RowQrDialog.vue'
import { getPermissions, getStoredUser, hasPermission } from '../utils/auth'
import { getSelectableCompanies, getSelectedCompanyId, isCrossCompanyUser } from '../utils/company'
import { permissionResource } from '../utils/permissions'
import { authScopeLabel, FIN_FLOW_STATUS, FIN_FLOW_TYPE, ORDER_STATUS, PERMISSION_ACTION } from '../constants/business'

const props = defineProps({
  config: { type: Object, required: true }
})
const router = useRouter()
const route = useRoute()
const currentResource = computed(() => permissionResource(route.path, route.query))
const canAction = action => hasPermission(currentResource.value, action)
// 顶部批量按钮同样按配置的动作权限控制，未配置 permission 的按钮保持默认展示。
const canToolbarAction = btn => {
  if (!btn.permission) return true
  const resource = btn.resource ? btn.resource : currentResource.value
  const actions = Array.isArray(btn.permission) ? btn.permission : [btn.permission]
  return actions.some(action => hasPermission(resource, action))
}
// 仅系统管理员角色可以授权员工角色；前端隐藏无权限字段，后端仍会二次校验。
const isAdminUser = () => {
  const roles = getStoredUser()?.roles || []
  return roles.map(item => String(item).toUpperCase()).includes('ADMIN') || getPermissions().includes('*:*')
}
// 表单“所属公司”字段：非跨公司账号固定为本人所属公司；跨公司账号默认当前顶栏所选公司，
// 全部公司视图下优先回落到登录人所属公司，再回落到第一个可选公司。
const loginUser = getStoredUser() || {}
const isCrossCompanyLogin = isCrossCompanyUser(loginUser)
const selectedLoginCompanyId = getSelectedCompanyId(loginUser)
// 只有跨公司账号处于「全部公司」视图时才能在表单选择所属公司；指定公司视图强制当前公司。
const isAllCompaniesLogin = isCrossCompanyLogin && selectedLoginCompanyId === 0
const formCompanyOptions = getSelectableCompanies(loginUser)
  .map(item => ({ id: Number(item.id), name: item.name || '未命名公司' }))
function defaultCompanyId() {
  if (selectedLoginCompanyId && selectedLoginCompanyId > 0) return selectedLoginCompanyId
  const homeCompanyId = Number(loginUser?.companyId || 0)
  if (homeCompanyId > 0) return homeCompanyId
  return formCompanyOptions.length ? Number(formCompanyOptions[0].id) : null
}
const visibleFormFields = computed(() => {
  const fields = (props.config.fields || [])
    .filter(field => !field.adminOnly || isAdminUser())
    // 新增时隐藏借用/归还等后续业务字段，编辑时再展示以支持修改。
    .filter(field => !(field.hideOnCreate && !editingId.value))
    // 按当前表单值动态显示/隐藏字段，例如其他事项仅固定消费显示周期、仅风险事项显示风险等级和说明。
    .filter(field => !field.visibleWhen || field.visibleWhen(form))
    // 员工的所属部门/角色改为编辑弹窗下方独立两行，不再占表单网格
    .filter(field => !isStaffRelationField(field))
  if (props.config.key !== 'devices') return fields
  // 设备台账：归属分厂已代表所属公司，隐藏重复的“所属公司”，并按先选分厂再选归属部门的顺序置顶。
  const deviceFields = fields.filter(field => field.prop !== 'companyId')
  const factoryField = deviceFields.filter(field => field.prop === 'factoryId')
  const deptField = deviceFields.filter(field => field.prop === 'deptId')
  const restFields = deviceFields.filter(field => !['factoryId', 'deptId'].includes(field.prop))
  return [...factoryField, ...deptField, ...restFields]
})

// 员工编辑弹窗下方固定的两行关联配置：角色、部门（按权限决定角色行是否显示）。
const staffRelationRows = computed(() => {
  if (props.config.key !== 'staffs') return []
  const order = { roleIds: 0, deptIds: 1 }
  return (props.config.fields || []).filter(field => isStaffRelationField(field))
    .filter(field => !field.adminOnly || isAdminUser())
    .sort((a, b) => (order[a.prop] ?? 9) - (order[b.prop] ?? 9))
})

// 单位、供应商在同一新增/编辑弹框内维护多条银行账户。
const supportsOwnerBanks = computed(() => ['units', 'suppliers'].includes(props.config.key))
const bankResource = computed(() => props.config.key === 'units' ? 'units' : 'suppliers')
const ownerBankName = computed(() => props.config.key === 'units' ? form.unitName : form.supName)

const rows = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const keyword = ref('')
const loading = ref(false)
const filterValues = reactive({})
// 关键字搜索实际匹配的字段名：配置里 keywordField 可能是下划线或驼峰，统一转成列文案提示用户。
const keywordColumnLabel = computed(() => {
  const raw = String(props.config.keywordField || '')
  if (!raw) return ''
  const camel = raw.replace(/_([a-z])/g, (_, ch) => ch.toUpperCase())
  const column = (props.config.columns || []).find(item => item.prop === camel || item.prop === raw)
  return column?.label || props.config.keywordLabel || ''
})
const keywordPlaceholder = computed(() => props.config.searchPlaceholder
  || (keywordColumnLabel.value ? '按' + keywordColumnLabel.value + '搜索' : '搜索' + props.config.title))
// 当前是否带有任一查询条件：有条件下空表提示“没有符合条件的数据”，无条件用模块默认空文案。
const hasActiveFilter = computed(() => String(keyword.value || '').trim() !== ''
  || (props.config.filters || []).some(field => {
    const value = filterValues[field.prop]
    if (Array.isArray(value)) return value.some(item => item !== '' && item !== null && item !== undefined)
    if (typeof value === 'boolean') return value
    return value !== '' && value !== null && value !== undefined
  }))
const emptyText = computed(() => {
  if (hasActiveFilter.value) return '没有符合条件的数据，可调整筛选或点击「重置」'
  return props.config.emptyText || '暂无数据，点击右上角新增'
})
const summary = ref(null)
const summaryLoading = ref(false)
const saving = ref(false)
const lookupLoading = ref(false)
// 关联下拉框当前输入的关键字，用于按名称/编码筛选选项（下拉关闭时清空）
const lookupQuery = ref('')
const dialogVisible = ref(false)
const permissionVisible = ref(false)
const roleStaffAuthVisible = ref(false)
const staffRoleVisible = ref(false)
const editingId = ref(null)
const activeRole = ref(null)
const activeStaff = ref(null)
const bankRows = ref([])
const bankLoading = ref(false)
const bankSaving = ref(false)
const bankEditorRef = ref(null)
const financeRelationVisible = ref(false)
const financeRelationTargetType = ref('plan')
const financeRelationTarget = ref(null)
const finSettleActionVisible = ref(false)
const finSettleActionMode = ref('receipt')
const finSettleActionTarget = ref(null)
const finAdjustVisible = ref(false)
const finInvoiceVisible = ref(false)
const finBatchInvoiceVisible = ref(false)
const finBatchInvoiceTargets = ref([])
const tableRef = ref(null)
const finFlowDetailVisible = ref(false)
const finFlowTarget = ref(null)
const finQuickVisible = ref(false)
const finQuickFlowType = ref(3)
const finLedgerCreateVisible = ref(false)
const finLedgerCreateType = ref(1)
const finSettleItemsVisible = ref(false)
const finSettleTarget = ref(null)
const form = reactive({})
const deviceDispatchDialogRef = ref(null)
const deviceRepairDialogRef = ref(null)
const matterRelationDialogRef = ref(null)
const lookups = reactive({})
const deptLeaderPickerVisible = ref(false)
const deptLeaderColumns = [
  { prop: 'staffCode', label: '工号', width: 120 },
  { prop: 'staffName', label: '姓名', width: 120 },
  { prop: 'deptId', label: '所属部门', minWidth: 140, render: row => lookupLabel('depts', lookupRecords('depts'), row.deptId) },
  { prop: 'post', label: '岗位', minWidth: 140 }
]
const deptLeaderFilters = [
  { prop: 'staffName', label: '负责人姓名' },
  { prop: 'staffCode', label: '负责人编码' }
]
const deptLeaderDisplay = computed(() => (form.leaderStaffId
  ? lookupLabel('staffs', lookupRecords('staffs'), form.leaderStaffId)
  : ''))

// ===== 工序任务页（裁剪/缝制/剪线/整烫/包装/质检）的领料与驳回 =====
const STAGE_TASK_KEYS = ['cutting-tasks', 'sewing-tasks', 'trimming-tasks', 'ironing-tasks', 'packing-tasks', 'qc-tasks']
const isStageTaskPanel = computed(() => STAGE_TASK_KEYS.includes(props.config.key))
// 工序阶段、领料类型、领料状态的口径统一来自后端枚举与公共信息字典，页面不再写死中文。
// 领料状态的颜色同样取自 flowRules（原先此处另有一份色表，与生产计划页不一致，已统一）。
const stageOptions = computed(() => enumOptions('PROCESS_STAGE'))
const itemTypeOptions = computed(() => dictOptions('REQ_TYPE'))
const reqStatusOptions = computed(() => enumOptions('MATERIAL_REQ_STATUS'))

// 按需从枚举/字典值集取标签文案。
function labelOf(options, value) {
  const hit = options.find(item => String(item.value) === String(value))
  return hit ? hit.label : ''
}

const materialVisible = ref(false)
const materialLoading = ref(false)
const materialConfirming = ref(false)
const materialRows = ref([])
const materialSelection = ref([])
const materialTask = ref(null)
const materialTableRef = ref(null)
// 工序任务编辑弹框内的工序/小工序与领料信息
const editingTaskRow = ref(null)
const taskDetailLoading = ref(false)
const taskDetailSubs = ref([])
const taskDetailProcesses = ref([])
const taskEditMaterials = ref([])
const taskDetailRows = computed(() => {
  const subs = taskDetailSubs.value || []
  if (subs.length) {
    return subs.map(item => ({ ...item, subName: item.subName || item.processName || '小工序' }))
  }
  return (taskDetailProcesses.value || []).map(item => ({
    ...item,
    subName: item.processName || '工序'
  }))
})
// 工序任务“查看工序”只读弹框：按编辑明细同样的口径整理工序/小工序说明。
const processViewVisible = ref(false)
const processViewLoading = ref(false)
const processViewRow = ref(null)
const processViewRows = ref([])
const processViewSubtitle = ref('')
function buildTaskProcessViewRows(detail) {
  const subs = detail?.subTasks || []
  const source = subs.length ? subs : (detail?.processes || [])
  return source.map(item => ({
    name: subs.length ? (item.subName || item.processName || '小工序') : (item.processName || '工序'),
    desc: item.processDesc || '',
    qtyPlan: item.qtyPlan,
    qtyDone: item.qtyDone,
    price: item.price,
    statusText: taskProcessStatusText(item.status)
  }))
}
const taskProcessStatusNames = { 1: '待生产', 2: '生产中', 3: '已完成', 4: '已驳回' }
function taskProcessStatusText(status) {
  return taskProcessStatusNames[Number(status)] || '—'
}


const materialTitle = computed(() => '领料信息 · ' + (materialTask.value?.taskNo || '工序任务'))
function stageText(value) { return labelOf(stageOptions.value, value) || '—' }
function itemTypeText(value) { return labelOf(itemTypeOptions.value, value) || '—' }
function reqStatusText(value) { return labelOf(reqStatusOptions.value, value) || '—' }
function reqTagType(value) { return tagTypeOf('MATERIAL_REQ', value) }
function numberText(value) { return Number(value || 0).toFixed(2).replace(/\.?0+$/, '') || '0' }
function money(value) { return Number(value || 0).toFixed(2) }
function sumQty(group) { return (group?.items || []).reduce((sum, item) => sum + Number(item.qtyReq || 0), 0) }
function sumAmount(group) { return (group?.items || []).reduce((sum, item) => sum + Number(item.amount || 0), 0) }
function materialSelectable(row) { return Number(row.status) === 3 }
function onMaterialSelectionChange(selection) { materialSelection.value = selection.map(row => row.reqNo) }
function rowClassName({ row }) {
  return isStageTaskPanel.value && Number(row.status) === 8 ? 'row-rejected' : ''
}

const entityNames = {
  depts: '部门', staffs: '员工', roles: '角色', pages: '页面',
  'staff-depts': '人员部门关系', 'staff-roles': '人员角色关系', 'dept-roles': '部门角色关系', permissions: '权限',
  units: '单位', suppliers: '供应商', banks: '银行账户', commons: '公共信息',
  styles: '款式', processes: '工序', materials: '物料',
  'style-processes': '款式工序', 'style-materials': '款式用料', attachments: '附件',
  orders: '订单', 'order-items': '订单明细', 'purchase-orders': '采购订单', 'purchase-items': '采购明细',
  'misc-orders': '其他事项', 'misc-order-items': '其他事项明细',
  'prod-plans': '生产计划', 'prod-tasks': '工序任务', 'cutting-tasks': '裁剪任务', 'sewing-tasks': '缝制任务', 'trimming-tasks': '剪线任务', 'ironing-tasks': '整烫任务',
  'packing-tasks': '包装任务', 'qc-tasks': '质检任务'
}
const entityName = computed(() => entityNames[props.config.key] || props.config.title.replace('管理', ''))
const createButtonLabel = computed(() => props.config.createLabel || '新增' + entityName.value)
const visibleColumns = computed(() => {
  const columns = props.config.columns || []
  const records = rows.value || []
  return columns.filter(column => {
    if (!column.when) return true
    return records.some(row => {
      try { return !!column.when(row) } catch { return false }
    })
  })
})
const operationWidth = computed(() => {
  if (props.config.operationWidth) return props.config.operationWidth
  if (props.config.detailPath) return 165
  if (isStageTaskPanel.value) return 450
  const actionCount = (props.config.detailPath ? 1 : 0)
    + (props.config.hideEdit ? 0 : 1)
    + (props.config.hideDelete ? 0 : 1)
    + ((props.config.rowActions || []).length)
    + (Array.isArray(props.config.qrFields) && props.config.qrFields.length ? 1 : 0)
  return Math.max(135, actionCount * 44 + 28)
})

// ===== 报工流水确认 / 工资单按订单生成 =====
const isWageReportPanel = computed(() => props.config.key === 'wage-reports')
const isWageBillPanel = computed(() => props.config.key === 'wage-bills')
const selectedRows = ref([])
const wageSummary = reactive({ count: 0, qty: 0, amount: 0, depts: [] })
const wageSummaryLoading = ref(false)
// 兼容后端 depts 返回对象/数组两种形态，避免 .map 报错导致页面一直 loading。
const wageDeptSummary = computed(() => {
  const depts = wageSummary.depts
  if (Array.isArray(depts)) return depts
  if (depts && typeof depts === 'object') {
    return Object.entries(depts).map(([id, item]) => ({
      deptName: item?.deptName || `部门${id}`,
      amount: item?.amount
    }))
  }
  return []
})
const orderBillVisible = ref(false)
const orderBillLoading = ref(false)
const finishedOrders = ref([])
const orderBillForm = reactive({ orderId: null, remark: '' })

// 多选行：工资单只允许勾选草稿单，避免把已提交财务的单据重复打包。
function rowSelectable(row) {
  if (isWageBillPanel.value) return Number(row.status) === 1
  return true
}

function onRowSelectionChange(rows) {
  selectedRows.value = rows
}

// 报工流水汇总：按当前筛选和登录人数据范围统计条数、件数与工资。
async function loadWageSummary() {
  if (!isWageReportPanel.value) return
  wageSummaryLoading.value = true
  try {
    const params = { ...filterValues }
    if (keyword.value) params.keyword = keyword.value
    const response = await getReportSummary(params)
    if (response.data?.code === 0) Object.assign(wageSummary, response.data.data || {})
  } catch {
    // 汇总失败不阻断列表展示
  } finally {
    wageSummaryLoading.value = false
  }
}

// 确认报工：组长或生产部负责人把「待确认」转为「已确认」，同时推进工序进度。
async function confirmReport(row) {
  await runReportAction(confirmReports, [row.id], '确认该条报工？确认后计入工序进度并进入工资汇总池。')
}

// 退回报工：必须填原因，退回后余量释放、工人可修改重报。
async function rejectReport(row) {
  let reason = ''
  try {
    const result = await ElMessageBox.prompt('请填写退回原因（工人会看到）', '退回报工', {
      inputPlaceholder: '例如：件数与实际不符，请核对后重报',
      inputValidator: value => (value && value.trim() ? true : '退回原因不能为空'),
      confirmButtonText: '确认退回'
    })
    reason = String(result.value || '').trim()
  } catch { return }
  await runReportAction(rejectReports, [row.id], null, reason)
}

// 撤销确认：已确认且未结算的报工回退为待确认，同时回退进度。
async function revokeConfirmReport(row) {
  await runReportAction(revokeConfirmReports, [row.id], '撤销确认后该条报工回到「待确认」，进度同步回退。确定撤销？')
}

// 批量确认：勾选多条待确认报工一次确认。
async function batchConfirmReports() {
  const ids = selectedRows.value.filter(row => Number(row.status) === 1).map(row => row.id)
  if (!ids.length) {
    ElMessage.warning('请先勾选「待确认」的报工记录')
    return
  }
  await runReportAction(confirmReports, ids, `确认选中的 ${ids.length} 条报工？`)
}

async function runReportAction(api, reportIds, confirmText, reason) {
  if (confirmText) {
    try {
      await ElMessageBox.confirm(confirmText, '报工确认', { type: 'warning' })
    } catch { return }
  }
  try {
    const response = await api({ reportIds, reason: reason || null })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '操作失败')
    ElMessage.success(response.data?.message || '操作成功')
    await load()
    await loadWageSummary()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '操作失败')
  }
}

// 打开「按订单生成工资单」对话框，只列已完工订单。
async function openGenerateBillsByOrder() {
  orderBillForm.orderId = null
  orderBillForm.remark = ''
  try {
    const response = await getBillEligibleOrders()
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载订单失败')
    finishedOrders.value = response.data?.data || []
  } catch {
    finishedOrders.value = []
  }
  orderBillVisible.value = true
}

async function doGenerateBillsByOrder() {
  if (!orderBillForm.orderId) {
    ElMessage.warning('请选择要结算的订单')
    return
  }
  orderBillLoading.value = true
  try {
    const response = await generateBillsByOrder({ orderId: orderBillForm.orderId, remark: orderBillForm.remark })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '生成失败')
    const data = response.data.data || {}
    ElMessage.success(`已生成 ${data.staffCount || 0} 张工资单，合计 ${formatMoney(data.amountTotal)} 元`)
    orderBillVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '生成工资单失败')
  } finally {
    orderBillLoading.value = false
  }
}

// 把勾选的草稿工资单打包提交财务申请工资。
async function submitSelectedBills() {
  const ids = selectedRows.value.map(row => row.id)
  if (!ids.length) {
    ElMessage.warning('请先勾选要提交财务的工资单')
    return
  }
  try {
    await ElMessageBox.confirm(`将选中的 ${ids.length} 张工资单打包提交财务申请发放？`, '提交财务', { type: 'warning' })
  } catch { return }
  try {
    const response = await submitBillsToFinance({ billIds: ids })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '提交失败')
    const data = response.data.data || {}
    ElMessage.success(`已提交财务：批次 ${data.batchNo || ''}，${data.staffCount || 0} 人，合计 ${formatMoney(data.totalAmount)} 元`)
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '提交财务失败')
  }
}

// ===== 操作列：每条记录能做什么，由模块配置 + flowRules 决定，不再按模块 key 写分支 =====
// 扩展模块时只需在配置里加 rowActions: [{ key, text, btn }] 并在下方 rowHandlers 注册处理函数。
// rowActionPermission 为 approve 时，操作按钮改由审批权限控制（如报工的确认/退回）。
const rowActionPermission = computed(() =>
  props.config.rowActionPermission === 'approve' ? PERMISSION_ACTION.APPROVE : PERMISSION_ACTION.EDIT)
function isAutoStockFlow(row) {
  if (props.config.key !== 'stock-flows' || !row) return false
  const sourceType = Number(row.sourceType)
  return (sourceType >= 1 && sourceType <= 5) || !!row.sourceNo
}
function rowActions(row) {
  const list = []
  const autoFlow = isAutoStockFlow(row)
  if (props.config.detailPath) list.push({ key: 'detail', text: '查看详情', btn: 'primary' })
  if (!props.config.hideEdit && canAction(PERMISSION_ACTION.EDIT) && !autoFlow) list.push({ key: 'edit', text: '编辑', btn: 'primary' })
  // 声明了 qrFields 的模块，每行都能把本行数据生成二维码。
  if (Array.isArray(props.config.qrFields) && props.config.qrFields.length && canAction(PERMISSION_ACTION.VIEW)) {
    list.push({ key: 'qr', text: props.config.qrButtonText || '二维码', btn: 'primary' })
  }
  if (props.config.key === 'staffs' && canAction(PERMISSION_ACTION.EDIT)) list.push({ key: 'resetPassword', text: '重置密码', btn: 'warning' })
  if (props.config.key === 'finance-flows' && canAction(PERMISSION_ACTION.APPROVE) && Number(row.status) === FIN_FLOW_STATUS.WAIT_AUDIT && [FIN_FLOW_TYPE.RECEIPT, FIN_FLOW_TYPE.PAYMENT].includes(Number(row.flowType))) {
    list.push({ key: 'confirmFinanceFlow', text: '确认核销', btn: 'success' })
  }
  // 行操作可按动作单独声明 permission / resource，未声明时沿用模块级 rowActionPermission。
  const actionAllowed = action => {
    const resource = action.resource || currentResource.value
    const permission = action.permission || rowActionPermission.value
    return hasPermission(resource, permission)
  }
  for (const action of (props.config.rowActions || [])) {
    if (action.visible && !action.visible(row)) continue
    if (action.adminOnly && !isAdminUser()) continue
    if (!actionAllowed(action)) continue
    list.push({ key: action.key, text: typeof action.text === 'function' ? action.text(row) : action.text, btn: action.btn || 'primary' })
  }
  if (isStageTaskPanel.value) {
    for (const action of flowActionsOf('TASK', row, { stage: props.config.fixedFilters?.stage })) {
      list.push({ key: action.key, text: action.text, btn: action.btn })
    }
  }
  if (!props.config.hideDelete && canAction(PERMISSION_ACTION.DELETE) && !autoFlow) list.push({ key: 'remove', text: '删除', btn: 'danger' })
  return list
}

const rowHandlers = {
  detail: openDetail,
  // 采购订单列表「到货」操作：跳到详情页并自动打开到货弹框。
  arrive: row => router.push(props.config.detailPath.replace(':id', row.id) + '?action=arrive'),
  edit: openEdit,
  qr: row => openRowQr(row),
  permission: openRolePermission,
  staffAuth: openRoleStaffAuth,
  roles: openStaffRoles,
  resetPassword,
  activate: activateStaff,
  resign: resignStaff,
  confirmFinanceFlow: row => confirmFinanceFlow(row),
  confirmStockFlow: row => confirmStockFlow(row),
  confirmReport: row => confirmReport(row),
  rejectReport: row => rejectReport(row),
  revokeConfirmReport: row => revokeConfirmReport(row),
  material: openMaterialPanel,
  viewProcess: row => openTaskProcessView(row),
  pickup: row => changeTaskStatus(row, 'pickup'),
  start: row => changeTaskStatus(row, 'start'),
  finish: row => changeTaskStatus(row, 'finish'),
  copyStyle: row => copyStyle(row),
  copyCommon: openCopyCommon,
  planRelations: row => openFinanceRelations(row, 'plan'),
  flowRelations: row => openFinanceRelations(row, 'flow'),
  financeReceipt: row => openFinSettleAction(row, 'receipt'),
  financePayment: row => openFinSettleAction(row, 'payment'),
  financeInvoice: openFinInvoice,
  financeAdjust: openFinAdjust,
  financeDetail: openFinDetail,
  settleConfirm: row => confirmSettle(row),
  settleVoid: row => voidSettle(row),
  settleItems: openSettleItems,
  deviceDispatch: row => deviceDispatchDialogRef.value?.open(row),
  deviceRepair: row => deviceRepairDialogRef.value?.open(row, 1),
  deviceMaintain: row => deviceRepairDialogRef.value?.open(row, 2),
  matterRelations: row => matterRelationDialogRef.value?.open(row),
  remove
}

// 顶部工具条按钮同样走配置：模块在配置里声明 toolbarActions，这里只登记处理函数。
const toolbarHandlers = {
  batchConfirmStockFlows,
  batchDeleteStockFlows,
  generateWageBillsByMonth,
  batchConfirmReports,
  generateWageBillsByOrder: openGenerateBillsByOrder,
  submitWageBillsToFinance: submitSelectedBills,
  quickCreate: () => openQuickRecord(3),
  quickReceipt: () => openQuickRecord(3),
  quickPayment: () => openQuickRecord(4),
  quickExpense: () => openQuickRecord(5),
  quickOtherIncome: () => openQuickRecord(6),
  financeReceivableCreate: () => openLedgerCreate(1),
  financePayableCreate: () => openLedgerCreate(2),
  financeBatchInvoice: openBatchInvoice
}

// ===== 财务应收应付行操作：收款/付款、开票、调整、明细 =====
function openFinSettleAction(row, mode) {
  finSettleActionMode.value = mode
  finSettleActionTarget.value = row
  finSettleActionVisible.value = true
}
function openFinAdjust(row) {
  finFlowTarget.value = row
  finAdjustVisible.value = true
}
function openFinInvoice(row) {
  finFlowTarget.value = row
  finInvoiceVisible.value = true
}
// 应收/应付多行合并开票：校验勾选行后打开合并开票弹窗。
function openBatchInvoice() {
  const rows = [...(selectedRows.value || [])]
  if (!rows.length) {
    ElMessage.warning('请先勾选需要开票的应收或应付记录')
    return
  }
  const first = rows[0]
  const samePartner = rows.every(row => Number(row.partnerId) === Number(first.partnerId)
    && Number(row.partnerType) === Number(first.partnerType))
  if (!samePartner) {
    ElMessage.warning('请选择同一客户/供应商的单据合并开票')
    return
  }
  const finished = rows.find(row => {
    const total = Number(row.taxInclusive ?? (Number(row.amount || 0) + Number(row.taxAmount || 0)))
    return total - Number(row.invoicedAmount || 0) <= 0
  })
  if (finished) {
    ElMessage.warning(`单据 ${finished.flowNo || ''} 已开票完成，请取消勾选后再生成发票`)
    return
  }
  finBatchInvoiceTargets.value = rows
  finBatchInvoiceVisible.value = true
}
// 合并开票成功后刷新列表并清空勾选。
async function afterBatchInvoiceSaved() {
  tableRef.value?.clearSelection?.()
  selectedRows.value = []
  await load()
}
function openFinDetail(row) {
  finFlowTarget.value = row
  finFlowDetailVisible.value = true
}
function openQuickRecord(type) {
  finQuickFlowType.value = type
  finQuickVisible.value = true
}
// 应收/应付页手工新增：type 1 应收 / 2 应付
function openLedgerCreate(type) {
  finLedgerCreateType.value = type
  finLedgerCreateVisible.value = true
}
function openSettleItems(row) {
  finSettleTarget.value = row
  finSettleItemsVisible.value = true
}
async function confirmSettle(row) {
  try {
    await ElMessageBox.confirm(`确认结算单 ${row.settleNo || ''}？确认后状态变为已确认。`, '确认结算单', { type: 'warning' })
  } catch { return }
  try {
    const response = await http.post(`/fin/settles/${row.id}/confirm`)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '确认失败')
    ElMessage.success('结算单已确认')
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '确认失败')
  }
}
async function voidSettle(row) {
  try {
    await ElMessageBox.confirm(`作废结算单 ${row.settleNo || ''}？作废后不可恢复。`, '作废结算单', { type: 'warning' })
  } catch { return }
  try {
    const response = await http.post(`/fin/settles/${row.id}/void`)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '作废失败')
    ElMessage.success('结算单已作废')
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '作废失败')
  }
}

// 管理员为员工设置新的临时密码。
async function resetPassword(row) {
  try {
    const result = await ElMessageBox.prompt(
      `为 ${row.staffName || row.loginName} 设置新密码（至少8位，包含字母和数字）`,
      '重置员工密码',
      { inputType: 'password', inputPlaceholder: '新密码', closeOnClickModal: false }
    )
    const response = await http.put(`/ct/staffs/${row.id}/password`, { newPassword: result.value })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '重置密码失败')
    ElMessage.success('密码已重置，请通知员工使用新密码登录')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.response?.data?.message || error?.message || '重置密码失败')
    }
  }
}

// ===== 行二维码：把当前行数据编码进二维码，手机扫码即可查看 =====
// 模块在配置里声明 qrFields（字段名数组，或 [{ prop, label }]）后，操作列出现「二维码」按钮。
const qrVisible = ref(false)
const qrRow = ref(null)
const qrTitle = computed(() => props.config.qrTitle || props.config.title || '二维码')

// 未配置 qrFields 时取表格前 6 个非计算列兜底，避免二维码内容过长。
const qrFields = computed(() => {
  const configured = props.config.qrFields
  if (Array.isArray(configured) && configured.length) {
    return configured.map(item => typeof item === 'string'
      ? { prop: item, label: (props.config.columns || []).find(column => column.prop === item)?.label || item }
      : item)
  }
  return (props.config.columns || [])
    .filter(column => column.prop && column.type !== 'compute')
    .slice(0, 6)
    .map(column => ({ prop: column.prop, label: column.label }))
})

// 单字段取值：枚举转中文、金额保留两位、日期格式化、关联字典取显示名。
function qrValueOf(prop, row) {
  if (!row) return ''
  const column = (props.config.columns || []).find(item => item.prop === prop)
  const raw = row[prop]
  if (raw === null || raw === undefined || raw === '') return ''
  if (!column) return String(raw)
  if (column.type === 'option') return optionLabel(column, raw)
  if (column.type === 'money') return Number(raw).toFixed(2)
  if (column.type === 'datetime') return formatDateTime(raw)
  if (lookupKeyForColumn(column, row)) return cellLookupLabel(column, row)
  return String(raw)
}

const qrRows = computed(() => {
  if (!qrRow.value) return []
  return qrFields.value.map(field => ({ label: field.label, value: qrValueOf(field.prop, qrRow.value) }))
})

function qrTimeText() {
  const d = new Date()
  const pad = value => String(value).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

// 二维码内容：标题 + 字段行 + 生成时间，纯文本，任何手机相机都能直接读出。
const qrPayload = computed(() => {
  if (!qrRow.value) return ''
  const lines = [qrTitle.value]
  for (const item of qrRows.value) {
    if (item.value !== '') lines.push(`${item.label}：${item.value}`)
  }
  lines.push(`生成时间：${qrTimeText()}`)
  return lines.join('\n')
})

function openRowQr(row) {
  qrRow.value = row
  qrVisible.value = true
}

// 打开财务计划与应收/应付多对多关联弹框。
function openFinanceRelations(row, targetType) {
  financeRelationTargetType.value = targetType
  financeRelationTarget.value = row
  financeRelationVisible.value = true
}

// 财务确认收款/付款流水并核销应收应付。
async function confirmFinanceFlow(row) {
  try {
    await ElMessageBox.confirm('确认审核该收付款流水并完成核销？', '确认核销', { type: 'warning' })
    const response = await http.post(`/fin/flows/${row.id}/confirm`)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '核销失败')
    ElMessage.success('核销成功')
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.response?.data?.message || error?.message || '核销失败')
    }
  }
}

// 确认出入库：按流水方向对整张出入库单过账（出库校验库存并扣减，入库增加库存）。
async function confirmStockFlow(row) {
  const isOut = Number(row.direction) === 2
  const actionText = isOut ? '确认出库' : '确认入库'
  try {
    await ElMessageBox.confirm(
      isOut
        ? `确认出库单 ${row.flowNo || ''}？将按明细校验库存并整单扣减，库存不足会整单拦截。`
        : `确认入库单 ${row.flowNo || ''}？确认后将增加对应仓库库存并记账。`,
      actionText,
      { type: 'warning', confirmButtonText: actionText }
    )
    const response = await http.post(`/st/flows/${encodeURIComponent(row.flowNo)}/confirm`)
    if (response.data?.code !== 0) throw new Error(response.data?.message || `${actionText}失败`)
    ElMessage.success(`${actionText}成功`)
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.response?.data?.message || error?.message || `${actionText}失败`)
    }
  }
}

// 批量确认出入库：勾选多行后按出入库单号去重，一次提交整批过账（任一单失败整批回滚）。
async function batchConfirmStockFlows() {
  const selected = selectedRows.value || []
  if (!selected.length) return ElMessage.warning('请先勾选要确认的出入库单')
  const pending = selected.filter(row => Number(row.status) === 10)
  const flowNos = [...new Set(pending.map(row => row.flowNo).filter(Boolean))]
  if (!flowNos.length) return ElMessage.warning('选中的单据中没有「待确认」的出入库单')
  try {
    await ElMessageBox.confirm(
      `确认选中的 ${flowNos.length} 张待确认出入库单？出库单将整单校验库存并扣减，入库单将增加库存并记账。`,
      '批量确认出入库',
      { type: 'warning', confirmButtonText: '批量确认' }
    )
  } catch { return }
  try {
    const response = await http.post('/st/flows/batch-confirm', flowNos)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '批量确认失败')
    ElMessage.success(`已确认 ${flowNos.length} 张出入库单`)
    selectedRows.value = []
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error?.message || '批量确认失败')
  }
}

// 批量删除：只允许删除手工新增的出入库单，自动生成的单据自动跳过。
async function batchDeleteStockFlows() {
  const selected = selectedRows.value || []
  if (!selected.length) return ElMessage.warning('请先勾选要删除的出入库单')
  const deletable = selected.filter(row => !isAutoStockFlow(row))
  if (!deletable.length) return ElMessage.warning('选中的都是自动生成的出入库单，不能删除')
  const skipped = selected.length - deletable.length
  try {
    await ElMessageBox.confirm(
      `确认删除选中的 ${deletable.length} 张手工出入库单？${skipped ? `另有 ${skipped} 张自动生成单据会自动跳过。` : ''}`,
      '批量删除',
      { type: 'warning', confirmButtonText: '批量删除' }
    )
  } catch { return }
  let success = 0
  const errors = []
  for (const row of deletable) {
    try {
      const response = await deleteOne(props.config.api, row.id)
      if (response.data?.code === 0) success += 1
      else errors.push(response.data?.message || `${row.flowNo || row.id} 删除失败`)
    } catch (error) {
      errors.push(error?.response?.data?.message || error?.message || `${row.flowNo || row.id} 删除失败`)
    }
  }
  if (success) ElMessage.success(`已删除 ${success} 张手工出入库单`)
  if (errors.length) ElMessage.warning(`${errors.length} 张删除失败：${errors[0]}`)
  selectedRows.value = []
  await load()
}

// 复制款式：后台按源款式连同工序、所需物料生成一条新记录，随后进入新记录详情页继续修改。
async function copyStyle(row) {
  const label = [row.styleCode, row.styleName].filter(Boolean).join(' ')
  try {
    await ElMessageBox.confirm(
      `复制款式「${label}」？将连同工序和所需物料一起复制成一条新记录，创建人与部门取当前登录账号。`,
      '复制款式',
      { type: 'warning', confirmButtonText: '复制' }
    )
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    throw error
  }
  try {
    const response = await copyStyleApi(row.id)
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '复制失败')
    const created = payload?.data
    if (!created?.id) throw new Error('复制成功但未返回款式主键')
    ElMessage.success(`已复制为 ${created.styleCode || created.id}，可修改后保存`)
    router.push(`/styles/${created.id}`)
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error?.message || '复制失败')
  }
}

const fieldLabelMap = {
  deptId: '部门', parentId: '上级部门', leaderStaffId: '负责人', staffId: '人员',
  roleId: '角色', pageId: '页面', parentPageId: '上级页面', subjectId: '授权对象',
  styleId: '款式', materialId: '物料', processId: '工序', unitId: '客户单位',
  supplierId: '默认供应商', uploaderId: '上传人', salesmanId: '业务员',
  ownerId: '所属对象', bizId: '业务单据ID', deptPath: '部门路径', orderNo: '订单号',
  orderId: '订单', poId: '采购订单', buyerId: '采购员', prodPlanId: '生产计划',
  styleCode: '款号快照', msOrderId: '其他事项', applicantId: '申请人', useDeptId: '使用部门',
  plannerId: '计划人', releaseBy: '下达人', issuedBy: '下发人', claimedBy: '领取人',
  qcInspectorId: '质检员'
}

const lookupKeys = computed(() => {
  const keys = new Set(props.config.lookupKeys || [])
  const fields = [...(props.config.fields || []), ...(props.config.columns || [])]
  fields.forEach(field => {
    const key = idLookupMap[field.prop]
    if (key) keys.add(key)
  })
  // 筛选项配置了 lookup 时同样需要加载对应下拉数据
  ;(props.config.filters || []).forEach(filter => {
    if (filter && filter.lookup) keys.add(filter.lookup)
  })
  return [...keys]
})

// 返回表单字段的显示标签，未配置时回退为字段属性名。
const fieldLabel = field => {
  if (props.config.key === 'devices' && field.prop === 'deptId') return '归属部门'
  return fieldLabelMap[field.prop] || field.label.replace(/ID$/, '')
}
// 判断字段是否为后台自动生成的业务编码：优先取配置的 autoCodeField；
// 未配置时，若模块有编码业务类型且表单里只有一个 *Code/*No 字段，也按自动编码处理。
const isAutoCodeField = field => {
  if (props.config.autoCodeField) return props.config.autoCodeField === field.prop
  if (!props.config.codeBizType) return false
  const codeProps = props.config.fields
    .filter(item => /(Code|No)$/.test(item.prop) && !item.lookup)
    .map(item => item.prop)
  return codeProps.length === 1 && codeProps[0] === field.prop
}
const disabledFieldsByKey = {
  depts: ['deptPath', 'deptLevel']
}
const isFieldDisabled = field => {
  if (field.disabled) return true
  if (field.enabledWhen && !field.enabledWhen(form)) return true
  return (disabledFieldsByKey[props.config.key] || []).includes(field.prop)
}
const isDeptLeaderField = field => props.config.key === 'depts' && field.prop === 'leaderStaffId'
const isDeviceFactoryField = field => props.config.key === 'devices' && field.prop === 'factoryId'
const isDeviceDeptField = field => props.config.key === 'devices' && field.prop === 'deptId'
// 判断部门是否属于指定分厂（公司根节点）：公司根节点自身不算“分厂下面的部门”。
function deptBelongsToFactory(dept, factoryId) {
  const rootId = Number(factoryId || 0)
  if (!rootId || !dept || Number(dept.deptType) === 2) return false
  const depts = lookupRecords('depts')
  const seen = new Set()
  let current = dept
  while (current && !seen.has(Number(current.id))) {
    if (Number(current.id) === rootId) return true
    seen.add(Number(current.id))
    const parentId = Number(current.parentId || 0)
    if (!parentId) break
    current = depts.find(item => Number(item.id) === parentId)
  }
  return Number(dept.companyId || 0) === rootId
}
const deviceFactoryOptions = computed(() => formCompanyOptions.map(item => ({ id: Number(item.id), name: item.name })))
function deviceFactoryDefault(row) {
  if (!isAllCompaniesLogin) return defaultCompanyId()
  const allowed = deviceFactoryOptions.value.map(item => Number(item.id))
  const factoryId = Number(row?.factoryId || 0)
  if (allowed.includes(factoryId)) return factoryId
  const companyId = Number(row?.companyId || 0)
  if (allowed.includes(companyId)) return companyId
  return defaultCompanyId()
}
function selectDeptLeader(staff) {
  form.leaderStaffId = staff?.id ?? null
}

// ===== 员工编辑弹窗：所属部门 / 角色通过弹框勾选，已选项以标签展示在表单内 =====
const staffRelationPickerVisible = ref(false)
const staffRelationPickerField = ref(null)
// 只有员工档案的部门、角色字段走弹框勾选，其余字段仍用下拉。
const isStaffRelationField = field => props.config.key === 'staffs' && ['deptIds', 'roleIds'].includes(field.prop)
// 组装弹框可选项：部门显示编码，角色显示编码 + 授权范围（全公司 / 本公司全部 / 本部门及下级 / 仅本人）。
const staffRelationPickerOptions = computed(() => {
  const field = staffRelationPickerField.value
  if (!field) return []
  if (field.prop === 'roleIds') {
    return lookupRecords('roles').map(role => ({
      id: Number(role.id),
      label: role.roleName,
      sub: role.roleCode + ' · ' + authScopeLabel(role.authScope)
    }))
  }
  return lookupRecords('depts').map(dept => ({
    id: Number(dept.id),
    label: dept.deptName || dept.shortName || dept.deptCode,
    sub: dept.deptCode
  }))
})
const staffRelationPickerTitle = computed(() => '选择' + (staffRelationPickerField.value?.label || ''))
const staffRelationPickerHint = computed(() => (staffRelationPickerField.value?.prop === 'roleIds'
  ? '一个员工可以同时关联多个角色，登录后权限自动合并；勾选后点击“确定”带回编辑框。'
  : '一个员工可以同时关联多个部门；勾选后点击“确定”带回编辑框。'))
const staffRelationPickerPlaceholder = computed(() => (staffRelationPickerField.value?.prop === 'roleIds'
  ? '搜索角色名称 / 角色编码'
  : '搜索部门名称 / 部门编码'))
const staffRelationPickerSelected = computed(() => (staffRelationPickerField.value
  ? (form[staffRelationPickerField.value.prop] || []).map(Number)
  : []))
// 表单内展示的已选标签（按 ID 映射名称，找不到的显示 #ID）。
const staffRelationSelected = field => (form[field.prop] || []).map(Number).filter(Number.isFinite).map(id => {
  const option = field.prop === 'roleIds'
    ? lookupRecords('roles').find(role => Number(role.id) === id)
    : lookupRecords('depts').find(dept => Number(dept.id) === id)
  if (!option) return { id, label: '#' + id }
  return { id, label: field.prop === 'roleIds' ? (option.roleName || option.roleCode) : (option.deptName || option.shortName || option.deptCode) }
})
function openStaffRelationPicker(field) {
  if (isFieldDisabled(field)) return
  staffRelationPickerField.value = field
  staffRelationPickerVisible.value = true
}
function applyStaffRelationPicker(ids) {
  const field = staffRelationPickerField.value
  if (!field) return
  form[field.prop] = (ids || []).map(Number)
}
function removeStaffRelation(field, id) {
  if (isFieldDisabled(field)) return
  form[field.prop] = (form[field.prop] || []).map(Number).filter(item => item !== Number(id))
}
// 判断表单字段是否应占据整行宽度。
const isWideField = field => field.type === 'textarea' || ['remark', 'techDesc', 'requestParams'].includes(field.prop)
// 判断字段是否为日期类型，以选择日期控件。
const isDateField = field => field.type === 'date' || field.type === 'datetime'
  || (/Date$|Time$/.test(field.prop) && field.type !== 'number')
// 判断日期字段是否需要精确到时分秒。
const isDateTimeField = field => field.type === 'datetime' || field.prop.toLowerCase().includes('time')
// 年份选择器（type=year）只选年，值格式 YYYY；其余日期/时间沿用原有格式。
const isYearField = field => field.type === 'year'
const pickerType = field => (isYearField(field) ? 'year' : (isDateTimeField(field) ? 'datetime' : 'date'))
const pickerValueFormat = field => (isYearField(field) ? 'YYYY' : (isDateTimeField(field) ? 'YYYY-MM-DD HH:mm:ss' : 'YYYY-MM-DD'))
// 根据字段业务类型返回数字输入框精度。
const inputPrecision = field => field.precision ?? (['taxRate', 'gramWeight', 'width', 'stdMinute', 'basePrice', 'quotePrice', 'stdPrice', 'safetyQty'].includes(field.prop) ? 2 : 0)
// 根据字段业务类型返回数字输入框步长。
const inputStep = field => 10 ** -Math.min(inputPrecision(field), 4)

// 把空值转换为页面统一占位符后显示。
const display = value => value === null || value === undefined || value === '' ? '—' : value
// 读取指定关联字典当前已缓存的记录。
const lookupRecords = key => lookups[key] || []
// 按字段关联字典格式化选项显示文本。
const optionLabelForLookup = (key, item) => lookupOptionLabel(key, item)

// 把字段枚举值转换为中文选项标签，来源为后端枚举或公共信息字典。
function optionLabel(column, value) {
  const option = resolveOptions(column).find(item => item.value === value)
  return option ? option.label : display(value)
}
// 按人民币格式显示金额，空值显示占位符。
function formatMoney(value) {
  return value === null || value === undefined ? '—' : '¥' + Number(value).toFixed(2)
}
// 把后端日期时间格式化为页面展示格式。
function formatDateTime(value) {
  return value ? String(value).replace('T', ' ').slice(0, 19) : '—'
}
// 将附件字节数格式化为 B、KB 或 MB。
function formatFileSize(value) {
  if (value === null || value === undefined) return '—'
  const bytes = Number(value)
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / 1024 / 1024).toFixed(1) + ' MB'
}

// 推断表格列对应的关联字典键。
function lookupKeyForColumn(column, row) {
  if (column.lookup) return column.lookup
  if (column.prop === 'subjectId') {
    return { 1: 'roles', 2: 'depts', 3: 'staffs' }[row.subjectType]
  }
  if (column.prop === 'ownerId') {
    return { 1: 'units', 2: 'suppliers', 3: 'units', 4: 'staffs' }[row.ownerType]
  }
  return idLookupMap[column.prop] || null
}
// 推断表单字段对应的关联字典键。
function lookupKeyForField(field) {
  if (field.lookup) return field.lookup
  if (field.prop === 'subjectId') {
    return { 1: 'roles', 2: 'depts', 3: 'staffs' }[form.subjectType] || null
  }
  if (field.prop === 'ownerId') {
    return { 1: 'units', 2: 'suppliers', 3: 'units', 4: 'staffs' }[form.ownerType] || null
  }
  if (field.prop === 'bizId') return null
  return idLookupMap[field.prop] || null
}
// 筛选字段可选中的选项列表：配置了 lookup 的筛选项取关联数据，其余沿用枚举/字典。
function filterOptions(field) {
  if (field.lookup) {
    const options = lookupRecords(field.lookup).map(item => ({
      value: item.id,
      label: lookupOptionLabel(field.lookup, item)
    }))
    if (field.includeEmpty) {
      return [{ value: 0, label: field.emptyLabel || '未指定' }, ...options]
    }
    return options
  }
  return resolveOptions(field)
}
// 关联下拉框输入筛选关键字（el-select filter-method 回调）。
function onLookupFilter(query) {
  lookupQuery.value = query || ''
}
function resetLookupQuery() {
  lookupQuery.value = ''
}
// 关联下拉框占位提示：部门上级下拉提示可按名称/编码筛选。
function lookupFieldPlaceholder(field) {
  if (props.config.key === 'depts' && field.prop === 'parentId') return '输入部门名称或编码筛选'
  return '请选择' + fieldLabel(field)
}
// 关联下拉选项的搜索文本：部门支持按名称、简称、编码匹配，其他沿用显示标签。
function lookupSearchText(key, item) {
  const label = String(optionLabelForLookup(key, item) ?? '')
  if (key === 'depts') return [label, item.shortName, item.deptCode].filter(Boolean).join(' ')
  return label
}
// 编辑部门时，上级部门不能选自己或自己的下级，避免形成循环层级。
function excludeSelfAndDescendants(depts, selfId) {
  const id = Number(selfId)
  if (!id) return depts
  const blocked = new Set([id])
  let changed = true
  while (changed) {
    changed = false
    depts.forEach(dept => {
      const parentId = Number(dept.parentId)
      const deptId = Number(dept.id)
      if (parentId && blocked.has(parentId) && !blocked.has(deptId)) {
        blocked.add(deptId)
        changed = true
      }
    })
  }
  return depts.filter(dept => !blocked.has(Number(dept.id)))
}
// 筛选字段可选中的关联记录列表。
function lookupItems(field) {
  const key = lookupKeyForField(field)
  if (!key) return []
  let items = lookupRecords(key)
  if (props.config.key === 'depts' && field.prop === 'parentId') {
    items = excludeSelfAndDescendants(items, editingId.value)
    // 上级部门按层级、编码排序，方便按组织顺序查找
    items = [...items].sort((a, b) => (Number(a.deptLevel) || 0) - (Number(b.deptLevel) || 0)
      || String(a.deptCode || '').localeCompare(String(b.deptCode || '')))
  }
  if (isDeviceDeptField(field)) {
    // 设备归属部门只能选择当前归属分厂下面的部门/班组，且必须先选归属分厂。
    items = items.filter(item => deptBelongsToFactory(item, form.factoryId))
  }
  const query = lookupQuery.value.trim().toLowerCase()
  if (query) {
    items = items.filter(item => lookupSearchText(key, item).toLowerCase().includes(query))
  }
  return items
}
// 把表格中的关联 ID 转成可读名称。
function cellLookupLabel(column, row) {
  const key = lookupKeyForColumn(column, row)
  return key ? lookupLabel(key, lookupRecords(key), row[column.prop]) : display(row[column.prop])
}

// 计算部门人数、角色权限数等派生列显示值。
function computedCell(column, row) {
  if (column.compute === 'deptMemberCount') {
    const relationStaff = lookupRecords('staffDepts')
      .filter(item => Number(item.deptId) === Number(row.id) && Number(item.status) === 1)
      .map(item => Number(item.staffId))
    const directStaff = lookupRecords('staffs')
      .filter(item => Number(item.deptId) === Number(row.id))
      .map(item => Number(item.id))
    return new Set([...relationStaff, ...directStaff]).size
  }
  if (column.compute === 'rolePageCount') {
    return new Set(lookupRecords('permissions')
      .filter(item => Number(item.subjectType) === 1 && Number(item.subjectId) === Number(row.id) && item.actionCode === PERMISSION_ACTION.VIEW && Number(item.operState) === 1)
      .map(item => Number(item.pageId))).size
  }
  if (column.compute === 'roleStaffCount') {
    return new Set(lookupRecords('staffRoles')
      .filter(item => Number(item.roleId) === Number(row.id) && Number(item.status) === 1)
      .map(item => Number(item.staffId))).size
  }
  if (column.compute === 'staffRoleNames') {
    const roleIds = lookupRecords('staffRoles')
      .filter(item => Number(item.staffId) === Number(row.id) && Number(item.status) === 1)
      .map(item => Number(item.roleId))
    const names = lookupRecords('roles')
      .filter(role => roleIds.includes(Number(role.id)))
      .map(role => role.roleName)
    return names.length ? names.join('、') : '—'
  }
  return '—'
}

// 并行加载当前表单和表格需要的关联下拉数据。
async function loadReferences() {
  if (!lookupKeys.value.length) return
  lookupLoading.value = true
  const results = await Promise.allSettled(
    lookupKeys.value.map(async key => ({ key, records: await loadLookupData(key) }))
  )
  results.forEach(result => {
    if (result.status === 'fulfilled') {
      lookups[result.value.key] = result.value.records
    }
  })
  lookupLoading.value = false
}

// 初始化模块自定义筛选条件，未配置筛选字段时保持空对象。
function initFilterValues() {
  Object.keys(filterValues).forEach(key => delete filterValues[key])
  for (const field of props.config.filters || []) {
    if (field.type === 'switch') filterValues[field.prop] = false
    else if (field.type === 'daterange') filterValues[field.prop] = null
    else filterValues[field.prop] = ''
  }
}

// 组装分页和汇总共用的查询参数；日期区间拆成 start/end 两个后端筛选参数。
function queryParams(withPaging = true) {
  const customFilters = {}
  for (const field of props.config.filters || []) {
    const value = filterValues[field.prop]
    if (field.type === 'daterange') {
      if (Array.isArray(value) && value.length === 2 && value[0] && value[1]) {
        customFilters[field.startProp || (field.prop + 'Start')] = value[0]
        customFilters[field.endProp || (field.prop + 'End')] = value[1]
      }
    } else if (value !== '' && value !== null && value !== undefined) {
      customFilters[field.prop] = value
    }
  }
  const params = {
    keyword: keyword.value,
    ...(props.config.fixedFilters || {}),
    ...customFilters
  }
  if (withPaging) {
    params.current = current.value
    params.size = size.value
  }
  return params
}

// 加载应收应付汇总条，接口失败不阻断列表展示。
async function loadSummary() {
  if (!props.config.summaryApi) return
  summaryLoading.value = true
  try {
    const response = await http.get(props.config.summaryApi, { params: queryParams(false) })
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '汇总查询失败')
    summary.value = payload?.data || null
  } catch (error) {
    summary.value = null
    ElMessage.error(error?.response?.data?.message || error.message || '汇总查询失败')
  } finally {
    summaryLoading.value = false
  }
}

// 按当前分页、关键字和筛选条件加载模块列表数据；用递增序号丢弃过期响应，避免快速切换筛选时旧数据覆盖新数据。
let loadSeq = 0
async function load() {
  const seq = ++loadSeq
  loading.value = true
  let loaded = false
  try {
    const response = await getPage(props.config.api, queryParams(true))
    if (seq !== loadSeq) return
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '查询失败')
    rows.value = payload?.data?.records || []
    total.value = payload?.data?.total || 0
    loaded = true
  } catch (error) {
    if (seq !== loadSeq) return
    ElMessage.error(error?.response?.data?.message || error.message || '查询失败')
  } finally {
    if (seq === loadSeq) loading.value = false
  }
  // 汇总单独异步加载，即使汇总接口异常或较慢也不影响列表展示。
  if (loaded) {
    loadSummary()
    loadWageSummary()
  }
}

// 回到第一页并按当前关键字重新查询列表。
function search() {
  current.value = 1
  load()
}
// 清空搜索条件并刷新模块列表。
function resetSearch() {
  keyword.value = ''
  current.value = 1
  initFilterValues()
  load()
}
// 多选字段在库里以逗号分隔字符串存储，回填时拆成数组供 el-select multiple 使用。
function splitMultiValue(value) {
  if (Array.isArray(value)) return value
  if (value === null || value === undefined || value === '') return []
  return String(value).split(',').map(item => item.trim()).filter(Boolean)
}

// 重置新增/编辑表单，并在编辑时回填当前行数据。
function resetForm(row) {
  Object.keys(form).forEach(key => delete form[key])
  props.config.fields.forEach(field => {
    let raw
    if (isDeviceFactoryField(field)) {
      raw = deviceFactoryDefault(row)
    } else if (isDeviceDeptField(field)) {
      // 编辑回填时，历史部门若不属于当前归属分厂则清空，避免保存非法关系。
      const rowDept = lookupRecords('depts').find(item => Number(item.id) === Number(row?.deptId))
      const factoryId = row?.deptId ? (Number(row.factoryId || row.companyId || 0) || defaultCompanyId()) : null
      raw = row?.deptId && (!isAllCompaniesLogin || deptBelongsToFactory(rowDept, factoryId))
        ? row.deptId
        : null
    } else {
      const defaultValue = field.type === 'company'
        ? defaultCompanyId()
        : (typeof field.default === 'function' ? field.default() : field.default)
      raw = row?.[field.prop] ?? defaultValue ?? null
    }
    form[field.prop] = field.multiple ? splitMultiValue(raw) : raw
  })
  Object.assign(form, props.config.fixedValues || {})
  resetLookupQuery()
}

// 按配置进入独立新增页或打开新增对话框。
function openCreate() {
  if (props.config.createMode === 'page' && props.config.createPath) {
    router.push(props.config.createPath)
    return
  }
  editingId.value = null
  editingTaskRow.value = null
  taskDetailSubs.value = []
  taskDetailProcesses.value = []
  taskEditMaterials.value = []
  resetForm()
  bankRows.value = []
  dialogVisible.value = true
}
// 进入当前记录的详情页面。
function openDetail(row) {
  if (!props.config.detailPath) return
  router.push(props.config.detailPath.replace(':id', row.id))
}
// 来源单据详情路由：销售订单(1) → 订单详情，采购单(2) → 采购订单详情；其余来源类型不跳转。
function sourceDetailPath(row) {
  if (!row || !row.sourceId) return ''
  const sourceType = Number(row.sourceType)
  if (sourceType === 1) return '/orders/' + row.sourceId
  if (sourceType === 2) return '/purchases/' + row.sourceId
  return ''
}
// 点击来源单号跳转到来源单据详情页。
function openSourceDetail(row) {
  const path = sourceDetailPath(row)
  if (path) router.push(path)
}
// 打开编辑弹窗并回填当前记录。
function openCopyCommon(row) {
  editingId.value = null
  editingTaskRow.value = null
  resetForm(row)
  bankRows.value = []
  dialogVisible.value = true
}
// 加载工序任务编辑弹框内的工序/小工序说明和领料单。
async function loadTaskEditDetail(row) {
  taskDetailLoading.value = true
  try {
    const detailRequest = getTaskDetail(row.id)
    const materialRequest = row.prodPlanId
      ? getMaterialReqs(row.prodPlanId)
      : Promise.resolve({ data: { code: 0, data: [] } })
    const [detailResponse, materialResponse] = await Promise.all([detailRequest, materialRequest])
    if (detailResponse.data?.code !== 0) {
      throw new Error(detailResponse.data?.message || '加载工序明细失败')
    }
    const detail = detailResponse.data?.data || {}
    taskDetailSubs.value = detail.subTasks || []
    taskDetailProcesses.value = detail.processes || []
    taskEditMaterials.value = materialResponse.data?.code === 0
      ? (materialResponse.data?.data || [])
      : []
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载工序明细失败')
  } finally {
    taskDetailLoading.value = false
  }
}
function openEditMaterial() {
  const row = editingTaskRow.value
  if (!row?.prodPlanId) {
    ElMessage.warning('该任务未关联生产计划，无法查看领料信息')
    return
  }
  openMaterialPanel(row)
}
// 阶段工序页面直接“查看工序”：只读加载任务详情并以卡片方式展示工序说明。
async function openTaskProcessView(row) {
  processViewRow.value = row
  processViewRows.value = []
  processViewSubtitle.value = [
    '任务号：' + (row.taskNo || '—'),
    '生产计划：' + (row.prodPlanNo || row.prodPlanId || '—'),
    '计划数量：' + numberText(row.qtyPlan) + ' 件',
    '阶段工序：' + stageText(row.processStage || props.config.fixedFilters?.stage)
  ].join(' · ')
  processViewVisible.value = true
  processViewLoading.value = true
  try {
    const response = await getTaskDetail(row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载工序明细失败')
    processViewRows.value = buildTaskProcessViewRows(response.data?.data || {})
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载工序明细失败')
    processViewVisible.value = false
  } finally {
    processViewLoading.value = false
  }
}
function openEdit(row) {
  // 配置了独立编辑页的模块直接跳转，不在列表中打开通用编辑弹框。
  if (props.config.editPath) {
    router.push(props.config.editPath.replace(':id', row.id))
    return
  }
  editingId.value = row.id
  editingTaskRow.value = isStageTaskPanel.value ? row : null
  taskDetailSubs.value = []
  taskDetailProcesses.value = []
  taskEditMaterials.value = []
  resetForm(row)
  // 员工编辑页面从关系数据回填多部门、多角色选择。
  if (props.config.key === 'staffs') {
    const deptIds = lookupRecords('staffDepts')
      .filter(item => Number(item.staffId) === Number(row.id) && Number(item.status) === 1)
      .map(item => Number(item.deptId))
    form.deptIds = deptIds.length ? deptIds : (row.deptId ? [Number(row.deptId)] : [])
    form.roleIds = isAdminUser()
      ? lookupRecords('staffRoles')
        .filter(item => Number(item.staffId) === Number(row.id) && Number(item.status) === 1)
        .map(item => Number(item.roleId))
      : []
  }
  bankRows.value = []
  dialogVisible.value = true
  if (supportsOwnerBanks.value) loadOwnerBanks(row.id)
  // 工序任务：编辑弹框同时展示计划工序/小工序说明和领料单，并可直接发起领料。
  if (isStageTaskPanel.value) loadTaskEditDetail(row)
}

// 读取单位或供应商已维护的银行账户。
async function loadOwnerBanks(ownerId) {
  bankLoading.value = true
  try {
    const response = await http.get(`/sys/${bankResource.value}/${ownerId}/bank-accounts`)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载银行账户失败')
    bankRows.value = response.data?.data || []
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载银行账户失败')
  } finally {
    bankLoading.value = false
  }
}
// 独立保存当前单位或供应商的银行账户，不依赖外层主档保存按钮。
async function saveOwnerBanks(payload) {
  if (!editingId.value) {
    ElMessage.warning('请先保存单位或供应商主档，再单独保存银行账户')
    return
  }
  bankSaving.value = true
  try {
    const response = await http.put(`/sys/${bankResource.value}/${editingId.value}/bank-accounts`, payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存银行账户失败')
    bankRows.value = response.data?.data || []
    ElMessage.success('银行账户已保存')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存银行账户失败')
  } finally {
    bankSaving.value = false
  }
}

// 打开角色页面权限配置弹窗。
function openRolePermission(row) {
  activeRole.value = row
  permissionVisible.value = true
}
// 打开角色人员批量授权弹窗。
function openRoleStaffAuth(row) {
  activeRole.value = row
  roleStaffAuthVisible.value = true
}
// 打开员工多角色关联配置弹窗。
function openStaffRoles(row) {
  activeStaff.value = row
  staffRoleVisible.value = true
}
// 启动未启用账号：二次确认后调用后台接口，状态由未启用变为试用。
async function activateStaff(row) {
  try {
    await ElMessageBox.confirm(
      `确认启动员工「${row.staffName}」的账号吗？启动后状态变为试用，员工可登录系统；未分配页面权限前无法查看任何业务页面。`,
      '启动账号',
      { type: 'warning', confirmButtonText: '确认启动', cancelButtonText: '取消' }
    )
    const response = await http.post(`/ct/staffs/${row.id}/activate`)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '启动账号失败')
    ElMessage.success('账号已启动，员工状态已变为试用')
    await Promise.all([loadReferences(), load()])
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.response?.data?.message || error.message || '启动账号失败')
    }
  }
}
// 办理离职：二次确认后调用后台接口，状态改为离职并冻结部门、角色和权限关系。
async function resignStaff(row) {
  try {
    await ElMessageBox.confirm(
      `确认将员工「${row.staffName}」设为离职吗？离职后其部门、角色及权限关系将全部冻结，且无法登录系统。`,
      '办理离职',
      { type: 'warning', confirmButtonText: '确认离职', cancelButtonText: '取消' }
    )
    const response = await http.post(`/ct/staffs/${row.id}/resign`)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '办理离职失败')
    ElMessage.success('已办理离职，相关权限关系已冻结')
    await Promise.all([loadReferences(), load()])
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.response?.data?.message || error.message || '办理离职失败')
    }
  }
}
// 当前日期（yyyy-MM-dd），用于员工离职日期等默认当天字段。
function localTodayText() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}
// 新增员工时按姓名拼音自动填充登录名，仅在登录名仍为空时填充，不覆盖用户手填。
async function fillStaffLoginName() {
  if (props.config.key !== 'staffs' || editingId.value || form.loginName || !form.staffName) return
  try {
    const response = await http.get('/ct/staffs/pinyin', { params: { name: form.staffName } })
    const pinyin = response.data?.code === 0 ? response.data?.data : ''
    if (pinyin && !form.loginName) form.loginName = pinyin
  } catch {
    // 拼音预览失败时保留手工填写
  }
}
// 处理字段联动变化，并自动刷新关联选项。
function onFieldChange(field, value) {
  // 设备所属公司与归属分厂保持一致（归属分厂只能是公司级）；切换分厂后清掉不属于新分厂的部门。
  if (props.config.key === 'devices' && ['companyId', 'factoryId'].includes(field.prop)) {
    if (value) {
      form.companyId = value
      form.factoryId = value
      if (form.deptId) {
        const currentDept = lookupRecords('depts').find(item => Number(item.id) === Number(form.deptId))
        if (!deptBelongsToFactory(currentDept, value)) form.deptId = null
      }
    }
  }
  if (field.prop === 'subjectType') form.subjectId = null
  if (field.prop === 'ownerType') form.ownerId = null
  // 工资构成切到计件工时清空工资（计件工按报工核算，不填固定工资）
  if (field.prop === 'salaryType' && Number(value) !== 1) form.salary = null
  if (props.config.key === 'staffs') {
    if (field.prop === 'status' && Number(value) === 3 && !form.leaveDate) form.leaveDate = localTodayText()
    if (field.prop === 'staffName') fillStaffLoginName()
  }
  // 其他事项：年度固定消费自动勾选并默认按年重复；切到其他类型取消固定消费；风险类型切换时清理风险等级。
  if (props.config.key === 'misc-orders' && field.prop === 'matterType') {
    const type = Number(value)
    if (type === 3) {
      form.fixedExpense = 1
      if (!Number(form.recurCycle)) form.recurCycle = 1
    } else {
      form.fixedExpense = 0
      form.recurCycle = 0
    }
    if (type !== 4) {
      form.riskLevel = 0
      form.riskDesc = ''
    }
  }
}
// 角色或员工关联保存后刷新当前列表展示。
async function afterRelationSaved() {
  await Promise.all([loadReferences(), load()])
}
// 校验表单后新增或修改记录，并刷新列表。编码由后端生成，前端不再预生成。
async function save() {
  const missing = props.config.fields
    // 编码字段新增时由后端生成，不参与前端必填校验。
    .filter(field => !(isAutoCodeField(field) && !editingId.value))
    .filter(field => field.required && (form[field.prop] === null || form[field.prop] === undefined || form[field.prop] === '' || (Array.isArray(form[field.prop]) && form[field.prop].length === 0)))
    .map(field => fieldLabel(field))
  if (missing.length) {
    ElMessage.warning('请填写：' + missing.join('、'))
    return
  }
  // 格式校验：配置了 pattern 的字段，非空时必须匹配正则（如电话、银行卡号）；非必填字段留空时跳过。
  const patternErrors = []
  props.config.fields.forEach(field => {
    if (!field.pattern) return
    const raw = form[field.prop]
    if (raw === null || raw === undefined || String(raw).trim() === '') return
    const value = String(raw).replace(/\s+/g, '')
    const re = field.pattern instanceof RegExp ? field.pattern : new RegExp(field.pattern)
    if (!re.test(value)) patternErrors.push(field.patternMessage || `${fieldLabel(field)}格式不正确`)
  })
  if (patternErrors.length) {
    ElMessage.warning(patternErrors.join('；'))
    return
  }
  let bankPayload = []
  if (supportsOwnerBanks.value) {
    try {
      bankPayload = bankEditorRef.value?.validateAndGetRows() || []
    } catch (error) {
      ElMessage.warning(error.message || '银行账户信息不完整')
      return
    }
  }
  const wasEditing = Boolean(editingId.value)
  // 多选字段提交前把数组拼回逗号分隔字符串，与库内 varchar 存储保持一致。
  const payload = { ...form }
  // 设备台账的归属分厂即所属公司：指定公司视图取当前公司；全部公司视图取所选公司根节点。
  if (props.config.key === 'devices') {
    const companyId = isAllCompaniesLogin ? (form.factoryId || form.companyId) : defaultCompanyId()
    payload.companyId = companyId
    payload.factoryId = companyId
  }
  // 非管理员不提交角色字段，避免携带旧值误触发后端角色授权校验。
  if (!isAdminUser()) delete payload.roleIds
  props.config.fields.forEach(field => {
    // 关联下拉多选（员工部门、角色）直接提交数组，普通多选仍按逗号字符串落库。
    if (field.multiple && !field.lookup && Array.isArray(payload[field.prop])) {
      payload[field.prop] = payload[field.prop].join(',')
    }
  })
  saving.value = true
  try {
    const response = wasEditing
      ? await updateOne(props.config.api, editingId.value, payload)
      : await createOne(props.config.api, payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存失败')
    const ownerId = editingId.value || response.data?.data?.id
    if (!wasEditing && ownerId) editingId.value = ownerId
    if (supportsOwnerBanks.value) {
      if (!ownerId) throw new Error('保存成功但未取得单位或供应商主键')
      const bankResponse = await http.put(`/sys/${bankResource.value}/${ownerId}/bank-accounts`, bankPayload)
      if (bankResponse.data?.code !== 0) throw new Error(bankResponse.data?.message || '保存银行账户失败')
    }
    ElMessage.success(wasEditing ? '修改成功' : '新增成功')
    dialogVisible.value = false
    // 公共信息就是全系统下拉字典，改完立即刷新选项缓存。
    if (props.config.reloadOptionsOnMount) await loadOptions(true)
    await Promise.all([loadReferences(), load()])
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存失败')
  } finally {
    saving.value = false
  }
}
// 二次确认后删除当前记录，并刷新列表。
async function remove(row) {
  try {
    await ElMessageBox.confirm('确认删除这条数据吗？删除后不可恢复。', '删除确认', { type: 'warning' })
    await deleteOne(props.config.api, row.id)
    ElMessage.success('删除成功')
    await Promise.all([loadReferences(), load()])
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.response?.data?.message || '删除失败')
    }
  }
}

// ===== 领料：工序组长查看该计划全部领料单，批量确认已领料 =====
async function openMaterialPanel(row) {
  if (!row?.prodPlanId) {
    ElMessage.warning('该任务未关联生产计划，无法查看领料信息')
    return
  }
  materialTask.value = row
  materialSelection.value = []
  materialRows.value = []
  materialVisible.value = true
  await refreshMaterials()
}

async function refreshMaterials() {
  const planId = materialTask.value?.prodPlanId
  if (!planId) return
  materialLoading.value = true
  try {
    const response = await getMaterialReqs(planId)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '查询领料单失败')
    materialRows.value = response.data?.data || []
    materialSelection.value = []
    // 默认勾选全部「已出库」领料单，组长打开领料框后直接点确认即可。
    await nextTick()
    materialRows.value.forEach(row => {
      if (materialSelectable(row)) materialTableRef.value?.toggleRowSelection(row, true)
    })
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '查询领料单失败')
  } finally {
    materialLoading.value = false
  }
}

async function confirmMaterials() {
  const planId = materialTask.value?.prodPlanId
  // 未手动勾选时默认确认全部已出库领料单，避免弹框打开后还要再点选。
  const reqNos = materialSelection.value.length
    ? materialSelection.value
    : materialRows.value.filter(materialSelectable).map(row => row.reqNo)
  if (!reqNos.length) {
    ElMessage.warning('该计划暂无「已出库」的领料单，请先在出入库流水确认出库')
    return
  }
  materialConfirming.value = true
  try {
    const response = await confirmPickBatch(planId, reqNos)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '确认领料失败')
    ElMessage.success('已确认领料 ' + reqNos.length + ' 张领料单')
    materialSelection.value = []
    await refreshMaterials()
    if (dialogVisible.value && editingTaskRow.value?.prodPlanId === planId) {
      taskEditMaterials.value = materialRows.value
    }
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '确认领料失败')
  } finally {
    materialConfirming.value = false
  }
}

function planLabel(row) {
  const id = row?.prodPlanId
  if (!id) return '—'
  const records = lookupRecords('prodPlans') || []
  const hit = (records || []).find(item => Number(item.id) === Number(id))
  return hit ? (hit.prodPlanNo || ('#' + id)) : ('#' + id)
}

// 工序任务进度：完成数量 / 计划数量，按 30% / 50% / 70% 切换渐变颜色（与生产计划进度条口径一致）。
function taskProgressRate(row) {
  const plan = Number(row?.qtyPlan || 0)
  if (plan <= 0) return 0
  const done = Number(row?.qtyDone || 0)
  return Math.max(0, Math.min(100, Math.round(done / plan * 100)))
}
function taskProgressTone(row) {
  const rate = taskProgressRate(row)
  if (rate >= 70) return 'tone-70'
  if (rate >= 50) return 'tone-50'
  if (rate >= 30) return 'tone-30'
  return 'tone-low'
}

// 推进任务状态：领取 / 开工 / 完工，状态非法由后端拦截并返回提示。
const TASK_ACTION_TEXT = { pickup: '领取', start: '开工', finish: '完工' }
async function changeTaskStatus(row, action) {
  const taskId = row?.id
  if (!taskId) return ElMessage.warning('该任务缺少主键，无法推进状态')
  const api = action === 'pickup' ? pickupTask : action === 'start' ? startTask : finishTask
  if (action === 'finish') {
    try {
      await ElMessageBox.confirm('确认该任务已完工？完工后该工序任务将不能再报工。', '任务完工', { type: 'warning' })
    } catch { return }
  }
  try {
    const response = await api(taskId)
    if (response.data?.code !== 0) throw new Error(response.data?.message || (TASK_ACTION_TEXT[action] + '失败'))
    ElMessage.success('任务已' + TASK_ACTION_TEXT[action] + '：' + (row.taskNo || taskId))
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || (TASK_ACTION_TEXT[action] + '失败'))
  }
}

// 按月上汇总报工生成计件工资单：已存在的工资单累加计件额，已发放的不覆盖。
async function generateWageBillsByMonth() {
  const now = new Date()
  const defaultPeriod = now.getFullYear() + '-' + String(now.getMonth() + 1).padStart(2, '0')
  let period = ''
  try {
    const result = await ElMessageBox.prompt('按该月份汇总已审核的报工记录，生成或累计计件工资单（已发放的工资单不会被覆盖）', '按月上汇总工资单', {
      inputValue: defaultPeriod,
      inputPattern: /^\d{4}-(0[1-9]|1[0-2])$/,
      inputErrorMessage: '请输入 yyyy-MM，例如 2026-11',
      confirmButtonText: '开始汇总'
    })
    period = String(result.value || '').trim()
  } catch { return }
  try {
    const response = await generateWageBills(period)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '汇总失败')
    const count = response.data?.data ?? 0
    ElMessage.success(`${period} 汇总完成，共处理 ${count} 名员工的计件工资单`)
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '汇总工资单失败')
  }
}

onMounted(async () => {
  initFilterValues()
  await Promise.all([loadReferences(), load()])
})
</script>

<style scoped>
.picker-field {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}

.picker-trigger {
  flex: 1;
  cursor: pointer;
}

/* 员工所属部门/角色弹框选择触发器：外观接近多选输入框，内部展示已选标签。 */
.staff-relation-block {
  margin-top: 4px;
  padding: 12px 14px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  background: #fafbfc;
}

/* 自助注册账号处于未启用状态时，提示管理员先改状态再授权角色。 */
.staff-unenabled-tip {
  margin: 0 0 10px;
  padding: 9px 12px;
  border: 1px solid #f3d8a6;
  border-radius: 8px;
  background: #fff8eb;
  color: #9a5b00;
  font-size: 13px;
  line-height: 1.6;
}
.staff-relation-row {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}
.staff-relation-row + .staff-relation-row { margin-top: 10px; }
.staff-relation-label {
  flex: 0 0 56px;
  line-height: 32px;
  color: #606266;
  font-size: 14px;
  text-align: right;
}
.staff-relation-value { flex: 1; }
.relation-trigger {
  flex: 1;
  min-height: 32px;
  max-height: 96px;
  overflow-y: auto;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 5px;
  padding: 4px 8px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background: #fff;
  cursor: pointer;
  box-sizing: border-box;
}
.relation-trigger:hover { border-color: #c0c4cc; }
.relation-trigger.is-disabled { background: #f5f7fa; color: #a8abb2; cursor: not-allowed; }
.relation-placeholder { color: #a8abb2; font-size: 13px; line-height: 22px; }

.ledger-filter {
  width: 140px;
}

.ledger-date-filter {
  width: 230px;
}

/* 任务状态按状态码区分标签色：待领取灰、已下发橙、已领取蓝、生产中紫、已完成绿、已驳回红 */
.el-tag.flow-tag-task-1 { --el-tag-bg-color: #f4f4f5; --el-tag-border-color: #d3d4d6; --el-tag-text-color: #909399; }
.el-tag.flow-tag-task-2 { --el-tag-bg-color: #fdf6ec; --el-tag-border-color: #f3d19e; --el-tag-text-color: #e6a23c; }
.el-tag.flow-tag-task-3 { --el-tag-bg-color: #ecf5ff; --el-tag-border-color: #a0cfff; --el-tag-text-color: #409eff; }
.el-tag.flow-tag-task-4 { --el-tag-bg-color: #f5f0ff; --el-tag-border-color: #c4b5fd; --el-tag-text-color: #722ed1; }
.el-tag.flow-tag-task-5 { --el-tag-bg-color: #f0f9eb; --el-tag-border-color: #b3e19d; --el-tag-text-color: #67c23a; }
.el-tag.flow-tag-task-8 { --el-tag-bg-color: #fef0f0; --el-tag-border-color: #fab6b6; --el-tag-text-color: #f56c6c; }

.task-detail-block {
  margin-top: 14px;
  padding: 12px 14px;
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  background: var(--el-fill-color-lighter);
}
.task-detail-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}
.task-detail-head-sub {
  margin-top: 14px;
}
.task-detail-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

/* 筛选条件：字段名称放在输入框前面 */
.filter-field {
  display: flex;
  align-items: center;
  gap: 6px;
}

.filter-label {
  color: var(--el-text-color-regular);
  font-size: 13px;
  white-space: nowrap;
}

.filter-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: auto;
}

/* 六个工序任务页查询区：五列等宽网格，标签固定宽度右对齐，查询/重置独立一行右对齐 */
.stage-task-toolbar {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 10px 14px;
  align-items: center;
  padding: 12px 14px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  background: #fafcff;
}
.stage-task-toolbar .filter-field {
  min-width: 0;
}
.stage-task-toolbar .filter-label {
  flex: 0 0 70px;
  text-align: right;
}
.stage-task-toolbar .filter-field .search-input,
.stage-task-toolbar .filter-field .ledger-filter,
.stage-task-toolbar .filter-field .ledger-date-filter {
  flex: 1 1 auto;
  width: auto;
  min-width: 0;
}
.stage-task-toolbar .filter-actions {
  grid-column: 1 / -1;
  justify-content: flex-end;
  margin-left: 0;
  padding-top: 10px;
  border-top: 1px dashed var(--el-border-color-lighter);
}
.stage-task-toolbar .filter-actions .table-toolbar-actions {
  margin-left: 4px;
}
@media (max-width: 1200px) {
  .stage-task-toolbar {
    grid-template-columns: 1fr;
  }
}

/* 任务进度条：按完成率分段渐变，低进度红色、30% 橙色、50% 蓝色、70% 以上绿色 */
.task-progress {
  width: 100%;
  padding-right: 4px;
}
.task-progress :deep(.el-progress__text) {
  font-size: 12px;
  min-width: 36px;
}
.task-progress.tone-low :deep(.el-progress-bar__inner) { background: linear-gradient(90deg, #f87171, #fb923c); }
.task-progress.tone-30 :deep(.el-progress-bar__inner) { background: linear-gradient(90deg, #f59e0b, #facc15); }
.task-progress.tone-50 :deep(.el-progress-bar__inner) { background: linear-gradient(90deg, #38bdf8, #2563eb); }
.task-progress.tone-70 :deep(.el-progress-bar__inner) { background: linear-gradient(90deg, #34d399, #16a34a); }

.ledger-switch {
  margin-left: 4px;
}

.ledger-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 28px;
  margin: 4px 0 14px;
  padding: 12px 16px;
  border: 1px solid var(--el-border-color-light);
  border-radius: 6px;
  background: var(--el-fill-color-lighter);
}

.ledger-summary-item {
  display: flex;
  align-items: baseline;
  gap: 8px;
  color: var(--el-text-color-secondary);
}

.ledger-summary-item strong {
  color: var(--el-text-color-primary);
  font-size: 16px;
}

.ledger-summary-overdue strong {
  color: var(--el-color-danger);
}
.operation-group{display:inline-flex;align-items:center;justify-content:center;gap:5px;white-space:nowrap;max-width:100%}
.operation-chip{height:25px;line-height:23px;padding:0 8px;border-radius:6px;border:1px solid transparent;font-size:12px;font-weight:500;cursor:pointer;background:#f5f7fa;color:#5b6b80;transition:all .16s ease;white-space:nowrap}
.operation-chip:hover{transform:translateY(-1px);filter:brightness(.98)}
.operation-chip:active{transform:translateY(0)}
.operation-chip.is-primary{color:#2563c9;background:#eef5ff;border-color:#d9e8ff}
.operation-chip.is-warning{color:#b36b00;background:#fff7e8;border-color:#ffe2b8}
.operation-chip.is-danger{color:#d14343;background:#fff1f1;border-color:#ffd6d6}
.operation-chip.is-success{color:#1f8f5f;background:#ecfaf3;border-color:#c8f0de}
.operation-chip.is-info{color:#4b6b88;background:#eef5f9;border-color:#d7e7f1}
</style>
