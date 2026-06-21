<template>
  <div class="page">
    <PageHeader title="图书管理" subtitle="维护馆藏图书、库存和可借数量">
      <el-button v-if="canManage" type="primary" :icon="Plus" @click="openCreate">新增图书</el-button>
    </PageHeader>

    <div class="toolbar">
      <el-input v-model="query.isbn" clearable placeholder="ISBN" style="width: 180px" />
      <el-input v-model="query.title" clearable placeholder="书名" style="width: 200px" />
      <el-input v-model="query.author" clearable placeholder="作者" style="width: 160px" />
      <el-select v-model="query.categoryId" clearable placeholder="类别" style="width: 180px">
        <el-option
          v-for="item in categories"
          :key="item.categoryId"
          :label="item.categoryName"
          :value="item.categoryId"
        />
      </el-select>
      <el-select v-model="query.publisherId" clearable placeholder="出版社" style="width: 200px">
        <el-option
          v-for="item in publishers"
          :key="item.publisherId"
          :label="item.publisherName"
          :value="item.publisherId"
        />
      </el-select>
      <el-button type="primary" :icon="Search" @click="loadData">查询</el-button>
      <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
    </div>

    <div class="table-panel">
      <el-table v-loading="loading" :data="rows" border>
        <el-table-column prop="isbn" label="ISBN" min-width="140" />
        <el-table-column prop="title" label="书名" min-width="180" show-overflow-tooltip />
        <el-table-column prop="author" label="作者" min-width="120" />
        <el-table-column label="出版社" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">{{ joinNames(row.publisherNames, row.publisherIds) }}</template>
        </el-table-column>
        <el-table-column label="类别" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">{{ joinNames(row.categoryNames, row.categoryIds) }}</template>
        </el-table-column>
        <el-table-column prop="price" label="单价" width="90" />
        <el-table-column prop="collectionCount" label="馆藏数量" width="100" />
        <el-table-column prop="availableCount" label="可借数量" width="100" />
        <el-table-column prop="bookStatus" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.bookStatus === '正常' ? 'success' : 'info'">{{ row.bookStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="出版社联系" width="110">
          <template #default="{ row }">
            <el-button link type="primary" @click="showPublisherContact(row)">查看</el-button>
          </template>
        </el-table-column>
        <el-table-column v-if="canManage" label="操作" fixed="right" width="270">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">修改</el-button>
            <el-button link type="success" @click="openPurchase(row)">增购</el-button>
            <el-dropdown style="margin: 0 8px" @command="(cmd) => openDispose(row, cmd)">
              <el-button link type="warning"
                >剔旧<el-icon class="el-icon--right"><ArrowDown /></el-icon
              ></el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="in-stock">在馆剔旧</el-dropdown-item>
                  <el-dropdown-item command="lost">借出遗失</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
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

    <el-dialog v-model="dialog.visible" :title="dialog.mode === 'create' ? '新增图书' : '修改图书'" width="760px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <div class="form-grid">
          <el-form-item label="ISBN" prop="isbn">
            <el-input v-model="form.isbn" :disabled="dialog.mode === 'edit'" />
          </el-form-item>
          <el-form-item label="书名" prop="title">
            <el-input v-model="form.title" />
          </el-form-item>
          <el-form-item label="作者" prop="author">
            <el-input v-model="form.author" />
          </el-form-item>
          <el-form-item label="出版社" prop="publisherIds">
            <el-select v-model="form.publisherIds" multiple collapse-tags collapse-tags-tooltip style="width: 100%">
              <el-option
                v-for="item in publishers"
                :key="item.publisherId"
                :label="item.publisherName"
                :value="item.publisherId"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="类别" prop="categoryIds">
            <el-select v-model="form.categoryIds" multiple collapse-tags collapse-tags-tooltip style="width: 100%">
              <el-option
                v-for="item in categories"
                :key="item.categoryId"
                :label="item.categoryName"
                :value="item.categoryId"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="位置" prop="locationId">
            <el-select v-model="form.locationId" style="width: 100%">
              <el-option
                v-for="item in locations"
                :key="item.locationId"
                :label="`${item.areaName}-${item.shelfNo}-${item.layerDesc || ''}`"
                :value="item.locationId"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="单价" prop="price">
            <el-input-number v-model="form.price" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
          <el-form-item label="出版日期">
            <el-date-picker v-model="form.publishDate" value-format="YYYY-MM-DD" type="date" style="width: 100%" />
          </el-form-item>
          <el-form-item label="馆藏数量" prop="collectionCount">
            <el-input-number v-model="form.collectionCount" :min="0" style="width: 100%" />
          </el-form-item>
          <el-form-item label="可借数量" prop="availableCount">
            <el-input-number v-model="form.availableCount" :min="0" style="width: 100%" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="actionDialog.visible" :title="actionDialog.title" width="420px">
      <el-form :model="actionForm" label-width="90px">
        <el-form-item v-if="actionDialog.type === 'purchase'" label="增购数量">
          <el-input-number v-model="actionForm.count" :min="1" />
        </el-form-item>
        <template v-else>
          <el-form-item label="剔旧册数">
            <el-input-number v-model="actionForm.count" :min="1" />
          </el-form-item>
          <el-form-item label="原因">
            <el-input v-model="actionForm.reason" type="textarea" />
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="actionDialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="actionSubmitting" @click="submitAction">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, reactive, ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Refresh, ArrowDown } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import PaginationBar from '@/components/PaginationBar.vue'
import { useUserStore } from '@/store/user'
import {
  getBooks,
  createBook,
  updateBook,
  deleteBook,
  purchaseBook,
  disposeBook,
  disposeLostBook,
  getCategories,
  getPublishers,
  getLocations,
  getPublisherContactByBook
} from '@/api/book'

