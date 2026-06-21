<template>
  <div class="page">
    <PageHeader title="借书登记" subtitle="输入借书证号和 ISBN 完成借阅登记" />
    <div class="table-panel">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px" style="max-width: 560px">
        <el-form-item label="借书证号" prop="readerCardNo"><el-input v-model="form.readerCardNo" /></el-form-item>
        <el-form-item label="ISBN" prop="isbn"><el-input v-model="form.isbn" /></el-form-item>
        <el-form-item><el-button type="primary" :loading="loading" @click="submit">借书</el-button></el-form-item>
      </el-form>
      <div v-if="readerInfo || bookInfo" style="margin-top: 16px; max-width: 560px">
        <el-alert
          v-if="readerInfo"
          :type="readerInfo.readerStatus === '正常' ? 'success' : 'warning'"
          show-icon
          :closable="false"
        >
          <template #title>读者：{{ readerInfo.readerName }}（{{ readerInfo.readerStatus }}）</template>
        </el-alert>
        <el-alert
          v-if="bookInfo"
          :type="bookInfo.availableCount > 0 ? 'success' : 'warning'"
          show-icon
          :closable="false"
          style="margin-top: 8px"
        >
          <template #title>图书：《{{ bookInfo.title }}》（可借数量：{{ bookInfo.availableCount }}）</template>
        </el-alert>
        <div v-if="readerInfo" class="preview-item">
          <span>当前借书数：</span>
          <span>{{ currentBorrowCount }}</span>
          <span v-if="readerTypeInfo"> / {{ readerTypeInfo.maxBorrowCount }}（上限）</span>
        </div>
        <div v-if="duplicateBorrow" class="preview-item warning">⚠️ 该读者已借阅此书（未归还），不能重复借阅</div>
      </div>
      <el-alert v-if="result.borrowId" class="result-alert" type="success" show-icon :closable="false">
        <template #title
          >借书成功，借阅编号：{{ result.borrowId }}，应还日期：{{ result.dueDate || '请在借阅记录中查看' }}</template
        >
      </el-alert>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { borrowBook, getBorrows } from '@/api/borrow'
import request from '@/api/request'

const formRef = ref()
const loading = ref(false)
const form = reactive({ readerCardNo: '', isbn: '' })
const result = reactive({ borrowId: null, dueDate: '' })
const readerInfo = ref(null)
const bookInfo = ref(null)
const currentBorrowCount = ref(0)
const readerTypeInfo = ref(null)
const duplicateBorrow = ref(false)
const rules = {
  readerCardNo: [{ required: true, message: '请输入借书证号', trigger: 'blur' }],
  isbn: [{ required: true, message: '请输入 ISBN', trigger: 'blur' }]
}

async function submit() {
  if (
    !(await formRef.value
      .validate()
      .then(() => true)
      .catch(() => false))
  )
    return
  loading.value = true
  try {
    // pre-validation: look up reader and book info
    try {
      const readers = await request({
        url: '/api/readers',
        method: 'get',
        params: { keyword: form.readerCardNo, pageSize: 1 }
      })
      const readerList = readers?.records || readers
      readerInfo.value = Array.isArray(readerList) && readerList.length > 0 ? readerList[0] : null
    } catch {
      throw new Error('读者信息查询失败，已停止借书')
    }
    try {
      // 使用 isbn 参数精确查询（后端 BookController 只接受 isbn/title 参数）
      const books = await request({ url: '/api/books', method: 'get', params: { isbn: form.isbn, pageSize: 1 } })
      const bookList = books?.records || books
      bookInfo.value = Array.isArray(bookList) && bookList.length > 0 ? bookList[0] : null
    } catch {
      throw new Error('图书信息查询失败，已停止借书')
    }
    // borrow limit and duplicate checks
    if (readerInfo.value) {
      try {
        const borrows = await request({
          url: '/api/borrows',
          method: 'get',
          params: { readerCardNo: form.readerCardNo, status: '借出', pageSize: 999 }
        })
        const borrowList = borrows?.records || borrows
        currentBorrowCount.value = Array.isArray(borrowList) ? borrowList.length : 0
        duplicateBorrow.value =
          Array.isArray(borrowList) && borrowList.some((b) => b.isbn === form.isbn || b.ISBN === form.isbn)
      } catch {
        throw new Error('借阅资格查询失败，已停止借书')
      }
      try {
        const types = await request({ url: '/api/reader-types', method: 'get' })
        const typeList = types?.records || types
        readerTypeInfo.value = Array.isArray(typeList)
          ? typeList.find(
              (t) => t.readerTypeId === readerInfo.value.readerTypeId || t.id === readerInfo.value.readerTypeId
            )
          : null
      } catch {
        throw new Error('读者类型查询失败，已停止借书')
      }
    }
    if (duplicateBorrow.value) {
      ElMessage.error('该读者已借阅此书（未归还），不能重复借阅')
      return
    }
    if (readerTypeInfo.value && currentBorrowCount.value >= readerTypeInfo.value.maxBorrowCount) {
      ElMessage.warning(`该读者当前借书数已达上限（${readerTypeInfo.value.maxBorrowCount} 本），不能再借阅`)
      loading.value = false
      return
    }
    if (readerInfo.value && readerInfo.value.readerStatus !== '正常') {
      ElMessage.warning('该读者状态为：' + readerInfo.value.readerStatus + '，请核实后再借阅')
      loading.value = false
      return
    }
    if (bookInfo.value && (!bookInfo.value.availableCount || bookInfo.value.availableCount <= 0)) {
      ElMessage.warning('该图书当前无可借数量')
      loading.value = false
      return
    }
    const data = await borrowBook(form)
    result.borrowId = data.borrowId
    const page = await getBorrows({
      pageNo: 1,
      pageSize: 20,
      readerCardNo: form.readerCardNo,
      isbn: form.isbn,
      status: '借出'
    })
    result.dueDate = page.records?.find((item) => item.borrowId === data.borrowId)?.dueDate || ''
    ElMessage.success('借书成功')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.result-alert {
  margin-top: 16px;
}
.preview-item {
  margin-top: 8px;
  padding: 8px 12px;
  background: #f5f7fa;
  border-radius: 4px;
  font-size: 14px;
}
.preview-item.warning {
  background: #fef0f0;
  color: #f56c6c;
  font-weight: 500;
}
</style>
