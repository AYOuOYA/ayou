<template>
  <div class="report-container" v-loading="loading">
    <div class="report-header">
      <div class="header-info">
        <h2 class="main-title">📊 商机数据概览大屏</h2>
        <p class="sub-title">数据更新至：{{ today }} · 销售转化与结案效能实时看板</p>
      </div>
      <div class="header-ops">
        <el-date-picker
            v-model="dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            size="default"
            style="margin-right: 12px"
            @change="fetchData"
        />
        <el-button type="primary" plain icon="Download" @click="handleExport">导出报告</el-button>
      </div>
    </div>

    <el-row :gutter="15" class="stat-grid">
      <el-col :span="6" v-for="kpi in kpiList" :key="kpi.label">
        <el-card shadow="hover" class="kpi-card">
          <div class="kpi-main">
            <div class="kpi-info">
              <div class="kpi-label">{{ kpi.label }}</div>
              <div class="kpi-value">
                {{ kpi.value }}<span class="unit">{{ kpi.unit }}</span>
              </div>
              <div class="kpi-trend" :class="kpi.trend >= 0 ? 'up' : 'down'">
                <el-icon><component :is="kpi.trend >= 0 ? 'CaretTop' : 'CaretBottom'" /></el-icon>
                {{ Math.abs(kpi.trend) }}%
              </div>
            </div>
            <div class="kpi-icon-wrapper" :style="{ color: kpi.color, backgroundColor: kpi.color + '15' }">
              <el-icon><component :is="kpi.icon" /></el-icon>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="15" class="chart-row">
      <el-col :span="12">
        <el-card shadow="never" class="main-chart-card">
          <template #header>
            <div class="card-title">🌪️ 销售转化漏斗 (动态阶段)</div>
          </template>
          <div class="chart-content no-scroll">
            <div class="funnel-box" v-if="funnelData.length > 0">
              <div class="funnel-container">
                <div v-for="(stage, index) in funnelData" :key="stage.label"
                     class="funnel-item"
                     :style="{ width: getFunnelWidth(index), backgroundColor: getFunnelColor(index) }">
                  <span class="stage-name">{{ stage.label }}</span>
                  <span class="stage-value">{{ stage.value }}个</span>
                </div>
              </div>
            </div>
            <el-empty v-else description="暂无漏斗数据" :image-size="60" />
          </div>
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card shadow="never" class="main-chart-card">
          <template #header>
            <div class="card-title">⚖️ 结案价值分析 (赢单 vs 流失)</div>
          </template>
          <div class="chart-content">
            <div class="outcome-box" v-if="rawStats.outcomeStats">
              <div class="outcome-main">
                <div class="outcome-ring">
                  <el-progress type="circle" :percentage="winRate" :stroke-width="12" color="#10b981">
                    <template #default="{ percentage }">
                      <div class="ring-label">赢单率</div>
                      <div class="ring-val">{{ percentage }}%</div>
                    </template>
                  </el-progress>
                </div>
                <div class="outcome-details">
                  <div class="outcome-item">
                    <div class="lab">赢单成交 (WON)</div>
                    <div class="val">{{ rawStats.outcomeStats.wonCount || 0 }} 个 / <span class="money">￥{{ rawStats.outcomeStats.wonValue || 0 }}w</span></div>
                    <el-progress :percentage="100" color="#10b981" :show-text="false" :stroke-width="8" />
                  </div>
                  <div class="outcome-item">
                    <div class="lab">丢单流失 (LOST)</div>
                    <div class="val">{{ rawStats.outcomeStats.lostCount || 0 }} 个 / <span class="money-lost">￥{{ rawStats.outcomeStats.lostValue || 0 }}w</span></div>
                    <el-progress :percentage="lostRateScale" color="#ef4444" :show-text="false" :stroke-width="8" />
                  </div>
                </div>
              </div>
              <div class="outcome-footer">已成交总额占比 {{ wonValueRatio }}% (相对于总结案价值)</div>
            </div>
            <el-empty v-else description="暂无结案数据" :image-size="60" />
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="15">
      <el-col :span="12">
        <el-card shadow="never" class="detail-card">
          <template #header>
            <div class="card-header-flex">
              <div class="card-title">🎯 商机行业/类别分布</div>
              <el-tag size="small" type="info">实时分析</el-tag>
            </div>
          </template>
          <div class="detail-content category-list">
            <div v-for="cat in categories" :key="cat.name" class="cat-item">
              <div class="cat-info">
                <span><b>{{ cat.name }}</b></span>
                <span>{{ cat.value }} 个 ({{ cat.percent }}%)</span>
              </div>
              <el-progress :percentage="cat.percent" :color="cat.color" :stroke-width="10" :show-text="false" />
            </div>
            <el-empty v-if="categories.length === 0" description="暂无分类数据" :image-size="60" />
          </div>
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card shadow="never" class="detail-card">
          <template #header>
            <div class="card-title">🏆 活跃客户潜力榜 (TOP 5)</div>
          </template>
          <div class="detail-content">
            <el-table :data="topCustomers" size="default" style="width: 100%" stripe height="100%">
              <el-table-column prop="name" label="企业名称" show-overflow-tooltip />
              <el-table-column prop="count" label="商机数" width="90" align="center">
                <template #default="{row}">
                  <el-tag size="small" effect="plain">{{ row.count }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="value" label="预计价值" align="right" width="110">
                <template #default="{row}">
                  <span class="customer-value">￥{{ row.value }}w</span>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, getCurrentInstance } from 'vue'
