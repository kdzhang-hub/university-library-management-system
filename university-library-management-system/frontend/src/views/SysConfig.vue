<template>
  <div class="page">
    <PageHeader title="系统参数" subtitle="维护罚款、登录锁定和会话超时参数" />
    <div class="table-panel">
      <el-table :data="rows" border>
        <el-table-column prop="configName" label="参数名称" min-width="160" />
        <el-table-column prop="configKey" label="参数键" min-width="180" />
        <el-table-column prop="configValue" label="参数值" width="140" />
        <el-table-column prop="configDesc" label="说明" min-width="240" show-overflow-tooltip />
        <el-table-column label="操作" width="100"
          ><template #default="{ row }"
            ><el-button link type="primary" @click="open(row)">修改</el-button></template
          ></el-table-column
        >
      </el-table>
    </div>
    <el-dialog v-model="visible" title="修改系统参数" width="520px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="参数名称"><el-input v-model="form.configName" /></el-form-item>
        <el-form-item label="参数键"><el-input v-model="form.configKey" /></el-form-item>
        <el-form-item label="参数值"><el-input v-model="form.configValue" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="form.configDesc" type="textarea" /></el-form-item>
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
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { getConfigs, updateConfig } from '@/api/system'

const rows = ref([])
const visible = ref(false)
const originalKey = ref('')
const form = reactive({ configName: '', configKey: '', configValue: '', configDesc: '' })
async function loadData() {
  rows.value = await getConfigs()
}
function open(row) {
  originalKey.value = row.configKey
  Object.assign(form, row)
  visible.value = true
}
async function submit() {
  // 仅发送后端 SysConfigRequest 接受的字段，configKey 由 URL 路径参数传递
  const { configName, configValue, configDesc } = form
  await updateConfig(originalKey.value, { configName, configValue, configDesc })
  ElMessage.success('保存成功')
  visible.value = false
  await loadData()
}
onMounted(loadData)
</script>
