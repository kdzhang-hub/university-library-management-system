<template>
  <div class="toolbar page-header">
    <div>
      <h2 class="page-title">{{ title }}</h2>
      <div v-if="subtitle" class="muted">{{ subtitle }}</div>
    </div>
    <div class="actions">
      <slot />
    </div>
  </div>
</template>

<script setup>
defineProps({
  title: { type: String, required: true },
  subtitle: { type: String, default: '' }
})
</script>

<style scoped>
.page-header {
  justify-content: space-between;
  background: linear-gradient(135deg, #f8fafc 0%, #fff 100%);
  border-left: 4px solid var(--primary, #3b82f6);
}

.actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  align-items: center;
}
</style>
