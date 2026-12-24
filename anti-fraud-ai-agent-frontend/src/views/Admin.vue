<template>
  <div class="admin-page">
    <div class="header">
      <div class="back-button" @click="router.push('/')">返回</div>
      <h1 class="title">站点访问统计</h1>
      <div class="header-actions">
        <ThemeToggle />
        <UserMenu />
      </div>
    </div>

    <main class="content">
      <div class="toolbar">
        <div>
          <h2 class="section-title">运营概览</h2>
          <p class="hint">访问量来自前端页面浏览上报；未登录访客按访客指纹去重，不保存原始 IP。</p>
        </div>
        <button class="refresh-button" :disabled="loading" @click="load">{{ loading ? '加载中...' : '刷新数据' }}</button>
      </div>

      <div v-if="error" class="error-banner">{{ error }}</div>

      <template v-if="stats">
        <div class="cards">
          <div v-for="card in cards" :key="card.label" class="card">
            <div class="card-label">{{ card.label }}</div>
            <div class="card-value">{{ formatNumber(card.value) }}</div>
            <div class="card-hint">{{ card.hint }}</div>
          </div>
        </div>

        <section class="panel">
          <div class="panel-header">
            <h2 class="section-title">近 14 天趋势</h2>
            <div class="legend">
              <span class="legend-item"><i class="dot visits-dot"></i>页面访问</span>
              <span class="legend-item"><i class="dot messages-dot"></i>对话消息</span>
            </div>
          </div>
          <div class="chart">
            <div v-for="day in stats.dailyTrend" :key="day.date" class="bar-group">
              <div class="bars">
                <div class="bar visits-bar" :style="{ height: barHeight(day.visits) }" :title="`访问 ${day.visits}`"></div>
                <div class="bar messages-bar" :style="{ height: barHeight(day.messages) }" :title="`消息 ${day.messages}`"></div>
              </div>
              <span class="bar-label">{{ shortDate(day.date) }}</span>
            </div>
          </div>
        </section>

        <section class="panel">
          <h2 class="section-title">热门页面</h2>
          <table v-if="stats.topPages.length" class="page-table">
            <thead>
              <tr><th>页面路径</th><th>访问次数</th></tr>
            </thead>
            <tbody>
              <tr v-for="page in stats.topPages" :key="page.path">
                <td class="path-cell">{{ page.path }}</td>
                <td>{{ formatNumber(page.visits) }}</td>
              </tr>
            </tbody>
          </table>
          <p v-else class="empty">暂无访问记录</p>
        </section>

        <section class="panel">
          <h2 class="section-title">用户使用情况</h2>
          <div class="table-scroll">
            <table v-if="stats.userUsages.length" class="detail-table">
              <thead>
                <tr>
                  <th>用户</th><th>浏览</th><th>会话</th><th>消息</th><th>最近访问</th><th>最近发言</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="item in stats.userUsages" :key="item.userId">
                  <td>
                    <div class="user-cell">{{ item.nickname || item.username }}</div>
                    <div class="sub-cell">@{{ item.username }}</div>
                  </td>
                  <td>{{ formatNumber(item.visits) }}</td>
                  <td>{{ formatNumber(item.conversations) }}</td>
                  <td>{{ formatNumber(item.messages) }}</td>
                  <td>{{ formatTime(item.lastVisitAt) }}</td>
                  <td>{{ formatTime(item.lastMessageAt) }}</td>
                </tr>
              </tbody>
            </table>
            <p v-else class="empty">暂无用户数据</p>
          </div>
        </section>

        <section class="panel">
          <h2 class="section-title">最近访问记录</h2>
          <p class="hint">匿名访客只显示指纹前缀，系统不保存原始 IP。</p>
          <div class="table-scroll">
            <table v-if="recentVisits.length" class="detail-table">
              <thead>
                <tr><th>访客</th><th>页面</th><th>时间</th></tr>
              </thead>
              <tbody>
                <tr v-for="(item, index) in recentVisits" :key="`${item.visitorKey}-${item.visitedAt}-${item.pagePath}-${index}`">
                  <td>{{ displayVisitor(item) }}</td>
                  <td class="path-cell">{{ item.pagePath }}</td>
                  <td>{{ formatTime(item.visitedAt) }}</td>
                </tr>
              </tbody>
            </table>
            <p v-else-if="visitLoading" class="empty">加载中...</p>
            <p v-else class="empty">暂无访问记录</p>
          </div>

          <div v-if="visitTotal > 0" class="pagination">
            <div class="pagination-info">共 {{ formatNumber(visitTotal) }} 条，第 {{ visitPage }} / {{ totalPages }} 页</div>
            <div class="pagination-actions">
              <label class="page-size-label">
                每页
                <select v-model.number="visitPageSize" :disabled="visitLoading" @change="changePageSize">
                  <option v-for="size in visitPageSizes" :key="size" :value="size">{{ size }}</option>
                </select>
                条
              </label>
              <button class="page-button" :disabled="visitLoading || visitPage <= 1" @click="changePage(visitPage - 1)">上一页</button>
              <button class="page-button" :disabled="visitLoading || visitPage >= totalPages" @click="changePage(visitPage + 1)">下一页</button>
            </div>
          </div>
        </section>
      </template>
    </main>

    <AppFooter />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useHead } from '@vueuse/head'