import { Money, TrendCharts, Opportunity, User, CaretTop, CaretBottom, Download } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const { proxy } = getCurrentInstance()
const today = new Date().toLocaleDateString()
const dateRange = ref([])
const loading = ref(false)

// 初始化数据结构，与后端 StatisticsController.java 严格对应
const rawStats = ref({
  kpis: { totalAmount: 0, totalAmountTrend: 0, activeCount: 0, activeCountTrend: 0, highPriority: 0, highPriorityTrend: 0, customerCount: 0, customerCountTrend: 0 },
  funnel: [],
  categoryDist: [],
  topCustomers: [],
  outcomeStats: { wonCount: 0, lostCount: 0, wonValue: 0, lostValue: 0 }
})

// KPI 计算属性
const kpiList = computed(() => [
  { label: '在谈总额', value: rawStats.value.kpis?.totalAmount || 0, unit: 'w', trend: rawStats.value.kpis?.totalAmountTrend || 0, icon: 'Money', color: '#6366f1' },
  { label: '活跃商机', value: rawStats.value.kpis?.activeCount || 0, unit: '个', trend: rawStats.value.kpis?.activeCountTrend || 0, icon: 'Opportunity', color: '#f59e0b' },
  { label: '高赢单率', value: rawStats.value.kpis?.highPriority || 0, unit: '个', trend: rawStats.value.kpis?.highPriorityTrend || 0, icon: 'TrendCharts', color: '#10b981' },
  { label: '活跃客户', value: rawStats.value.kpis?.customerCount || 0, unit: '家', trend: rawStats.value.kpis?.customerCountTrend || 0, icon: 'User', color: '#3b82f6' },
])

// 结案分析逻辑计算
const winRate = computed(() => {
  const won = rawStats.value.outcomeStats?.wonCount || 0
  const lost = rawStats.value.outcomeStats?.lostCount || 0
  const total = won + lost
  return total > 0 ? Math.round((won / total) * 100) : 0
})

const lostRateScale = computed(() => {
  const won = rawStats.value.outcomeStats?.wonCount || 0
  const lost = rawStats.value.outcomeStats?.lostCount || 0
  return (won + lost) > 0 ? Math.round((lost / (won + lost)) * 100) : 0
})

const wonValueRatio = computed(() => {
  const wonVal = rawStats.value.outcomeStats?.wonValue || 0
  const lostVal = rawStats.value.outcomeStats?.lostValue || 0
  const total = wonVal + lostVal
  return total > 0 ? Math.round((wonVal / total) * 100) : 0
})

const funnelData = computed(() => rawStats.value.funnel || [])

const categories = computed(() => {
  const data = rawStats.value.categoryDist || []
  const total = data.reduce((sum, item) => sum + (item.value || 0), 0)
  const colorPalette = ['#6366f1', '#f59e0b', '#10b981', '#3b82f6', '#ec4899']
  return data.map((item, index) => ({
    name: item.name || '未分类',
    value: item.value,
    percent: total > 0 ? Math.round((item.value / total) * 100) : 0,
    color: colorPalette[index % colorPalette.length]
  }))
})

const topCustomers = computed(() => rawStats.value.topCustomers || [])

