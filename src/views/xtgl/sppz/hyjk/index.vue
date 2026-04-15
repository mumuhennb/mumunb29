<template>
  <div class="hyjk-page" v-loading="loading">
    <ElAlert
      v-if="hasUnsavedChanges"
      title="当前有未保存变更，离开页面前请先保存。"
      type="warning"
      :closable="false"
      show-icon
      class="dirty-alert"
    />

    <ElRow :gutter="12" class="summary-row">
      <ElCol :xs="24" :sm="12" :md="6">
        <ElCard shadow="never" class="summary-card">
          <div class="summary-label">货源总数</div>
          <div class="summary-value">{{ sourceStats.total }}</div>
        </ElCard>
      </ElCol>
      <ElCol :xs="24" :sm="12" :md="6">
        <ElCard shadow="never" class="summary-card">
          <div class="summary-label">监听中货源</div>
          <div class="summary-value text-primary">{{ sourceStats.listening }}</div>
        </ElCard>
      </ElCol>
      <ElCol :xs="24" :sm="12" :md="6">
        <ElCard shadow="never" class="summary-card">
          <div class="summary-label">待保存分区</div>
          <div class="summary-value text-warning">{{ sourceStats.pendingSections }}</div>
        </ElCard>
      </ElCol>
      <ElCol :xs="24" :sm="12" :md="6">
        <ElCard shadow="never" class="summary-card">
          <div class="summary-label">最近日志时间</div>
          <div class="summary-sub">{{ sourceStats.lastLogTime }}</div>
        </ElCard>
      </ElCol>
    </ElRow>

    <ElCard shadow="never" class="content-card art-table-card">
      <div class="section-title">全局同步参数</div>
      <div class="switch-grid">
        <div class="switch-item"
          ><span>推送变更</span
          ><ElSwitch v-model="config.tskg" :active-value="1" :inactive-value="0"
        /></div>
        <div class="switch-item"
          ><span>下架180天删除</span
          ><ElSwitch v-model="config.zmsjkg" :active-value="1" :inactive-value="0"
        /></div>
        <div class="switch-item"
          ><span>同步价格</span
          ><ElSwitch v-model="config.tbjgkg" :active-value="1" :inactive-value="0"
        /></div>
        <div class="switch-item"
          ><span>同步说明</span
          ><ElSwitch v-model="config.tbsmkg" :active-value="1" :inactive-value="0"
        /></div>
        <div class="switch-item"
          ><span>同步商品名称</span
          ><ElSwitch v-model="config.tbsjmc" :active-value="1" :inactive-value="0"
        /></div>
        <div class="switch-item"
          ><span>同步上下架</span
          ><ElSwitch v-model="config.tbztkg" :active-value="1" :inactive-value="0"
        /></div>
        <div class="switch-item"
          ><span>奸商模式</span
          ><ElSwitch v-model="config.qzdqjg" :active-value="1" :inactive-value="0"
        /></div>
        <div class="switch-item"
          ><span>克隆上架(全局)</span
          ><ElSwitch v-model="config.klsjkg" :active-value="1" :inactive-value="0"
        /></div>
        <div class="switch-item"
          ><span>启用前缀替换</span
          ><ElSwitch v-model="config.qzkg" :active-value="1" :inactive-value="0"
        /></div>
        <div class="switch-item"
          ><span>启用跳过规则</span
          ><ElSwitch v-model="config.tgkg" :active-value="1" :inactive-value="0"
        /></div>
        <div class="switch-item"
          ><span>分类映射开关</span
          ><ElSwitch v-model="config.flyskg" :active-value="1" :inactive-value="0"
        /></div>
      </div>

      <ElRow :gutter="12" class="number-row">
        <ElCol :xs="24" :md="6">
          <ElFormItem label="轮询间隔(秒)">
            <ElInputNumber v-model="config.ltxgjg" :min="0" :step="10" class="w-full" />
          </ElFormItem>
        </ElCol>
        <ElCol :xs="24" :md="6">
          <ElFormItem label="自动映射最小样本">
            <ElInputNumber
              v-model="config.auto_map_min_samples"
              :min="0"
              :step="1"
              class="w-full"
            />
          </ElFormItem>
        </ElCol>
        <ElCol :xs="24" :md="6">
          <ElFormItem label="自动映射纯度阈值">
            <ElInputNumber
              v-model="config.auto_map_min_ratio"
              :min="0"
              :max="1"
              :step="0.01"
              class="w-full"
            />
          </ElFormItem>
        </ElCol>
        <ElCol :xs="24" :md="6">
          <ElFormItem label="价格运算方式">
            <ElSelect v-model="config.price_mode" class="w-full">
              <ElOption :value="0" label="乘法（倍数）" />
              <ElOption :value="1" label="加法（固定额）" />
              <ElOption :value="2" label="先乘后加" />
            </ElSelect>
          </ElFormItem>
        </ElCol>
      </ElRow>

      <div class="showdoc-row">
        <span class="showdoc-label">ShowDoc 推送地址</span>
        <ElInput
          v-model="config.sdurl"
          class="showdoc-input"
          placeholder="请输入 ShowDoc 推送地址"
        />
        <div class="showdoc-actions">
          <ElButton
            type="success"
            class="showdoc-btn"
            :loading="showdocTestLoading"
            @click="testShowdocUrl"
          >
            推送测试
          </ElButton>
          <ElButton type="primary" plain class="showdoc-btn" @click="openShowdocBindDialog">
            扫码绑定
          </ElButton>
        </div>
      </div>

      <div class="inline-actions">
        <ElSpace wrap>
          <ElButton type="primary" :loading="isSaving('base')" @click="saveBaseConf"
            >保存全局参数</ElButton
          >
          <ElTag v-if="baseSectionDirty" type="warning" effect="plain">全局参数未保存</ElTag>
          <ElButton type="warning" :loading="prefixExecLoading" @click="executePrefixReplace"
            >执行前缀替换</ElButton
          >
        </ElSpace>
      </div>
    </ElCard>

    <ElCard shadow="never" class="table-card art-table-card hyjk-source-card">
      <template #header>
        <div class="table-header">
          <h3 class="table-title">货源配置</h3>
          <ElTag type="success" effect="light"
            >{{ filteredHuoyuans.length }} / {{ huoyuans.length }} 个货源</ElTag
          >
        </div>
      </template>

      <ArtTableHeader
        :loading="loading"
        layout="refresh,size,fullscreen,settings"
        fullClass="hyjk-source-card"
        @refresh="refreshSourceData"
      >
        <template #left>
          <div class="source-toolbar">
            <ElInput
              v-model.trim="sourceKeyword"
              clearable
              class="source-input"
              placeholder="搜索货源名称 / HID"
            />
            <ElSelect v-model="sourceListenFilter" class="source-select">
              <ElOption label="全部状态" value="all" />
              <ElOption label="监听中" value="on" />
              <ElOption label="未监听" value="off" />
            </ElSelect>
            <ElButton @click="resetSourceFilter">重置筛选</ElButton>
          </div>
        </template>
      </ArtTableHeader>

      <ElTable :data="filteredHuoyuans" :border="true" :size="tableSize" row-key="hid">
        <ElTableColumn label="货源ID" prop="hid" width="90" align="center" />
        <ElTableColumn label="货源名称" prop="name" min-width="140" align="center" />
        <ElTableColumn label="监听" width="90" align="center">
          <template #default="{ row }">
            <ElSwitch
              v-model="hyListenMap[hidKey(row.hid)]"
              :active-value="1"
              :inactive-value="0"
            />
          </template>
        </ElTableColumn>
        <ElTableColumn label="克隆上架" width="96" align="center">
          <template #default="{ row }">
            <ElSwitch v-model="klsjHyMap[hidKey(row.hid)]" :active-value="1" :inactive-value="0" />
          </template>
        </ElTableColumn>
        <ElTableColumn label="价格(倍数/加额)" min-width="150" align="center">
          <template #default="{ row }">
            <span class="mono"
              >{{ jgbsMap[hidKey(row.hid)] || 0 }} / +{{ jgjeMap[hidKey(row.hid)] || 0 }}</span
            >
          </template>
        </ElTableColumn>
        <ElTableColumn label="操作" width="360" align="center">
          <template #default="{ row }">
            <ElSpace wrap>
              <ElButton size="small" type="primary" plain @click.stop="openPriceDialog(row)"
                >设置价格</ElButton
              >
              <ElButton
                size="small"
                type="primary"
                plain
                :disabled="hyListenMap[hidKey(row.hid)] !== 1"
                @click.stop="openUnifiedDialog(row, 'map')"
              >
                货源配置
              </ElButton>
              <ElButton size="small" type="info" plain @click.stop="openViewCatsDialog(row)"
                >查看分类</ElButton
              >
            </ElSpace>
          </template>
        </ElTableColumn>
      </ElTable>

      <div class="config-actions">
        <ElSpace wrap>
          <ElButton
            type="primary"
            size="default"
            :loading="isSaving('sources')"
            @click="saveSourcesConf"
            >保存货源配置</ElButton
          >
          <ElTag v-if="sourcesSectionDirty" type="warning" effect="plain">货源配置未保存</ElTag>
          <ElButton
            type="primary"
            plain
            size="default"
            :loading="isSaving('rules')"
            @click="saveRulesConf"
            >保存规则配置</ElButton
          >
          <ElTag v-if="rulesSectionDirty" type="warning" effect="plain">规则配置未保存</ElTag>
          <ElButton type="success" size="default" :loading="isSaving('all')" @click="saveConf"
            >保存全部配置</ElButton
          >
          <ElButton type="danger" plain size="default" @click="onClearAllConfig">一键清空</ElButton>
        </ElSpace>
      </div>
    </ElCard>

    <ElCard shadow="never" class="table-card art-table-card hyjk-log-card">
      <template #header>
        <div class="table-header">
          <h3 class="table-title">变更日志</h3>
          <ElTag type="info" effect="light">共 {{ logTotal }} 条</ElTag>
        </div>
      </template>

      <ArtTableHeader
        :loading="logLoading"
        layout="refresh,size,fullscreen,settings"
        fullClass="hyjk-log-card"
        @refresh="refreshLogs"
      >
        <template #left>
          <div class="log-toolbar">
            <ElSelect v-model="searchField" placeholder="字段" clearable class="w-160">
              <ElOption
                v-for="opt in searchFieldOptions"
                :key="opt.value"
                :label="opt.label"
                :value="opt.value"
              />
            </ElSelect>
            <ElInput
              v-model="searchKeyword"
              clearable
              placeholder="输入关键词（自动防抖搜索）"
              class="w-260"
              @keyup.enter="onLogSearch"
            />
            <ElButton type="primary" plain @click="onLogSearch">立即搜索</ElButton>
            <ElButton @click="resetLogSearch">重置</ElButton>
          </div>
        </template>
      </ArtTableHeader>

      <ArtTable
        row-key="id"
        :loading="logLoading"
        :data="logs"
        :columns="logTableColumns"
        :pagination="logPagination"
        empty-text="暂无日志数据"
        empty-height="320px"
        @pagination:current-change="onLogPageChange"
        @pagination:size-change="onLogPageSizeChange"
      >
        <template #data_before="{ row }">
          <div class="log-content-cell" v-html="formatLogCellHTML(row.data_before)"></div>
        </template>

        <template #data_after="{ row }">
          <div class="log-content-cell" v-html="formatLogCellHTML(row.data_after)"></div>
        </template>

        <template #remark="{ row }">
          <ElButton link type="primary" @click.stop="openLogDialog('备注', row.remark)"
            >查看</ElButton
          >
        </template>

        <template #push_status="{ row }">
          <ElTag v-if="row.push_status == 1" type="success" size="small">成功</ElTag>
          <ElTag v-else-if="row.push_status == 0" type="danger" size="small">失败</ElTag>
          <ElTag v-else-if="row.push_status == 2" type="warning" size="small">跳过</ElTag>
          <ElTag v-else-if="row.push_status == 3" type="info" size="small">手动</ElTag>
          <ElTag v-else size="small">未知</ElTag>
        </template>
      </ArtTable>
    </ElCard>

    <ElDialog
      class="rule-dialog"
      v-model="unifiedDialogVisible"
      :width="getDialogWidth()"
      :title="unifiedDialogName + ' 配置'"
      append-to-body
      destroy-on-close
      :lock-scroll="false"
      top="6vh"
    >
      <ElTabs v-model="unifiedActiveTab" class="dialog-tabs">
        <ElTabPane label="对标分类" name="map">
          <div class="tab-pane-wrap">
            <div class="tab-header-tips"
              >同一本站分类可绑定多个货源，并分别填写上游分类
              ID（空格/逗号/分号/换行自动分割）。</div
            >
            <div class="dialog-toolbar">
              <ElInput
                v-model="mapKeyword"
                clearable
                class="toolbar-input"
                placeholder="搜索本地分类/ID"
              />
              <div class="toolbar-switch">
                <span class="mini-label">仅看已配置</span>
                <ElSwitch v-model="mapOnlyConfigured" />
              </div>
              <ElTag type="info" effect="light" class="toolbar-count"
                >{{ mapRowsFiltered.length }} / {{ mapRows.length }}</ElTag
              >
            </div>
            <ElScrollbar class="dialog-scrollbar" max-height="52vh">
              <div class="table-wrap">
                <table class="map-table">
                  <thead>
                    <tr>
                      <th style="width: 180px">本地分类</th>
                      <th style="width: 260px">关联货源（多选）</th>
                      <th>对应货源分类 ID（可多填）</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr v-for="row in mapRowsFiltered" :key="row.fenlei_id">
                      <td>{{ row.fenlei_name }}</td>
                      <td>
                        <ElSelect
                          v-model="row.hidList"
                          multiple
                          filterable
                          clearable
                          collapse-tags
                          collapse-tags-tooltip
                          placeholder="选择货源"
                          style="width: 240px"
                          @change="onMapRowHidsChange(row)"
                        >
                          <ElOption
                            v-for="opt in row._hidOptions"
                            :key="opt.value"
                            :label="opt.label"
                            :value="opt.value"
                          />
                        </ElSelect>
                      </td>
                      <td>
                        <div class="hid-wrap">
                          <div v-for="hid in row.hidList" :key="hid" class="inline-hid">
                            <div class="inline-hid-head">
                              <span class="mini-label">货源</span>
                              <span class="hid-tag">{{ findHidLabel(row._hidOptions, hid) }}</span>
                              <div class="tag-editor">
                                <ElTag
                                  v-for="(v, idx) in row.upstreamArr[hid]"
                                  :key="idx"
                                  closable
                                  @close="removeOneId(row, hid, idx)"
                                >
                                  {{ v }}
                                </ElTag>
                                <ElInput
                                  v-model="row.upstreamDraft[hid]"
                                  size="small"
                                  placeholder="输入 ID，空格/逗号分隔"
                                  @input="onDraftTyping(row, hid)"
                                  @keyup.enter="addIdsFromDraft(row, hid)"
                                />
                              </div>
                            </div>
                            <div class="tag-buttons">
                              <ElButton
                                size="small"
                                type="primary"
                                @click="addIdsFromDraft(row, hid)"
                                >添加</ElButton
                              >
                              <ElButton
                                size="small"
                                type="warning"
                                plain
                                @click="clearIds(row, hid)"
                                >清空</ElButton
                              >
                            </div>
                          </div>
                        </div>
                      </td>
                    </tr>
                    <tr v-if="!mapRowsFiltered.length">
                      <td colspan="3"><div class="empty-row">暂无匹配数据</div></td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </ElScrollbar>
          </div>
        </ElTabPane>

        <ElTabPane label="前缀规则" name="prefix">
          <div class="tab-pane-wrap">
            <div class="tab-header-tips">前缀替换示例：上游“【上游】xxx”替换为“【本地】xxx”。</div>
            <div class="prefix-rule-wrap">
              <div class="prefix-row" v-for="(row, idx) in prefixRows" :key="idx">
                <ElInput v-model="row.from" placeholder="上游前缀" />
                <span class="mid">→</span>
                <ElInput v-model="row.to" placeholder="替换为（可留空）" />
                <ElButton
                  v-if="prefixRows.length > 1"
                  size="small"
                  type="danger"
                  @click="prefixRows.splice(idx, 1)"
                  >删除</ElButton
                >
              </div>
              <ElButton size="small" type="primary" @click="prefixRows.push({ from: '', to: '' })"
                >新增规则</ElButton
              >
            </div>

            <div class="tab-header-tips with-gap">
              默认新增前缀
              <ElSwitch v-model="addPrefix.globalEnabled" :active-value="1" :inactive-value="0" />
              <span class="muted">开启后会按分类在名称开头追加前缀（若已存在则不重复）。</span>
            </div>
            <div class="dialog-toolbar">
              <ElInput
                v-model="prefixKeyword"
                clearable
                class="toolbar-input"
                placeholder="搜索本地分类/ID"
              />
              <div class="toolbar-switch">
                <span class="mini-label">仅看已启用</span>
                <ElSwitch v-model="prefixOnlyConfigured" />
              </div>
              <ElTag type="info" effect="light" class="toolbar-count"
                >{{ prefixFenleiFiltered.length }} / {{ allLocalFenlei.length }}</ElTag
              >
            </div>
            <ElScrollbar class="dialog-scrollbar" max-height="48vh">
              <div class="table-wrap">
                <table class="map-table">
                  <thead>
                    <tr>
                      <th style="width: 220px">本地分类</th>
                      <th style="width: 120px">启用</th>
                      <th>前缀文本</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr v-for="c in prefixFenleiFiltered" :key="c.id">
                      <td>{{ c.name }}</td>
                      <td>
                        <ElSwitch
                          v-model="getAddPrefixItem(c.id).enabled"
                          :active-value="1"
                          :inactive-value="0"
                        />
                      </td>
                      <td>
                        <ElInput
                          v-model="getAddPrefixItem(c.id).text"
                          maxlength="20"
                          show-word-limit
                          placeholder="例如：【学妹】"
                          style="max-width: 360px"
                        />
                      </td>
                    </tr>
                    <tr v-if="!prefixFenleiFiltered.length">
                      <td colspan="3"><div class="empty-row">暂无匹配数据</div></td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </ElScrollbar>
          </div>
        </ElTabPane>

        <ElTabPane label="跳过规则" name="skip">
          <table class="map-table">
            <tbody>
              <tr>
                <th style="width: 160px">跳过 cid</th>
                <td
                  ><ElInput
                    v-model="skipTemp.cidListStr"
                    placeholder="如 101 105 110（空格/逗号分隔）"
                /></td>
              </tr>
              <tr>
                <th>跳过 cid 区间</th>
                <td class="range-row">
                  <ElInputNumber
                    v-model="skipTemp.cidRangeStart"
                    :controls="true"
                    style="width: 130px"
                  />
                  <span>~</span>
                  <ElInputNumber
                    v-model="skipTemp.cidRangeEnd"
                    :controls="true"
                    style="width: 130px"
                  />
                </td>
              </tr>
              <tr>
                <th>跳过本地分类</th>
                <td>
                  <ElSelect
                    v-model="skipTemp.fenleiList"
                    multiple
                    clearable
                    filterable
                    style="width: 100%"
                    placeholder="选择分类"
                  >
                    <ElOption
                      v-for="f in allLocalFenlei"
                      :key="f.id"
                      :label="f.name"
                      :value="String(f.id)"
                    />
                  </ElSelect>
                </td>
              </tr>
            </tbody>
          </table>
        </ElTabPane>

        <ElTabPane label="分类价格" name="price">
          <div class="tab-pane-wrap">
            <div class="tab-header-tips"
              >未设置分类默认使用该货源“价格倍数”。当前默认倍数：{{ currentDialogMainRate }}</div
            >
            <div class="dialog-toolbar">
              <ElInput
                v-model="priceKeyword"
                clearable
                class="toolbar-input"
                placeholder="搜索分类名称/ID"
              />
              <div class="toolbar-switch">
                <span class="mini-label">仅看已改价</span>
                <ElSwitch v-model="priceOnlyChanged" />
              </div>
              <ElTag type="info" effect="light" class="toolbar-count"
                >{{ priceRowsFiltered.length }} / {{ priceRows.length }}</ElTag
              >
            </div>
            <ElScrollbar class="dialog-scrollbar" max-height="52vh">
              <div class="table-wrap">
                <table class="map-table">
                  <thead>
                    <tr><th>分类名称</th><th style="width: 200px">倍数</th></tr>
                  </thead>
                  <tbody>
                    <tr v-for="r in priceRowsFiltered" :key="r.fenlei_id">
                      <td>{{ r.fenlei_name }}</td>
                      <td
                        ><ElInputNumber
                          v-model="r.rate"
                          :step="0.01"
                          :controls="true"
                          style="width: 160px"
                      /></td>
                    </tr>
                    <tr v-if="!priceRowsFiltered.length">
                      <td colspan="2"><div class="empty-row">暂无匹配数据</div></td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </ElScrollbar>
          </div>
        </ElTabPane>
      </ElTabs>
      <template #footer>
        <ElButton @click="unifiedDialogVisible = false">取消</ElButton>
        <ElButton type="primary" @click="saveUnifiedDialog">保存</ElButton>
      </template>
    </ElDialog>

    <ElDialog
      v-model="priceDialogVisible"
      :title="priceDlgName + ' - 价格配置'"
      :width="getSmallDialogWidth()"
      append-to-body
      destroy-on-close
    >
      <ElForm label-position="left" label-width="100px">
        <ElFormItem label="价格倍数">
          <ElInputNumber
            v-model="priceDlgRate"
            :step="0.01"
            :controls="true"
            style="width: 180px"
          />
        </ElFormItem>
        <ElFormItem label="价格加额">
          <ElInputNumber v-model="priceDlgAdd" :step="0.01" :controls="true" style="width: 180px" />
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElButton @click="priceDialogVisible = false">取消</ElButton>
        <ElButton type="primary" @click="savePriceDialog">保存</ElButton>
      </template>
    </ElDialog>

    <ElDialog
      v-model="viewCatsDialog"
      :title="viewCatsName + ' 分类查看'"
      :width="getSmallDialogWidth()"
      append-to-body
      destroy-on-close
    >
      <div class="dual-col">
        <div class="dual-box">
          <div class="dual-title">跳过分类</div>
          <div v-if="viewCatsSkip.length">
            <div v-for="fid in viewCatsSkip" :key="fid" class="line-item"
              >[{{ fid }}] {{ getLocalFenleiName(fid) }}</div
            >
          </div>
          <div v-else class="muted">暂无</div>
        </div>
        <div class="dual-box">
          <div class="dual-title">本站所有分类</div>
          <div class="line-item" v-for="f in allLocalFenlei" :key="f.id">{{ f.name }}</div>
        </div>
      </div>
      <template #footer>
        <ElButton type="primary" @click="viewCatsDialog = false">我知道了</ElButton>
      </template>
    </ElDialog>

    <ElDialog
      v-model="showdocBindDialog"
      title="绑定 ShowDoc 推送"
      :width="getSmallDialogWidth()"
      append-to-body
      destroy-on-close
    >
      <div class="showdoc-dialog-body">
        <div class="qr-wrap">
          <template v-if="showdocQrUrl">
            <img :src="showdocQrUrl" alt="二维码" class="qr-img" />
          </template>
          <template v-else>
            <span v-if="showdocLoading">二维码加载中...</span>
            <span v-else>暂无二维码</span>
          </template>
        </div>
        <div class="muted">请使用微信扫码授权，成功后会自动写入推送地址。</div>
        <ElButton size="small" type="primary" plain @click="fetchShowdocQrcode"
          >重新获取二维码</ElButton
        >
      </div>
      <template #footer>
        <ElButton @click="showdocBindDialog = false">关闭</ElButton>
      </template>
    </ElDialog>

    <ElDialog v-model="logDialog" :title="logDialogTitle" width="420px" append-to-body>
      <div class="json-viewer" v-html="syntaxHighlight(logDialogContent)"></div>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { storeToRefs } from 'pinia'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { onBeforeRouteLeave } from 'vue-router'
  import type { ColumnOption } from '@/types/component'
  import {
    fetchHyjkAllFenlei,
    fetchHyjkClearConfig,
    fetchHyjkConfig,
    fetchHyjkHuoyuanWithFenlei,
    fetchHyjkLogs,
    fetchHyjkPrefixImpactPreview,
    fetchHyjkPrefixExecute,
    fetchHyjkSaveBaseConfig,
    fetchHyjkSaveConfig,
    fetchHyjkSaveRulesConfig,
    fetchHyjkSaveSourcesConfig,
    fetchHyjkShowdocQrcode,
    fetchHyjkShowdocScanStatus,
    fetchHyjkShowdocTest,
    type HyjkFenleiItem,
    type HyjkHuoyuanItem,
    type HyjkLogItem
  } from '@/api/xtgl/sppz/hyjkapi'
  import { useTableStore } from '@/store/modules/table'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'Hyjk' })

  interface SkipRule {
    cidList: number[]
    cidRange: number[]
    fenleiList: number[]
  }

  interface PrefixRule {
    from: string
    to: string
  }

  interface MapRow {
    fenlei_id: string
    fenlei_name: string
    hidList: string[]
    upstreamArr: Record<string, string[]>
    upstreamDraft: Record<string, string>
    _hidOptions: Array<{ value: string; label: string }>
  }

  const loading = ref(false)
  const { tableSize } = storeToRefs(useTableStore())
  const saveLoadingTarget = ref<'' | 'all' | 'base' | 'sources' | 'rules'>('')
  const configVersion = ref('')
  const savedSnapshot = ref('')
  const savedBaseSnapshot = ref('')
  const savedSourcesSnapshot = ref('')
  const savedRulesSnapshot = ref('')

  const huoyuans = ref<HyjkHuoyuanItem[]>([])
  const allFenlei = ref<HyjkFenleiItem[]>([])

  const config = reactive({
    tskg: 0,
    sdurl: '',
    zmsjkg: 0,
    tbjgkg: 0,
    tbsmkg: 0,
    tbsjmc: 0,
    tbztkg: 0,
    qzdqjg: 0,
    klsjkg: 0,
    ltxgjg: 300,
    qzkg: 1,
    tgkg: 1,
    flyskg: 0,
    price_mode: 0,
    auto_map_min_samples: 8,
    auto_map_min_ratio: 0.6
  })

  const hyListenMap = reactive<Record<string, number>>({})
  const jgbsMap = reactive<Record<string, number>>({})
  const jgjeMap = reactive<Record<string, number>>({})
  const tggzMap = reactive<Record<string, SkipRule>>({})
  const qzgzMap = reactive<Record<string, PrefixRule[]>>({})
  const categoryPriceMap = reactive<Record<string, Record<string, number>>>({})
  const fenleiBindMap = reactive<Record<string, Record<string, string>>>({})
  const klsjHyMap = reactive<Record<string, number>>({})

  const addPrefix = reactive({
    globalEnabled: 0,
    byCategory: {} as Record<string, { enabled: number; text: string }>
  })

  const unifiedDialogVisible = ref(false)
  const unifiedDialogHid = ref('')
  const unifiedDialogName = ref('')
  const unifiedActiveTab = ref('map')
  const mapRows = ref<MapRow[]>([])
  const prefixRows = ref<PrefixRule[]>([{ from: '', to: '' }])
  const skipTemp = reactive({
    cidListStr: '',
    cidRangeStart: undefined as any,
    cidRangeEnd: undefined as any,
    fenleiList: [] as string[]
  })
  const priceRows = ref<Array<{ fenlei_id: string; fenlei_name: string; rate: number }>>([])
  const mapKeyword = ref('')
  const mapOnlyConfigured = ref(false)
  const prefixKeyword = ref('')
  const prefixOnlyConfigured = ref(false)
  const priceKeyword = ref('')
  const priceOnlyChanged = ref(false)

  const priceDialogVisible = ref(false)
  const priceDlgHid = ref('')
  const priceDlgName = ref('')
  const priceDlgRate = ref(5)
  const priceDlgAdd = ref(0)

  const viewCatsDialog = ref(false)
  const viewCatsName = ref('')
  const viewCatsSkip = ref<string[]>([])

  const showdocBindDialog = ref(false)
  const showdocQrUrl = ref('')
  const showdocQrScene = ref('')
  const showdocLoading = ref(false)
  const showdocTestLoading = ref(false)
  const prefixExecLoading = ref(false)

  const logs = ref<HyjkLogItem[]>([])
  const logLoading = ref(false)
  const logPage = ref(1)
  const logPageSize = ref(10)
  const logTotal = ref(0)
  const searchField = ref('')
  const searchKeyword = ref('')
  const sourceKeyword = ref('')
  const sourceListenFilter = ref<'all' | 'on' | 'off'>('all')
  const searchFieldOptions = [
    { label: '全部', value: '' },
    { label: '货源名称', value: 'huoyuan_name' },
    { label: '分类名称', value: 'fenlei_name' },
    { label: '商品名称', value: 'platform_name' },
    { label: '动作', value: 'action' },
    { label: '变更前内容', value: 'data_before' },
    { label: '变更后内容', value: 'data_after' }
  ]

  const logTableColumns = ref<ColumnOption<HyjkLogItem>[]>([
    { prop: 'id', label: 'ID', width: 70, align: 'center' },
    { prop: 'product_id', label: '商品ID', width: 90, align: 'center' },
    { prop: 'huoyuan_name', label: '货源名称', minWidth: 120, align: 'center' },
    { prop: 'fenlei_name', label: '分类名称', minWidth: 120, align: 'center' },
    { prop: 'platform_name', label: '商品名称', minWidth: 140, align: 'center' },
    { prop: 'action', label: '动作', width: 90, align: 'center' },
    { prop: 'data_before', label: '变更前', minWidth: 260, align: 'left', useSlot: true },
    { prop: 'data_after', label: '变更后', minWidth: 260, align: 'left', useSlot: true },
    { prop: 'op_time', label: '时间', minWidth: 160, align: 'center' },
    { prop: 'remark', label: '备注', width: 88, align: 'center', useSlot: true },
    { prop: 'push_status', label: '推送状态', width: 90, align: 'center', useSlot: true },
    { prop: 'operator', label: '操作人', minWidth: 100, align: 'center' }
  ])
  const logPagination = computed(() => ({
    current: logPage.value,
    size: logPageSize.value,
    total: logTotal.value
  }))

  const logDialog = ref(false)
  const logDialogTitle = ref('')
  const logDialogContent = ref('')

  const allLocalFenlei = computed(() => {
    if (allFenlei.value.length) {
      return allFenlei.value.map((f) => ({ id: String(f.id), name: String(f.name || f.id) }))
    }
    const map = new Map<string, { id: string; name: string }>()
    huoyuans.value.forEach((h) => {
      ;(h.fenlei_list || []).forEach((f) => {
        const id = String(f.fenlei_id)
        if (!map.has(id)) {
          map.set(id, { id, name: String(f.fenlei_name || id) })
        }
      })
    })
    return Array.from(map.values())
  })

  const allFenleiNameMap = computed(() => {
    const m: Record<string, string> = {}
    allLocalFenlei.value.forEach((f) => {
      m[String(f.id)] = f.name
    })
    return m
  })

  const filteredHuoyuans = computed(() => {
    const keyword = sourceKeyword.value.trim().toLowerCase()
    const listen = sourceListenFilter.value
    return huoyuans.value.filter((item) => {
      const hid = hidKey(item.hid)
      const hitKeyword =
        !keyword ||
        String(item.name || '')
          .toLowerCase()
          .includes(keyword) ||
        hid.toLowerCase().includes(keyword)
      if (!hitKeyword) return false
      if (listen === 'all') return true
      const isListening = Number(hyListenMap[hid] || 0) === 1
      return listen === 'on' ? isListening : !isListening
    })
  })

  const hidKey = (hid: number | string) => String(hid)

  const getLocalFenleiName = (fid: string) => allFenleiNameMap.value[String(fid)] || String(fid)
  const isSaving = (target: 'all' | 'base' | 'sources' | 'rules') =>
    saveLoadingTarget.value === target

  const getAddPrefixItem = (fid: string) => {
    const id = String(fid)
    if (!addPrefix.byCategory[id]) {
      addPrefix.byCategory[id] = { enabled: 0, text: '' }
    }
    return addPrefix.byCategory[id]
  }

  const getAddPrefixPreviewItem = (fid: string) =>
    addPrefix.byCategory[String(fid)] || { enabled: 0, text: '' }

  const currentDialogMainRate = computed(() => Number(jgbsMap[unifiedDialogHid.value] || 1))

  const mapRowsFiltered = computed(() => {
    const keyword = mapKeyword.value.trim().toLowerCase()
    return mapRows.value.filter((row) => {
      const hitKeyword =
        !keyword ||
        String(row.fenlei_name || '')
          .toLowerCase()
          .includes(keyword) ||
        String(row.fenlei_id || '')
          .toLowerCase()
          .includes(keyword)
      if (!hitKeyword) return false
      if (!mapOnlyConfigured.value) return true
      return (row.hidList || []).length > 0
    })
  })

  const prefixFenleiFiltered = computed(() => {
    const keyword = prefixKeyword.value.trim().toLowerCase()
    return allLocalFenlei.value.filter((item) => {
      const hitKeyword =
        !keyword ||
        String(item.name || '')
          .toLowerCase()
          .includes(keyword) ||
        String(item.id || '')
          .toLowerCase()
          .includes(keyword)
      if (!hitKeyword) return false
      if (!prefixOnlyConfigured.value) return true
      const cfg = getAddPrefixPreviewItem(String(item.id))
      return Number(cfg.enabled || 0) === 1 || String(cfg.text || '').trim().length > 0
    })
  })

  const priceRowsFiltered = computed(() => {
    const keyword = priceKeyword.value.trim().toLowerCase()
    const mainRate = currentDialogMainRate.value
    return priceRows.value.filter((row) => {
      const hitKeyword =
        !keyword ||
        String(row.fenlei_name || '')
          .toLowerCase()
          .includes(keyword) ||
        String(row.fenlei_id || '')
          .toLowerCase()
          .includes(keyword)
      if (!hitKeyword) return false
      if (!priceOnlyChanged.value) return true
      return Number(row.rate) !== Number(mainRate)
    })
  })

  const getDialogWidth = () => {
    const w = window.innerWidth
    if (w < 430) return '96vw'
    if (w < 800) return '92vw'
    if (w < 1200) return '900px'
    return '1000px'
  }

  const getSmallDialogWidth = () => {
    const w = window.innerWidth
    if (w < 430) return '96vw'
    if (w < 800) return '92vw'
    return '560px'
  }

  const resetRecord = (obj: Record<string, any>) => {
    Object.keys(obj).forEach((k) => delete obj[k])
  }

  const parseObj = (input: any): Record<string, any> => {
    if (!input) return {}
    if (typeof input === 'object' && !Array.isArray(input)) return input
    if (typeof input === 'string') {
      try {
        const x = JSON.parse(input)
        return x && typeof x === 'object' && !Array.isArray(x) ? x : {}
      } catch {
        return {}
      }
    }
    return {}
  }

  const parseList = (input: any): any[] => {
    if (!input) return []
    if (Array.isArray(input)) return input
    if (typeof input === 'string') {
      try {
        const x = JSON.parse(input)
        return Array.isArray(x) ? x : []
      } catch {
        return []
      }
    }
    return []
  }

  const splitMulti = (raw: string) =>
    String(raw || '')
      .split(/[\s,;，；、\n\r]+/)
      .map((s) => s.trim())
      .filter(Boolean)

  const pushUnique = (arr: string[], vals: string[]) => {
    vals.forEach((v) => {
      if (!arr.includes(v)) arr.push(v)
    })
  }

  const uniqJoin = (arr: string[]) =>
    Array.from(new Set((arr || []).map((s) => String(s).trim()).filter(Boolean))).join(',')

  const normalizeSkipRule = (raw: any): SkipRule => {
    const obj = parseObj(raw)
    return {
      cidList: parseList(obj.cidList)
        .map((x) => Number(x))
        .filter((x) => Number.isFinite(x)),
      cidRange: parseList(obj.cidRange)
        .map((x) => Number(x))
        .filter((x) => Number.isFinite(x)),
      fenleiList: parseList(obj.fenleiList)
        .map((x) => Number(x))
        .filter((x) => Number.isFinite(x))
    }
  }

  const normalizePrefixRules = (raw: any): PrefixRule[] => {
    const list = parseList(raw)
    return list
      .map((r) => ({ from: String(r?.from || ''), to: String(r?.to || '') }))
      .filter((r) => r.from || r.to)
  }

  const resolveRequestErrorMessage = (error: unknown, fallback: string) => {
    if (!isHttpError(error)) return fallback
    if (error.code === 401) return '未登录或登录已过期，请重新登录'
    if (error.code === 403) return '当前账号没有权限，仅超级管理员可操作'
    if (error.code === 409) return error.message || '配置已被其他管理员更新，请刷新页面后重试'
    if (error.code === 404) return '接口不存在，请确认后端已更新'
    if (error.code >= 500) return error.message || fallback
    if (error.message) return error.message
    return fallback
  }

  const applyConfigData = (d: Record<string, any>) => {
    config.tskg = Number(d.tskg ?? config.tskg)
    config.sdurl = String(d.sdurl ?? config.sdurl ?? '')
    config.zmsjkg = Number(d.zmsjkg ?? config.zmsjkg)
    config.tbjgkg = Number(d.tbjgkg ?? config.tbjgkg)
    config.tbsmkg = Number(d.tbsmkg ?? config.tbsmkg)
    config.tbsjmc = Number(d.tbsjmc ?? config.tbsjmc)
    config.tbztkg = Number(d.tbztkg ?? config.tbztkg)
    config.qzdqjg = Number(d.qzdqjg ?? config.qzdqjg)
    config.klsjkg = Number(d.klsjkg ?? config.klsjkg)
    config.ltxgjg = Number(d.ltxgjg ?? config.ltxgjg)
    config.qzkg = Number(d.qzkg ?? config.qzkg)
    config.tgkg = Number(d.tgkg ?? config.tgkg)
    config.flyskg = Number(d.flyskg ?? config.flyskg)
    config.price_mode = Number(d.price_mode ?? config.price_mode)
    config.auto_map_min_samples = Number(d.auto_map_min_samples ?? config.auto_map_min_samples)
    config.auto_map_min_ratio = Number(d.auto_map_min_ratio ?? config.auto_map_min_ratio)

    const hyidSet = new Set(
      String(d.hyid || '')
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean)
    )

    const rateObj = parseObj(d.huoyuan_price_rate)
    const addObj = parseObj(d.huoyuan_price_add)
    const skipObj = parseObj(d.skip_rule)
    const replaceObj = parseObj(d.replace_rule)
    const cateRateObj = parseObj(d.huoyuan_category_price)
    const bindObj = parseObj(d.huoyuan_category_bind)
    const klsjObj = parseObj(d.huoyuan_klsj_map)

    huoyuans.value.forEach((h) => {
      const hid = hidKey(h.hid)
      if (hyidSet.size) {
        hyListenMap[hid] = hyidSet.has(hid) ? 1 : 0
      }
      if (Object.prototype.hasOwnProperty.call(rateObj, hid)) {
        jgbsMap[hid] = Number(rateObj[hid]) || 1
      }
      if (Object.prototype.hasOwnProperty.call(addObj, hid)) {
        jgjeMap[hid] = Number(addObj[hid]) || 0
      }
      if (Object.prototype.hasOwnProperty.call(skipObj, hid)) {
        tggzMap[hid] = normalizeSkipRule(skipObj[hid])
      }
      if (Object.prototype.hasOwnProperty.call(replaceObj, hid)) {
        qzgzMap[hid] = normalizePrefixRules(replaceObj[hid])
      }
      if (Object.prototype.hasOwnProperty.call(cateRateObj, hid)) {
        categoryPriceMap[hid] = parseObj(cateRateObj[hid])
      }
      if (Object.prototype.hasOwnProperty.call(bindObj, hid)) {
        fenleiBindMap[hid] = parseObj(bindObj[hid])
      }
      if (Object.prototype.hasOwnProperty.call(klsjObj, hid)) {
        klsjHyMap[hid] = Number(klsjObj[hid]) || 0
      }
    })

    let globalEnabled = Number(d.add_prefix_enabled ?? 0)
    let byCat = parseObj(d.add_prefix_by_category)
    if (!Object.keys(byCat).length && d.add_prefix_rule) {
      const old = parseObj(d.add_prefix_rule)
      globalEnabled = Number(old.enabled ?? globalEnabled)
      byCat = parseObj(old.by_category)
    }
    addPrefix.globalEnabled = globalEnabled
    addPrefix.byCategory = {}
    allLocalFenlei.value.forEach((f) => {
      const x = parseObj(byCat[String(f.id)])
      addPrefix.byCategory[String(f.id)] = {
        enabled: Number(x.enabled || 0),
        text: String(x.text || '')
      }
    })
    configVersion.value = String(d.config_version || '')
  }

  const fetchData = async () => {
    loading.value = true
    try {
      const [fenleiData, hyData, cfg] = await Promise.all([
        fetchHyjkAllFenlei(),
        fetchHyjkHuoyuanWithFenlei(),
        fetchHyjkConfig()
      ])

      const allFenleiRaw = (hyData as any)?.all_fenlei || fenleiData
      allFenlei.value = (allFenleiRaw || []).map((f: any) => ({
        id: String(f.id || f.fenlei_id),
        name: String(f.name || f.fenlei_name || f.id || f.fenlei_id)
      }))
      huoyuans.value = (hyData?.data || []) as HyjkHuoyuanItem[]

      config.klsjkg = Number(hyData?.klsjkg ?? 0)
      config.qzkg = Number(hyData?.qzkg ?? 1)
      config.tgkg = Number(hyData?.tgkg ?? 1)
      config.flyskg = Number(hyData?.flyskg ?? 0)
      config.price_mode = Number(hyData?.price_mode ?? 0)

      resetRecord(hyListenMap)
      resetRecord(jgbsMap)
      resetRecord(jgjeMap)
      resetRecord(tggzMap)
      resetRecord(qzgzMap)
      resetRecord(categoryPriceMap)
      resetRecord(fenleiBindMap)
      resetRecord(klsjHyMap)

      huoyuans.value.forEach((h) => {
        const hid = hidKey(h.hid)
        hyListenMap[hid] = Number(h.huoyuan_listen || 0)
        jgbsMap[hid] = Number(h.price_rate ?? 5)
        jgjeMap[hid] = Number(h.price_add ?? 0)
        tggzMap[hid] = normalizeSkipRule(h.skip_rule)
        qzgzMap[hid] = normalizePrefixRules(h.replace_rule)
        categoryPriceMap[hid] = parseObj(h.category_price)
        fenleiBindMap[hid] = {}
        klsjHyMap[hid] = Number(h.klsj_on ?? config.klsjkg)
      })

      applyConfigData(cfg || {})
      syncSavedSnapshot()
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '配置加载失败'))
    } finally {
      loading.value = false
    }
  }

  const findHidLabel = (opts: Array<{ value: string; label: string }>, hid: string) => {
    const m = opts.find((o) => o.value === hid)
    return m ? m.label : `hid=${hid}`
  }

  const openUnifiedDialog = (row: HyjkHuoyuanItem, startTab = 'map') => {
    unifiedDialogHid.value = String(row.hid)
    unifiedDialogName.value = String(row.name || `hid=${row.hid}`)
    unifiedActiveTab.value = startTab

    const hidOptions = huoyuans.value.map((h) => ({
      value: String(h.hid),
      label: `${h.name}(hid=${h.hid})`
    }))
    const perFenlei: Record<string, { hidList: string[]; upstreamStr: Record<string, string> }> = {}

    huoyuans.value.forEach((h) => {
      const hbind = fenleiBindMap[String(h.hid)] || {}
      Object.keys(hbind).forEach((fid) => {
        if (!perFenlei[fid]) {
          perFenlei[fid] = { hidList: [], upstreamStr: {} }
        }
        perFenlei[fid].hidList.push(String(h.hid))
        perFenlei[fid].upstreamStr[String(h.hid)] = hbind[fid]
      })
    })

    mapRows.value = allLocalFenlei.value.map((f) => {
      const exist = perFenlei[String(f.id)] || { hidList: [], upstreamStr: {} }
      const upstreamArr: Record<string, string[]> = {}
      const upstreamDraft: Record<string, string> = {}
      exist.hidList.forEach((hid) => {
        upstreamArr[hid] = splitMulti(exist.upstreamStr[hid] || '')
        upstreamDraft[hid] = ''
      })
      return {
        fenlei_id: String(f.id),
        fenlei_name: f.name,
        hidList: [...exist.hidList],
        upstreamArr,
        upstreamDraft,
        _hidOptions: hidOptions
      }
    })

    const hid = String(row.hid)
    prefixRows.value = qzgzMap[hid]?.length
      ? qzgzMap[hid].map((x) => ({ from: x.from, to: x.to }))
      : [{ from: '', to: '' }]

    const skip = tggzMap[hid] || { cidList: [], cidRange: [], fenleiList: [] }
    skipTemp.cidListStr = (skip.cidList || []).join(',')
    skipTemp.cidRangeStart = skip.cidRange?.[0]
    skipTemp.cidRangeEnd = skip.cidRange?.[1]
    skipTemp.fenleiList = (skip.fenleiList || []).map((x) => String(x))

    const cmap = categoryPriceMap[hid] || {}
    const main = jgbsMap[hid] || 1
    priceRows.value = allLocalFenlei.value.map((f) => ({
      fenlei_id: String(f.id),
      fenlei_name: f.name,
      rate: Object.prototype.hasOwnProperty.call(cmap, String(f.id))
        ? Number(cmap[String(f.id)])
        : Number(main)
    }))

    mapKeyword.value = ''
    mapOnlyConfigured.value = false
    prefixKeyword.value = ''
    prefixOnlyConfigured.value = false
    priceKeyword.value = ''
    priceOnlyChanged.value = false

    unifiedDialogVisible.value = true
  }

  const onMapRowHidsChange = (row: MapRow) => {
    Object.keys(row.upstreamArr).forEach((hid) => {
      if (!row.hidList.includes(hid)) {
        delete row.upstreamArr[hid]
        delete row.upstreamDraft[hid]
      }
    })
    row.hidList.forEach((hid) => {
      if (!row.upstreamArr[hid]) row.upstreamArr[hid] = []
      if (!row.upstreamDraft[hid]) row.upstreamDraft[hid] = ''
    })
  }

  const addIdsFromDraft = (row: MapRow, hid: string) => {
    const vals = splitMulti(row.upstreamDraft[hid] || '')
    if (vals.length) pushUnique(row.upstreamArr[hid], vals)
    row.upstreamDraft[hid] = ''
  }

  const onDraftTyping = (row: MapRow, hid: string) => {
    if (/[\s,;，；、\n\r]$/.test(row.upstreamDraft[hid] || '')) addIdsFromDraft(row, hid)
  }

  const removeOneId = (row: MapRow, hid: string, idx: number) => row.upstreamArr[hid].splice(idx, 1)

  const clearIds = (row: MapRow, hid: string) => {
    row.upstreamArr[hid] = []
    row.upstreamDraft[hid] = ''
  }

  const saveUnifiedDialog = () => {
    const allHids = huoyuans.value.map((h) => String(h.hid))
    const newBind: Record<string, Record<string, string>> = {}
    allHids.forEach((hid) => {
      newBind[hid] = {}
    })

    mapRows.value.forEach((r) => {
      r.hidList.forEach((hid) => {
        const ids = uniqJoin(r.upstreamArr[hid] || [])
        if (ids) {
          if (!newBind[hid]) newBind[hid] = {}
          newBind[hid][r.fenlei_id] = ids
        }
      })
    })

    resetRecord(fenleiBindMap)
    Object.keys(newBind).forEach((hid) => {
      fenleiBindMap[hid] = newBind[hid]
    })

    const hid = unifiedDialogHid.value
    qzgzMap[hid] = prefixRows.value.filter((r) => r.from || r.to)

    const list = splitMulti(skipTemp.cidListStr)
      .map((x) => Number(x))
      .filter((x) => Number.isFinite(x))
    const start = Number(skipTemp.cidRangeStart)
    const end = Number(skipTemp.cidRangeEnd)
    const fenlei = (skipTemp.fenleiList || [])
      .map((x) => Number(x))
      .filter((x) => Number.isFinite(x))

    tggzMap[hid] = {
      cidList: list,
      cidRange: Number.isFinite(start) && Number.isFinite(end) && start <= end ? [start, end] : [],
      fenleiList: fenlei
    }

    const main = Number(jgbsMap[hid] || 1)
    const obj: Record<string, number> = {}
    priceRows.value.forEach((r) => {
      if (Number(r.rate) !== main) obj[r.fenlei_id] = Number(r.rate || 1)
    })
    categoryPriceMap[hid] = obj

    unifiedDialogVisible.value = false
  }

  const openViewCatsDialog = (row: HyjkHuoyuanItem) => {
    const hid = String(row.hid)
    viewCatsName.value = String(row.name || `hid=${hid}`)
    viewCatsSkip.value = (tggzMap[hid]?.fenleiList || []).map((x) => String(x))
    viewCatsDialog.value = true
  }

  const openPriceDialog = (row: HyjkHuoyuanItem) => {
    const hid = String(row.hid)
    priceDlgHid.value = hid
    priceDlgName.value = String(row.name || `hid=${hid}`)
    priceDlgRate.value = Number(jgbsMap[hid] || 5)
    priceDlgAdd.value = Number(jgjeMap[hid] || 0)
    priceDialogVisible.value = true
  }

  const savePriceDialog = () => {
    const hid = priceDlgHid.value
    jgbsMap[hid] = Number(priceDlgRate.value || 0)
    jgjeMap[hid] = Number(priceDlgAdd.value || 0)
    priceDialogVisible.value = false
    ElMessage.success('价格配置已更新（点击“保存货源配置”或“保存全部配置”后生效）')
  }

  const resetSourceFilter = () => {
    sourceKeyword.value = ''
    sourceListenFilter.value = 'all'
  }

  const stableStringify = (input: unknown): string => {
    if (input === null || input === undefined) return String(input)
    if (Array.isArray(input)) {
      return `[${input.map((item) => stableStringify(item)).join(',')}]`
    }
    if (typeof input === 'object') {
      const obj = input as Record<string, unknown>
      const keys = Object.keys(obj).sort()
      return `{${keys.map((key) => `${JSON.stringify(key)}:${stableStringify(obj[key])}`).join(',')}}`
    }
    return JSON.stringify(input)
  }

  const snapshotPayload = (payload: Record<string, any>) => {
    const cloned = { ...payload }
    delete cloned.config_version
    return stableStringify(cloned)
  }

  const buildSaveJSON = () => {
    const enabled = huoyuans.value
      .filter((h) => Number(hyListenMap[hidKey(h.hid)]) === 1)
      .map((h) => String(h.hid))

    const priceRate: Record<string, number> = {}
    const priceAdd: Record<string, number> = {}
    const skipRule: Record<string, SkipRule> = {}
    const replaceRule: Record<string, PrefixRule[]> = {}
    const categoryRate: Record<string, Record<string, number>> = {}
    const categoryBind: Record<string, Record<string, string>> = {}
    const listen: Record<string, number> = {}

    enabled.forEach((hid) => {
      priceRate[hid] = Number(jgbsMap[hid] || 1)
      priceAdd[hid] = Number(jgjeMap[hid] || 0)
      skipRule[hid] = tggzMap[hid] || { cidList: [], cidRange: [], fenleiList: [] }
      replaceRule[hid] = (qzgzMap[hid] || []).filter((r) => r.from || r.to)
      categoryRate[hid] = categoryPriceMap[hid] || {}
      categoryBind[hid] = fenleiBindMap[hid] || {}
    })

    huoyuans.value.forEach((h) => {
      listen[String(h.hid)] = Number(hyListenMap[String(h.hid)] || 0)
    })

    const byCat: Record<string, { enabled: number; text: string }> = {}
    Object.keys(addPrefix.byCategory || {}).forEach((fid) => {
      const item = addPrefix.byCategory[fid] || { enabled: 0, text: '' }
      const enabled = Number(item.enabled || 0)
      const text = String(item.text || '').trim()
      if (enabled || text) byCat[fid] = { enabled, text }
    })

    const klsjMap: Record<string, number> = {}
    huoyuans.value.forEach((h) => {
      const hid = String(h.hid)
      klsjMap[hid] = Number(klsjHyMap[hid] || 0)
    })

    return {
      hyid: enabled.join(','),
      huoyuan_price_rate: JSON.stringify(priceRate),
      huoyuan_category_price: JSON.stringify(categoryRate),
      huoyuan_category_bind: JSON.stringify(categoryBind),
      huoyuan_price_add: JSON.stringify(priceAdd),
      huoyuan_category_add: JSON.stringify({}),
      skip_rule: JSON.stringify(skipRule),
      replace_rule: JSON.stringify(replaceRule),
      add_prefix_enabled: Number(addPrefix.globalEnabled || 0),
      add_prefix_by_category: JSON.stringify(byCat),
      auto_map_min_samples: Number(config.auto_map_min_samples || 0),
      auto_map_min_ratio: Number(config.auto_map_min_ratio || 0),
      huoyuan_klsj_map: JSON.stringify(klsjMap),
      huoyuan_listen: JSON.stringify(listen),
      tskg: config.tskg,
      sdurl: config.sdurl,
      zmsjkg: config.zmsjkg,
      tbjgkg: config.tbjgkg,
      tbsmkg: config.tbsmkg,
      tbsjmc: config.tbsjmc,
      tbztkg: config.tbztkg,
      qzdqjg: config.qzdqjg,
      klsjkg: config.klsjkg,
      ltxgjg: config.ltxgjg,
      qzkg: config.qzkg,
      tgkg: config.tgkg,
      flyskg: config.flyskg,
      price_mode: config.price_mode,
      config_version: configVersion.value || ''
    }
  }

  const pickPayload = (source: Record<string, any>, keys: string[]) => {
    const out: Record<string, any> = {}
    keys.forEach((key) => {
      out[key] = source[key]
    })
    return out
  }

  const buildBaseSaveJSON = () => {
    const all = buildSaveJSON()
    return pickPayload(all, [
      'tskg',
      'sdurl',
      'zmsjkg',
      'tbjgkg',
      'tbsmkg',
      'tbsjmc',
      'tbztkg',
      'qzdqjg',
      'klsjkg',
      'ltxgjg',
      'qzkg',
      'tgkg',
      'flyskg',
      'price_mode',
      'auto_map_min_samples',
      'auto_map_min_ratio',
      'config_version'
    ])
  }

  const buildSourcesSaveJSON = () => {
    const all = buildSaveJSON()
    return pickPayload(all, [
      'hyid',
      'huoyuan_price_rate',
      'huoyuan_category_price',
      'huoyuan_price_add',
      'huoyuan_category_add',
      'huoyuan_klsj_map',
      'huoyuan_listen',
      'config_version'
    ])
  }

  const buildRulesSaveJSON = () => {
    const all = buildSaveJSON()
    return pickPayload(all, [
      'skip_rule',
      'replace_rule',
      'huoyuan_category_bind',
      'add_prefix_enabled',
      'add_prefix_by_category',
      'config_version'
    ])
  }

  const baseSectionDirty = computed(
    () => snapshotPayload(buildBaseSaveJSON()) !== savedBaseSnapshot.value
  )
  const sourcesSectionDirty = computed(
    () => snapshotPayload(buildSourcesSaveJSON()) !== savedSourcesSnapshot.value
  )
  const rulesSectionDirty = computed(
    () => snapshotPayload(buildRulesSaveJSON()) !== savedRulesSnapshot.value
  )
  const hasUnsavedChanges = computed(() => snapshotPayload(buildSaveJSON()) !== savedSnapshot.value)
  const sourceStats = computed(() => ({
    total: huoyuans.value.length,
    listening: huoyuans.value.filter((item) => Number(hyListenMap[hidKey(item.hid)] || 0) === 1)
      .length,
    pendingSections: [
      baseSectionDirty.value,
      sourcesSectionDirty.value,
      rulesSectionDirty.value
    ].filter(Boolean).length,
    lastLogTime: logs.value[0]?.op_time || '-'
  }))

  const syncSavedSnapshot = () => {
    savedSnapshot.value = snapshotPayload(buildSaveJSON())
    savedBaseSnapshot.value = snapshotPayload(buildBaseSaveJSON())
    savedSourcesSnapshot.value = snapshotPayload(buildSourcesSaveJSON())
    savedRulesSnapshot.value = snapshotPayload(buildRulesSaveJSON())
  }

  const saveBySection = async (
    target: 'all' | 'base' | 'sources' | 'rules',
    saver: (payload: Record<string, any>) => Promise<any>,
    payload: Record<string, any>,
    successMessage: string
  ) => {
    try {
      saveLoadingTarget.value = target
      await saver(payload)
      ElMessage.success(successMessage)
      await fetchData()
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '保存失败'))
    } finally {
      saveLoadingTarget.value = ''
    }
  }

  const saveBaseConf = async () => {
    await saveBySection('base', fetchHyjkSaveBaseConfig, buildBaseSaveJSON(), '全局参数保存成功')
  }

  const saveSourcesConf = async () => {
    await saveBySection(
      'sources',
      fetchHyjkSaveSourcesConfig,
      buildSourcesSaveJSON(),
      '货源配置保存成功'
    )
  }

  const saveRulesConf = async () => {
    await saveBySection('rules', fetchHyjkSaveRulesConfig, buildRulesSaveJSON(), '规则配置保存成功')
  }

  const saveConf = async () => {
    await saveBySection('all', fetchHyjkSaveConfig, buildSaveJSON(), '配置保存成功')
  }

  const onClearAllConfig = async () => {
    try {
      await ElMessageBox.confirm('确认清空所有配置吗？', '提示', {
        type: 'warning',
        confirmButtonText: '确认',
        cancelButtonText: '取消'
      })
      await fetchHyjkClearConfig()
      ElMessage.success('已清空所有配置')
      await fetchData()
    } catch (error: unknown) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(resolveRequestErrorMessage(error, '清空失败'))
    }
  }

  const refreshSourceData = async () => {
    await fetchData()
  }

  const fetchLogs = async () => {
    logLoading.value = true
    try {
      const res = await fetchHyjkLogs({
        page: logPage.value,
        page_size: logPageSize.value,
        field: searchField.value || undefined,
        kw: searchKeyword.value || undefined
      })
      logs.value = res.data || []
      logTotal.value = Number(res.total || 0)
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '日志加载失败'))
    } finally {
      logLoading.value = false
    }
  }

  const refreshLogs = async () => {
    await fetchLogs()
  }

  const onLogSearch = async () => {
    logPage.value = 1
    await fetchLogs()
  }

  const resetLogSearch = () => {
    searchField.value = ''
    searchKeyword.value = ''
    void onLogSearch()
  }

  const onLogPageChange = async (page: number) => {
    logPage.value = page
    await fetchLogs()
  }

  const onLogPageSizeChange = async (size: number) => {
    logPageSize.value = size
    logPage.value = 1
    await fetchLogs()
  }

  const normalizeLogLineBreaks = (text: string) =>
    text
      .replace(/\r\n|\r/g, '\n')
      .replace(/<br\s*\/?>/gi, '\n')
      .replace(/&lt;br\s*\/?&gt;/gi, '\n')
      .replace(/\\r\\n|\\n|\\r/g, '\n')
      .replace(/&#10;|&#13;/gi, '\n')
      .replace(/\/n/g, '\n')

  const formatLogCellHTML = (val: any) => {
    if (val == null) return ''
    const raw = normalizeLogLineBreaks(String(val))
    let esc = raw.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
    esc = esc.replace(/\r?\n/g, '<br />')
    return esc
  }

  const syntaxHighlight = (json: any) => {
    if (!json) return ''
    let text = typeof json === 'string' ? json : JSON.stringify(json, null, 2)
    text = text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
    return text.replace(
      /("(\\u[\da-fA-F]{4}|\\[^u]|[^\\"])*"(?:\s*:)?|\b(true|false|null)\b|-?\d+(?:\.\d*)?(?:[eE][+-]?\d+)?)/g,
      (match) => {
        let cls = 'number'
        if (/^"/.test(match)) cls = /:$/.test(match) ? 'key' : 'string'
        else if (/true|false/.test(match)) cls = 'boolean'
        else if (/null/.test(match)) cls = 'null'
        return `<span class="${cls}">${match}</span>`
      }
    )
  }

  const openLogDialog = (title: string, content: string) => {
    logDialogTitle.value = title
    logDialogContent.value = content
    logDialog.value = true
  }

  let showdocTimer: number | null = null
  let logSearchTimer: number | null = null
  let polling = false

  const stopShowdocPolling = () => {
    if (showdocTimer) {
      window.clearInterval(showdocTimer)
      showdocTimer = null
    }
  }

  const pollShowdocStatus = async () => {
    if (polling || !showdocBindDialog.value || !showdocQrScene.value) return
    polling = true
    try {
      const res = await fetchHyjkShowdocScanStatus(showdocQrScene.value)
      if (res.status === 'success' && res.url) {
        config.sdurl = res.url
        stopShowdocPolling()
        showdocBindDialog.value = false
        ElMessage.success('ShowDoc 绑定成功')
      }
    } finally {
      polling = false
    }
  }

  const fetchShowdocQrcode = async () => {
    try {
      showdocLoading.value = true
      const data = await fetchHyjkShowdocQrcode()
      showdocQrUrl.value = data.url
      showdocQrScene.value = data.qrscene
      stopShowdocPolling()
      showdocTimer = window.setInterval(pollShowdocStatus, 3000)
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '获取二维码失败'))
    } finally {
      showdocLoading.value = false
    }
  }

  const openShowdocBindDialog = async () => {
    showdocBindDialog.value = true
    await fetchShowdocQrcode()
  }

  const testShowdocUrl = async () => {
    try {
      showdocTestLoading.value = true
      const res = await fetchHyjkShowdocTest(config.sdurl)
      if (res.success) ElMessage.success(res.msg || '推送成功')
      else ElMessage.error(res.msg || '推送失败')
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '推送失败'))
    } finally {
      showdocTestLoading.value = false
    }
  }

  const executePrefixReplace = async () => {
    try {
      prefixExecLoading.value = true
      const impact = await fetchHyjkPrefixImpactPreview()
      const count = Number(impact.all || 0)
      if (count <= 0) {
        ElMessage.info('未检测到可替换商品，无需执行')
        return
      }
      await ElMessageBox.confirm(`预计影响 ${count} 个商品，确认执行前缀替换吗？`, '执行确认', {
        type: 'warning',
        confirmButtonText: '确认执行',
        cancelButtonText: '取消'
      })
      const res = await fetchHyjkPrefixExecute()
      ElMessage.success(res.msg || '执行成功')
      await fetchLogs()
    } catch (error: unknown) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(resolveRequestErrorMessage(error, '执行失败'))
    } finally {
      prefixExecLoading.value = false
    }
  }

  const handleBeforeUnload = (event: BeforeUnloadEvent) => {
    if (!hasUnsavedChanges.value) return
    event.preventDefault()
    event.returnValue = ''
  }

  onBeforeRouteLeave(async () => {
    if (!hasUnsavedChanges.value) return true
    try {
      await ElMessageBox.confirm('当前有未保存变更，确认离开当前页面吗？', '未保存提醒', {
        type: 'warning',
        confirmButtonText: '仍然离开',
        cancelButtonText: '留在当前页'
      })
      return true
    } catch {
      return false
    }
  })

  onMounted(async () => {
    window.addEventListener('beforeunload', handleBeforeUnload)
    await Promise.all([fetchData(), fetchLogs()])
  })

  onUnmounted(() => {
    window.removeEventListener('beforeunload', handleBeforeUnload)
    stopShowdocPolling()
    if (logSearchTimer) {
      window.clearTimeout(logSearchTimer)
      logSearchTimer = null
    }
  })

  watch(showdocBindDialog, (v) => {
    if (!v) stopShowdocPolling()
  })

  watch([searchField, searchKeyword], () => {
    if (logSearchTimer) {
      window.clearTimeout(logSearchTimer)
    }
    logSearchTimer = window.setTimeout(() => {
      void onLogSearch()
    }, 360)
  })
