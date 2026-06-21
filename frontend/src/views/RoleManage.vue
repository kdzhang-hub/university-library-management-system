<template>
  <div class="page">
    <PageHeader title="角色权限管理" subtitle="维护系统角色及对应的权限列表" />
    <el-card>
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索角色名称" clearable style="width: 220px" />
        <el-button type="primary" @click="openDialog()">新增角色</el-button>
      </div>
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="roleId" label="编号" width="80" />
        <el-table-column prop="roleName" label="角色名称" width="150" />
        <el-table-column label="权限列表" min-width="300">
          <template #default="{ row }">
            <el-tag v-for="p in parsePermissions(row.permissionList)" :key="p" size="small" style="margin-right: 6px">{{
              p
            }}</el-tag>
            <span v-if="!parsePermissions(row.permissionList).length" class="muted">未配置</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="openDialog(row)">编辑</el-button>
            <el-popconfirm title="确认删除该角色？" @confirm="handleDelete(row.roleId)">
              <template #reference>
                <el-button
                  size="small"
                  type="danger"
                  :disabled="['系统管理员', '图书管理员', '读者'].includes(row.roleName)"
                  >删除</el-button
                >
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
      <PaginationBar
        v-model:pageNo="pageNo"
        v-model:pageSize="pageSize"
        :total="total"
        @update:page-no="loadData"
        @update:page-size="loadData"
      />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑角色' : '新增角色'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="角色名称" prop="roleName">
          <el-input v-model="form.roleName" placeholder="如：系统管理员" />
        </el-form-item>
        <el-form-item label="权限列表" prop="permissionList">
          <el-checkbox-group v-model="form._permissions">
            <el-checkbox label="BOOK_MANAGE">图书管理</el-checkbox>
            <el-checkbox label="BOOK_QUERY">图书查询</el-checkbox>
            <el-checkbox label="READER_MANAGE">读者管理</el-checkbox>
            <el-checkbox label="BORROW_MANAGE">借阅管理</el-checkbox>
            <el-checkbox label="BORROW_QUERY">借阅查询</el-checkbox>
            <el-checkbox label="FINE_MANAGE">罚款管理</el-checkbox>
            <el-checkbox label="DISPOSAL_MANAGE">剔旧管理</el-checkbox>
            <el-checkbox label="USER_MANAGE">用户管理</el-checkbox>
            <el-checkbox label="ROLE_MANAGE">角色管理</el-checkbox>
            <el-checkbox label="CONFIG_MANAGE">系统配置</el-checkbox>
            <el-checkbox label="AUDIT_VIEW">日志审计</el-checkbox>
            <el-checkbox label="AUDIT_CREATE">操作记录</el-checkbox>
            <el-checkbox label="PROFILE_VIEW">个人中心</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import PaginationBar from '@/components/PaginationBar.vue'
import request from '@/api/request'

const loading = ref(false)
const saving = ref(false)
const tableData = ref([])
const keyword = ref('')
const pageNo = ref(1)
const pageSize = ref(10)
const total = ref(0)
const dialogVisible = ref(false)
const isEdit = ref(false)
const formRef = ref()

const form = reactive({
  roleId: null,
  roleName: '',
  permissionList: '',
  _permissions: []
})

const rules = {
  roleName: [{ required: true, message: '请输入角色名称', trigger: 'blur' }]
}

function parsePermissions(list) {
  if (!list) return []
  try {
    if (typeof list === 'string') {
      if (list.startsWith('[')) return JSON.parse(list)
      return list
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean)
    }
    if (Array.isArray(list)) return list
  } catch {
    return []
  }
  return []
}

async function loadData() {
  loading.value = true
  try {
    const res = await request({ url: '/api/roles', method: 'get', params: { pageNo: 1, pageSize: 1000 } })
    let list = Array.isArray(res) ? res : res?.records || []
    if (keyword.value) {
      list = list.filter((r) => r.roleName && r.roleName.includes(keyword.value))
    }
    total.value = list.length
    const start = (pageNo.value - 1) * pageSize.value
    tableData.value = list.slice(start, start + pageSize.value)
  } catch {
    ElMessage.error('加载角色列表失败')
  } finally {
    loading.value = false
  }
}

function openDialog(row) {
  isEdit.value = !!row
  if (row) {
    form.roleId = row.roleId
    form.roleName = row.roleName
    form.permissionList = row.permissionList
    form._permissions = parsePermissions(row.permissionList)
  } else {
    form.roleId = null
    form.roleName = ''
    form.permissionList = ''
    form._permissions = []
  }
  dialogVisible.value = true
}

async function handleSave() {
  if (
    !(await formRef.value
      .validate()
      .then(() => true)
      .catch(() => false))
  )
    return
  saving.value = true
  try {
    form.permissionList = JSON.stringify(form._permissions)
    if (isEdit.value) {
      await request({ url: `/api/roles/${form.roleId}`, method: 'put', data: form })
      // 成功提示统一放在重新查询数据库之后
    } else {
      await request({ url: '/api/roles', method: 'post', data: form })
      // 成功提示统一放在重新查询数据库之后
    }
    await loadData()
    dialogVisible.value = false
    ElMessage.success(isEdit.value ? '角色已更新，数据已刷新' : '角色已创建，数据已刷新')
  } catch {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

async function handleDelete(id) {
  try {
    await request({ url: `/api/roles/${id}`, method: 'delete' })
    await loadData()
    ElMessage.success('角色已删除，数据已刷新')
  } catch {
    ElMessage.error('删除失败')
  }
}

onMounted(loadData)
</script>

<style scoped>
.page {
  display: grid;
  gap: 16px;
}
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
}
.muted {
  color: #9ca3af;
}
</style>
