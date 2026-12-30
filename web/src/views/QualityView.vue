<template>
  <section class="quality-page">
    <div class="page-heading">
      <div>
        <p class="order-breadcrumb">生产管理 / 质检管理</p>
        <h1 class="page-title">质检管理</h1>
        <p class="page-desc">记录生产抽检、缺陷与返修；终检合格后自动生成成品库存。</p>
      </div>
      <div class="page-actions">
        <el-button :loading="loading" @click="load">刷新</el-button>
        <el-button v-if="canAdd" type="primary" @click="openInspect">新增抽检</el-button>
      </div>
    </div>

    <section class="content-panel filter-panel">
      <el-input v-model="keyword" clearable placeholder="按质检批次号搜索" style="width:200px" @keyup.enter="search" @clear="search" />
      <el-select v-model="orderFilter" clearable filterable placeholder="全部订单" style="width:210px" @change="search">
        <el-option v-for="item in orders" :key="item.id" :label="item.orderNo" :value="item.id" />
      </el-select>
      <el-select v-model="resultFilter" clearable placeholder="质检结论" style="width:130px" @change="search">
        <el-option label="合格" :value="QC_INSPECTION_RESULT.PASSED" />
        <el-option label="不合格" :value="QC_INSPECTION_RESULT.FAILED" />
      </el-select>
      <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" start-placeholder="质检开始日期" end-placeholder="质检结束日期" style="width:260px" @change="search" />
      <el-button type="primary" plain @click="search">查询</el-button>
      <el-button @click="resetSearch">重置</el-button>
    </section>

    <section class="content-panel table-panel">
      <el-table v-loading="loading" :data="rows" border stripe :empty-text="emptyText">
        <el-table-column prop="qcNo" label="质检批次" width="155" />
        <el-table-column prop="qcDate" label="质检日期" width="115" />
        <el-table-column label="订单号" width="140"><template #default="{row}">{{ row.orderNo || '—' }}</template></el-table-column>
        <el-table-column label="工序任务" width="150"><template #default="{row}">{{ row.taskNo || '—' }}</template></el-table-column>
        <el-table-column label="工序" width="100"><template #default="{row}">{{ stageText(row.processStage) }}</template></el-table-column>
        <el-table-column prop="styleCode" label="款号" width="120" />
        <el-table-column prop="qtySample" label="抽检" width="80" />
        <el-table-column prop="qtyPass" label="合格" width="80" />
        <el-table-column prop="qtyReject" label="不合格" width="80" />
        <el-table-column label="结论" width="100"><template #default="{row}"><el-tag :type="row.result === QC_INSPECTION_RESULT.PASSED ? 'success' : 'danger'">{{ row.result === QC_INSPECTION_RESULT.PASSED ? '合格' : '不合格' }}</el-tag></template></el-table-column>
        <el-table-column label="操作" width="140" fixed="right"><template #default="{row}"><el-button link type="primary" @click="openDetail(row)">详情 / 返修</el-button></template></el-table-column>
      </el-table>
      <el-pagination v-model:current-page="current" v-model:page-size="size" class="pager" background
        layout="total, sizes, prev, pager, next" :page-sizes="[10,20,50]" :total="total" @current-change="load" @size-change="search" />
    </section>

    <el-dialog v-model="inspectVisible" title="新增生产抽检" width="760px" destroy-on-close>
      <el-form :model="form" label-position="top">
        <div class="form-grid">
          <el-form-item label="生产任务" required><el-select v-model="form.taskId" filterable style="width:100%"><el-option v-for="task in tasks" :key="task.id" :label="`${task.taskNo} · ${stageText(task.processStage)} · 完成 ${task.qtyDone || 0}`" :value="task.id" /></el-select></el-form-item>
          <el-form-item label="质检类型"><el-select v-model="form.qcType" style="width:100%"><el-option label="首件检" :value="1" /><el-option label="巡检" :value="2" /><el-option label="终检" :value="3" /></el-select></el-form-item>
          <el-form-item label="抽检数量" required><el-input-number v-model="form.qtySample" :min="0" :precision="2" style="width:100%" /></el-form-item>
          <el-form-item label="合格数量" required><el-input-number v-model="form.qtyPass" :min="0" :precision="2" style="width:100%" /></el-form-item>
          <el-form-item label="不合格数量"><el-input-number v-model="form.qtyReject" :min="0" :precision="2" style="width:100%" /></el-form-item>
          <el-form-item label="缺陷"><el-select v-model="form.defectCode" clearable filterable style="width:100%" @change="onDefectChange"><el-option v-for="item in defects" :key="item.id" :label="`${item.defectCode} ${item.defectName}`" :value="item.defectCode" /></el-select></el-form-item>
          <el-form-item label="处理方式"><el-select v-model="form.handle" style="width:100%"><el-option label="返修" :value="2" /><el-option label="让步接收" :value="1" /><el-option label="报废" :value="3" /></el-select></el-form-item>
          <el-form-item label="成品入库仓库"><el-select v-model="form.warehouseId" clearable style="width:100%"><el-option v-for="item in warehouses" :key="item.id" :label="item.whName" :value="item.id" /></el-select></el-form-item>
          <el-form-item label="备注" class="wide"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
        </div>
      </el-form>
      <template #footer><el-button @click="inspectVisible=false">取消</el-button><el-button type="primary" :loading="saving" @click="submitInspect">提交质检</el-button></template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="质检详情与返修" width="860px" destroy-on-close>
      <el-descriptions :column="3" border>
        <el-descriptions-item label="质检批次">{{ detail.record?.qcNo }}</el-descriptions-item>
        <el-descriptions-item label="抽检/合格/不合格">{{ detail.record?.qtySample }} / {{ detail.record?.qtyPass }} / {{ detail.record?.qtyReject }}</el-descriptions-item>
        <el-descriptions-item label="结论">{{ detail.record?.result === QC_INSPECTION_RESULT.PASSED ? '合格' : '不合格' }}</el-descriptions-item>
      </el-descriptions>
      <el-table :data="detail.repairs || []" border stripe style="margin-top:14px" empty-text="无返修单">
        <el-table-column prop="repairNo" label="返修单号" width="150" />
        <el-table-column prop="qty" label="数量" width="90" />
        <el-table-column prop="reason" label="原因" min-width="160" />
        <el-table-column label="状态" width="100"><template #default="{row}">{{ repairStatus(row.status) }}</template></el-table-column>
        <el-table-column label="复检" width="100"><template #default="{row}">{{ recheckText(row.recheckResult) }}</template></el-table-column>
        <el-table-column label="操作" width="130"><template #default="{row}"><el-button link type="primary" @click="handleRepair(row)">处理 / 复检</el-button></template></el-table-column>
      </el-table>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createQcInspection, getEligibleQcTasks, getQcDefects, getQcDetail, getQcPage, processRepair } from '../api/qc'
