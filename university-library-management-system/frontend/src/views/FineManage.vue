<template>
  <div class="page">
    <PageHeader title="罚款管理" subtitle="查询未缴罚款并办理收缴" />
    <div class="toolbar">
      <el-input v-if="!isReader" v-model="readerCardNo" clearable placeholder="借书证号" style="width: 180px" />
      <el-button type="primary" :icon="Search" @click="loadData">查询未缴罚款</el-button>
    </div>
    <div class="table-panel">
      <el-table :data="rows" border>
        <el-table-column prop="fine_id" label="罚款编号" width="100" />
        <el-table-column prop="reader_card_no" label="借书证号" width="130" />
        <el-table-column prop="isbn" label="ISBN" min-width="140" />
        <el-table-column prop="borrow_id" label="借阅编号" width="100" />
        <el-table-column prop="overdue_days" label="逾期天数" width="100" />
        <el-table-column prop="fine_amount" label="罚款金额" width="110" />
        <el-table-column prop="payment_status" label="缴纳状态" width="110">
          <template #default="{ row }"
            ><el-tag type="warning">{{ row.payment_status }}</el-tag></template
          >
        </el-table-column>
        <el-table-column v-if="!isReader" label="操作" width="110">
          <template #default="{ row }"><el-button link type="primary" @click="openPay(row)">缴纳</el-button></template>
        </el-table-column>
      </el-table>
    </div>
    <el-dialog v-model="visible" title="罚款收缴" width="420px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="罚款金额"><el-input v-model="form.fineAmount" disabled /></el-form-item>
        <el-form-item label="缴纳金额"
          ><el-input-number v-model="form.paidAmount" :min="0" :precision="2" style="width: 100%"
        /></el-form-item>
        <el-form-item label="缴费方式">
          <el-select v-model="form.paymentMethod" style="width: 100%"
            ><el-option label="现金" value="现金" /><el-option label="校园卡" value="校园卡" /><el-option
              label="微信"
              value="微信" /><el-option label="支付宝" value="支付宝" /><el-option label="银行卡" value="银行卡"
          /></el-select>
        </el-form-item>
      </el-form>
      <template #footer
        ><el-button @click="visible = false">取消</el-button
        ><el-button type="primary" @click="submitPay">确认收缴</el-button></template
      >
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, reactive, ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import { useUserStore } from '@/store/user'
import { getUnpaidFines, payFine } from '@/api/fine'

const userStore = useUserStore()
const isReader = computed(() => userStore.roleName === '读者')
const readerCardNo = ref(isReader.value ? userStore.readerCardNo : '')
const rows = ref([])
const visible = ref(false)
const form = reactive({ fineId: null, fineAmount: 0, paidAmount: 0, paymentMethod: '校园卡' })

async function loadData() {
  rows.value = await getUnpaidFines({ readerCardNo: readerCardNo.value || undefined })
}
function openPay(row) {
  Object.assign(form, {
    fineId: row.fine_id,
    fineAmount: row.fine_amount,
    paidAmount: Number(row.fine_amount),
    paymentMethod: '校园卡'
  })
  visible.value = true
}
async function submitPay() {
  await payFine(form.fineId, { paidAmount: form.paidAmount, paymentMethod: form.paymentMethod })
  await loadData()
  visible.value = false
  ElMessage.success('缴纳成功，罚款数据已刷新')
}
onMounted(loadData)
</script>
