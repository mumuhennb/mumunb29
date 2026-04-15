<template>
  <ElCard shadow="never" class="tools-tab">
    <template #header>
      <div class="row-between">
        <span class="title">小工具</span>
        <ElSpace wrap>
          <ElTag size="small">文献 {{ priceTag('adwenxain') }}</ElTag>
          <ElTag size="small">改写 {{ priceTag('adrewrite') }}</ElTag>
          <ElTag size="small">配图 {{ priceTag('adillustration') }}</ElTag>
          <ElTag size="small">图表 {{ priceTag('adcreatechart') }}</ElTag>
          <ElTag size="small">题目 {{ priceTag('adcreatetitle') }}</ElTag>
          <ElTag size="small">大纲 {{ priceTag('adcreateoutline') }}</ElTag>
        </ElSpace>
      </div>
    </template>

    <div class="entry-grid">
      <button v-for="item in entries" :key="item.key" type="button" class="entry" @click="active = item.key">
        {{ item.label }}
      </button>
    </div>

    <ElTabs v-model="active">
      <ElTabPane label="参考文献获取" name="wxlist">
        <ElForm label-width="100px">
          <ElFormItem label="关键词">
            <ElInput v-model.trim="tools.keyword" maxlength="200" placeholder="输入论文主题关键词" />
          </ElFormItem>
          <ElFormItem label="文献范围">
            <ElSelect v-model="tools.referenceType" style="width: 220px">
              <ElOption label="全部" value="全部" />
              <ElOption label="中文" value="中文" />
              <ElOption label="英文" value="英文" />
            </ElSelect>
          </ElFormItem>
          <ElFormItem label="补充要求">
            <ElInput v-model.trim="tools.content" type="textarea" :rows="5" placeholder="可选：补充检索方向和约束条件" />
          </ElFormItem>
          <ElFormItem>
            <ElButton type="primary" :loading="busy.toolLiterature" @click="onToolLiterature">
              获取文献
            </ElButton>
          </ElFormItem>
        </ElForm>
      </ElTabPane>

      <ElTabPane label="段落改写" name="rewrite">
        <ElForm label-width="100px">
          <ElFormItem label="改写模式">
            <ElSelect v-model="tools.rewriteType" style="width: 220px">
              <ElOption label="扩写" value="expand" />
              <ElOption label="缩写" value="shorten" />
              <ElOption label="润色" value="polish" />
              <ElOption label="学术化" value="academic" />
            </ElSelect>
          </ElFormItem>
          <ElFormItem label="参考文献范围">
            <ElSelect v-model="tools.referenceType" style="width: 220px">
              <ElOption label="全部" value="全部" />
              <ElOption label="中文" value="中文" />
              <ElOption label="英文" value="英文" />
            </ElSelect>
          </ElFormItem>
          <ElFormItem label="原文内容">
            <ElInput v-model.trim="tools.content" type="textarea" :rows="8" placeholder="请输入待改写段落" />
          </ElFormItem>
          <ElFormItem>
            <ElButton type="primary" :loading="busy.toolRewrite" @click="onToolRewrite">提交改写</ElButton>
          </ElFormItem>
        </ElForm>
      </ElTabPane>

      <ElTabPane label="段落配图" name="illustration">
        <ElForm label-width="100px">
          <ElFormItem label="匹配模式">
            <ElSelect v-model="tools.matchType" style="width: 220px">
              <ElOption label="精准匹配" value="精准匹配" />
              <ElOption label="相近匹配" value="相近匹配" />
            </ElSelect>
          </ElFormItem>
          <ElFormItem label="配图描述">
            <ElInput v-model.trim="tools.content" type="textarea" :rows="8" placeholder="请输入段落内容或图像描述" />
          </ElFormItem>
          <ElFormItem>
            <ElButton type="primary" :loading="busy.toolIllustration" @click="onToolIllustration">
              生成配图
            </ElButton>
          </ElFormItem>
        </ElForm>
      </ElTabPane>

      <ElTabPane label="图表生成" name="chart">
        <ElForm label-width="110px">
          <ElFormItem label="图表类型">
            <ElSelect v-model="tools.chartType" style="width: 220px">
              <ElOption label="柱状图" value="bar" />
              <ElOption label="折线图" value="line" />
              <ElOption label="饼图" value="pie" />
              <ElOption label="雷达图" value="radar" />
            </ElSelect>
          </ElFormItem>
          <ElFormItem label="引用文献">
            <ElSwitch v-model="tools.enableReferences" />
          </ElFormItem>
          <ElFormItem label="联网数据">
            <ElSwitch v-model="tools.enableOnlineData" />
          </ElFormItem>
          <ElFormItem label="图表描述">
            <ElInput
              v-model.trim="tools.content"
              type="textarea"
              :rows="8"
              placeholder="请输入图表指标、维度、样本说明等"
            />
          </ElFormItem>
          <ElFormItem>
            <ElButton type="primary" :loading="busy.toolChart" @click="onToolChart">生成图表</ElButton>
          </ElFormItem>
        </ElForm>
      </ElTabPane>

      <ElTabPane label="推荐题目" name="title">
        <ElForm label-width="100px">
          <ElFormItem label="研究方向">
            <ElInput
              v-model.trim="tools.keyword"
              maxlength="200"
              placeholder="例如：数字经济背景下中小企业融资效率"
            />
          </ElFormItem>
          <ElFormItem label="题目类型">
            <ElSelect v-model="tools.titleType" style="width: 220px">
              <ElOption label="实证研究" value="empirical" />
              <ElOption label="理论研究" value="theoretical" />
              <ElOption label="案例研究" value="case" />
              <ElOption label="对比研究" value="comparative" />
              <ElOption label="综述研究" value="review" />
            </ElSelect>
          </ElFormItem>
          <ElFormItem>
            <ElButton type="primary" :loading="busy.title" @click="onTitle">生成推荐题目</ElButton>
          </ElFormItem>
        </ElForm>

        <div class="result-list">
          <div class="result-head">推荐题目（点击复制）</div>
          <div v-if="!tools.titleResults.length" class="empty">暂无结果</div>
          <button
            v-for="(row, idx) in tools.titleResults"
            :key="idx"
            type="button"
            class="result-item"
            @click="copyTitle(row.title || row.name || row.text || '')"
          >
            {{ row.title || row.name || row.text || '-' }}
          </button>
        </div>
      </ElTabPane>

      <ElTabPane label="大纲生成" name="outline">
        <ElForm label-width="100px">
          <ElFormItem label="论文主题">
            <ElInput v-model.trim="tools.outlineTopic" maxlength="200" placeholder="请输入论文主题" />
          </ElFormItem>
          <ElFormItem label="学科领域">
            <ElInput v-model.trim="tools.outlineField" maxlength="50" style="max-width: 280px" />
          </ElFormItem>
          <ElFormItem label="三级目录">
            <ElSwitch v-model="tools.outlineUseThirdLevel" />
          </ElFormItem>
          <ElFormItem>
            <ElButton type="primary" :loading="busy.toolOutline" @click="onToolOutline">生成大纲</ElButton>
          </ElFormItem>
          <ElFormItem label="结果">
            <ElInput
              v-model="tools.outlineResult"
              type="textarea"
              :rows="14"
              placeholder="生成结果会显示在这里，可直接编辑"
            />
          </ElFormItem>
        </ElForm>
      </ElTabPane>
    </ElTabs>
  </ElCard>