const userStore = useUserStore()
const canManage = computed(() => userStore.hasPermission('BOOK_MANAGE'))
const loading = ref(false)
const saving = ref(false)
const actionSubmitting = ref(false)
const rows = ref([])
const total = ref(0)
const categories = ref([])
const publishers = ref([])
const locations = ref([])
const formRef = ref()

const query = reactive({
  pageNo: 1,
  pageSize: 10,
  isbn: '',
  title: '',
  author: '',
  categoryId: null,
  publisherId: null
})
const dialog = reactive({ visible: false, mode: 'create' })
const actionDialog = reactive({ visible: false, type: 'purchase', title: '', isbn: '' })
const actionForm = reactive({ count: 1, reason: '' })
const form = reactive(defaultForm())

const rules = {
  isbn: [{ required: true, message: '请输入 ISBN', trigger: 'blur' }],
  title: [{ required: true, message: '请输入书名', trigger: 'blur' }],
  author: [{ required: true, message: '请输入作者', trigger: 'blur' }],
  publisherIds: [{ type: 'array', required: true, message: '请至少选择一个出版社', trigger: 'change' }],
  categoryIds: [{ type: 'array', required: true, message: '请至少选择一个类别', trigger: 'change' }],
  locationId: [{ required: true, message: '请选择位置', trigger: 'change' }]
}

function defaultForm() {
  return {
    isbn: '',
    title: '',
    author: '',
    publisherIds: [],
    categoryIds: [],
    price: 0,
    publishDate: '',
    collectionCount: 1,
    availableCount: 1,
    locationId: null
  }
}

function assignForm(data = {}) {
  Object.assign(form, defaultForm(), data, {
    publisherIds: normalizeIds(data.publisherIds, data.publisherId),
    categoryIds: normalizeIds(data.categoryIds, data.categoryId)
  })
}

function normalizeIds(ids, fallbackId) {
  if (Array.isArray(ids)) return ids.filter((item) => item !== null && item !== undefined)
  return fallbackId ? [fallbackId] : []
}

function joinNames(names, ids) {
  if (Array.isArray(names) && names.length > 0) return names.join('、')
  if (Array.isArray(ids) && ids.length > 0) return ids.join('、')
  return '-'
}

async function showPublisherContact(row) {
  const data = await getPublisherContactByBook(row.isbn)
  const publisherName = data.publisher_name || data.publisherName || '未填写'
  const phone = data.phone || '未填写'
  const postalCode = data.postal_code || data.postalCode || '未填写'
  const address = data.address || '未填写'
  await ElMessageBox.alert(
    `出版社：${publisherName}\n电话：${phone}\n邮编：${postalCode}\n地址：${address}`,
    `《${row.title}》出版社联系方式`,
    { confirmButtonText: '关闭' }
  )
}