import AppFooter from '../components/AppFooter.vue'
import UserMenu from '../components/UserMenu.vue'
import ThemeToggle from '../components/ThemeToggle.vue'
import { fetchAdminStats, fetchRecentVisits } from '../api'

useHead({ title: '后台统计 - 反诈 AI 超级智能体平台' })

const router = useRouter()
const stats = ref(null)
const loading = ref(false)
const error = ref('')
const recentVisits = ref([])
const visitPage = ref(1)
const visitPageSize = ref(15)
const visitTotal = ref(0)
const visitLoading = ref(false)

let visitConfigInitialized = false

const totalPages = computed(() => Math.max(1, Math.ceil(visitTotal.value / visitPageSize.value)))

const visitPageSizes = computed(() => stats.value?.visitPageSizes || [])

const cards = computed(() => {
  const s = stats.value
  if (!s) return []
  return [
    { label: '累计访问', value: s.totalVisits, hint: '页面浏览次数' },
    { label: '独立访客', value: s.uniqueVisitors, hint: '按访客指纹去重' },
    { label: '注册用户', value: s.registeredUsers, hint: '累计注册账号' },
    { label: '近 30 天活跃用户', value: s.activeUsers30d, hint: '有对话的用户' },
    { label: '今日访问', value: s.todayVisits, hint: `近 7 天 ${s.last7DaysVisits}` },
    { label: '累计会话', value: s.totalConversations, hint: '全部历史会话' },
    { label: '累计消息', value: s.totalMessages, hint: '用户与 AI 消息总数' },
    { label: '今日消息', value: s.todayMessages, hint: `近 7 天 ${s.last7DaysMessages}` }
  ]
})

const maxBarValue = computed(() => {
  const trend = stats.value?.dailyTrend || []
  return Math.max(1, ...trend.flatMap(day => [day.visits, day.messages]))
})

const barHeight = value => `${Math.max(2, Math.round((value / maxBarValue.value) * 120))}px`

const shortDate = value => {
  const parts = String(value).split('-')
  return parts.length === 3 ? `${parts[1]}/${parts[2]}` : String(value)
}

const formatNumber = value => (value ?? 0).toLocaleString('zh-CN')

const formatTime = value => value
  ? new Date(value).toLocaleString('zh-CN', { hour12: false })
  : '—'

const displayVisitor = item => item.username
  ? `${item.nickname || item.username}（@${item.username}）`
  : `匿名访客 ${item.visitorKey}`

const loadRecentVisits = async () => {
  visitLoading.value = true
  try {
    const data = await fetchRecentVisits({ page: visitPage.value, pageSize: visitPageSize.value })
    recentVisits.value = data.records || []
    visitTotal.value = data.total ?? 0
    visitPage.value = data.page ?? 1
    visitPageSize.value = data.pageSize ?? 15
  } finally {
    visitLoading.value = false
  }
}

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    const data = await fetchAdminStats()
    stats.value = data
    if (!visitConfigInitialized && data.defaultVisitPageSize) {
      visitPageSize.value = data.defaultVisitPageSize
      visitPage.value = 1
      visitConfigInitialized = true
    }
    await loadRecentVisits()
  } catch (e) {
    error.value = e.message || '加载统计数据失败'
  } finally {
    loading.value = false
  }
}

const changePage = async page => {
  if (page < 1 || page > totalPages.value || visitLoading.value) return
  visitPage.value = page
  error.value = ''
  try {
    await loadRecentVisits()
  } catch (e) {
    error.value = e.message || '加载访问记录失败'
  }
}

const changePageSize = async () => {
  visitPage.value = 1
  error.value = ''
  try {
    await loadRecentVisits()
  } catch (e) {
    error.value = e.message || '加载访问记录失败'
  }
}

onMounted(load)
</script>