import { loadLookupData } from '../api/lookups'
import { hasPermission } from '../utils/auth'
import { PERMISSION_ACTION, QC_INSPECTION_RESULT } from '../constants/business'
import { enumOptions } from '../utils/options'

const loading=ref(false), saving=ref(false), inspectVisible=ref(false), detailVisible=ref(false)
const rows=ref([]), total=ref(0), current=ref(1), size=ref(10), keyword=ref('')
const orderFilter=ref(null), resultFilter=ref(null), dateRange=ref([]), orders=ref([])
const tasks=ref([]), defects=ref([]), warehouses=ref([])
const detail=reactive({record:null,repairs:[]})
const form=reactive({taskId:null,qcType:2,qtySample:0,qtyPass:0,qtyReject:0,defectCode:'',defectName:'',defectLevel:2,handle:2,warehouseId:null,remark:''})
const canAdd=computed(()=>hasPermission('/quality',PERMISSION_ACTION.ADD))
const emptyText=computed(()=>String(keyword.value||'').trim()||orderFilter.value!=null||resultFilter.value!=null||(dateRange.value&&dateRange.value.length)?'没有符合条件的质检记录，可调整筛选或点击重置':'暂无质检记录，点击右上角新增抽检')

async function load(){loading.value=true;try{const params={current:current.value,size:size.value,keyword:keyword.value};if(orderFilter.value!=null)params.orderId=orderFilter.value;if(resultFilter.value!=null)params.result=resultFilter.value;if(dateRange.value&&dateRange.value.length===2){params.qcDateStart=dateRange.value[0];params.qcDateEnd=dateRange.value[1]}const r=await getQcPage(params);if(r.data?.code!==0)throw new Error(r.data?.message);rows.value=r.data.data?.records||[];total.value=r.data.data?.total||0}catch(e){ElMessage.error(e?.response?.data?.message||e.message||'查询失败')}finally{loading.value=false}}
function search(){current.value=1;load()}
function resetSearch(){keyword.value='';orderFilter.value=null;resultFilter.value=null;dateRange.value=[];search()}
async function loadOptions(){try{const [ts,ds,ws,os]=await Promise.all([getEligibleQcTasks(),getQcDefects(),loadLookupData('warehouses'),loadLookupData('orders')]);tasks.value=ts.data?.data||[];defects.value=ds.data?.data||[];warehouses.value=ws||[];orders.value=os||[]}catch(e){ElMessage.error(e?.message||'加载质检基础数据失败')}}
async function openInspect(){Object.assign(form,{taskId:null,qcType:2,qtySample:0,qtyPass:0,qtyReject:0,defectCode:'',defectName:'',defectLevel:2,handle:2,warehouseId:null,remark:''});inspectVisible.value=true;await loadOptions()}
function onDefectChange(code){const d=defects.value.find(x=>x.defectCode===code);form.defectName=d?.defectName||'';form.defectLevel=d?.defectLevel||2}
async function submitInspect(){if(!form.taskId||Number(form.qtySample)<=0)return ElMessage.warning('请选择任务并填写抽检数量');if(Number(form.qtyPass)+Number(form.qtyReject)!==Number(form.qtySample))return ElMessage.warning('合格数 + 不合格数必须等于抽检数');saving.value=true;try{const body={...form,result:Number(form.qtyReject)>0?2:1};const r=await createQcInspection(body);if(r.data?.code!==0)throw new Error(r.data?.message||'提交失败');ElMessage.success('质检完成');inspectVisible.value=false;await load()}catch(e){ElMessage.error(e?.response?.data?.message||e.message||'提交失败')}finally{saving.value=false}}
async function openDetail(row){const r=await getQcDetail(row.id);detail.record=r.data?.data?.record||row;detail.repairs=r.data?.data?.repairs||[];detailVisible.value=true}
async function handleRepair(row){try{const result=await ElMessageBox.prompt('输入复检结果：1合格，2仍不合格；可先填写备注后处理','返修处理',{inputPlaceholder:'1 或 2',inputValue:'1'});const recheck=Number(result.value);const r=await processRepair(row.id,{recheckResult:recheck,endDate:new Date().toLocaleDateString('sv-SE'),remark:'页面处理'});if(r.data?.code!==0)throw new Error(r.data?.message);ElMessage.success('返修处理已保存');await openDetail(detail.record);await load()}catch(e){if(e!=='cancel'&&e!=='close')ElMessage.error(e?.response?.data?.message||e.message||'处理失败')}}
const processStageOptions=computed(()=>enumOptions('PROCESS_STAGE'))
const repairStatusOptions=computed(()=>enumOptions('REPAIR_STATUS'))
const recheckOptions=computed(()=>enumOptions('QC_RECHECK_RESULT'))
const stageText=v=>processStageOptions.value.find(item=>Number(item.value)===Number(v))?.label||`工序 ${v||'—'}`
const repairStatus=v=>repairStatusOptions.value.find(item=>Number(item.value)===Number(v))?.label||'—'
const recheckText=v=>recheckOptions.value.find(item=>Number(item.value)===Number(v))?.label||'—'
onMounted(()=>{load();loadOptions()})
</script>

<style scoped>
.page-actions{display:flex;gap:8px}.filter-panel{display:flex;gap:10px;margin-bottom:14px}.table-panel{padding:0}.pager{margin:16px}.form-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:0 18px}.wide{grid-column:1/-1}
</style>
