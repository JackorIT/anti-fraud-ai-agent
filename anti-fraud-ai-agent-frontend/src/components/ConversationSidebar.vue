<template>
  <aside class="conversation-sidebar" :class="{ open }">
    <div class="sidebar-header">
      <button class="new-chat-button" @click="$emit('create')">+ 新对话</button>
      <button class="close-button" title="收起会话列表" @click="$emit('close')">×</button>
    </div>

    <div class="conversation-list">
      <div v-if="!conversations.length" class="empty-tip">暂无历史对话</div>
      <div
        v-for="item in conversations"
        :key="item.id"
        class="conversation-item"
        :class="{ active: item.id === activeId }"
        @click="$emit('select', item.id)"
      >
        <div class="conversation-title">{{ item.title || '新对话' }}</div>
        <div class="conversation-meta">
          <span>{{ formatDate(item.updatedAt) }}</span>
          <span v-if="item.mode === 'rag'" class="mode-badge">知识库</span>
          <button class="delete-button" title="删除会话" @click.stop="$emit('remove', item.id)">删除</button>
        </div>
      </div>
    </div>
  </aside>
  <div v-if="open" class="sidebar-backdrop" @click="$emit('close')"></div>
</template>

<script setup>
defineProps({
  conversations: {
    type: Array,
    default: () => []
  },
  activeId: {
    type: String,
    default: ''
  },
  open: {
    type: Boolean,
    default: false
  }
})

defineEmits(['select', 'create', 'remove', 'close'])

const formatDate = value => {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  const now = new Date()
  const isSameDay = date.toDateString() === now.toDateString()
  if (isSameDay) {
    return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  }
  const isSameYear = date.getFullYear() === now.getFullYear()
  return date.toLocaleDateString('zh-CN', isSameYear
    ? { month: '2-digit', day: '2-digit' }
    : { year: 'numeric', month: '2-digit', day: '2-digit' })
}
</script>

<style scoped>
.conversation-sidebar {
  width: 250px;
  flex-shrink: 0;
  background: var(--bg-surface);
  border-right: 1px solid var(--border-color);
  height: 100vh;
  position: sticky;
  top: 0;
  display: flex;
  flex-direction: column;
}

.sidebar-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 16px 14px;
  border-bottom: 1px solid var(--border-color);
}

.new-chat-button {
  flex: 1;
  background: #2471a3;
  color: #fff;
  border: none;
  border-radius: 8px;
  padding: 10px 0;
  font-size: 14px;
}

.new-chat-button:hover {
  background: #1a5276;
}

.close-button {
  display: none;
  background: transparent;
  border: none;
  font-size: 22px;
  color: #888;
  line-height: 1;
  padding: 0 4px;
}

.conversation-list {
  flex: 1;
  overflow-y: auto;
  padding: 8px;
}

.empty-tip {
  text-align: center;
  color: var(--text-faint);
  font-size: 13px;
  padding: 32px 0;
}

.conversation-item {
  padding: 10px 12px;
  border-radius: 8px;
  cursor: pointer;
  margin-bottom: 4px;
  border: 1px solid transparent;
}

.conversation-item:hover {
  background: var(--bg-subtle);
}

.conversation-item.active {
  background: var(--bg-subtle);
  border-color: var(--brand-secondary);
}

.conversation-title {
  font-size: 14px;
  color: var(--text-main);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.conversation-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 6px;
  font-size: 12px;
  color: var(--text-faint);
}

.mode-badge {
  background: rgba(39, 174, 96, 0.12);
  color: #4a8a4a;
  border-radius: 4px;
  padding: 1px 6px;
}

.delete-button {
  margin-left: auto;
  background: transparent;
  border: none;
  color: #bbb;
  font-size: 12px;
  padding: 0 2px;
  visibility: hidden;
}

.conversation-item:hover .delete-button,
.conversation-item.active .delete-button {
  visibility: visible;
}

.delete-button:hover {
  color: #d4443c;
}

.sidebar-backdrop {
  display: none;
}

@media (max-width: 768px) {
  .conversation-sidebar {
    position: fixed;
    left: 0;
    top: 0;
    z-index: 40;
    transform: translateX(-100%);
    transition: transform 0.25s;
    width: 260px;
    box-shadow: 2px 0 16px rgba(0, 0, 0, 0.15);
  }

  .conversation-sidebar.open {
    transform: translateX(0);
  }

  .close-button {
    display: block;
  }

  .sidebar-backdrop {
    display: block;
    position: fixed;
    inset: 0;
    background: rgba(0, 0, 0, 0.35);
    z-index: 35;
  }
}
</style>
