<template>
  <div class="page">
    <PageHeader title="操作日志" subtitle="查询关键业务操作记录" />
    <div class="toolbar">
      <el-input v-model="query.operatorUserId" clearable placeholder="操作人用户编号" style="width: 170px" />
      <el-select v-model="query.operationType" clearable placeholder="操作类型" style="width: 160px">
        <el-option v-for="item in types" :key="item" :label="item" :value="item" />
      </el-select>
      <el-date-picker
        v-model="range"
        type="datetimerange"
        value-format="YYYY-MM-DD HH:mm:ss"
        start-placeholder="开始时间"
        end-placeholder="结束时间"
      />
      <el-button type="primary" :icon="Search" @click="loadData">查询</el-button>
    </div>
    <div class="table-panel">
      <el-table :data="rows" border>
        <el-table-column prop="logId" label="日志编号" width="100" />
        <el-table-column prop="operatorUserId" label="操作人" width="100" />
        <el-table-column prop="operationType" label="操作类型" width="120" />
        <el-table-column prop="operationTime" label="操作时间" width="170" />
        <el-table-column prop="ipAddress" label="IP 地址" width="140" />
        <el-table-column prop="operationSummary" label="操作内容摘要" min-width="260" show-overflow-tooltip />
      </el-table>
      <PaginationBar
        v-model:page-no="query.pageNo"
        v-model:page-size="query.pageSize"
        :total="total"
        @update:page-no="loadData"
        @update:page-size="loadData"
      />
    </div>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { Search } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import PaginationBar from '@/components/PaginationBar.vue'
import { getLogs } from '@/api/system'

const types = [
  '借书',
  '还书',
  '续借',
  '图书入库',
  '图书剔旧',
  '读者办证',
  '挂失',
  '解挂',
  '注销',
  '罚款收缴',
  '权限变更',
  '登录',
  '其他',
  '出版社维护',
  '类别维护',
  '位置维护',
  '读者类型维护',
  '读者信息修改',
  '系统参数修改',
  '用户注册',
  '用户登出',
  '密码修改'
]
const rows = ref([])
const total = ref(0)
const range = ref([])
const query = reactive({ pageNo: 1, pageSize: 10, operatorUserId: '', operationType: '' })
async function loadData() {
  const data = await getLogs({ ...query, startTime: range.value?.[0], endTime: range.value?.[1] })
  rows.value = data.records || []
  total.value = data.total || 0
}
onMounted(loadData)
</script>
