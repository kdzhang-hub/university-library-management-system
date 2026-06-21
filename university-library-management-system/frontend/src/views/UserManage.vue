<template>
  <div class="page">
    <PageHeader title="用户管理" subtitle="维护登录用户、账户状态和角色分配">
      <el-button type="primary" :icon="Plus" @click="openDialog()">新增用户</el-button>
    </PageHeader>
    <div class="toolbar">
      <el-input v-model="query.username" clearable placeholder="用户名" style="width: 180px" />
      <el-button type="primary" :icon="Search" @click="loadData">查询</el-button>
    </div>
    <div class="table-panel">
      <el-alert
        v-if="apiNote"
        type="warning"
        show-icon
        :closable="false"
        :title="apiNote"
        style="margin-bottom: 12px"
      />
      <el-table :data="rows" border>
        <el-table-column prop="userId" label="用户编号" width="100" />
        <el-table-column prop="username" label="用户名" min-width="140" />
        <el-table-column prop="linkedReaderCardNo" label="关联借书证号" min-width="140" />
        <el-table-column prop="roleId" label="角色编号" width="100" />
        <el-table-column prop="accountStatus" label="账户状态" width="110" />
        <el-table-column prop="loginFailedCount" label="失败次数" width="100" />
        <el-table-column label="操作" width="230">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">修改</el-button>
            <el-button link type="warning" @click="disable(row)">禁用</el-button>
            <el-button link type="success" @click="reset(row)">重置密码</el-button>
          </template>
        </el-table-column>
      </el-table>
      <PaginationBar
        v-model:page-no="query.pageNo"
        v-model:page-size="query.pageSize"
        :total="total"
        @update:page-no="loadData"
        @update:page-size="loadData"
      />
    </div>
    <el-dialog v-model="visible" :title="form.userId ? '修改用户' : '新增用户'" width="520px">
      <el-form :model="form" label-width="120px">
        <el-form-item label="用户名"><el-input v-model="form.username" /></el-form-item>
        <el-form-item label="密码" v-if="!form.userId"
          ><el-input
            v-model="form.password"
            type="password"
            show-password
            placeholder="至少12位，含大小写、数字和特殊字符"
        /></el-form-item>
        <el-form-item label="关联借书证号"><el-input v-model="form.linkedReaderCardNo" /></el-form-item>
        <el-form-item label="角色">
          <el-select v-model="form.roleId" style="width: 100%"
            ><el-option v-for="role in roles" :key="role.roleId" :label="role.roleName" :value="role.roleId"
          /></el-select>
        </el-form-item>
        <el-form-item label="账户状态"
          ><el-select v-model="form.accountStatus" style="width: 100%"
            ><el-option label="正常" value="正常" /><el-option label="锁定" value="锁定" /><el-option
              label="禁用"
              value="禁用" /></el-select
        ></el-form-item>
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
import { Plus, Search } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import PaginationBar from '@/components/PaginationBar.vue'
import { getUsers, createUser, updateUser, disableUser, resetPassword, getRoles } from '@/api/system'

const rows = ref([])
const roles = ref([])
const total = ref(0)
const visible = ref(false)
const apiNote = ref('')
const query = reactive({ pageNo: 1, pageSize: 10, username: '' })
const form = reactive({
  userId: null,
  username: '',
  password: '',
  linkedReaderCardNo: '',
  roleId: null,
  accountStatus: '正常'
})

async function loadRoles() {
  try {
    roles.value = (await getRoles({ pageNo: 1, pageSize: 100 })).records || []
  } catch {
    roles.value = []
  }
}
async function loadData() {
  apiNote.value = ''
  try {
    const data = await getUsers(query)
    rows.value = data.records || []
    total.value = data.total || 0
  } catch {
    apiNote.value = '用户接口连接失败，请确认后端 8080 端口和数据库连接状态。'
  }
}
function openDialog(row) {
  Object.assign(
    form,
    {
      userId: null,
      username: '',
      password: '',
      linkedReaderCardNo: '',
      roleId: roles.value[0]?.roleId,
      accountStatus: '正常'
    },
    row || {}
  )
  visible.value = true
}
async function submit() {
  const { userId, ...payload } = form
  userId ? await updateUser(userId, payload) : await createUser(payload)
  await loadData()
  visible.value = false
  ElMessage.success('保存成功，用户数据已刷新')
}
async function disable(row) {
  await ElMessageBox.confirm(`确认禁用用户 ${row.username}？`, '禁用确认', { type: 'warning' })
  await disableUser(row.userId)
  await loadData()
  ElMessage.success('已禁用，用户数据已刷新')
}
async function reset(row) {
  await ElMessageBox.confirm(`确认重置用户 ${row.username} 的密码？`, '重置确认', { type: 'warning' })
  const data = await resetPassword(row.userId)
  await ElMessageBox.alert(`临时密码：${data.temporaryPassword}\n用户首次登录后必须修改密码。`, '密码重置成功', {
    confirmButtonText: '我已保存'
  })
}
onMounted(async () => {
  await loadRoles()
  await loadData()
})
</script>
