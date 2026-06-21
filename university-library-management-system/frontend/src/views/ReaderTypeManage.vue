<template>
  <div class="page">
    <PageHeader title="读者类型管理" subtitle="设置借阅上限、借阅周期和有效年限">
      <el-button type="primary" :icon="Plus" @click="openDialog()">新增读者类型</el-button>
    </PageHeader>
    <div class="table-panel">
      <el-table :data="rows" border>
        <el-table-column prop="readerTypeId" label="编号" width="90" />
        <el-table-column prop="typeName" label="类型名称" min-width="160" />
        <el-table-column prop="maxBorrowCount" label="借阅上限" width="120" />
        <el-table-column prop="borrowDays" label="借阅周期" width="120" />
        <el-table-column prop="validYears" label="有效年限" width="120" />
        <el-table-column label="操作" width="150">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">修改</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <PaginationBar
        v-model:page-no="page.pageNo"
        v-model:page-size="page.pageSize"
        :total="page.total"
        @update:page-no="loadData"
        @update:page-size="loadData"
      />
    </div>
    <el-dialog v-model="visible" :title="form.readerTypeId ? '修改读者类型' : '新增读者类型'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="类型名称" prop="typeName"><el-input v-model="form.typeName" /></el-form-item>
        <el-form-item label="借阅上限"><el-input-number v-model="form.maxBorrowCount" :min="1" /></el-form-item>
        <el-form-item label="借阅周期"><el-input-number v-model="form.borrowDays" :min="1" /></el-form-item>
        <el-form-item label="有效年限"><el-input-number v-model="form.validYears" :min="1" /></el-form-item>
      </el-form>
      <template #footer
        ><el-button @click="visible = false">取消</el-button
        ><el-button type="primary" @click="submit">保存</el-button></template
      >
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import PaginationBar from '@/components/PaginationBar.vue'
import { getReaderTypes, createReaderType, updateReaderType, deleteReaderType } from '@/api/reader'

const rows = ref([])
const visible = ref(false)
const formRef = ref()
const page = reactive({ pageNo: 1, pageSize: 10, total: 0 })
const form = reactive({ readerTypeId: null, typeName: '', maxBorrowCount: 5, borrowDays: 30, validYears: 4 })
const rules = { typeName: [{ required: true, message: '请输入类型名称', trigger: 'blur' }] }
async function loadData() {
  const data = await getReaderTypes(page)
  rows.value = data.records || []
  page.total = data.total || 0
}
function openDialog(row) {
  Object.assign(form, { readerTypeId: null, typeName: '', maxBorrowCount: 5, borrowDays: 30, validYears: 4 }, row || {})
  visible.value = true
}
async function submit() {
  if (
    !(await formRef.value
      .validate()
      .then(() => true)
      .catch(() => false))
  )
    return
  const { readerTypeId, ...payload } = form
  readerTypeId ? await updateReaderType(readerTypeId, payload) : await createReaderType(payload)
  await loadData()
  visible.value = false
  ElMessage.success('保存成功，数据已刷新')
}
async function remove(row) {
  await ElMessageBox.confirm(`确认删除读者类型“${row.typeName}”？`, '删除确认', { type: 'warning' })
  await deleteReaderType(row.readerTypeId)
  await loadData()
  ElMessage.success('删除成功，数据已刷新')
}
onMounted(loadData)
</script>