</template>

<script setup lang="ts">
  import { inject, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { adzsStoreKey, type AdzsPageStore } from '../store'

  const s = inject(adzsStoreKey) as AdzsPageStore | undefined
  if (!s) throw new Error('Adzs store missing')

  const active = ref('wxlist')
  const tools = s.tools
  const busy = s.busy
  const price = s.price
  const onToolLiterature = s.onToolLiterature
  const onToolRewrite = s.onToolRewrite
  const onToolIllustration = s.onToolIllustration
  const onToolChart = s.onToolChart
  const onTitle = s.onTitle
  const onToolOutline = s.onToolOutline

  const entries = [
    { key: 'wxlist', label: '参考文献获取' },
    { key: 'rewrite', label: '段落改写' },
    { key: 'illustration', label: '段落配图' },
    { key: 'chart', label: '图表生成' },
    { key: 'title', label: '推荐题目' },
    { key: 'outline', label: '大纲生成' }
  ]

  function priceTag(serviceKey: string) {
    const val = Number(price(serviceKey) || 0)
    return val > 0 ? `¥${val.toFixed(2)}` : '免费'
  }

  async function copyTitle(title: string) {
    const text = String(title || '').trim()
    if (!text) return
    try {
      await navigator.clipboard.writeText(text)
      ElMessage.success('已复制题目')
    } catch {
      ElMessage.warning('复制失败，请手动复制')
    }
  }
</script>

<style scoped lang="scss">
  .tools-tab {
    .row-between {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
      flex-wrap: wrap;
    }

    .title {
      font-weight: 600;
    }

    .entry-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
      gap: 8px;
      margin-bottom: 10px;
    }

    .entry {
      border: 1px solid var(--el-border-color);
      border-radius: 8px;
      padding: 8px 10px;
      background: #fff;
      cursor: pointer;
      font-size: 13px;
      color: var(--el-text-color-regular);
    }

    .entry:hover {
      border-color: var(--el-color-primary);
      color: var(--el-color-primary);
    }

    .result-list {
      border: 1px solid var(--el-border-color-lighter);
      border-radius: 8px;
      padding: 10px;
      background: #fcfdff;
    }

    .result-head {
      font-size: 13px;
      color: var(--el-text-color-secondary);
      margin-bottom: 8px;
    }

    .empty {
      color: var(--el-text-color-secondary);
      font-size: 12px;
    }

    .result-item {
      width: 100%;
      text-align: left;
      border: 1px solid var(--el-border-color);
      border-radius: 8px;
      padding: 8px 10px;
      background: #fff;
      margin-bottom: 8px;
      cursor: pointer;
      color: var(--el-text-color-primary);
    }

    .result-item:last-child {
      margin-bottom: 0;
    }

    .result-item:hover {
      border-color: var(--el-color-primary);
      color: var(--el-color-primary);
    }
  }
</style>
