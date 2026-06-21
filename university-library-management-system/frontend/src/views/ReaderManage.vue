<template>
  <div class="page">
    <PageHeader title="读者管理" subtitle="读者办证、信息维护和状态处理">
      <el-button type="primary" :icon="Plus" @click="openCreate">读者办证</el-button>
    </PageHeader>
    <div class="toolbar">
      <el-input v-model="query.keyword" clearable placeholder="证号、姓名、电话" style="width: 220px" />
      <el-input v-model="query.department" clearable placeholder="单位" style="width: 180px" />
      <el-select v-model="query.status" clearable placeholder="状态" style="width: 140px">
        <el-option label="正常" value="正常" />
        <el-option label="挂失" value="挂失" />
        <el-option label="注销" value="注销" />
      </el-select>
      <el-button type="primary" :icon="Search" @click="loadData">查询</el-button>
      <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
    </div>
    <div class="table-panel">
      <el-table :data="rows" border>
        <el-table-column prop="readerCardNo" label="借书证号" width="130" />
        <el-table-column prop="readerName" label="姓名" width="110" />
        <el-table-column prop="gender" label="性别" width="80" />
        <el-table-column prop="department" label="单位" min-width="150" />
        <el-table-column prop="phone" label="电话" width="130" />
        <el-table-column prop="readerTypeId" label="读者类型" width="120" :formatter="typeName" />
        <el-table-column prop="issueDate" label="办证日期" width="120" />
        <el-table-column prop="expireDate" label="有效期" width="120" />
        <el-table-column prop="readerStatus" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="statusType(row.readerStatus)">{{ row.readerStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">修改</el-button>
            <el-button link type="warning" @click="loss(row)">挂失</el-button>
            <el-button link type="success" @click="unlock(row)">解挂</el-button>
            <el-button link type="danger" @click="cancel(row)">注销</el-button>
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

    <el-dialog v-model="visible" :title="form.readerCardNo && mode === 'edit' ? '修改读者' : '读者办证'" width="760px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <div class="form-grid">
          <el-form-item v-if="mode === 'edit'" label="借书证号"
            ><el-input v-model="form.readerCardNo" disabled
          /></el-form-item>
          <el-form-item label="姓名" prop="readerName"><el-input v-model="form.readerName" /></el-form-item>
          <el-form-item label="性别" prop="gender">
            <el-select v-model="form.gender" style="width: 100%"
              ><el-option label="男" value="男" /><el-option label="女" value="女" /><el-option
                label="其他"
                value="其他"
            /></el-select>
          </el-form-item>
          <el-form-item label="单位" prop="department"><el-input v-model="form.department" /></el-form-item>
          <el-form-item label="电话" prop="phone"><el-input v-model="form.phone" maxlength="11" /></el-form-item>
          <el-form-item label="身份证号" prop="idCardNo"
            ><el-input v-model="form.idCardNo" maxlength="18"
          /></el-form-item>
          <el-form-item label="读者类型" prop="readerTypeId">
            <el-select v-model="form.readerTypeId" style="width: 100%"
              ><el-option
                v-for="item in readerTypes"
                :key="item.readerTypeId"
                :label="item.typeName"
                :value="item.readerTypeId"
            /></el-select>
          </el-form-item>
          <el-form-item label="办证日期" prop="issueDate"
            ><el-date-picker v-model="form.issueDate" value-format="YYYY-MM-DD" type="date" style="width: 100%"
          /></el-form-item>
          <el-form-item label="有效期" prop="expireDate"
            ><el-date-picker v-model="form.expireDate" value-format="YYYY-MM-DD" type="date" style="width: 100%"
          /></el-form-item>
        </div>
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
import { Plus, Search, Refresh } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import PaginationBar from '@/components/PaginationBar.vue'
import {
  getReaderTypes,
  getReaders,
  createReader,
  updateReader,
  markReaderLoss,
  unlockReader,
  cancelReader
} from '@/api/reader'

const rows = ref([])
const readerTypes = ref([])
const total = ref(0)
const visible = ref(false)
const mode = ref('create')
const formRef = ref()
const query = reactive({ pageNo: 1, pageSize: 10, keyword: '', department: '', status: '' })
const form = reactive(defaultForm())
const phonePattern = /^\d{11}$/
const idCardPattern = /^[1-9]\d{5}(19|20)\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\d|3[01])\d{3}[\dXx]$/
function validateOptionalPhone(_rule, value, callback) {
  const phone = (value || '').trim()
  if (!phone || phonePattern.test(phone)) {
    callback()
    return
  }
  callback(new Error('电话号码必须是11位数字'))
}
const rules = {
  readerName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }],
  department: [{ required: true, message: '请输入单位', trigger: 'blur' }],
  phone: [{ validator: validateOptionalPhone, trigger: 'blur' }],
  idCardNo: [
    { required: true, message: '请输入身份证号', trigger: 'blur' },
    { pattern: idCardPattern, message: '身份证号必须是18位有效身份证号', trigger: 'blur' }
  ],
  readerTypeId: [{ required: true, message: '请选择读者类型', trigger: 'change' }],
  issueDate: [{ required: true, message: '请选择办证日期', trigger: 'change' }],
  expireDate: [{ required: true, message: '请选择有效期', trigger: 'change' }]
}