function buildPayload() {
  return {
    title: form.title,
    author: form.author,
    publisherIds: Array.isArray(form.publisherIds) ? [...form.publisherIds] : [],
    categoryIds: Array.isArray(form.categoryIds) ? [...form.categoryIds] : [],
    price: form.price,
    publishDate: form.publishDate || null,
    collectionCount: form.collectionCount,
    availableCount: form.availableCount,
    locationId: form.locationId
  }
}

async function validateCurrentForm() {
  if (!formRef.value) return false
  try {
    await formRef.value.validate()
    return true
  } catch {
    return false
  }
}

async function loadOptions() {
  try {
    const [pub, cat, loc] = await Promise.all([
      getPublishers({ pageNo: 1, pageSize: 200 }),
      getCategories({ pageNo: 1, pageSize: 200 }),
      getLocations({ pageNo: 1, pageSize: 200 })
    ])
    publishers.value = Array.isArray(pub?.records) ? pub.records : []
    categories.value = Array.isArray(cat?.records) ? cat.records : []
    locations.value = Array.isArray(loc?.records) ? loc.records : []
  } catch {
    publishers.value = []
    categories.value = []
    locations.value = []
  }
}

async function loadData() {
  loading.value = true
  try {
    const data = await getBooks({ ...query })
    rows.value = Array.isArray(data?.records) ? data.records : []
    total.value = Number(data?.total) || 0
    return true
  } catch {
    return false
  } finally {
    loading.value = false
  }
}

async function resetQuery() {
  Object.assign(query, {
    pageNo: 1,
    pageSize: 10,
    isbn: '',
    title: '',
    author: '',
    categoryId: null,
    publisherId: null
  })
  await loadData()
}

function openCreate() {
  dialog.mode = 'create'
  assignForm()
  dialog.visible = true
}

function openEdit(row) {
  dialog.mode = 'edit'
  assignForm(row)
  dialog.visible = true
}

async function submitForm() {
  if (!(await validateCurrentForm())) return
  if (form.availableCount > form.collectionCount) {
    ElMessage.error('可借数量不能大于馆藏数量')
    return
  }
  saving.value = true
  try {
    if (dialog.mode === 'create') {
      await createBook({ isbn: form.isbn, ...buildPayload() })
      query.pageNo = 1
    } else {
      await updateBook(form.isbn, buildPayload())
    }
    const refreshed = await loadData()
    if (!refreshed) return
    dialog.visible = false
    ElMessage.success('保存成功，页面和数据库数据已同步')
  } finally {
    saving.value = false
  }
}
function openPurchase(row) {
  Object.assign(actionDialog, { visible: true, type: 'purchase', title: `图书增购：${row.title}`, isbn: row.isbn })
  Object.assign(actionForm, { count: 1, reason: '' })
}

function openDispose(row, disposeType) {
  const title =
    disposeType === 'lost' ? `借出遗失剔旧：${row.title}（仅扣馆藏数，不扣可借数）` : `在馆剔旧：${row.title}`
  Object.assign(actionDialog, { visible: true, type: disposeType, title, isbn: row.isbn })
  Object.assign(actionForm, { count: 1, reason: '' })
}

async function submitAction() {
  actionSubmitting.value = true
  try {
    if (actionDialog.type === 'purchase') {
      await purchaseBook(actionDialog.isbn, { count: actionForm.count })
    } else if (actionDialog.type === 'lost') {
      await disposeLostBook(actionDialog.isbn, { count: actionForm.count, reason: actionForm.reason })
    } else {
      await disposeBook(actionDialog.isbn, { count: actionForm.count, reason: actionForm.reason })
    }
    const refreshed = await loadData()
    if (!refreshed) return
    actionDialog.visible = false
    ElMessage.success('操作成功，库存数据已刷新')
  } finally {
    actionSubmitting.value = false
  }
}
async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确认删除《${row.title}》？删除前必须保证所有副本已归还。`, '删除确认', {
      type: 'warning'
    })
  } catch {
    return
  }
  await deleteBook(row.isbn)
  if (rows.value.length === 1 && query.pageNo > 1) query.pageNo -= 1
  const refreshed = await loadData()
  if (refreshed) ElMessage.success('删除成功，数据已刷新')
}
onMounted(async () => {
  await Promise.allSettled([loadOptions(), loadData()])
})
</script>
