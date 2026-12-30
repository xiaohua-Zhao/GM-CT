<template>
  <section class="shipping-page">
    <div class="page-heading">
      <div>
        <p class="order-breadcrumb">业务 / 成品发货</p>
        <h1 class="page-title">成品发货</h1>
        <p class="page-desc">从订单欠数生成发货单，确认出库后回写已发数量并生成应收。</p>
      </div>
      <div class="page-actions"><el-button :loading="loading" @click="load">刷新</el-button><el-button v-if="canAdd" type="primary" @click="openCreate">新增发货单</el-button></div>
    </div>
    <section class="content-panel filter-panel">
      <el-input v-model="keyword" clearable placeholder="按发货单号搜索" style="width:190px" @keyup.enter="search" @clear="search" />
      <el-select v-model="orderFilter" clearable filterable placeholder="全部订单" style="width:210px" @change="search">
        <el-option v-for="item in orders" :key="item.id" :label="item.orderNo" :value="item.id" />
      </el-select>
      <el-select v-model="statusFilter" clearable placeholder="发货状态" style="width:140px" @change="search">
        <el-option v-for="item in deliveryStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="signFilter" clearable placeholder="签收状态" style="width:140px" @change="search">
        <el-option v-for="item in deliverySignOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" start-placeholder="发货开始日期" end-placeholder="发货结束日期" style="width:250px" @change="search" />
      <el-button type="primary" plain @click="search">查询</el-button>
      <el-button @click="resetSearch">重置</el-button>
    </section>
    <section class="content-panel table-panel">
      <el-table v-loading="loading" :data="rows" border stripe :empty-text="emptyText">
        <el-table-column prop="deliveryNo" label="发货单号" width="160" />
        <el-table-column label="订单号" width="150"><template #default="{row}">{{ orderNo(row.orderId) }}</template></el-table-column>
        <el-table-column label="客户" min-width="160"><template #default="{row}">{{ unitName(row.unitId) }}</template></el-table-column>
        <el-table-column prop="qty" label="数量" width="90" />
        <el-table-column prop="stockOutNo" label="出库单号" width="160" />
        <el-table-column label="状态" width="110"><template #default="{row}"><el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag></template></el-table-column>
        <el-table-column label="签收" width="100"><template #default="{row}">{{ signText(row.signStatus) }}</template></el-table-column>
        <el-table-column label="操作" width="220" fixed="right"><template #default="{row}"><el-button link type="primary" @click="openDetail(row)">详情</el-button><el-button v-if="row.status===DELIVERY_STATUS.DRAFT && canApprove" link type="success" @click="confirm(row)">确认出库</el-button><el-button v-if="(row.status===DELIVERY_STATUS.OUT||row.status===DELIVERY_STATUS.SENT) && canApprove" link type="success" @click="sign(row)">标记签收</el-button></template></el-table-column>
      </el-table>
      <el-pagination v-model:current-page="current" v-model:page-size="size" class="pager" background layout="total, sizes, prev, pager, next" :page-sizes="[10,20,50]" :total="total" @current-change="load" @size-change="search" />
    </section>

    <el-dialog v-model="createVisible" title="新增成品发货单" width="1000px" destroy-on-close>
      <el-form :model="form" label-position="top"><div class="form-grid">
        <el-form-item label="订单" required><el-select v-model="form.orderId" filterable style="width:100%" @change="loadOrderItems"><el-option v-for="o in orders" :key="o.id" :label="o.orderNo + ' · ' + unitName(o.unitId)" :value="o.id" /></el-select></el-form-item>
        <el-form-item label="运输方式"><el-select v-model="form.transportType" style="width:100%"><el-option label="物流快递" :value="1" /><el-option label="自备车直送" :value="2" /></el-select></el-form-item>
        <el-form-item label="承运商"><el-input v-model="form.logisticsCompany" /></el-form-item>
        <el-form-item label="物流单号"><el-input v-model="form.trackingNo" /></el-form-item>
        <el-form-item label="车牌号"><el-input v-model="form.plateNo" /></el-form-item>
        <el-form-item label="司机电话"><el-input v-model="form.driverPhone" /></el-form-item>
        <el-form-item label="备注" class="wide"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </div></el-form>
      <el-table :data="orderItems" border stripe empty-text="请选择订单">
        <el-table-column prop="itemNo" label="行号" width="70" /><el-table-column prop="styleCode" label="款号" width="120" /><el-table-column prop="color" label="颜色" width="90" /><el-table-column prop="size" label="尺码" width="80" /><el-table-column prop="qty" label="订单数" width="90" /><el-table-column prop="qtyShipped" label="已发" width="90" />
        <el-table-column label="本次发货" width="150"><template #default="{row}"><el-input-number v-model="row.deliveryQty" :min="0" :max="Math.max(0, Number(row.qty||0)-Number(row.qtyShipped||0))" :precision="2" style="width:100%" /></template></el-table-column>
      </el-table>
      <template #footer><el-button @click="createVisible=false">取消</el-button><el-button type="primary" :loading="saving" @click="submitCreate">保存发货单</el-button></template>
    </el-dialog>
    <el-dialog v-model="detailVisible" title="发货单详情" width="820px" destroy-on-close>
      <el-descriptions :column="2" border><el-descriptions-item label="发货单号">{{ detail.delivery?.deliveryNo }}</el-descriptions-item><el-descriptions-item label="状态">{{ statusText(detail.delivery?.status) }}</el-descriptions-item><el-descriptions-item label="出库单号">{{ detail.delivery?.stockOutNo || '—' }}</el-descriptions-item><el-descriptions-item label="物流单号">{{ detail.delivery?.trackingNo || '—' }}</el-descriptions-item></el-descriptions>
      <el-table :data="detail.items || []" border stripe style="margin-top:14px"><el-table-column prop="styleCode" label="款号" /><el-table-column prop="color" label="颜色" /><el-table-column prop="size" label="尺码" /><el-table-column prop="qty" label="发货数量" /></el-table>
    </el-dialog>
  </section>
