<template>
  <section class="matter-page">
    <div class="matter-summary-grid">
      <div class="matter-summary-card is-total">
        <div class="summary-label">全部事项</div>
        <div class="summary-value">{{ overview.total }}<span class="summary-unit">项</span></div>
        <div class="summary-desc">消防整改、采购计划、固定消费及风险事项</div>
      </div>
      <div class="matter-summary-card is-fire">
        <div class="summary-label">消防待整改</div>
        <div class="summary-value">{{ overview.firePendingCount }}<span class="summary-unit">项</span></div>
        <div class="summary-desc">已逾期 {{ overview.fireOverdueCount }} 项 · 待验收 {{ overview.fireAcceptanceCount }} 项</div>
      </div>
      <div class="matter-summary-card is-fixed">
        <div class="summary-label">年度固定消费</div>
        <div class="summary-value">{{ money(overview.fixedExpenseAmount) }}<span class="summary-unit">元</span></div>
        <div class="summary-desc">共 {{ overview.fixedExpenseCount }} 项，例如房租、年费等</div>
      </div>
      <div class="matter-summary-card is-risk">
        <div class="summary-label">风险/异常事项</div>
        <div class="summary-value">{{ overview.riskCount }}<span class="summary-unit">项</span></div>
        <div class="summary-desc">已登记风险等级或风险说明的事项</div>
      </div>
      <div class="matter-summary-card is-due">
        <div class="summary-label">到期提醒</div>
        <div class="summary-value">{{ overview.dueSoonCount + overview.overdueCount }}<span class="summary-unit">项</span></div>
        <div class="summary-desc">30天内到期 {{ overview.dueSoonCount }} 项 · 已逾期 {{ overview.overdueCount }} 项</div>
      </div>
    </div>

    <div class="content-panel matter-panel">
      <div class="panel-heading matter-heading">
        <div>
          <h3>其他事项台账</h3>
          <p>统一记录消防检查整改、采购设备计划、年度固定消费、风险异常事项，并可关联报账单和应收应付单</p>
        </div>
        <el-button v-if="canEdit" type="primary" :icon="Plus" @click="openCreate">新增事项</el-button>
      </div>

      <div class="matter-type-tabs">
        <button
          v-for="item in typeTabs"
          :key="item.value"
          type="button"
          class="matter-type-tab"
          :class="[{ active: String(query.matterType ?? '') === String(item.value ?? '') }, 'is-' + item.value]"
          @click="selectTypeTab(item.value)"
        >
          <span class="type-dot"></span>
          <span>{{ item.label }}</span>
        </button>
      </div>

      <div class="matter-filter-grid">
        <div class="matter-filter-item">
          <span class="matter-filter-label">关键词</span>
          <el-input v-model="query.keyword" clearable :placeholder="filterKeywordPlaceholder" @keyup.enter="search" @clear="search" />
        </div>

        <template v-if="isFireView">
          <div class="matter-filter-item">
            <span class="matter-filter-label">隐患等级</span>
            <el-select v-model="query.riskLevel" clearable placeholder="全部隐患等级" @change="search">
              <el-option v-for="item in hazardOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </div>
          <div class="matter-filter-item">
            <span class="matter-filter-label">整改状态</span>
            <el-select v-model="query.rectifyStatus" clearable placeholder="全部整改状态" @change="search">
              <el-option v-for="item in rectifyStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </div>
          <div class="matter-filter-item">
            <span class="matter-filter-label">责任部门</span>
            <el-select v-model="query.rectifyDeptId" filterable clearable placeholder="全部责任部门" @change="search">
              <el-option v-for="item in deptOptions" :key="item.id" :label="deptLabel(item)" :value="item.id" />
            </el-select>
          </div>
        </template>

        <template v-else>
          <div class="matter-filter-item">
            <span class="matter-filter-label">年度固定消费</span>
            <el-select v-model="query.fixedExpense" clearable placeholder="全部" @change="search">
              <el-option label="是" :value="1" />
              <el-option label="否" :value="0" />
            </el-select>
          </div>
          <div class="matter-filter-item">
            <span class="matter-filter-label">风险等级</span>
            <el-select v-model="query.riskLevel" clearable placeholder="全部风险等级" @change="search">
              <el-option v-for="item in riskOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </div>
          <div class="matter-filter-item">
            <span class="matter-filter-label">事项状态</span>
            <el-select v-model="query.status" clearable placeholder="全部状态" @change="search">
              <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </div>
        </template>
      </div>
      <div class="matter-filter-actions">
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="resetSearch">重置</el-button>
        <span class="matter-total-hint">共 {{ total }} 条{{ isFireView ? '消防整改事项' : '事项' }}</span>
      </div>

      <el-table
        v-loading="loading"
        :data="rows"
        row-key="id"
        border
        stripe
        :row-class-name="rowClassName"
        :empty-text="emptyText"
      >
        <template v-if="isFireView">
          <el-table-column prop="miscNo" label="事项单号" width="145" />
          <el-table-column label="整改事项 / 隐患" min-width="230" show-overflow-tooltip>
            <template #default="{ row }">
              <div class="matter-title-cell">
                <span class="matter-title-text">{{ row.title || '—' }}</span>
                <span class="matter-fire-location">{{ row.hazardLocation || '未填写隐患地点' }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="隐患等级" width="100" align="center">
            <template #default="{ row }">
              <el-tag v-if="Number(row.riskLevel) > 0" :type="hazardTagType(row.riskLevel)" effect="light" size="small">
                {{ hazardLabel(row.riskLevel) }}
              </el-tag>
              <span v-else class="matter-muted">—</span>
            </template>
          </el-table-column>
          <el-table-column prop="inspectionUnit" label="检查单位" width="160" show-overflow-tooltip />
          <el-table-column label="检查日期" width="110">
            <template #default="{ row }">{{ row.inspectionDate || '—' }}</template>
          </el-table-column>
          <el-table-column label="整改期限" width="170">
            <template #default="{ row }">
              <div class="matter-deadline-cell">
                <span>{{ row.rectifyDeadline || row.nextDueDate || '未设置' }}</span>
                <el-tag v-if="dueTag(row)" :type="dueTag(row).type" effect="light" size="small">{{ dueTag(row).label }}</el-tag>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="责任部门" width="125" show-overflow-tooltip>
            <template #default="{ row }">{{ deptName(row.rectifyDeptId || row.deptId) }}</template>
          </el-table-column>
          <el-table-column label="责任人" width="105" show-overflow-tooltip>
            <template #default="{ row }">{{ staffName(row.rectifyOwnerId) }}</template>
          </el-table-column>
          <el-table-column label="整改状态" width="105" align="center">
            <template #default="{ row }">
              <el-tag :type="rectifyStatusTagType(row.rectifyStatus)" effect="light">
                {{ rectifyStatusLabel(row.rectifyStatus) }}
              </el-tag>
            </template>
          </el-table-column>
        </template>

        <template v-else>
          <el-table-column prop="miscNo" label="事项单号" width="150" />
          <el-table-column label="事项类型" width="145">
            <template #default="{ row }">
              <span class="matter-type-badge" :class="'is-' + Number(row.matterType)">{{ typeLabel(row.matterType) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="事项名称 / 事由" min-width="210" show-overflow-tooltip>
            <template #default="{ row }">
              <div class="matter-title-cell">
                <span class="matter-title-text">{{ row.title || '—' }}</span>
                <span v-if="Number(row.matterType) === 4 && row.riskDesc" class="matter-risk-desc">{{ row.riskDesc }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="申请部门" width="120" show-overflow-tooltip>
            <template #default="{ row }">{{ deptName(row.deptId) }}</template>
          </el-table-column>
          <el-table-column label="申请人" width="100" show-overflow-tooltip>
            <template #default="{ row }">{{ staffName(row.applicantId) }}</template>
          </el-table-column>
          <el-table-column prop="applyDate" label="申请日期" width="110" />
          <el-table-column label="固定消费/周期" width="155">
            <template #default="{ row }">
              <template v-if="Number(row.fixedExpense) === 1">
                <el-tag type="warning" effect="light" size="small">{{ cycleLabel(row.recurCycle) }}</el-tag>
                <span class="matter-sub-text">{{ row.nextDueDate || '未设置日期' }}</span>
              </template>
              <span v-else class="matter-muted">—</span>
            </template>
          </el-table-column>
          <el-table-column label="金额（含税）" width="130" align="right">
            <template #default="{ row }">
              <div class="matter-money">{{ money(row.amountTax) }}</div>
              <div class="matter-sub-text">不含税 {{ money(row.amount) }}</div>
            </template>
          </el-table-column>
          <el-table-column label="到期 / 风险" width="175">
            <template #default="{ row }">
              <div class="matter-alert-tags">
                <el-tag v-if="dueTag(row)" :type="dueTag(row).type" effect="light" size="small">{{ dueTag(row).label }}</el-tag>
                <el-tag v-if="Number(row.riskLevel) > 0" :type="riskTagType(row.riskLevel)" effect="light" size="small">{{ Number(row.matterType) === 1 ? hazardLabel(row.riskLevel) : riskLabel(row.riskLevel) }}</el-tag>
              </div>
              <span v-if="!dueTag(row) && Number(row.riskLevel) <= 0" class="matter-muted">—</span>
            </template>
          </el-table-column>
          <el-table-column prop="viewerLabel" label="可见范围" width="145" show-overflow-tooltip>
            <template #default="{ row }">{{ row.viewerLabel || '所有有权限人员' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="95" align="center">
            <template #default="{ row }">
              <el-tag :type="statusTagType(row.status)" effect="light">{{ statusLabel(row.status) }}</el-tag>
            </template>
          </el-table-column>
        </template>

        <el-table-column v-if="canEdit" label="操作" fixed="right" width="238" align="center">
          <template #default="{ row }">
            <div class="matter-operation-group">
              <button type="button" class="matter-operation-chip is-edit" @click.stop="openEdit(row)">编辑</button>
              <button type="button" class="matter-operation-chip is-link" @click.stop="openRelations(row)">关联单据</button>
              <button type="button" class="matter-operation-chip is-delete" @click.stop="removeMatter(row)">删除</button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="current"
        v-model:page-size="size"
        class="matter-pager"
        background
        layout="total, sizes, prev, pager, next, jumper"
        :page-sizes="[10, 20, 50]"
        :total="total"
        @current-change="load"
        @size-change="search"
      />
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="1020px"
      top="4vh"
      destroy-on-close
      class="matter-dialog"
    >
      <div class="matter-form-top">
        <div class="matter-form-code">
          <span>事项单号</span>
          <el-input :model-value="form.miscNo || '保存后自动生成（MS 开头）'" disabled />
        </div>
        <div class="matter-form-type-tip">
          <span class="tip-label">请选择事项类型</span>
          <span class="tip-desc">{{ currentType.desc }}</span>
        </div>
      </div>
      <div class="matter-type-selector">
        <button
          v-for="item in typeOptions"
          :key="item.value"
          type="button"
          class="matter-type-option"
          :class="[{ active: Number(form.matterType) === item.value }, 'is-' + item.value]"
          @click="changeMatterType(item.value)"
        >
          <span class="option-dot"></span>
          <span class="option-label">{{ item.label }}</span>
        </button>
      </div>

      <el-form label-position="top" class="matter-form">
        <div class="matter-form-section">
          <div class="matter-section-title">基础信息</div>
          <div class="matter-form-grid">
            <el-form-item :label="titleLabel" required class="span-2">
              <el-input v-model="form.title" maxlength="100" show-word-limit :placeholder="titlePlaceholder" />
            </el-form-item>
            <el-form-item :label="isFireForm ? '登记部门' : '申请部门'">
              <el-select v-model="form.deptId" filterable clearable placeholder="请选择部门">
                <el-option v-for="item in deptOptions" :key="item.id" :label="deptLabel(item)" :value="item.id" />
              </el-select>
            </el-form-item>
            <el-form-item :label="isFireForm ? '检查 / 登记人' : '申请人'">
              <el-select v-model="form.applicantId" filterable clearable placeholder="请选择人员">
                <el-option v-for="item in staffOptions" :key="item.id" :label="staffOptionLabel(item)" :value="item.id" />
              </el-select>
            </el-form-item>
            <el-form-item :label="isFireForm ? '检查 / 登记日期' : '申请日期'" required>
              <el-date-picker v-model="form.applyDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择日期" />
            </el-form-item>
            <el-form-item v-if="!isFireForm" label="事项状态">
              <el-select v-model="form.status">
                <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </div>
        </div>

        <div class="matter-form-section">
          <div class="matter-section-title">{{ formSectionTitle }}</div>
          <div class="matter-form-grid">
            <template v-if="Number(form.matterType) === 1">
              <el-form-item label="检查单位 / 上级检查部门" required class="span-2">
                <el-input v-model="form.inspectionUnit" maxlength="120" placeholder="例如：消防救援大队 / 公司安全检查组" />
              </el-form-item>
              <el-form-item label="检查日期" required>
                <el-date-picker v-model="form.inspectionDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择检查日期" />
              </el-form-item>
              <el-form-item label="整改期限" required>
                <el-date-picker v-model="form.rectifyDeadline" type="date" value-format="YYYY-MM-DD" placeholder="请选择要求完成整改的日期" />
              </el-form-item>
              <el-form-item label="隐患地点 / 区域" required class="span-2">
                <el-input v-model="form.hazardLocation" maxlength="255" placeholder="例如：2号仓库东侧消防通道、缝制车间二楼配电箱" />
              </el-form-item>
              <el-form-item label="隐患等级" required class="span-2">
                <el-radio-group v-model="form.riskLevel" class="matter-risk-radios">
                  <el-radio-button :value="1">一般隐患</el-radio-button>
                  <el-radio-button :value="2">较大隐患</el-radio-button>
                  <el-radio-button :value="3">重大隐患</el-radio-button>
                </el-radio-group>
              </el-form-item>
              <el-form-item label="责任部门" required>
                <el-select v-model="form.rectifyDeptId" filterable clearable placeholder="请选择整改责任部门">
                  <el-option v-for="item in deptOptions" :key="item.id" :label="deptLabel(item)" :value="item.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="整改责任人" required>
                <el-select v-model="form.rectifyOwnerId" filterable clearable placeholder="请选择整改责任人">
                  <el-option v-for="item in staffOptions" :key="item.id" :label="staffOptionLabel(item)" :value="item.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="整改要求 / 措施" required class="span-2">
                <el-input v-model="form.rectifyMeasure" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="填写上级检查提出的整改要求、具体整改措施和完成标准" />
              </el-form-item>
              <el-form-item label="整改状态" required>
                <el-select v-model="form.rectifyStatus">
                  <el-option v-for="item in rectifyStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
              </el-form-item>
              <el-form-item label="整改费用（元，选填）">
                <el-input-number v-model="form.amount" :min="0" :precision="2" :step="100" controls-position="right" style="width: 100%" />
              </el-form-item>
              <el-form-item v-if="Number(form.rectifyStatus) === 2 || Number(form.rectifyStatus) === 3" label="整改完成 / 验收日期">
                <el-date-picker v-model="form.finishDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择整改完成或验收日期" />
              </el-form-item>
              <el-form-item :required="Number(form.rectifyStatus) === 3" :class="{ 'span-2': Number(form.rectifyStatus) !== 2 }" label="整改完成情况 / 验收结果">
                <el-input v-model="form.rectifyResult" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="填写整改落实情况、复查验收结论或销号说明" />
              </el-form-item>
            </template>

            <template v-else-if="Number(form.matterType) === 2">
              <el-form-item label="供应商">
                <el-select v-model="form.supplierId" filterable clearable placeholder="请选择供应商">
                  <el-option v-for="item in supplierOptions" :key="item.id" :label="supplierLabel(item)" :value="item.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="预计完成日期">
                <el-date-picker v-model="form.expectDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择预计完成日期" />
              </el-form-item>
              <el-form-item label="合同 / 发票号">
                <el-input v-model="form.contractNo" placeholder="采购合同号或发票号" />
              </el-form-item>
              <el-form-item label="内部关联类型">
                <el-select v-model="form.refType">
                  <el-option label="不关联" :value="0" />
                  <el-option label="销售订单" :value="1" />
                  <el-option label="采购单" :value="2" />
                </el-select>
              </el-form-item>
              <el-form-item label="内部关联单号">
                <el-input v-model="form.refNo" :disabled="!Number(form.refType)" placeholder="选择关联类型后填写单号" />
              </el-form-item>
              <el-form-item label="验收 / 证书单号">
                <el-input v-model="form.certNo" placeholder="设备验收单号或证书号" />
              </el-form-item>
            </template>

            <template v-else-if="Number(form.matterType) === 3">
              <el-form-item label="固定消费周期" required>
                <el-select v-model="form.recurCycle">
                  <el-option v-for="item in cycleOptions" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
              </el-form-item>
              <el-form-item label="下次到期 / 缴费日期" required>
                <el-date-picker v-model="form.nextDueDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择下次缴费日期" />
              </el-form-item>
              <el-form-item label="收款单位 / 供应商">
                <el-select v-model="form.supplierId" filterable clearable placeholder="请选择收款单位或供应商">
                  <el-option v-for="item in supplierOptions" :key="item.id" :label="supplierLabel(item)" :value="item.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="合同 / 发票号">
                <el-input v-model="form.contractNo" placeholder="租赁合同编号或发票号" />
              </el-form-item>
            </template>

            <template v-else-if="Number(form.matterType) === 4">
              <el-form-item label="风险等级" required>
                <el-radio-group v-model="form.riskLevel" class="matter-risk-radios">
                  <el-radio-button :value="1">低风险</el-radio-button>
                  <el-radio-button :value="2">中风险</el-radio-button>
                  <el-radio-button :value="3">高风险</el-radio-button>
                </el-radio-group>
              </el-form-item>
              <el-form-item label="预计处理完成日期">
                <el-date-picker v-model="form.expectDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择预计完成日期" />
              </el-form-item>
              <el-form-item label="风险 / 异常说明" required class="span-2">
                <el-input v-model="form.riskDesc" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="请详细描述风险或异常情况、影响范围及处理建议" />
              </el-form-item>
            </template>

            <template v-else>
              <el-form-item label="到期日期">
                <el-date-picker v-model="form.nextDueDate" type="date" value-format="YYYY-MM-DD" placeholder="选填，到期前可提醒" />
              </el-form-item>
              <el-form-item label="供应商 / 往来单位">
                <el-select v-model="form.supplierId" filterable clearable placeholder="请选择供应商或往来单位">
                  <el-option v-for="item in supplierOptions" :key="item.id" :label="supplierLabel(item)" :value="item.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="合同 / 发票号">
                <el-input v-model="form.contractNo" placeholder="合同编号或发票号" />
              </el-form-item>
              <el-form-item label="内部关联类型">
                <el-select v-model="form.refType">
                  <el-option label="不关联" :value="0" />
                  <el-option label="销售订单" :value="1" />
                  <el-option label="采购单" :value="2" />
                </el-select>
              </el-form-item>
              <el-form-item label="内部关联单号">
                <el-input v-model="form.refNo" :disabled="!Number(form.refType)" placeholder="选择关联类型后填写单号" />
              </el-form-item>
            </template>

            <template v-if="Number(form.matterType) !== 1 && Number(form.matterType) !== 4">
              <el-form-item label="不含税金额">
                <el-input-number v-model="form.amount" :min="0" :precision="2" :step="100" controls-position="right" style="width: 100%" />
              </el-form-item>
              <el-form-item label="税率（0.13 = 13%）">
                <el-input-number v-model="form.taxRate" :min="0" :max="1" :precision="4" :step="0.01" controls-position="right" style="width: 100%" />
              </el-form-item>
              <el-form-item label="价税合计（自动计算）">
                <div class="matter-calculated-money">{{ money(amountTax) }} 元</div>
              </el-form-item>
            </template>
            <template v-else-if="Number(form.matterType) === 4">
              <el-form-item label="涉及金额（选填）">
                <el-input-number v-model="form.amount" :min="0" :precision="2" :step="100" controls-position="right" style="width: 100%" />
              </el-form-item>
            </template>

            <el-form-item v-if="Number(form.matterType) === 2 || Number(form.matterType) === 3" label="预计完成 / 付款日期">
              <el-date-picker v-model="form.expectDate" type="date" value-format="YYYY-MM-DD" placeholder="选填" />
            </el-form-item>
          </div>
        </div>

        <div class="matter-form-section">
          <div class="matter-section-title">可见范围与备注</div>
          <div class="matter-form-grid">
            <el-form-item label="可见人员" class="span-2">
              <el-select v-model="form.viewerIds" multiple filterable collapse-tags collapse-tags-tooltip placeholder="留空表示所有有权限管理人员可见">
                <el-option v-for="item in staffOptions" :key="item.id" :label="staffOptionLabel(item)" :value="item.id" />
              </el-select>
              <div class="matter-form-hint">留空表示所有有“其他事项”查看权限的管理人员可见；指定人员后仅管理员、创建人及所选人员可见。</div>
            </el-form-item>
            <el-form-item label="备注" class="span-2">
              <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="300" show-word-limit placeholder="补充说明，选填" />
            </el-form-item>
          </div>
        </div>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <MatterRelationDialog ref="relationDialogRef" @saved="load" />
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import http from '../api/http'
import { loadLookupData } from '../api/lookups'
import { getStoredUser, hasPermission } from '../utils/auth'
import { PERMISSION_ACTION } from '../constants/business'
import MatterRelationDialog from '../components/MatterRelationDialog.vue'

const RESOURCE = '/misc?tab=misc-orders'
const canEdit = computed(() => hasPermission(RESOURCE, PERMISSION_ACTION.EDIT))

const typeOptions = [
  { value: 1, label: '消防检查整改', desc: '上级或内部消防检查后需要整顿的事项，记录检查单位、隐患、整改期限、责任人和验收销号情况。' },
  { value: 2, label: '采购/设备采购计划', desc: '设备采购计划、固定资产、装修采购等，可关联采购单和报账单。' },
  { value: 3, label: '年度固定消费', desc: '房租、年费、固定服务费等每年重复发生的固定支出，默认按年记录。' },
  { value: 4, label: '风险/异常事项', desc: '登记风险或异常情况，标记风险等级并持续跟踪，提醒管理人员关注。' },
  { value: 5, label: '其他事项', desc: '其他日常费用、临时事项及需要留痕的费用支出。' }
]
const typeTabs = [{ value: '', label: '全部事项' }, ...typeOptions]
const cycleOptions = [
  { value: 1, label: '每年' },
  { value: 2, label: '每半年' },
  { value: 3, label: '每季度' },
  { value: 4, label: '每月' }
]
const riskOptions = [
  { value: 1, label: '低风险' },
  { value: 2, label: '中风险' },
  { value: 3, label: '高风险' }
]
const hazardOptions = [
  { value: 1, label: '一般隐患' },
  { value: 2, label: '较大隐患' },
  { value: 3, label: '重大隐患' }
]
const rectifyStatusOptions = [
  { value: 0, label: '待整改' },
  { value: 1, label: '整改中' },
  { value: 2, label: '待验收' },
  { value: 3, label: '已完成' }
]
const statusOptions = [
  { value: 1, label: '草稿' },
  { value: 2, label: '审批中' },
  { value: 3, label: '执行中' },
  { value: 4, label: '已完成' },
  { value: 5, label: '取消' }
]

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(20)
const query = reactive({
  keyword: '',
  matterType: '',
  fixedExpense: null,
  riskLevel: null,
  status: null,
  rectifyStatus: null,
  rectifyDeptId: null
})
const hasActiveQuery = computed(() => String(query.keyword || '').trim() !== ''
  || query.fixedExpense != null || query.riskLevel != null || query.status != null
  || query.rectifyStatus != null || query.rectifyDeptId != null)
const emptyText = computed(() => hasActiveQuery.value
  ? (isFireView.value ? '没有符合条件的消防整改事项，可调整筛选或点击「重置」' : '没有符合条件的事项，可调整筛选或点击「重置」')
  : (isFireView.value ? '暂无消防整改事项，点击右上角新增' : '暂无其他事项，点击右上角新增'))
const overview = reactive({
  total: 0,
  fixedExpenseCount: 0,
  fixedExpenseAmount: 0,
  riskCount: 0,
  dueSoonCount: 0,
  overdueCount: 0,
  firePendingCount: 0,
  fireOverdueCount: 0,
  fireAcceptanceCount: 0
})

const deptOptions = ref([])
const staffOptions = ref([])
const supplierOptions = ref([])

const dialogVisible = ref(false)
const editingId = ref(null)
const form = reactive({})
const relationDialogRef = ref(null)

const isFireView = computed(() => Number(query.matterType) === 1)
const isFireForm = computed(() => Number(form.matterType) === 1)
const currentType = computed(() => typeOptions.find(item => item.value === Number(form.matterType)) || typeOptions[4])
const filterKeywordPlaceholder = computed(() => isFireView.value
  ? '事项单号 / 整改事项 / 隐患地点 / 检查单位'
  : '事项单号 / 事项名称 / 事由')
const dialogTitle = computed(() => {
  const prefix = editingId.value ? '编辑' : '新增'
  return prefix + (isFireForm.value ? '消防整改事项' : '其他事项')
})
const titleLabel = computed(() => isFireForm.value ? '整改事项 / 隐患名称' : '事项名称 / 事由')
const formSectionTitle = computed(() => {
  const type = Number(form.matterType)
  if (type === 1) return '消防检查整改信息'
  if (type === 2) return '采购 / 设备采购计划信息'
  if (type === 3) return '年度固定消费信息'
  if (type === 4) return '风险 / 异常信息'
  return '其他事项信息'
})
const titlePlaceholder = computed(() => {
  const type = Number(form.matterType)
  if (type === 1) return '例如：二楼缝制车间灭火器过期、消防通道堆放杂物整改'
  if (type === 2) return '例如：缝纫车间新增设备采购计划'
  if (type === 3) return '例如：2027年度厂房房租'
  if (type === 4) return '例如：仓库消防通道堆放异常'
  return '请填写事项名称或具体事由'
})
const amountTax = computed(() => {
  const amount = Number(form.amount || 0)
  const rate = Number(form.taxRate || 0)
  return Math.round((amount * (1 + rate)) * 100) / 100
})

function todayText() {
  return new Date().toLocaleDateString('sv-SE')
}
function money(value) {
  return Number(value || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}
function typeLabel(value) {
  return typeOptions.find(item => item.value === Number(value))?.label || '其他事项'
}
function cycleLabel(value) {
  return cycleOptions.find(item => item.value === Number(value))?.label || '每年'
}
function riskLabel(value) {
  return riskOptions.find(item => item.value === Number(value))?.label || ''
}
function hazardLabel(value) {
  return hazardOptions.find(item => item.value === Number(value))?.label || ''
}
function riskTagType(value) {
  if (Number(value) === 3) return 'danger'
  if (Number(value) === 2) return 'warning'
  return 'info'
}
function hazardTagType(value) {
  if (Number(value) === 3) return 'danger'
  if (Number(value) === 2) return 'warning'
  return 'info'
}
function rectifyStatusLabel(value) {
  return rectifyStatusOptions.find(item => item.value === Number(value ?? 0))?.label || '待整改'
}
function rectifyStatusTagType(value) {
  if (Number(value) === 3) return 'success'
  if (Number(value) === 2) return 'primary'
  if (Number(value) === 1) return 'warning'
  return 'danger'
}
function statusLabel(value) {
  return statusOptions.find(item => item.value === Number(value))?.label || '—'
}
function statusTagType(value) {
  if (Number(value) === 4) return 'success'
  if (Number(value) === 5) return 'info'
  if (Number(value) === 2) return 'warning'
  if (Number(value) === 3) return 'primary'
  return 'info'
}
function deptLabel(item) {
  return item.deptName || item.shortName || item.deptCode || ('部门#' + item.id)
}
function staffOptionLabel(item) {
  return (item.staffName || '') + (item.staffCode ? '（' + item.staffCode + '）' : '')
}
function supplierLabel(item) {
  return item.supName || item.supCode || ('供应商#' + item.id)
}
function deptName(id) {
  if (!id) return '—'
  const item = deptOptions.value.find(entry => Number(entry.id) === Number(id))
  return item ? deptLabel(item) : '#' + id
}
function staffName(id) {
  if (!id) return '—'
  const item = staffOptions.value.find(entry => Number(entry.id) === Number(id))
  return item ? item.staffName : '#' + id
}
function dueTag(row) {
  if (!row) return null
  if (Number(row.status) === 4 || Number(row.status) === 5) return null
  if (Number(row.matterType) === 1 && Number(row.rectifyStatus) === 3) return null
  const due = Number(row.matterType) === 1 ? (row.rectifyDeadline || row.nextDueDate) : row.nextDueDate
  if (!due) return null
  const today = new Date(todayText() + 'T00:00:00')
  const target = new Date(String(due).slice(0, 10) + 'T00:00:00')
  if (Number.isNaN(target.getTime())) return null
  const days = Math.round((target - today) / 86400000)
  if (days < 0) return { type: 'danger', label: (Number(row.matterType) === 1 ? '逾期 ' : '已逾期 ') + Math.abs(days) + ' 天' }
  if (days === 0) return { type: 'danger', label: '今日到期' }
  if (days <= 30) return { type: 'warning', label: days + ' 天内到期' }
  return null
}
function rowClassName({ row }) {
  const due = dueTag(row)
  if ((due && due.type === 'danger') || Number(row.riskLevel) >= 3) return 'matter-row-alert'
  return ''
}

async function load() {
  loading.value = true
  try {
    const response = await http.get('/ms/orders/page', {
      params: {
        current: current.value,
        size: size.value,
        keyword: query.keyword?.trim() || undefined,
        matterType: query.matterType === '' || query.matterType === null ? undefined : query.matterType,
        fixedExpense: query.fixedExpense === null || query.fixedExpense === '' ? undefined : query.fixedExpense,
        riskLevel: query.riskLevel === null || query.riskLevel === '' ? undefined : query.riskLevel,
        status: query.status === null || query.status === '' ? undefined : query.status,
        rectifyStatus: query.rectifyStatus === null || query.rectifyStatus === '' ? undefined : query.rectifyStatus,
        rectifyDeptId: query.rectifyDeptId === null || query.rectifyDeptId === '' ? undefined : query.rectifyDeptId
      }
    })
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '其他事项查询失败')
    rows.value = payload?.data?.records || []
    total.value = payload?.data?.total || 0
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '其他事项查询失败')
  } finally {
    loading.value = false
  }
}
async function loadOverview() {
  try {
    const response = await http.get('/ms/orders/overview')
    if (response.data?.code !== 0) return
    Object.assign(overview, response.data?.data || {})
  } catch {
    // 概览失败不影响主列表展示。
  }
}
function search() {
  current.value = 1
  load()
}
function resetSearch() {
  query.keyword = ''
  query.matterType = ''
  query.fixedExpense = null
  query.riskLevel = null
  query.status = null
  query.rectifyStatus = null
  query.rectifyDeptId = null
  search()
}
function selectTypeTab(value) {
  query.matterType = value
  query.fixedExpense = null
  query.riskLevel = null
  query.status = null
  query.rectifyStatus = null
  query.rectifyDeptId = null
  search()
}

async function loadOptionsList() {
  try {
    const [depts, staffs, suppliers] = await Promise.all([
      loadLookupData('depts'),
      loadLookupData('staffs'),
      loadLookupData('suppliers')
    ])
    deptOptions.value = depts
    staffOptions.value = staffs
    supplierOptions.value = suppliers
  } catch (error) {
    ElMessage.error(error?.message || '加载下拉选项失败')
  }
}

function resetForm(row = null) {
  Object.keys(form).forEach(key => delete form[key])
  const user = getStoredUser() || {}
  const type = Number(row?.matterType || 5)
  Object.assign(form, {
    id: row?.id || null,
    miscNo: row?.miscNo || '',
    matterType: type,
    title: row?.title || '',
    deptId: row?.deptId ?? user.deptId ?? null,
    applicantId: row?.applicantId ?? user.id ?? null,
    applyDate: row?.applyDate || todayText(),
    status: Number(row?.status || 1),
    fixedExpense: Number(row?.fixedExpense ?? (type === 3 ? 1 : 0)),
    recurCycle: Number(row?.recurCycle || (type === 3 ? 1 : 0)),
    nextDueDate: row?.nextDueDate || '',
    expectDate: row?.expectDate || '',
    finishDate: row?.finishDate || '',
    amount: Number(row?.amount || 0),
    taxRate: Number(row?.taxRate ?? (type === 1 ? 0 : 0.13)),
    supplierId: row?.supplierId ?? null,
    refType: Number(row?.refType || 0),
    refNo: row?.refNo || '',
    contractNo: row?.contractNo || '',
    certNo: row?.certNo || '',
    riskLevel: Number(row?.riskLevel || 0),
    riskDesc: row?.riskDesc || '',
    inspectionUnit: row?.inspectionUnit || '',
    inspectionDate: row?.inspectionDate || (type === 1 ? todayText() : ''),
    rectifyDeadline: row?.rectifyDeadline || (type === 1 ? (row?.nextDueDate || '') : ''),
    hazardLocation: row?.hazardLocation || '',
    rectifyOwnerId: row?.rectifyOwnerId ?? (type === 1 ? (user.id ?? null) : null),
    rectifyDeptId: row?.rectifyDeptId ?? (type === 1 ? (user.deptId ?? null) : null),
    rectifyStatus: Number(row?.rectifyStatus ?? 0),
    rectifyMeasure: row?.rectifyMeasure || '',
    rectifyResult: row?.rectifyResult || '',
    viewerIds: Array.isArray(row?.viewerIds) ? [...row.viewerIds] : [],
    remark: row?.remark || ''
  })
}
function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}
function openEdit(row) {
  editingId.value = row.id
  resetForm(row)
  dialogVisible.value = true
}
function changeMatterType(value) {
  const oldType = Number(form.matterType)
  form.matterType = value
  if (value === 3) {
    form.fixedExpense = 1
    if (![1, 2, 3, 4].includes(Number(form.recurCycle))) form.recurCycle = 1
  } else {
    form.fixedExpense = 0
    if (oldType === 3) form.recurCycle = 0
  }
  if (value === 1) {
    form.taxRate = 0
    if (!form.inspectionDate) form.inspectionDate = todayText()
    if (!form.rectifyStatus && form.rectifyStatus !== 0) form.rectifyStatus = 0
  }
  if (value !== 4) {
    form.riskLevel = 0
    form.riskDesc = ''
  }
  if (oldType === 1 && value !== 1) {
    form.inspectionUnit = ''
    form.inspectionDate = ''
    form.rectifyDeadline = ''
    form.hazardLocation = ''
    form.rectifyOwnerId = null
    form.rectifyDeptId = null
    form.rectifyStatus = 0
    form.rectifyMeasure = ''
    form.rectifyResult = ''
    form.finishDate = ''
  }
}

function validateForm() {
  if (!form.title || !String(form.title).trim()) {
    ElMessage.warning(isFireForm.value ? '请填写整改事项 / 隐患名称' : '请填写事项名称 / 事由')
    return false
  }
  if (!form.applyDate) {
    ElMessage.warning(isFireForm.value ? '请选择检查/登记日期' : '请选择申请日期')
    return false
  }
  const type = Number(form.matterType)
  if (type === 1) {
    if (!StringUtils(form.inspectionUnit)) { ElMessage.warning('请填写检查单位 / 上级检查部门'); return false }
    if (!form.inspectionDate) { ElMessage.warning('请选择检查日期'); return false }
    if (!form.rectifyDeadline) { ElMessage.warning('请选择整改期限'); return false }
    if (!StringUtils(form.hazardLocation)) { ElMessage.warning('请填写隐患地点 / 区域'); return false }
    if (!(Number(form.riskLevel) > 0)) { ElMessage.warning('请选择隐患等级'); return false }
    if (!form.rectifyDeptId) { ElMessage.warning('请选择责任部门'); return false }
    if (!form.rectifyOwnerId) { ElMessage.warning('请选择整改责任人'); return false }
    if (!StringUtils(form.rectifyMeasure)) { ElMessage.warning('请填写整改要求 / 措施'); return false }
    if (Number(form.rectifyStatus) === 3 && !StringUtils(form.rectifyResult)) {
      ElMessage.warning('整改已完成时请填写整改完成情况 / 验收结果')
      return false
    }
  }
  if (type === 3 && !form.nextDueDate) {
    ElMessage.warning('年度固定消费必须填写下次到期/缴费日期')
    return false
  }
  if (type === 4 && !form.riskDesc?.trim()) {
    ElMessage.warning('风险/异常事项必须填写风险说明')
    return false
  }
  if (type === 4 && !(Number(form.riskLevel) > 0)) {
    ElMessage.warning('风险/异常事项请选择风险等级')
    return false
  }
  if (Number(form.refType) > 0 && !form.refNo?.trim()) {
    ElMessage.warning('选择内部关联类型后请填写内部关联单号')
    return false
  }
  return true
}
function StringUtils(value) {
  return value !== null && value !== undefined && String(value).trim() !== ''
}
async function save() {
  if (!validateForm() || saving.value) return
  saving.value = true
  try {
    const type = Number(form.matterType)
    const fireStatus = Number(form.rectifyStatus ?? 0)
    const fireMappedStatus = fireStatus === 3 ? 4 : fireStatus === 0 ? 1 : 3
    const payload = {
      matterType: type,
      title: form.title.trim(),
      deptId: form.deptId || null,
      applicantId: form.applicantId || null,
      applyDate: form.applyDate,
      status: type === 1 ? fireMappedStatus : Number(form.status || 1),
      fixedExpense: type === 3 ? 1 : 0,
      recurCycle: type === 3 ? Number(form.recurCycle || 1) : 0,
      nextDueDate: type === 1 ? (form.rectifyDeadline || null) : ([3, 5].includes(type) ? (form.nextDueDate || null) : null),
      expectDate: [2, 4].includes(type) ? (form.expectDate || null) : null,
      finishDate: type === 1 ? (form.finishDate || null) : null,
      amount: Number(form.amount || 0),
      taxRate: type === 4 || type === 1 ? 0 : Number(form.taxRate || 0),
      supplierId: [4, 1].includes(type) ? null : (form.supplierId || null),
      refType: (type === 2 || type === 5) ? Number(form.refType || 0) : 0,
      refNo: ((type === 2 || type === 5) && Number(form.refType) > 0) ? form.refNo.trim() : null,
      contractNo: [2, 3, 5].includes(type) ? (form.contractNo || null) : null,
      certNo: type === 2 ? (form.certNo || null) : null,
      riskLevel: type === 4 || type === 1 ? Number(form.riskLevel || 0) : 0,
      riskDesc: type === 4 ? form.riskDesc.trim() : null,
      inspectionUnit: type === 1 ? (form.inspectionUnit || '').trim() : null,
      inspectionDate: type === 1 ? (form.inspectionDate || null) : null,
      rectifyDeadline: type === 1 ? (form.rectifyDeadline || null) : null,
      hazardLocation: type === 1 ? (form.hazardLocation || '').trim() : null,
      rectifyOwnerId: type === 1 ? (form.rectifyOwnerId || null) : null,
      rectifyDeptId: type === 1 ? (form.rectifyDeptId || null) : null,
      rectifyStatus: type === 1 ? fireStatus : null,
      rectifyMeasure: type === 1 ? (form.rectifyMeasure || '').trim() : null,
      rectifyResult: type === 1 ? (form.rectifyResult || '').trim() || null : null,
      viewerIds: Array.isArray(form.viewerIds) ? form.viewerIds.map(Number) : [],
      remark: form.remark || null
    }
    const response = editingId.value
      ? await http.put(`/ms/orders/${editingId.value}`, payload)
      : await http.post('/ms/orders', payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存失败')
    ElMessage.success(editingId.value ? '事项修改成功' : '事项新增成功')
    dialogVisible.value = false
    await Promise.all([load(), loadOverview()])
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存失败')
  } finally {
    saving.value = false
  }
}
async function removeMatter(row) {
  try {
    await ElMessageBox.confirm(`确认删除「${row.title || row.miscNo}」吗？删除后不可恢复。`, '删除事项', {
      type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消'
    })
    const response = await http.delete(`/ms/orders/${row.id}`)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '删除失败')
    ElMessage.success('事项已删除')
    if (rows.value.length === 1 && current.value > 1) current.value -= 1
    await Promise.all([load(), loadOverview()])
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.response?.data?.message || error.message || '删除失败')
    }
  }
}
function openRelations(row) {
  relationDialogRef.value?.open(row)
}