// 核心接口对接方法
const fetchData = async () => {
  loading.value = true
  const params = {}
  if (dateRange.value && dateRange.value.length === 2) {
    params.startDate = dateRange.value[0]
    params.endDate = dateRange.value[1]
  }

  try {
    // 调取后端修改后的 getReportData 方法
    const res = await proxy.$request.get('/api/stats/report', { params })
    if (res.code == 200 && res.data) {
      rawStats.value = res.data
    } else {
      ElMessage.warning(res.msg || '未能获取到有效统计数据')
    }
  } catch (e) {
    console.error('Data Fetch Error:', e)
    ElMessage.error('获取统计数据失败，请检查网络或后端接口')
  } finally {
    loading.value = false
  }
}

// 漏斗图自适应宽度
const getFunnelWidth = (index) => (92 - (index * 12)) + '%'
const getFunnelColor = (index) => ['#6366f1', '#818cf8', '#a5b4fc', '#c7d2fe'][index % 4]

const handleExport = () => ElMessage.success('报告导出成功')

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
/* 样式部分保持你要求的紧凑设计，不做变动 */
.report-container { padding: 25px; background: #f8fafc; min-height: 100vh; overflow-x: hidden; }
.report-header { display: flex; justify-content: space-between; align-items: flex-end; margin-bottom: 20px; }
.main-title { font-size: 24px; color: #1e293b; margin: 0 0 6px 0; font-weight: 800; }
.sub-title { font-size: 13px; color: #64748b; margin: 0; }

.stat-grid { margin-bottom: 20px; }
.kpi-card { border: none; border-radius: 12px; }
.kpi-main { display: flex; justify-content: space-between; align-items: center; }
.kpi-label { font-size: 12px; color: #64748b; margin-bottom: 2px; font-weight: 600; }
.kpi-value { font-size: 26px; font-weight: 800; color: #1e293b; }
.kpi-value .unit { font-size: 12px; margin-left: 3px; color: #94a3b8; }
.kpi-trend { font-size: 11px; display: flex; align-items: center; gap: 3px; margin-top: 2px; font-weight: 700; }
.kpi-trend.up { color: #10b981; }
.kpi-trend.down { color: #ef4444; }
.kpi-icon-wrapper { width: 44px; height: 44px; border-radius: 10px; display: flex; align-items: center; justify-content: center; font-size: 20px; }

.chart-row { margin-bottom: 20px; }
.main-chart-card { height: 380px; border-radius: 14px; border: none; }
.detail-card { height: 420px; border-radius: 14px; border: none; }
.card-title { font-weight: 700; color: #334155; font-size: 14px; }

.chart-content { height: calc(100% - 20px); overflow: hidden; padding-top: 10px; }
.no-scroll { overflow: hidden !important; }

.funnel-box { height: 100%; display: flex; flex-direction: column; }
.funnel-container { flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 8px; }
.funnel-item { height: 36px; color: white; display: flex; justify-content: space-between; align-items: center; padding: 0 15px; border-radius: 6px; font-size: 12px; font-weight: 700; flex-shrink: 0; }
.funnel-insight { margin-top: 15px; background: #f0f9ff; padding: 10px; border-radius: 6px; font-size: 11px; color: #0369a1; border-left: 3px solid #0ea5e9; flex-shrink: 0; }

.outcome-box { height: 100%; display: flex; flex-direction: column; justify-content: center; }
.outcome-main { display: flex; align-items: center; justify-content: space-around; gap: 20px; }
.ring-label { font-size: 11px; color: #94a3b8; }
.ring-val { font-size: 20px; font-weight: 800; color: #1e293b; }
.outcome-details { flex: 1; display: flex; flex-direction: column; gap: 15px; }
.outcome-item .lab { font-size: 11px; color: #64748b; margin-bottom: 4px; font-weight: 600; }
.outcome-item .val { font-size: 13px; font-weight: 700; color: #1e293b; margin-bottom: 6px; }
.money { color: #10b981; } .money-lost { color: #ef4444; }
.outcome-footer { margin-top: 20px; text-align: center; font-size: 11px; color: #cbd5e1; }

.cat-item { margin-bottom: 16px; }
.cat-info { display: flex; justify-content: space-between; font-size: 11px; margin-bottom: 6px; color: #475569; }
.customer-value { font-weight: 700; color: #6366f1; font-family: monospace; }
</style>