</template>
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { confirmDelivery, createDelivery, getDelivery, getDeliveryPage, getDeliveryOrderDetail, signDelivery } from '../api/shipping'
import { loadLookupData } from '../api/lookups'
import { hasPermission } from '../utils/auth'
import { DELIVERY_STATUS, PERMISSION_ACTION } from '../constants/business'
import { enumOptions } from '../utils/options'
const loading=ref(false),saving=ref(false),createVisible=ref(false),detailVisible=ref(false),rows=ref([]),total=ref(0),current=ref(1),size=ref(10),keyword=ref('')
const orderFilter=ref(null),statusFilter=ref(null),signFilter=ref(null),dateRange=ref([])
const orders=ref([]),units=ref([]),orderItems=ref([]),detail=reactive({delivery:null,items:[]})
const form=reactive({orderId:null,transportType:1,logisticsCompany:'',trackingNo:'',plateNo:'',driverPhone:'',remark:''})
const canAdd=computed(()=>hasPermission('/shipping',PERMISSION_ACTION.ADD)),canApprove=computed(()=>hasPermission('/shipping',PERMISSION_ACTION.APPROVE))
const emptyText=computed(()=>String(keyword.value||'').trim()||orderFilter.value!=null||statusFilter.value!=null||signFilter.value!=null||(dateRange.value&&dateRange.value.length)?'没有符合条件的发货单，可调整筛选或点击重置':'暂无发货单，点击右上角新增发货单')
async function load(){loading.value=true;try{const params={current:current.value,size:size.value,keyword:keyword.value};if(orderFilter.value!=null)params.orderId=orderFilter.value;if(statusFilter.value!=null)params.status=statusFilter.value;if(signFilter.value!=null)params.signStatus=signFilter.value;if(dateRange.value&&dateRange.value.length===2){params.deliveryDateStart=dateRange.value[0];params.deliveryDateEnd=dateRange.value[1]}const r=await getDeliveryPage(params);if(r.data?.code!==0)throw new Error(r.data?.message);rows.value=r.data.data?.records||[];total.value=r.data.data?.total||0}catch(e){ElMessage.error(e?.response?.data?.message||e.message||'查询失败')}finally{loading.value=false}}
function search(){current.value=1;load()}
function resetSearch(){keyword.value='';orderFilter.value=null;statusFilter.value=null;signFilter.value=null;dateRange.value=[];search()}
async function loadOptions(){try{const [os,us]=await Promise.all([loadLookupData('orders'),loadLookupData('units')]);orders.value=os||[];units.value=us||[]}catch(e){ElMessage.error(e?.message||'加载基础数据失败')}}
async function openCreate(){Object.assign(form,{orderId:null,transportType:1,logisticsCompany:'',trackingNo:'',plateNo:'',driverPhone:'',remark:''});orderItems.value=[];createVisible.value=true;await loadOptions()}
async function loadOrderItems(){orderItems.value=[];if(!form.orderId)return;const r=await getDeliveryOrderDetail(form.orderId);orderItems.value=(r.data?.data?.items||[]).map(x=>({...x,deliveryQty:Math.max(0,Number(x.qty||0)-Number(x.qtyShipped||0))}))}
async function submitCreate(){if(!form.orderId)return ElMessage.warning('请选择订单');const items=orderItems.value.filter(x=>Number(x.deliveryQty)>0).map(x=>({orderItemId:x.id,qty:x.deliveryQty}));if(!items.length)return ElMessage.warning('请填写发货数量');saving.value=true;try{const r=await createDelivery({...form,items});if(r.data?.code!==0)throw new Error(r.data?.message);ElMessage.success('发货单已创建');createVisible.value=false;await load()}catch(e){ElMessage.error(e?.response?.data?.message||e.message||'创建失败')}finally{saving.value=false}}
async function openDetail(row){const r=await getDelivery(row.id);detail.delivery=r.data?.data?.delivery||row;detail.items=r.data?.data?.items||[];detailVisible.value=true}
async function confirm(row){try{await ElMessageBox.confirm('确认出库并生成应收？','确认发货',{type:'warning'});const r=await confirmDelivery(row.id);if(r.data?.code!==0)throw new Error(r.data?.message);ElMessage.success('已出库，应收已生成');await load()}catch(e){if(e!=='cancel'&&e!=='close')ElMessage.error(e?.response?.data?.message||e.message||'出库失败')}}
async function sign(row){try{await ElMessageBox.confirm('确认客户已签收？','签收登记',{type:'info'});const r=await signDelivery(row.id);if(r.data?.code!==0)throw new Error(r.data?.message);ElMessage.success('签收已登记');await load()}catch(e){if(e!=='cancel'&&e!=='close')ElMessage.error(e?.response?.data?.message||e.message||'签收失败')}}
const unitName=id=>units.value.find(x=>Number(x.id)===Number(id))?.unitName||`客户 #${id||'—'}`
const orderNo=id=>orders.value.find(x=>Number(x.id)===Number(id))?.orderNo||`订单 #${id||'—'}`
const deliveryStatusOptions=computed(()=>enumOptions('DELIVERY_STATUS'))
const deliverySignOptions=computed(()=>enumOptions('DELIVERY_SIGN_STATUS'))
const statusText=v=>deliveryStatusOptions.value.find(item=>Number(item.value)===Number(v))?.label||'—'
const statusType=v=>({[DELIVERY_STATUS.DRAFT]:'info',[DELIVERY_STATUS.OUT]:'warning',[DELIVERY_STATUS.SENT]:'warning',[DELIVERY_STATUS.SIGNED]:'success',[DELIVERY_STATUS.ABNORMAL]:'danger',[DELIVERY_STATUS.VOID]:'info'}[v]||'info')
const signText=v=>deliverySignOptions.value.find(item=>Number(item.value)===Number(v))?.label||'—'
onMounted(()=>{load();loadOptions()})
</script>
<style scoped>.page-actions{display:flex;gap:8px}.filter-panel{display:flex;gap:10px;margin-bottom:14px}.table-panel{padding:0}.pager{margin:16px}.form-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:0 18px}.wide{grid-column:1/-1}</style>