onMounted(async () => {
  await loadOptionsList()
  await Promise.all([load(), loadOverview()])
})
</script>

<style scoped>
.matter-page { display: flex; flex-direction: column; gap: 16px; }
.matter-summary-grid { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 14px; }
.matter-summary-card { position: relative; overflow: hidden; min-height: 96px; padding: 16px 18px; border-radius: 12px; border: 1px solid #e3eaf3; background: #fff; box-shadow: 0 4px 14px rgba(31, 58, 95, .05); }
.matter-summary-card::after { content: ''; position: absolute; right: -26px; top: -26px; width: 84px; height: 84px; border-radius: 50%; opacity: .14; background: #2f6fed; }
.matter-summary-card.is-fire::after { background: #e04f2f; }
.matter-summary-card.is-fixed::after { background: #d98a00; }
.matter-summary-card.is-risk::after { background: #d94646; }
.matter-summary-card.is-due::after { background: #7357e8; }
.summary-label { color: #63758b; font-size: 13px; font-weight: 600; }
.summary-value { margin-top: 6px; color: #1f3a5f; font-size: 24px; font-weight: 700; line-height: 1.1; }
.summary-unit { margin-left: 4px; color: #7d8da1; font-size: 13px; font-weight: 400; }
.summary-desc { margin-top: 6px; color: #8b99ab; font-size: 12px; overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }
.matter-panel { padding: 18px 20px 16px; }
.matter-heading { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; }
.matter-heading h3 { margin: 0 0 4px; color: #1f3a5f; font-size: 19px; }
.matter-heading p { margin: 0; color: #8190a5; font-size: 13px; }
.matter-type-tabs { display: flex; flex-wrap: wrap; gap: 8px; margin: 16px 0 14px; }
.matter-type-tab { display: inline-flex; align-items: center; gap: 6px; padding: 6px 13px; border-radius: 999px; border: 1px solid #dbe3ee; background: #fff; color: #5b6c82; font-size: 13px; cursor: pointer; transition: all .16s; }
.matter-type-tab:hover { border-color: #a9bdd8; color: #2f6fed; }
.matter-type-tab.active { border-color: #2f6fed; background: #edf4ff; color: #1f5edb; font-weight: 600; box-shadow: 0 2px 8px rgba(47, 111, 237, .12); }
.type-dot, .option-dot { width: 7px; height: 7px; border-radius: 50%; background: #2f6fed; }
.matter-type-tab.is-1 .type-dot, .matter-type-badge.is-1, .matter-type-option.is-1 .option-dot { background: #d9534f; }
.matter-type-tab.is-2 .type-dot, .matter-type-badge.is-2, .matter-type-option.is-2 .option-dot { background: #2f6fed; }
.matter-type-tab.is-3 .type-dot, .matter-type-badge.is-3, .matter-type-option.is-3 .option-dot { background: #d98a00; }
.matter-type-tab.is-4 .type-dot, .matter-type-badge.is-4, .matter-type-option.is-4 .option-dot { background: #b42318; }
.matter-type-tab.is-5 .type-dot, .matter-type-badge.is-5, .matter-type-option.is-5 .option-dot { background: #7b8da3; }
.matter-filter-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px 14px; padding: 14px; border: 1px solid #e6edf6; border-radius: 10px; background: #f8fafd; }
.matter-filter-item { display: flex; flex-direction: column; gap: 6px; min-width: 0; }
.matter-filter-label { color: #52657d; font-size: 12px; font-weight: 600; }
.matter-filter-item :deep(.el-select), .matter-filter-item :deep(.el-input) { width: 100%; }
.matter-filter-actions { display: flex; align-items: center; gap: 8px; margin: 12px 0 14px; }
.matter-total-hint { margin-left: auto; color: #7f8ea3; font-size: 13px; }
.matter-type-badge { display: inline-flex; align-items: center; padding: 3px 9px; border-radius: 999px; color: #fff; font-size: 12px; font-weight: 600; white-space: nowrap; }
.matter-title-cell { display: flex; flex-direction: column; gap: 2px; min-width: 0; }
.matter-title-text { color: #223854; font-weight: 600; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.matter-risk-desc { color: #b42318; font-size: 12px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.matter-fire-location { color: #b45309; font-size: 12px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.matter-deadline-cell { display: flex; flex-direction: column; align-items: flex-start; gap: 3px; }
.matter-sub-text { color: #8b99ab; font-size: 12px; }
.matter-muted { color: #a8b4c3; }
.matter-money { color: #1f3a5f; font-weight: 600; }
.matter-alert-tags { display: flex; flex-wrap: wrap; gap: 4px; }
.matter-operation-group { display: flex; justify-content: center; flex-wrap: wrap; gap: 5px; }
.matter-operation-chip { padding: 4px 9px; border-radius: 999px; border: 1px solid transparent; font-size: 12px; line-height: 1.3; cursor: pointer; transition: all .15s; }
.matter-operation-chip.is-edit { color: #1f5edb; border-color: #bcd0f3; background: #f2f7ff; }
.matter-operation-chip.is-edit:hover { background: #1f5edb; color: #fff; }
.matter-operation-chip.is-link { color: #087f5b; border-color: #b7e3d3; background: #f1fbf7; }
.matter-operation-chip.is-link:hover { background: #087f5b; color: #fff; }
.matter-operation-chip.is-delete { color: #c92a2a; border-color: #f4c7c7; background: #fff5f5; }
.matter-operation-chip.is-delete:hover { background: #c92a2a; color: #fff; }
.matter-pager { margin-top: 14px; justify-content: flex-end; }
:deep(.matter-row-alert) { --el-table-tr-bg-color: #fff7f6; }
.matter-dialog :deep(.el-dialog__header) { padding-bottom: 8px; }
.matter-form-top { display: flex; align-items: center; gap: 16px; padding: 10px 14px; border-radius: 10px; border: 1px solid #e3ebf5; background: #f8fafd; }
.matter-form-code { display: flex; align-items: center; gap: 8px; flex: 0 0 290px; }
.matter-form-code span { color: #5f7188; font-size: 12px; white-space: nowrap; }
.matter-form-type-tip { display: flex; flex-direction: column; gap: 2px; min-width: 0; }
.tip-label { color: #1f3a5f; font-size: 13px; font-weight: 600; }
.tip-desc { color: #7d8da1; font-size: 12px; }
.matter-type-selector { display: flex; flex-wrap: wrap; gap: 8px; margin: 14px 0 4px; }
.matter-type-option { display: inline-flex; align-items: center; gap: 6px; padding: 7px 13px; border-radius: 8px; border: 1px solid #dce5f0; background: #fff; color: #52657d; font-size: 13px; cursor: pointer; transition: all .15s; }
.matter-type-option:hover { border-color: #a9bdd8; color: #1f5edb; }
.matter-type-option.active { border-color: #2f6fed; background: #edf4ff; color: #1f5edb; font-weight: 600; box-shadow: 0 2px 8px rgba(47, 111, 237, .12); }
.matter-form-section { margin-top: 16px; padding: 14px 16px 4px; border: 1px solid #e7eef7; border-radius: 10px; background: #fff; }
.matter-section-title { margin-bottom: 12px; padding-left: 9px; border-left: 3px solid #2f6fed; color: #1f3a5f; font-size: 14px; font-weight: 600; }
.matter-form-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 18px; }
.matter-form-grid .span-2 { grid-column: span 2; }
.matter-form-grid :deep(.el-form-item) { margin-bottom: 14px; }
.matter-form-grid :deep(.el-form-item__label) { padding-bottom: 4px; color: #52657d; font-size: 12px; font-weight: 600; }
.matter-form-grid :deep(.el-select), .matter-form-grid :deep(.el-date-editor), .matter-form-grid :deep(.el-input) { width: 100%; }
.matter-form-hint { margin-top: 4px; color: #8b99ab; font-size: 12px; line-height: 1.5; }
.matter-calculated-money { height: 32px; padding: 0 11px; border: 1px solid #e1e8f1; border-radius: 6px; background: #f5f8fc; color: #1f5edb; font-size: 14px; font-weight: 600; line-height: 30px; }
.matter-risk-radios { width: 100%; }
.matter-risk-radios :deep(.el-radio-button) { flex: 1; }
.matter-risk-radios :deep(.el-radio-button__inner) { width: 100%; }
@media (max-width: 1500px) {
  .matter-summary-grid { grid-template-columns: repeat(3, minmax(0, 1fr)); }
}
@media (max-width: 1200px) {
  .matter-filter-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 900px) {
  .matter-summary-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 760px) {
  .matter-summary-grid, .matter-filter-grid, .matter-form-grid { grid-template-columns: 1fr; }
  .matter-form-grid .span-2 { grid-column: span 1; }
  .matter-form-top { flex-direction: column; align-items: stretch; }
  .matter-form-code { flex-basis: auto; }
}
</style>
