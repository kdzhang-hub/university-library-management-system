<template>
  <div class="page">
    <PageHeader title="图书类别管理" subtitle="维护类别名称和默认借阅天数">
      <el-button type="primary" :icon="Plus" @click="openDialog()">新增类别</el-button>
    </PageHeader>
    <div class="table-panel">
      <el-table :data="rows" border>
        <el-table-column prop="categoryId" label="编号" width="90" />
        <el-table-column prop="categoryName" label="类别名称" min-width="180" />
        <el-table-column prop="defaultBorrowDays" label="默认借阅天数" width="150" />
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
    <el-dialog v-model="visible" :title="form.categoryId ? '修改类别' : '新增类别'" width="460px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="类别名称" prop="categoryName"><el-input v-model="form.categoryName" /></el-form-item>
        <el-form-item label="默认借阅天数" prop="defaultBorrowDays"
          ><el-input-number v-model="form.defaultBorrowDays" :min="1"
        /></el-form-item>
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
import { getCategories, createCategory, updateCategory, deleteCategory } from '@/api/book'

const rows = ref([])
const visible = ref(false)
const formRef = ref()
const page = reactive({ pageNo: 1, pageSize: 10, total: 0 })
const form = reactive({ categoryId: null, categoryName: '', defaultBorrowDays: 30 })
const rules = { categoryName: [{ required: true, message: '请输入类别名称', trigger: 'blur' }] }
async function loadData() {
  const data = await getCategories(page)
  rows.value = data.records || []
  page.total = data.total || 0
}
function openDialog(row) {
  Object.assign(form, { categoryId: null, categoryName: '', defaultBorrowDays: 30 }, row || {})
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
  const { categoryId, ...payload } = form
  categoryId ? await updateCategory(categoryId, payload) : await createCategory(payload)
  await loadData()
  visible.value = false
  ElMessage.success('保存成功，数据已刷新')
}
async function remove(row) {
  await ElMessageBox.confirm(`确认删除类别“${row.categoryName}”？`, '删除确认', { type: 'warning' })
  await deleteCategory(row.categoryId)
  await loadData()
  ElMessage.success('删除成功，数据已刷新')
}
onMounted(loadData)
</script>
