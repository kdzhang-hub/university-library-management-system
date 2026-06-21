<template>
  <div class="page">
    <PageHeader title="出版社管理" subtitle="维护出版社联系方式和订书编号">
      <el-button type="primary" :icon="Plus" @click="openDialog()">新增出版社</el-button>
    </PageHeader>
    <div class="toolbar">
      <el-input v-model="keyword" clearable placeholder="出版社名称" style="width: 240px" />
      <el-button type="primary" :icon="Search" @click="loadData">查询</el-button>
    </div>
    <div class="table-panel">
      <el-table :data="filteredRows" border>
        <el-table-column prop="publisherId" label="编号" width="90" />
        <el-table-column prop="publisherName" label="出版社名称" min-width="180" />
        <el-table-column prop="orderNo" label="订书编号" min-width="130" />
        <el-table-column prop="phone" label="电话" min-width="130" />
        <el-table-column prop="postalCode" label="邮编" width="100" />
        <el-table-column prop="address" label="地址" min-width="220" show-overflow-tooltip />
        <el-table-column label="操作" width="150" fixed="right">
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
    <el-dialog v-model="visible" :title="form.publisherId ? '修改出版社' : '新增出版社'" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="名称" prop="publisherName"><el-input v-model="form.publisherName" /></el-form-item>
        <el-form-item label="订书编号"><el-input v-model="form.orderNo" /></el-form-item>
        <el-form-item label="电话"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item label="邮编"><el-input v-model="form.postalCode" /></el-form-item>
        <el-form-item label="地址"><el-input v-model="form.address" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, reactive, ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import PaginationBar from '@/components/PaginationBar.vue'
import { getPublishers, createPublisher, updatePublisher, deletePublisher } from '@/api/book'

const rows = ref([])
const keyword = ref('')
const visible = ref(false)
const formRef = ref()
const page = reactive({ pageNo: 1, pageSize: 10, total: 0 })
const form = reactive({ publisherId: null, publisherName: '', orderNo: '', phone: '', postalCode: '', address: '' })
const rules = { publisherName: [{ required: true, message: '请输入出版社名称', trigger: 'blur' }] }
const filteredRows = computed(() =>
  rows.value.filter((item) => !keyword.value || item.publisherName?.includes(keyword.value))
)

async function loadData() {
  const data = await getPublishers(page)
  rows.value = data.records || []
  page.total = data.total || 0
}

function openDialog(row) {
  Object.assign(
    form,
    { publisherId: null, publisherName: '', orderNo: '', phone: '', postalCode: '', address: '' },
    row || {}
  )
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
  const { publisherId, ...payload } = form
  if (publisherId) await updatePublisher(publisherId, payload)
  else await createPublisher(payload)
  await loadData()
  visible.value = false
  ElMessage.success('保存成功，数据已刷新')
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除出版社“${row.publisherName}”？`, '删除确认', { type: 'warning' })
  await deletePublisher(row.publisherId)
  await loadData()
  ElMessage.success('删除成功，数据已刷新')
}

onMounted(loadData)
</script>