<style scoped>
.admin-page {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  background: var(--bg-page);
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 16px 24px;
  background: linear-gradient(135deg, #1a5276, #2471a3);
  color: #fff;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.back-button {
  font-size: 15px;
  cursor: pointer;
  white-space: nowrap;
}

.back-button:before {
  content: '←';
  margin-right: 8px;
}

.title {
  font-size: 20px;
  margin: 0;
}

.content {
  width: 100%;
  max-width: 1100px;
  margin: 0 auto;
  padding: 28px 20px 40px;
  flex: 1;
}

.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  gap: 16px;
  margin-bottom: 20px;
}

.section-title {
  font-size: 18px;
  color: var(--text-main);
  margin: 0 0 6px;
}

.hint {
  font-size: 13px;
  color: var(--text-muted);
  margin: 0;
  line-height: 1.6;
}

.refresh-button {
  border: none;
  border-radius: 8px;
  background: #2471a3;
  color: #fff;
  padding: 9px 18px;
  font-size: 14px;
  white-space: nowrap;
}

.refresh-button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.error-banner {
  background: #fdf2f1;
  border: 1px solid #f5d5d2;
  color: #c0392b;
  border-radius: 8px;
  padding: 12px 16px;
  margin-bottom: 20px;
  font-size: 14px;
}

.cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 14px;
  margin-bottom: 24px;
}

.card {
  background: var(--bg-surface);
  border-radius: 12px;
  padding: 18px;
  box-shadow: var(--shadow-card);
}

.card-label {
  font-size: 13px;
  color: var(--text-muted);
}

.card-value {
  font-size: 30px;
  font-weight: 700;
  color: var(--brand-primary);
  margin: 8px 0 4px;
}

.card-hint {
  font-size: 12px;
  color: var(--text-faint);
}

.panel {
  background: var(--bg-surface);
  border-radius: 12px;
  padding: 20px;
  margin-bottom: 20px;
  box-shadow: var(--shadow-card);
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-bottom: 18px;
}

.legend {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: var(--text-muted);
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 6px;
}

.dot {
  width: 10px;
  height: 10px;
  border-radius: 2px;
  display: inline-block;
}

.visits-dot {
  background: #2471a3;
}

.messages-dot {
  background: #27ae60;
}

.chart {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  height: 160px;
  overflow-x: auto;
  padding-bottom: 4px;
}

.bar-group {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  flex: 1 0 32px;
}

.bars {
  height: 120px;
  display: flex;
  align-items: flex-end;
  gap: 3px;
}

.bar {
  width: 12px;
  border-radius: 3px 3px 0 0;
  min-height: 2px;
}

.visits-bar {
  background: #2471a3;
}

.messages-bar {
  background: #27ae60;
}

.bar-label {
  font-size: 11px;
  color: var(--text-faint);
  white-space: nowrap;
}

.page-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 14px;
}

.page-table th,
.page-table td {
  text-align: left;
  padding: 10px 12px;
  border-bottom: 1px solid var(--border-color);
}

.page-table th {
  color: var(--text-muted);
  font-weight: 500;
}

.path-cell {
  word-break: break-all;
  color: var(--brand-secondary);
}

.table-scroll {
  overflow-x: auto;
}

.detail-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
  min-width: 620px;
}

.detail-table th,
.detail-table td {
  text-align: left;
  padding: 10px 12px;
  border-bottom: 1px solid var(--border-color);
  white-space: nowrap;
}

.detail-table th {
  color: var(--text-muted);
  font-weight: 500;
}

.user-cell {
  color: var(--text-main);
  font-weight: 500;
}

.sub-cell {
  color: var(--text-faint);
  font-size: 12px;
  margin-top: 2px;
}

.pagination {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px solid var(--border-color);
  font-size: 13px;
  color: var(--text-muted);
}

.pagination-info {
  white-space: nowrap;
}

.pagination-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.page-size-label {
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--text-muted);
}

.page-size-label select {
  border: 1px solid var(--border-color);
  border-radius: 6px;
  padding: 4px 8px;
  background: var(--bg-surface);
  color: var(--text-main);
  outline: none;
}

.page-button {
  border: 1px solid var(--border-color);
  background: var(--bg-surface);
  color: var(--text-main);
  border-radius: 6px;
  padding: 5px 12px;
  font-size: 13px;
  cursor: pointer;
}

.page-button:hover:not(:disabled) {
  border-color: var(--brand-primary);
  color: var(--brand-primary);
}

.page-button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.empty {
  color: var(--text-faint);
  font-size: 14px;
  margin: 8px 0 0;
}

@media (max-width: 768px) {
  .header {
    padding: 12px 16px;
  }

  .title {
    font-size: 16px;
  }

  .toolbar {
    flex-direction: column;
    align-items: flex-start;
  }

  .card-value {
    font-size: 24px;
  }
}
</style>
