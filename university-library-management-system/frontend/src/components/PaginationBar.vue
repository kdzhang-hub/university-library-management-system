<template>
  <div class="pager">
    <el-pagination
      background
      layout="total, sizes, prev, pager, next, jumper"
      :total="total"
      :page-size="pageSize"
      :current-page="pageNo"
      :page-sizes="[10, 20, 50, 100]"
      @size-change="$emit('update:pageSize', $event)"
      @current-change="$emit('update:pageNo', $event)"
    />
  </div>
</template>

<script setup>
defineProps({
  total: { type: Number, default: 0 },
  pageNo: { type: Number, default: 1 },
  pageSize: { type: Number, default: 10 }
})

defineEmits(['update:pageNo', 'update:pageSize'])
</script>

<style scoped>
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
  padding-top: 4px;
}
</style>