</script>

<style scoped lang="scss">
  .hyjk-page {
    padding-bottom: 8px;
  }

  .summary-row {
    margin-bottom: 12px;
  }

  .summary-card {
    min-height: 92px;
    border: 1px solid var(--el-border-color-lighter);

    :deep(.el-card__body) {
      display: flex;
      flex-direction: column;
      justify-content: center;
      gap: 6px;
      padding: 14px 16px;
    }
  }

  .summary-label {
    color: var(--el-text-color-secondary);
    font-size: 12px;
    line-height: 1.3;
  }

  .summary-value {
    color: var(--el-text-color-primary);
    font-size: 28px;
    line-height: 1;
    font-weight: 700;
    font-variant-numeric: tabular-nums;
  }

  .summary-sub {
    color: var(--el-text-color-primary);
    font-size: 14px;
    font-weight: 600;
    line-height: 1.4;
    word-break: break-all;
  }

  .text-primary {
    color: var(--el-color-primary);
  }

  .text-warning {
    color: var(--el-color-warning);
  }

  .dirty-alert {
    margin-bottom: 12px;
  }

  .content-card,
  .table-card {
    margin-bottom: 12px;

    :deep(.el-card__body) {
      padding-top: 12px;
    }

    :deep(.el-input-number) {
      width: 100%;
    }
  }

  .section-title {
    margin-bottom: 10px;
    font-size: 15px;
    font-weight: 600;
  }

  .switch-grid {
    margin-bottom: 10px;
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(230px, 1fr));
    gap: 10px;
  }

  .switch-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    min-height: 44px;
    padding: 10px 12px;
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 8px;
    background: var(--el-fill-color-extra-light);
  }

  .number-row {
    margin-top: 4px;
  }

  .showdoc-row {
    margin-top: 6px;
    display: grid;
    grid-template-columns: 120px minmax(260px, 1fr) auto;
    gap: 12px;
    align-items: center;
  }

  .showdoc-input {
    width: 100%;
  }

  .showdoc-actions {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    gap: 10px;
    flex-wrap: wrap;
  }

  .showdoc-btn {
    min-width: 108px;
  }

  .showdoc-label {
    color: var(--el-text-color-regular);
    font-size: 12px;
    white-space: nowrap;
  }

  .inline-actions {
    margin-top: 10px;
  }

  .table-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
  }

  .table-card :deep(#art-table-header) {
    margin-bottom: 10px;
  }

  .source-toolbar {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 0;
    flex-wrap: wrap;
  }

  .source-input {
    width: 260px;
  }

  .source-select {
    width: 140px;
  }

  .config-actions {
    margin-top: 12px;
    display: flex;
    justify-content: flex-end;
    gap: 10px;
    flex-wrap: wrap;
  }

  .config-actions :deep(.el-space) {
    justify-content: flex-end;
  }

  .table-title {
    margin: 0;
    font-size: 18px;
    font-weight: 600;
  }

  .mono {
    font-variant-numeric: tabular-nums;
    font-family: Consolas, Menlo, Monaco, monospace;
  }

  .log-toolbar {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 0;
    flex-wrap: wrap;
  }

  .w-160 {
    width: 160px;
  }

  .w-260 {
    width: 260px;
  }

  .rule-dialog {
    :deep(.el-dialog) {
      max-height: 88vh;
    }

    :deep(.el-dialog__body) {
      max-height: calc(88vh - 120px);
      overflow: hidden;
    }
  }

  .dialog-tabs {
    :deep(.el-tabs__content) {
      overflow: hidden;
    }
  }

  .tab-pane-wrap {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .dialog-toolbar {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-wrap: wrap;
  }

  .toolbar-input {
    width: 280px;
    max-width: 100%;
  }

  .toolbar-switch {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .toolbar-count {
    margin-left: auto;
  }

  .dialog-scrollbar {
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 8px;
    padding: 4px 8px;
    background: var(--el-bg-color-overlay);
  }

  .table-wrap {
    min-width: 860px;
  }

  .map-table {
    width: 100%;
    border-collapse: collapse;
  }

  .map-table th,
  .map-table td {
    border-bottom: 1px solid var(--el-border-color-lighter);
    padding: 8px 10px;
    text-align: left;
    vertical-align: top;
  }

  .map-table th {
    background: var(--el-fill-color-extra-light);
    font-weight: 600;
  }

  .tab-header-tips {
    margin: 4px 0 10px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
    display: flex;
    align-items: center;
    gap: 8px;
    flex-wrap: wrap;
  }

  .with-gap {
    margin-top: 12px;
  }

  .empty-row {
    padding: 26px 0;
    text-align: center;
    color: var(--el-text-color-secondary);
    font-size: 13px;
  }

  .hid-wrap {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .inline-hid {
    display: flex;
    flex-direction: column;
    gap: 6px;
    background: var(--el-fill-color-extra-light);
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 8px;
    padding: 8px;
    min-width: 260px;
  }

  .inline-hid-head {
    display: flex;
    align-items: center;
    gap: 6px;
    flex-wrap: wrap;
  }

  .mini-label {
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .hid-tag {
    font-size: 12px;
    color: var(--el-text-color-primary);
    font-weight: 600;
  }

  .tag-editor {
    display: flex;
    align-items: center;
    gap: 6px;
    flex-wrap: wrap;
  }

  .tag-editor :deep(.el-input) {
    width: 180px;
  }

  .tag-buttons {
    display: flex;
    gap: 6px;
  }

  .prefix-row {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 8px;
  }

  .mid {
    color: var(--el-text-color-secondary);
  }

  .range-row {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .dual-col {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 12px;
  }

  .dual-box {
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 8px;
    padding: 10px;
    max-height: 360px;
    overflow: auto;
  }

  .dual-title {
    margin-bottom: 6px;
    color: var(--el-text-color-secondary);
    font-weight: 600;
  }

  .line-item {
    padding: 2px 0;
  }

  .muted {
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }

  .showdoc-dialog-body {
    text-align: center;
    display: grid;
    gap: 10px;
    justify-items: center;
  }

  .qr-wrap {
    width: 220px;
    height: 220px;
    border-radius: 10px;
    overflow: hidden;
    border: 1px solid var(--el-border-color-lighter);
    display: flex;
    align-items: center;
    justify-content: center;
    background: #fff;
  }

  .qr-img {
    width: 100%;
    height: 100%;
    object-fit: contain;
  }

  .log-content-cell {
    font-size: 13px;
    line-height: 1.6;
    white-space: normal;
    word-break: break-all;
    overflow-wrap: anywhere;
    text-align: left;
  }

  .json-viewer {
    background: #23272e;
    color: #eee;
    font-family: Consolas, Menlo, Monaco, monospace;
    font-size: 13px;
    line-height: 1.7;
    border-radius: 6px;
    padding: 12px;
    word-break: break-all;
  }

  .json-viewer :deep(.key) {
    color: #36c6d3;
  }

  .json-viewer :deep(.string) {
    color: #b6e876;
  }

  .json-viewer :deep(.number) {
    color: #d798e0;
  }

  .json-viewer :deep(.boolean) {
    color: #f6cd46;
  }

  .json-viewer :deep(.null) {
    color: #f6747a;
  }

  @media (max-width: 900px) {
    .showdoc-row {
      grid-template-columns: 1fr;
      gap: 8px;
    }

    .showdoc-actions {
      justify-content: flex-start;
    }

    .showdoc-btn {
      flex: 1 1 calc(50% - 6px);
      min-width: 0;
    }

    .w-160,
    .w-260 {
      width: 100%;
    }

    .source-input,
    .source-select {
      width: 100%;
    }

    .dual-col {
      grid-template-columns: 1fr;
    }

    .toolbar-count {
      margin-left: 0;
    }

    .table-wrap {
      min-width: 760px;
    }
  }

  @media (max-width: 520px) {
    .showdoc-btn {
      flex-basis: 100%;
    }
  }
</style>