function defaultForm() {
  return {
    readerCardNo: '',
    readerName: '',
    gender: '男',
    department: '',
    phone: '',
    idCardNo: '',
    readerTypeId: null,
    issueDate: '',
    expireDate: '',
    readerStatus: '正常'
  }
}
function typeName(row) {
  return readerTypes.value.find((item) => item.readerTypeId === row.readerTypeId)?.typeName || row.readerTypeId
}
function statusType(status) {
  return status === '正常' ? 'success' : status === '挂失' ? 'warning' : 'info'
}
async function loadTypes() {
  const data = await getReaderTypes({ pageNo: 1, pageSize: 100 })
  readerTypes.value = data.records || []
}
async function loadData() {
  const data = await getReaders(query)
  rows.value = data.records || []
  total.value = data.total || 0
}
function resetQuery() {
  Object.assign(query, { pageNo: 1, pageSize: 10, keyword: '', department: '', status: '' })
  loadData()
}
function openCreate() {
  mode.value = 'create'
  Object.assign(form, defaultForm())
  visible.value = true
}
function openEdit(row) {
  mode.value = 'edit'
  Object.assign(form, defaultForm(), row)
  visible.value = true
}
async function submit() {
  form.phone = (form.phone || '').trim()
  form.idCardNo = (form.idCardNo || '').trim()
  if (
    !(await formRef.value
      .validate()
      .then(() => true)
      .catch(() => false))
  )
    return
  const payload = { ...form }
  delete payload.readerCardNo
  delete payload.readerStatus
  if (mode.value === 'create') {
    await createReader(payload)
  } else {
    // 状态变更必须通过专用按钮（挂失/解挂/注销），不通过通用修改接口
    await updateReader(form.readerCardNo, payload)
  }
  await loadData()
  visible.value = false
  ElMessage.success(mode.value === 'create' ? '办证成功，借书证号已自动生成' : '保存成功')
}
async function loss(row) {
  await markReaderLoss(row.readerCardNo)
  await loadData()
  ElMessage.success('已挂失')
}
async function unlock(row) {
  await unlockReader(row.readerCardNo)
  await loadData()
  ElMessage.success('已解挂')
}
async function cancel(row) {
  await ElMessageBox.confirm(`确认注销读者“${row.readerName}”？系统会校验未还图书和未缴罚款。`, '注销确认', {
    type: 'warning'
  })
  await cancelReader(row.readerCardNo)
  await loadData()
  ElMessage.success('已注销')
}
onMounted(async () => {
  await loadTypes()
  await loadData()
})
</script>
