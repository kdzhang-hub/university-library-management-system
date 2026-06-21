<template>
  <div class="page">
    <PageHeader title="书架位置管理" subtitle="维护馆藏区域、书架号和层位说明">
      <el-button type="primary" :icon="Plus" @click="openDialog()">新增位置</el-button>
    </PageHeader>
    <div class="table-panel">
      <el-table :data="rows" border>
        <el-table-column prop="locationId" label="编号" width="90" />
        <el-table-column prop="areaName" label="馆藏区域" min-width="160" />
        <el-table-column prop="shelfNo" label="书架号" width="120" />
        <el-table-column prop="layerDesc" label="层位说明" min-width="160" />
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
    <el-dialog v-model="visible" :title="form.locationId ? '修改位置' : '新增位置'" width="500px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="馆藏区域" prop="areaName"><el-input v-model="form.areaName" /></el-form-item>
        <el-form-item label="书架号" prop="shelfNo"><el-input v-model="form.shelfNo" /></el-form-item>
        <el-form-item label="层位说明"><el-input v-model="form.layerDesc" /></el-form-item>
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
import { getLocations, createLocation, updateLocation, deleteLocation } from '@/api/book'

const rows = ref([])
const visible = ref(false)
const formRef = ref()
const page = reactive({ pageNo: 1, pageSize: 10, total: 0 })
const form = reactive({ locationId: null, areaName: '', shelfNo: '', layerDesc: '' })
const rules = {
  areaName: [{ required: true, message: '请输入馆藏区域', trigger: 'blur' }],
  shelfNo: [{ required: true, message: '请输入书架号', trigger: 'blur' }]
}
async function loadData() {
  const data = await getLocations(page)
  rows.value = data.records || []
  page.total = data.total || 0
}
function openDialog(row) {
  Object.assign(form, { locationId: null, areaName: '', shelfNo: '', layerDesc: '' }, row || {})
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
  const { locationId, ...payload } = form
  locationId ? await updateLocation(locationId, payload) : await createLocation(payload)
  await loadData()
  visible.value = false
  ElMessage.success('保存成功，数据已刷新')
}
async function remove(row) {
  await ElMessageBox.confirm(`确认删除位置“${row.areaName}-${row.shelfNo}”？`, '删除确认', { type: 'warning' })
  await deleteLocation(row.locationId)
  await loadData()
  ElMessage.success('删除成功，数据已刷新')
}
onMounted(loadData)
</script>
