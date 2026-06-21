<template>
  <div class="page">
    <PageHeader title="个人中心" subtitle="修改个人电话、密码并查看借阅记录" />
    <el-alert
      v-if="userStore.mustChangePassword"
      type="warning"
      show-icon
      :closable="false"
      title="当前使用的是临时密码，请先修改密码后再使用其他功能。"
      style="margin-bottom: 16px"
    />
    <el-card class="info-card" v-if="readerInfo && !userStore.mustChangePassword">
      <template #header><span>个人信息</span></template>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="借书证号">{{ readerInfo.readerCardNo }}</el-descriptions-item>
        <el-descriptions-item label="姓名">{{ readerInfo.readerName }}</el-descriptions-item>
        <el-descriptions-item label="性别">{{ readerInfo.gender }}</el-descriptions-item>
        <el-descriptions-item label="单位">{{ readerInfo.department }}</el-descriptions-item>
        <el-descriptions-item label="读者类型">{{ readerTypeName }}</el-descriptions-item>
        <el-descriptions-item label="办证日期">{{ readerInfo.issueDate }}</el-descriptions-item>
        <el-descriptions-item label="有效期">{{ readerInfo.expireDate }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag
            :type="
              readerInfo.readerStatus === '正常' ? 'success' : readerInfo.readerStatus === '挂失' ? 'warning' : 'danger'
            "
          >
            {{ readerInfo.readerStatus }}
          </el-tag>
        </el-descriptions-item>
      </el-descriptions>
    </el-card>
    <div class="table-panel profile-grid">
      <el-form
        v-if="!userStore.mustChangePassword"
        ref="phoneFormRef"
        :model="phoneForm"
        :rules="phoneRules"
        label-width="90px"
      >
        <h3>修改电话</h3>
        <el-form-item label="电话" prop="phone"><el-input v-model="phoneForm.phone" maxlength="11" /></el-form-item>
        <el-button type="primary" @click="savePhone">保存电话</el-button>
      </el-form>
      <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-width="90px">
        <h3>修改密码</h3>
        <el-form-item label="原密码" prop="oldPassword"
          ><el-input v-model="passwordForm.oldPassword" type="password" show-password
        /></el-form-item>
        <el-form-item label="新密码" prop="newPassword"
          ><el-input v-model="passwordForm.newPassword" type="password" show-password
        /></el-form-item>
        <el-button type="primary" @click="savePassword">保存密码</el-button>
      </el-form>
    </div>
    <div v-if="!userStore.mustChangePassword" class="table-panel">
      <h3>个人借阅记录</h3>
      <el-table :data="records" border>
        <el-table-column prop="reader_card_no" label="借书证号" width="130" />
        <el-table-column prop="isbn" label="ISBN" min-width="140" />
        <el-table-column prop="title" label="书名" min-width="180" />
        <el-table-column prop="borrow_date" label="借书日期" width="120" />
        <el-table-column prop="due_date" label="应还日期" width="120" />
        <el-table-column prop="actual_return_date" label="实际归还日期" width="130" />
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { useUserStore } from '@/store/user'
import { updateMyPhone } from '@/api/reader'
import { changePassword } from '@/api/auth'
import { getBorrowDetails } from '@/api/statistics'
import request from '@/api/request'
import { STRONG_PASSWORD_PATTERN } from '@/utils/password'

const userStore = useUserStore()
const router = useRouter()
const phoneForm = reactive({ phone: '' })
const phoneFormRef = ref()
const phoneRules = {
  phone: [
    { required: true, message: '请输入电话号码', trigger: 'blur' },
    { pattern: /^\d{11}$/, message: '电话号码必须是11位数字', trigger: 'blur' }
  ]
}
const passwordForm = reactive({ oldPassword: '', newPassword: '' })
const passwordFormRef = ref()
const passwordRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 12, max: 64, message: '密码长度 12-64', trigger: 'blur' },
    {
      pattern: STRONG_PASSWORD_PATTERN,
      message: '需包含大小写字母、数字和特殊字符',
      trigger: 'blur'
    }
  ]
}
const records = ref([])
const readerInfo = ref(null)
const readerTypeName = ref('')

async function savePhone() {
  phoneForm.phone = phoneForm.phone.trim()
  await phoneFormRef.value.validate()
  await updateMyPhone(phoneForm)
  ElMessage.success('电话修改成功')
}
async function savePassword() {
  await passwordFormRef.value.validate()
  await changePassword(passwordForm)
  userStore.markPasswordChanged()
  ElMessage.success('密码修改成功')
  Object.assign(passwordForm, { oldPassword: '', newPassword: '' })
  router.replace('/dashboard')
}
async function loadRecords() {
  const data = await getBorrowDetails({ readerCardNo: userStore.readerCardNo || undefined })
  records.value = (data || []).filter((item) => (item.reader_card_no || item.readerCardNo) === userStore.readerCardNo)
}
onMounted(async () => {
  if (userStore.mustChangePassword) return
  loadRecords()
  if (userStore.readerCardNo) {
    try {
      const data = await request({ url: '/api/readers/me', method: 'get' })
      readerInfo.value = data
      try {
        const types = await request({ url: '/api/reader-types', method: 'get' })
        const allTypes = types?.records || types || []
        const t = allTypes.find((x) => x.readerTypeId === data.readerTypeId)
        if (t) readerTypeName.value = t.typeName
      } catch {
        /* ignore */
      }
    } catch {
      /* ignore */
    }
  }
})
</script>

<style scoped>
.profile-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(260px, 1fr));
  gap: 20px;
}

.profile-grid h3,
.table-panel h3 {
  margin-top: 0;
}

@media (max-width: 900px) {
  .profile-grid {
    grid-template-columns: 1fr;
  }
}
</style>
