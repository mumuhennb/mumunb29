<template>
  <div class="paper-tab">
    <ElRow :gutter="12" class="paper-editor-row">
      <ElCol :xs="24" :md="10" class="editor-col">
        <ElCard shadow="never" class="paper-settings-card">
          <template #header>
            <div class="card-header-row">
              <span class="card-title">论文设置</span>
              <ElTag type="info" effect="light">预计费用 ¥{{ paperPrice }}</ElTag>
            </div>
          </template>

          <ElForm :model="paperForm" label-width="96px">
            <ElFormItem label="论文标题" required>
              <div class="title-row">
                <ElInput v-model.trim="paperForm.title" placeholder="请输入论文标题" />
                <ElButton
                  type="primary"
                  :loading="titleGenerating"
                  :disabled="titleGenerating"
                  @click="handleGenerateTitles"
                >
                  {{ titleGenerating ? '生成中...' : '生成题目' }}
                </ElButton>
              </div>
            </ElFormItem>

            <ElFormItem label="论文字符" required>
              <ElSelect v-model="paperForm.word_count" style="width: 100%">
                <ElOption
                  v-for="wordCount in WORD_COUNT_OPTIONS"
                  :key="wordCount"
                  :label="`${wordCount}字`"
                  :value="wordCount"
                />
              </ElSelect>
            </ElFormItem>

            <ElFormItem label="专业方向">
              <ElAutocomplete
                v-model="majorSearchText"
                clearable
                :fetch-suggestions="searchMajors"
                placeholder="搜索专业（如：学前教育、临床医学）"
                :trigger-on-focus="true"
                @select="handleMajorSelect"
              >
                <template #default="{ item }">
                  <div class="major-option-row">
                    <span class="major-label">{{ item.label }}</span>
                    <span class="major-category">{{ item.categoryName }}</span>
                  </div>
                </template>
              </ElAutocomplete>
            </ElFormItem>

            <ElFormItem>
              <ElButton
                type="primary"
                :loading="outlineGenerating"
                :disabled="outlineGenerating"
                @click="openOutlineLevelModal"
              >
                {{ outlineGenerating ? '正在生成大纲...' : '生成大纲' }}
              </ElButton>
            </ElFormItem>

            <ElFormItem label="特殊要求">
              <ElInput
                v-model.trim="paperForm.requirements"
                type="textarea"
                :rows="4"
                placeholder="请输入论文特殊要求（选填）"
              />
            </ElFormItem>

            <ElFormItem label="开题报告">
              <div class="proposal-upload-wrap">
                <ElUpload
                  ref="proposalUploadRef"
                  action="#"
                  :auto-upload="false"
                  :show-file-list="false"
                  accept=".docx"
                  :on-change="handleProposalUploadChange"
                  :disabled="proposalParsing"
                >
                  <ElButton
                    size="small"
                    :loading="proposalParsing"
                    :disabled="proposalParsing"
                    :icon="UploadFilled"
                  >
                    {{ proposalParsing ? '正在解析...' : proposalUploadLabel }}
                  </ElButton>
                </ElUpload>

                <div v-if="proposalFile && !proposalParsing" class="proposal-file-row">
                  <span class="success-text">已上传：{{ proposalFile.name }}</span>
                  <ElButton text type="danger" @click="clearProposalFile">清除</ElButton>
                </div>

                <div v-if="proposalError" class="error-text">{{ proposalError }}</div>
                <div class="form-tip">上传后会自动回填标题、字数、专业和可解析大纲。</div>
              </div>
            </ElFormItem>

            <ElFormItem label="论文内容选项">
              <div class="switch-group">
                <div class="switch-row">
                  <span>生成图表</span>
                  <ElSwitch v-model="paperForm.enable_chart" />
                </div>
                <div class="switch-row">
                  <span>生成表格</span>
                  <ElSwitch v-model="paperForm.enable_table" />
                </div>
                <div class="switch-row">
                  <span>生成附录（问卷）</span>
                  <ElSwitch v-model="paperForm.enable_appendix" />
                </div>
                <div class="switch-row">
                  <span>精准标注（正文角标引用）</span>
                  <ElSwitch v-model="paperForm.enable_citation" />
                </div>
              </div>
            </ElFormItem>

            <ElFormItem label="附加文档">
              <div class="switch-group">
                <div class="switch-row">
                  <span>生成任务书（+¥{{ addonPriceText('taskbook') }}）</span>
                  <ElSwitch v-model="paperForm.generate_task_book" />
                </div>
                <div class="switch-row">
                  <span>生成开题报告（+¥{{ addonPriceText('proposal') }}）</span>
                  <ElSwitch v-model="paperForm.generate_proposal" />
                </div>
                <div class="switch-row">
                  <span>降 AIGC（+¥{{ addonPriceText('reduce_aigc') }}）</span>
                  <ElSwitch v-model="paperForm.reduce_aigc" />
                </div>
                <div class="switch-row">
                  <span>论文模板</span>
                  <ElButton size="small" @click="openTemplateDialog">
                    {{ selectedTemplateName || '选择模板' }}
                  </ElButton>
                </div>
              </div>
            </ElFormItem>

            <ElFormItem>
              <ElSpace>
                <ElButton type="primary" :loading="paperSubmitting" @click="submitPaperOrder">
                  提交订单
                </ElButton>
                <ElButton @click="resetPaperForm">重置</ElButton>
              </ElSpace>
            </ElFormItem>
          </ElForm>
        </ElCard>
      </ElCol>

      <ElCol :xs="24" :md="14" class="editor-col">
        <ElCard shadow="never" class="paper-outline-card">
          <template #header>
            <div class="card-header-row">
              <span class="card-title">论文大纲</span>
              <span class="muted-text">可编辑，可增删三级标题</span>
            </div>
          </template>

          <div v-if="!paperOutlineGenerated" class="outline-empty-wrap">
            <template v-if="outlineGenerating">
              <el-icon class="outline-loading-icon"><Loading /></el-icon>
              <p class="outline-loading-text">正在生成大纲，请稍候...</p>
            </template>
            <ElEmpty v-else description="暂无大纲，请先点击“生成大纲”" />
          </div>

          <div v-else class="outline-editor">
            <div class="outline-toolbar">
              <ElButton type="primary" @click="addChapter">新增章节</ElButton>
            </div>

            <div
              v-for="(chapter, cIndex) in outlineChapters"
              :key="`chapter-${cIndex}`"
              class="chapter-card"
            >
              <ElRow :gutter="8" align="middle">
                <ElCol :span="4" class="chapter-number">
                  {{ chapterNo(cIndex) }}
                </ElCol>
                <ElCol :span="17">
                  <ElInput v-model.trim="chapter.chapter_title" placeholder="章节标题" />
                </ElCol>
                <ElCol :span="3" class="chapter-action">
                  <ElButton text type="danger" @click="removeChapter(cIndex)">删除</ElButton>
                </ElCol>
              </ElRow>

              <div class="section-list">
                <div
                  v-for="(section, sIndex) in chapter.sections"
                  :key="`section-${cIndex}-${sIndex}`"
                  class="section-item"
                >
                  <ElRow :gutter="8" align="middle">
                    <ElCol :span="18">
                      <ElInput
                        v-model.trim="section.section_title"
                        placeholder="小节标题"
                        size="small"
                      >
                        <template #prepend>{{ sectionNo(cIndex, sIndex) }}</template>
                      </ElInput>
                    </ElCol>
                    <ElCol :span="6" class="section-action">
                      <ElSpace size="small">
                        <ElButton text type="primary" @click="addSubsection(cIndex, sIndex)"
                          >加三级</ElButton
                        >
                        <ElButton text type="danger" @click="removeSection(cIndex, sIndex)"
                          >删小节</ElButton
                        >
                      </ElSpace>
                    </ElCol>
                  </ElRow>

                  <div v-if="section.subsections.length > 0" class="subsection-list">
                    <div
                      v-for="(subsection, subIndex) in section.subsections"
                      :key="`sub-${cIndex}-${sIndex}-${subIndex}`"
                      class="subsection-item"
                    >
                      <ElRow :gutter="8" align="middle">
                        <ElCol :span="18">
                          <ElInput
                            v-model.trim="subsection.subsection_title"
                            placeholder="三级标题"
                            size="small"
                          >
                            <template #prepend>{{
                              subsectionNo(cIndex, sIndex, subIndex)
                            }}</template>
                          </ElInput>
                        </ElCol>
                        <ElCol :span="6" class="section-action">
                          <ElButton
                            text
                            type="danger"
                            @click="removeSubsection(cIndex, sIndex, subIndex)"
                          >
                            删除
                          </ElButton>
                        </ElCol>
                      </ElRow>
                    </div>
                  </div>
                </div>

                <ElButton text type="primary" @click="addSection(cIndex)">新增小节</ElButton>
              </div>
            </div>
          </div>
        </ElCard>
      </ElCol>
    </ElRow>
    <ElCard v-if="showInlineRecords" shadow="never" class="paper-task-card">
      <template #header>
        <div class="card-header-row">
          <span class="card-title">生成任务</span>
          <ElButton text @click="loadPaperTasks">刷新</ElButton>
        </div>
      </template>

      <ElTable :data="paperTasks" border stripe max-height="340" empty-text="暂无任务">
        <ElTableColumn prop="title" label="论文标题" min-width="220" show-overflow-tooltip />
        <ElTableColumn label="进度" width="260">
          <template #default="scope">
            <ElProgress
              :percentage="scope.row.progress"
              :status="progressStatus(scope.row.status)"
              :stroke-width="10"
            />
          </template>
        </ElTableColumn>
        <ElTableColumn label="状态" width="120" align="center">
          <template #default="scope">
            <ElTag :type="statusTagType(scope.row.status)" effect="light">
              {{ statusText(scope.row.status) }}
            </ElTag>
          </template>
        </ElTableColumn>
        <ElTableColumn label="更新时间" width="170" align="center">
          <template #default="scope">{{
            formatTime(scope.row.updated_at || scope.row.updatedAt || scope.row.created_at)
          }}</template>
        </ElTableColumn>
        <ElTableColumn label="操作" min-width="260" align="center" fixed="right">
          <template #default="scope">
            <ElSpace wrap>
              <ElButton
                link
                type="primary"
                :loading="syncingTaskId === scope.row.task_id"
                @click="syncTask(scope.row)"
              >
                同步
              </ElButton>
              <ElButton link type="success" @click="downloadPaper(scope.row)">下载论文</ElButton>
              <ElButton
                v-if="scope.row.with_taskbook"
                link
                type="success"
                :disabled="scope.row.taskbook_download_expired"
                @click="downloadAddon(scope.row, 'taskbook')"
              >
                下载任务书
              </ElButton>
              <ElButton
                v-if="scope.row.with_proposal"
                link
                type="warning"
                :disabled="scope.row.proposal_download_expired"
                @click="downloadAddon(scope.row, 'proposal')"
              >
                下载开题
              </ElButton>
            </ElSpace>
          </template>
        </ElTableColumn>
      </ElTable>
    </ElCard>

    <ElDialog v-model="titleDialogVisible" title="选择生成题目" width="760px" destroy-on-close>
      <div v-if="generatedTitles.length > 0" class="title-list">
        <div
          v-for="(title, index) in generatedTitles"
          :key="`${title}-${index}`"
          class="title-item"
          @click="selectTitle(title)"
        >
          <span>{{ index + 1 }}. {{ title }}</span>
          <ElButton link type="primary" @click.stop="selectTitle(title)">选择</ElButton>
        </div>
      </div>
      <ElEmpty v-else description="暂无推荐题目" />

      <template #footer>
        <ElSpace>
          <ElButton :loading="titleGenerating" @click="handleGenerateTitles">换一批</ElButton>
          <ElButton @click="titleDialogVisible = false">关闭</ElButton>
        </ElSpace>
      </template>
    </ElDialog>

    <ElDialog
      v-model="outlineLevelDialogVisible"
      title="选择大纲层级"
      width="420px"
      destroy-on-close
    >
      <div class="outline-level-body">请选择要生成的目录层级：</div>
      <template #footer>
        <ElSpace>
          <ElButton @click="outlineLevelDialogVisible = false">取消</ElButton>
          <ElButton type="primary" :loading="outlineGenerating" @click="handleGenerateOutline(2)">
            二级标题
          </ElButton>
          <ElButton type="success" :loading="outlineGenerating" @click="handleGenerateOutline(3)">
            三级标题
          </ElButton>
        </ElSpace>
      </template>
    </ElDialog>

    <ElDialog v-model="templateDialogVisible" title="选择论文模板" width="860px" destroy-on-close>
      <div class="template-toolbar">
        <ElInput
          v-model.trim="templateKeyword"
          placeholder="按模板名搜索"
          clearable
          @keyup.enter="loadTemplates"
        />
        <ElSelect v-model="templateFilter" style="width: 130px">
          <ElOption label="全部" value="all" />
          <ElOption label="公共" value="public" />
          <ElOption label="我的" value="personal" />
        </ElSelect>
        <ElSpace>
          <ElButton :loading="templateLoading" @click="loadTemplates">刷新</ElButton>
          <ElButton type="primary" @click="openTemplateEditor(null)">新建模板</ElButton>
        </ElSpace>
      </div>

      <ElTable
        :data="filteredTemplates"
        border
        max-height="420"
        row-key="_rowKey"
        @row-click="handleTemplateRowClick"
      >
        <ElTableColumn label="选择" width="92" align="center">
          <template #default="scope">
            <ElTag
              v-if="selectedTemplateId === templateIdOf(scope.row)"
              type="success"
              size="small"
            >
              已选
            </ElTag>
            <ElButton v-else text type="primary" @click.stop="handleTemplateRowClick(scope.row)">
              选择
            </ElButton>
          </template>
        </ElTableColumn>
        <ElTableColumn prop="name" label="模板名称" min-width="220" show-overflow-tooltip />
        <ElTableColumn label="可见性" width="110" align="center">
          <template #default="scope">{{ templateVisibility(scope.row) }}</template>
        </ElTableColumn>
        <ElTableColumn label="来源" width="110" align="center">
          <template #default="scope">{{ scope.row.source || '-' }}</template>
        </ElTableColumn>
        <ElTableColumn label="更新时间" width="170" align="center">
          <template #default="scope">{{
            formatTime(scope.row.updated_at || scope.row.updatedAt)
          }}</template>
        </ElTableColumn>
        <ElTableColumn label="操作" width="90" align="center">
          <template #default="scope">
            <ElTooltip content="预览模板" placement="top">
              <ElButton
                link
                type="primary"
                class="template-icon-action"
                @click.stop="openTemplatePreview(scope.row)"
              >
                <el-icon><View /></el-icon>
              </ElButton>
            </ElTooltip>
          </template>
        </ElTableColumn>
      </ElTable>

      <template #footer>
        <ElSpace>
          <ElButton @click="templateDialogVisible = false">取消</ElButton>
          <ElButton type="primary" @click="confirmTemplateSelection">确定</ElButton>
        </ElSpace>
      </template>
    </ElDialog>

    <ElDialog
      v-model="templatePreviewVisible"
      title="模板预览"
      width="min(1080px, 96vw)"
      append-to-body
      destroy-on-close
    >
      <div v-loading="templateDetailLoading" class="template-preview-wrap">
        <div class="template-meta-grid">
          <div class="template-meta-item">
            <span class="template-meta-label">模板ID</span>
            <span class="template-meta-value">{{ templatePreviewState.id || '-' }}</span>
          </div>
          <div class="template-meta-item">
            <span class="template-meta-label">模板名称</span>
            <span class="template-meta-value">{{ templatePreviewState.name || '-' }}</span>
          </div>
          <div class="template-meta-item">
            <span class="template-meta-label">可见性</span>
            <span class="template-meta-value">{{
              templateVisibilityText(templatePreviewState.isPublic)
            }}</span>
          </div>
          <div class="template-meta-item">
            <span class="template-meta-label">来源</span>
            <span class="template-meta-value">{{ templatePreviewState.source || '-' }}</span>
          </div>
        </div>

        <div class="template-preview-layout">
          <div class="template-preview-card">
            <div class="template-preview-title">文档效果预览</div>
            <div
              class="template-paper"
              :style="previewPaperStyle(templatePreviewState.visualConfig)"
            >
              <div
                class="template-preview-line"
                :style="
                  previewTextStyle(templatePreviewState.visualConfig.headings.level1, {
                    noIndent: true,
                    pageBreakBefore:
                      templatePreviewState.visualConfig.headings.level1.pageBreakBefore
                  })
                "
              >
                {{ previewHeadingText(templatePreviewState.visualConfig, 'level1') }}
              </div>
              <div
                class="template-preview-line"
                :style="
                  previewTextStyle(templatePreviewState.visualConfig.headings.level2, {
                    noIndent: true,
                    pageBreakBefore:
                      templatePreviewState.visualConfig.headings.level2.pageBreakBefore
                  })
                "
              >
                {{ previewHeadingText(templatePreviewState.visualConfig, 'level2') }}
              </div>
              <div
                class="template-preview-line"
                :style="
                  previewTextStyle(templatePreviewState.visualConfig.headings.level3, {
                    noIndent: true,
                    pageBreakBefore:
                      templatePreviewState.visualConfig.headings.level3.pageBreakBefore
                  })
                "
              >
                {{ previewHeadingText(templatePreviewState.visualConfig, 'level3') }}
              </div>
              <div
                class="template-preview-line"
                :style="previewTextStyle(templatePreviewState.visualConfig.body)"
              >
                本文以样例段落展示当前模板样式效果。你可以在编辑器中调整字体、字号、行距、段前后间距和缩进。
              </div>
              <div
                class="template-preview-line"
                :style="
                  previewTextStyle(templatePreviewState.visualConfig.references.body, {
                    noIndent: true,
                    hangingIndent: templatePreviewState.visualConfig.references.body.hangingIndent
                  })
                "
              >
                [1] 王某某. 高等教育研究方法[M]. 北京: 教育出版社, 2025.
              </div>
            </div>
          </div>

          <div class="template-preview-card">
            <div class="template-preview-title">格式摘要</div>
            <div class="template-summary-list">
              <div class="template-summary-item">
                <span>编号样式</span>
                <strong>{{
                  numberingStyleLabel(templatePreviewState.visualConfig.titleNumberingStyle)
                }}</strong>
              </div>
              <div class="template-summary-item">
                <span>页边距（上/右/下/左）</span>
                <strong>{{
                  `${templatePreviewState.visualConfig.margins.top} / ${templatePreviewState.visualConfig.margins.right} / ${templatePreviewState.visualConfig.margins.bottom} / ${templatePreviewState.visualConfig.margins.left} cm`
                }}</strong>
              </div>
              <div class="template-summary-item">
                <span>一级标题</span>
                <strong>{{ styleBrief(templatePreviewState.visualConfig.headings.level1) }}</strong>
              </div>
              <div class="template-summary-item">
                <span>二级标题</span>
                <strong>{{ styleBrief(templatePreviewState.visualConfig.headings.level2) }}</strong>
              </div>
              <div class="template-summary-item">
                <span>三级标题</span>
                <strong>{{ styleBrief(templatePreviewState.visualConfig.headings.level3) }}</strong>
              </div>
              <div class="template-summary-item">
                <span>正文</span>
                <strong>{{ styleBrief(templatePreviewState.visualConfig.body) }}</strong>
              </div>
              <div class="template-summary-item">
                <span>前置顺序</span>
                <strong>{{
                  templatePreviewState.visualConfig.additional.frontMatterOrder === 'abstract_toc'
                    ? '摘要 → 目录 → 正文'
                    : '目录 → 摘要 → 正文'
                }}</strong>
              </div>
              <div class="template-summary-item">
                <span>页眉内容</span>
                <strong>{{
                  templatePreviewState.visualConfig.headerFooter.header.content || '-'
                }}</strong>
              </div>
              <div class="template-summary-item">
                <span>图表样式</span>
                <strong>{{
                  `${templatePreviewState.visualConfig.tableFigure.tableTitle.fontFamily} / ${templatePreviewState.visualConfig.tableFigure.tableTitle.fontSize}pt`
                }}</strong>
              </div>
            </div>

            <div class="template-preview-json">
              <div class="template-preview-title">原始配置（只读）</div>
              <ElInput
                :model-value="templatePreviewState.configText"
                type="textarea"
                :rows="10"
                readonly
              />
            </div>
          </div>
        </div>
      </div>

      <template #footer>
        <ElSpace>
          <ElButton @click="templatePreviewVisible = false">关闭</ElButton>
          <ElButton
            type="primary"
            :disabled="!templatePreviewState.id"
            @click="applyPreviewTemplate"
          >
            使用该模板
          </ElButton>
          <ElButton
            v-if="templatePreviewState.canEdit"
            type="warning"
            :disabled="!templatePreviewState.id"
            @click="openEditorFromPreview"
          >
            编辑模板
          </ElButton>
        </ElSpace>
      </template>
    </ElDialog>

    <ElDialog
      v-model="templateEditorVisible"
      :title="templateEditorMode === 'create' ? '新建模板' : '编辑模板'"
      width="min(1180px, 96vw)"
      append-to-body
      destroy-on-close
      class="template-editor-dialog"
    >
      <div v-loading="templateEditorLoading" class="template-editor-shell">
        <div class="template-editor-main">
          <ElForm :model="templateEditorForm" label-width="92px" class="template-editor-basic">
            <ElFormItem label="模板ID">
              <ElInput :model-value="templateEditorForm.id || '新建后自动生成'" :disabled="true" />
            </ElFormItem>
            <ElFormItem label="模板名称">
              <ElInput v-model.trim="templateEditorForm.name" placeholder="请输入模板名称" />
            </ElFormItem>
            <ElFormItem label="公开模板">
              <ElSwitch v-model="templateEditorForm.isPublic" />
            </ElFormItem>
          </ElForm>

          <ElTabs v-model="templateEditorTab" type="card" class="template-editor-tabs">
            <ElTabPane label="封面设置" name="cover">
              <div class="template-tab-section">
                <div class="template-panel">
                  <div class="template-subtitle">封面文档</div>
                  <div class="form-tip">上传 .docx 封面文档后可在模板内直接复用。</div>
                  <div
                    v-if="templateEditorForm.visualConfig.cover.originalFilename"
                    class="template-uploaded-file"
                  >
                    <span>{{ templateEditorForm.visualConfig.cover.originalFilename }}</span>
                    <ElButton text type="danger" @click="deleteTemplateCoverFile">删除</ElButton>
                  </div>
                  <ElUpload
                    action="#"
                    :auto-upload="false"
                    :show-file-list="false"
                    :disabled="isUploadingCover"
                    :on-change="handleCoverUploadChange"
                    accept=".docx"
                    :file-list="coverFileList"
                  >
                    <ElButton
                      type="primary"
                      :loading="isUploadingCover"
                      size="small"
                      :icon="UploadFilled"
                    >
                      {{ isUploadingCover ? '上传中...' : '上传封面文档' }}
                    </ElButton>
                  </ElUpload>
                </div>

                <div class="template-panel">
                  <div class="template-subtitle">自动解析格式</div>
                  <div class="form-tip">上传参考文档，系统会把解析结果回填到下方各配置标签页。</div>
                  <ElUpload
                    action="#"
                    :auto-upload="false"
                    :show-file-list="false"
                    :disabled="isParsingFormat || !templateEditorForm.id"
                    :on-change="handleFormatUploadChange"
                    accept=".docx"
                    :file-list="formatFileList"
                  >
                    <ElButton
                      type="success"
                      :loading="isParsingFormat"
                      size="small"
                      :disabled="!templateEditorForm.id"
                    >
                      {{
                        isParsingFormat
                          ? '解析中...'
                          : templateEditorForm.id
                            ? '上传文档并解析'
                            : '请先保存模板'
                      }}
                    </ElButton>
                  </ElUpload>
                </div>

                <div class="template-panel">
                  <div class="template-subtitle">前置内容顺序</div>
                  <ElRadioGroup
                    v-model="templateEditorForm.visualConfig.additional.frontMatterOrder"
                  >
                    <ElRadio label="toc_abstract">目录 → 摘要 → 正文</ElRadio>
                    <ElRadio label="abstract_toc">摘要 → 目录 → 正文</ElRadio>
                  </ElRadioGroup>
                  <ElForm
                    :model="templateEditorForm.visualConfig.additional"
                    label-width="96px"
                    class="template-grid-form compact"
                  >
                    <ElFormItem label="前置页码">
                      <ElRadioGroup
                        v-model="templateEditorForm.visualConfig.additional.frontMatterPageNumber"
                      >
                        <ElRadio label="roman">罗马数字</ElRadio>
                        <ElRadio label="arabic">阿拉伯数字</ElRadio>
                      </ElRadioGroup>
                    </ElFormItem>
                    <ElFormItem label="目录深度">
                      <ElInputNumber
                        v-model="templateEditorForm.visualConfig.additional.tocDepth"
                        :min="1"
                        :max="6"
                        controls-position="right"
                      />
                    </ElFormItem>
                  </ElForm>
                </div>
              </div>
            </ElTabPane>

            <ElTabPane label="页边距" name="margins">
              <div class="template-tab-section">
                <div class="template-panel">
                  <div class="template-subtitle">页边距预设</div>
                  <ElSelect
                    v-model="templateEditorForm.visualConfig.margins.preset"
                    @change="applyMarginPreset"
                  >
                    <ElOption label="普通（2.54cm）" value="normal" />
                    <ElOption label="窄（1.27cm）" value="narrow" />
                    <ElOption label="适中（左右1.91cm）" value="moderate" />
                    <ElOption label="宽（左右5.08cm）" value="wide" />
                    <ElOption label="自定义" value="custom" />
                  </ElSelect>
                </div>

                <ElForm
                  :model="templateEditorForm.visualConfig.margins"
                  label-width="92px"
                  class="template-grid-form"
                >
                  <ElFormItem label="上边距 (cm)">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.margins.top"
                      :min="0"
                      :max="10"
                      :step="0.1"
                      controls-position="right"
                      @change="setMarginCustom"
                    />
                  </ElFormItem>
                  <ElFormItem label="下边距 (cm)">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.margins.bottom"
                      :min="0"
                      :max="10"
                      :step="0.1"
                      controls-position="right"
                      @change="setMarginCustom"
                    />
                  </ElFormItem>
                  <ElFormItem label="左边距 (cm)">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.margins.left"
                      :min="0"
                      :max="10"
                      :step="0.1"
                      controls-position="right"
                      @change="setMarginCustom"
                    />
                  </ElFormItem>
                  <ElFormItem label="右边距 (cm)">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.margins.right"
                      :min="0"
                      :max="10"
                      :step="0.1"
                      controls-position="right"
                      @change="setMarginCustom"
                    />
                  </ElFormItem>
                </ElForm>
              </div>
            </ElTabPane>

            <ElTabPane label="标题格式" name="headings">
              <div class="template-tab-section">
                <div class="template-panel">
                  <div class="template-subtitle">标题编号格式</div>
                  <ElSelect
                    v-model="templateEditorForm.visualConfig.titleNumberingStyle"
                    style="max-width: 320px"
                  >
                    <ElOption
                      v-for="option in numberingStyleOptions"
                      :key="option.value"
                      :label="option.label"
                      :value="option.value"
                    />
                  </ElSelect>
                </div>

                <div
                  v-if="templateEditorForm.visualConfig.titleNumberingStyle === 'custom'"
                  class="template-grid-form custom-numbering-grid"
                >
                  <ElInput
                    v-model.trim="templateEditorForm.visualConfig.customNumbering.level1"
                    placeholder="一级编号模板（如：第一章 / 一、 / 1.）"
                  >
                    <template #prepend>一级</template>
                  </ElInput>
                  <ElInput
                    v-model.trim="templateEditorForm.visualConfig.customNumbering.level2"
                    placeholder="二级编号模板（如：1.1 / （一））"
                  >
                    <template #prepend>二级</template>
                  </ElInput>
                  <ElInput
                    v-model.trim="templateEditorForm.visualConfig.customNumbering.level3"
                    placeholder="三级编号模板（如：1.1.1 / (a)）"
                  >
                    <template #prepend>三级</template>
                  </ElInput>
                </div>

                <div class="template-editor-inline">
                  <span class="template-label">当前层级</span>
                  <ElRadioGroup v-model="headingEditorLevel" size="small">
                    <ElRadioButton
                      v-for="option in headingLevelOptions"
                      :key="option.value"
                      :label="option.value"
                    >
                      {{ option.label }}
                    </ElRadioButton>
                  </ElRadioGroup>
                </div>

                <ElForm :model="currentHeadingStyle" label-width="96px" class="template-grid-form">
                  <ElFormItem label="字体">
                    <ElSelect v-model="currentHeadingStyle.fontFamily">
                      <ElOption
                        v-for="option in fontFamilyOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="字号">
                    <ElSelect v-model="currentHeadingStyle.fontSize">
                      <ElOption
                        v-for="option in fontSizeOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="对齐方式">
                    <ElSelect v-model="currentHeadingStyle.alignment">
                      <ElOption
                        v-for="option in alignmentOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="行距类型">
                    <ElSelect
                      v-model="currentHeadingStyle.lineHeightType"
                      @change="syncStyleLineHeight(currentHeadingStyle)"
                    >
                      <ElOption
                        v-for="option in lineHeightTypeOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem
                    v-if="currentHeadingStyle.lineHeightType === 'multiple'"
                    label="行距倍数"
                  >
                    <ElInputNumber
                      v-model="currentHeadingStyle.lineHeightMultiple"
                      :min="0.5"
                      :max="10"
                      :step="0.1"
                      controls-position="right"
                      @change="syncStyleLineHeight(currentHeadingStyle)"
                    />
                  </ElFormItem>
                  <ElFormItem
                    v-if="
                      currentHeadingStyle.lineHeightType === 'fixed' ||
                      currentHeadingStyle.lineHeightType === 'minimum'
                    "
                    label="行距值 (磅)"
                  >
                    <ElInputNumber
                      v-model="currentHeadingStyle.lineHeightValue"
                      :min="1"
                      :max="100"
                      controls-position="right"
                      @change="syncStyleLineHeight(currentHeadingStyle)"
                    />
                  </ElFormItem>
                  <ElFormItem label="首行缩进">
                    <ElInputNumber
                      v-model="currentHeadingStyle.firstLineIndent"
                      :min="0"
                      :max="10"
                      :step="0.5"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="缩进单位">
                    <ElSelect v-model="currentHeadingStyle.indentUnit">
                      <ElOption
                        v-for="option in indentUnitOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="段前间距">
                    <ElInputNumber
                      v-model="currentHeadingStyle.spaceBefore"
                      :min="0"
                      :max="100"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="段前单位">
                    <ElSelect v-model="currentHeadingStyle.spaceBeforeUnit">
                      <ElOption
                        v-for="option in spacingUnitOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="段后间距">
                    <ElInputNumber
                      v-model="currentHeadingStyle.spaceAfter"
                      :min="0"
                      :max="100"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="段后单位">
                    <ElSelect v-model="currentHeadingStyle.spaceAfterUnit">
                      <ElOption
                        v-for="option in spacingUnitOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                </ElForm>

                <div class="template-switch-row">
                  <span>加粗</span>
                  <ElSwitch v-model="currentHeadingStyle.bold" />
                  <span>斜体</span>
                  <ElSwitch v-model="currentHeadingStyle.italic" />
                  <span>下划线</span>
                  <ElSwitch v-model="currentHeadingStyle.underline" />
                  <span>段前分页</span>
                  <ElSwitch v-model="currentHeadingStyle.pageBreakBefore" />
                </div>
              </div>
            </ElTabPane>

            <ElTabPane label="正文格式" name="body">
              <div class="template-tab-section">
                <ElForm
                  :model="templateEditorForm.visualConfig.body"
                  label-width="96px"
                  class="template-grid-form"
                >
                  <ElFormItem label="字体">
                    <ElSelect v-model="templateEditorForm.visualConfig.body.fontFamily">
                      <ElOption
                        v-for="option in fontFamilyOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="字号">
                    <ElSelect v-model="templateEditorForm.visualConfig.body.fontSize">
                      <ElOption
                        v-for="option in fontSizeOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="对齐方式">
                    <ElSelect v-model="templateEditorForm.visualConfig.body.alignment">
                      <ElOption
                        v-for="option in alignmentOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="行距类型">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.body.lineHeightType"
                      @change="syncStyleLineHeight(templateEditorForm.visualConfig.body)"
                    >
                      <ElOption
                        v-for="option in lineHeightTypeOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem
                    v-if="templateEditorForm.visualConfig.body.lineHeightType === 'multiple'"
                    label="行距倍数"
                  >
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.body.lineHeightMultiple"
                      :min="0.5"
                      :max="10"
                      :step="0.1"
                      controls-position="right"
                      @change="syncStyleLineHeight(templateEditorForm.visualConfig.body)"
                    />
                  </ElFormItem>
                  <ElFormItem
                    v-if="
                      templateEditorForm.visualConfig.body.lineHeightType === 'fixed' ||
                      templateEditorForm.visualConfig.body.lineHeightType === 'minimum'
                    "
                    label="行距值 (磅)"
                  >
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.body.lineHeightValue"
                      :min="1"
                      :max="100"
                      controls-position="right"
                      @change="syncStyleLineHeight(templateEditorForm.visualConfig.body)"
                    />
                  </ElFormItem>
                  <ElFormItem label="首行缩进">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.body.firstLineIndent"
                      :min="0"
                      :max="10"
                      :step="0.5"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="缩进单位">
                    <ElSelect v-model="templateEditorForm.visualConfig.body.indentUnit">
                      <ElOption
                        v-for="option in indentUnitOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="段前间距">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.body.spaceBefore"
                      :min="0"
                      :max="100"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="段前单位">
                    <ElSelect v-model="templateEditorForm.visualConfig.body.spaceBeforeUnit">
                      <ElOption
                        v-for="option in spacingUnitOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="段后间距">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.body.spaceAfter"
                      :min="0"
                      :max="100"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="段后单位">
                    <ElSelect v-model="templateEditorForm.visualConfig.body.spaceAfterUnit">
                      <ElOption
                        v-for="option in spacingUnitOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                </ElForm>
                <div class="template-switch-row">
                  <span>加粗</span>
                  <ElSwitch v-model="templateEditorForm.visualConfig.body.bold" />
                  <span>斜体</span>
                  <ElSwitch v-model="templateEditorForm.visualConfig.body.italic" />
                  <span>下划线</span>
                  <ElSwitch v-model="templateEditorForm.visualConfig.body.underline" />
                </div>
              </div>
            </ElTabPane>

            <ElTabPane label="目录格式" name="toc">
              <div class="template-tab-section">
                <div class="template-panel">
                  <div class="template-subtitle">目录标题</div>
                  <ElForm
                    :model="templateEditorForm.visualConfig.tableOfContents.title"
                    label-width="96px"
                    class="template-grid-form"
                  >
                    <ElFormItem label="字体">
                      <ElSelect
                        v-model="templateEditorForm.visualConfig.tableOfContents.title.fontFamily"
                      >
                        <ElOption
                          v-for="option in fontFamilyOptions"
                          :key="option.value"
                          :label="option.label"
                          :value="option.value"
                        />
                      </ElSelect>
                    </ElFormItem>
                    <ElFormItem label="字号">
                      <ElSelect
                        v-model="templateEditorForm.visualConfig.tableOfContents.title.fontSize"
                      >
                        <ElOption
                          v-for="option in fontSizeOptions"
                          :key="option.value"
                          :label="option.label"
                          :value="option.value"
                        />
                      </ElSelect>
                    </ElFormItem>
                    <ElFormItem label="对齐方式">
                      <ElSelect
                        v-model="templateEditorForm.visualConfig.tableOfContents.title.alignment"
                      >
                        <ElOption
                          v-for="option in alignmentOptions"
                          :key="option.value"
                          :label="option.label"
                          :value="option.value"
                        />
                      </ElSelect>
                    </ElFormItem>
                    <ElFormItem label="行距类型">
                      <ElSelect
                        v-model="
                          templateEditorForm.visualConfig.tableOfContents.title.lineHeightType
                        "
                        @change="
                          syncTocStyleLineHeight(
                            templateEditorForm.visualConfig.tableOfContents.title
                          )
                        "
                      >
                        <ElOption
                          v-for="option in lineHeightTypeOptions"
                          :key="option.value"
                          :label="option.label"
                          :value="option.value"
                        />
                      </ElSelect>
                    </ElFormItem>
                    <ElFormItem
                      v-if="
                        templateEditorForm.visualConfig.tableOfContents.title.lineHeightType ===
                        'multiple'
                      "
                      label="行距倍数"
                    >
                      <ElInputNumber
                        v-model="
                          templateEditorForm.visualConfig.tableOfContents.title.lineHeightMultiple
                        "
                        :min="0.5"
                        :max="10"
                        :step="0.1"
                        controls-position="right"
                        @change="
                          syncTocStyleLineHeight(
                            templateEditorForm.visualConfig.tableOfContents.title
                          )
                        "
                      />
                    </ElFormItem>
                    <ElFormItem
                      v-if="
                        templateEditorForm.visualConfig.tableOfContents.title.lineHeightType ===
                          'fixed' ||
                        templateEditorForm.visualConfig.tableOfContents.title.lineHeightType ===
                          'minimum'
                      "
                      label="行距值 (磅)"
                    >
                      <ElInputNumber
                        v-model="
                          templateEditorForm.visualConfig.tableOfContents.title.lineHeightValue
                        "
                        :min="1"
                        :max="100"
                        controls-position="right"
                        @change="
                          syncTocStyleLineHeight(
                            templateEditorForm.visualConfig.tableOfContents.title
                          )
                        "
                      />
                    </ElFormItem>
                    <ElFormItem label="段前间距">
                      <ElInputNumber
                        v-model="templateEditorForm.visualConfig.tableOfContents.title.spaceBefore"
                        :min="0"
                        :max="100"
                        controls-position="right"
                      />
                    </ElFormItem>
                    <ElFormItem label="段前单位">
                      <ElSelect
                        v-model="
                          templateEditorForm.visualConfig.tableOfContents.title.spaceBeforeUnit
                        "
                      >
                        <ElOption
                          v-for="option in spacingUnitOptions"
                          :key="option.value"
                          :label="option.label"
                          :value="option.value"
                        />
                      </ElSelect>
                    </ElFormItem>
                    <ElFormItem label="段后间距">
                      <ElInputNumber
                        v-model="templateEditorForm.visualConfig.tableOfContents.title.spaceAfter"
                        :min="0"
                        :max="100"
                        controls-position="right"
                      />
                    </ElFormItem>
                    <ElFormItem label="段后单位">
                      <ElSelect
                        v-model="
                          templateEditorForm.visualConfig.tableOfContents.title.spaceAfterUnit
                        "
                      >
                        <ElOption
                          v-for="option in spacingUnitOptions"
                          :key="option.value"
                          :label="option.label"
                          :value="option.value"
                        />
                      </ElSelect>
                    </ElFormItem>
                  </ElForm>
                  <div class="template-switch-row">
                    <span>加粗</span>
                    <ElSwitch
                      v-model="templateEditorForm.visualConfig.tableOfContents.title.bold"
                    />
                    <span>斜体</span>
                    <ElSwitch
                      v-model="templateEditorForm.visualConfig.tableOfContents.title.italic"
                    />
                    <span>下划线</span>
                    <ElSwitch
                      v-model="templateEditorForm.visualConfig.tableOfContents.title.underline"
                    />
                  </div>
                </div>

                <div class="template-panel">
                  <div class="template-subtitle">目录条目</div>
                  <div class="template-editor-inline">
                    <span class="template-label">当前层级</span>
                    <ElRadioGroup v-model="currentTocLevel" size="small">
                      <ElRadioButton
                        v-for="item in tocLevelOptions"
                        :key="item.value"
                        :label="item.value"
                      >
                        {{ item.label }}
                      </ElRadioButton>
                    </ElRadioGroup>
                  </div>
                  <ElForm :model="currentTocStyle" label-width="96px" class="template-grid-form">
                    <ElFormItem label="字体">
                      <ElSelect v-model="currentTocStyle.fontFamily">
                        <ElOption
                          v-for="option in fontFamilyOptions"
                          :key="option.value"
                          :label="option.label"
                          :value="option.value"
                        />
                      </ElSelect>
                    </ElFormItem>
                    <ElFormItem label="字号">
                      <ElSelect v-model="currentTocStyle.fontSize">
                        <ElOption
                          v-for="option in fontSizeOptions"
                          :key="option.value"
                          :label="option.label"
                          :value="option.value"
                        />
                      </ElSelect>
                    </ElFormItem>
                    <ElFormItem label="对齐方式">
                      <ElSelect v-model="currentTocStyle.alignment">
                        <ElOption
                          v-for="option in alignmentOptions"
                          :key="option.value"
                          :label="option.label"
                          :value="option.value"
                        />
                      </ElSelect>
                    </ElFormItem>
                    <ElFormItem label="行距类型">
                      <ElSelect
                        v-model="currentTocStyle.lineHeightType"
                        @change="syncTocStyleLineHeight(currentTocStyle)"
                      >
                        <ElOption
                          v-for="option in lineHeightTypeOptions"
                          :key="option.value"
                          :label="option.label"
                          :value="option.value"
                        />
                      </ElSelect>
                    </ElFormItem>
                    <ElFormItem
                      v-if="currentTocStyle.lineHeightType === 'multiple'"
                      label="行距倍数"
                    >
                      <ElInputNumber
                        v-model="currentTocStyle.lineHeightMultiple"
                        :min="0.5"
                        :max="10"
                        :step="0.1"
                        controls-position="right"
                        @change="syncTocStyleLineHeight(currentTocStyle)"
                      />
                    </ElFormItem>
                    <ElFormItem
                      v-if="
                        currentTocStyle.lineHeightType === 'fixed' ||
                        currentTocStyle.lineHeightType === 'minimum'
                      "
                      label="行距值 (磅)"
                    >
                      <ElInputNumber
                        v-model="currentTocStyle.lineHeightValue"
                        :min="1"
                        :max="100"
                        controls-position="right"
                        @change="syncTocStyleLineHeight(currentTocStyle)"
                      />
                    </ElFormItem>
                    <ElFormItem label="目录缩进">
                      <ElInputNumber
                        v-model="currentTocStyle.indent"
                        :min="0"
                        :max="12"
                        :step="0.5"
                        controls-position="right"
                      />
                    </ElFormItem>
                    <ElFormItem label="段前间距">
                      <ElInputNumber
                        v-model="currentTocStyle.spaceBefore"
                        :min="0"
                        :max="100"
                        controls-position="right"
                      />
                    </ElFormItem>
                    <ElFormItem label="段前单位">
                      <ElSelect v-model="currentTocStyle.spaceBeforeUnit">
                        <ElOption
                          v-for="option in spacingUnitOptions"
                          :key="option.value"
                          :label="option.label"
                          :value="option.value"
                        />
                      </ElSelect>
                    </ElFormItem>
                    <ElFormItem label="段后间距">
                      <ElInputNumber
                        v-model="currentTocStyle.spaceAfter"
                        :min="0"
                        :max="100"
                        controls-position="right"
                      />
                    </ElFormItem>
                    <ElFormItem label="段后单位">
                      <ElSelect v-model="currentTocStyle.spaceAfterUnit">
                        <ElOption
                          v-for="option in spacingUnitOptions"
                          :key="option.value"
                          :label="option.label"
                          :value="option.value"
                        />
                      </ElSelect>
                    </ElFormItem>
                  </ElForm>
                  <div class="template-switch-row">
                    <span>加粗</span>
                    <ElSwitch v-model="currentTocStyle.bold" />
                    <span>斜体</span>
                    <ElSwitch v-model="currentTocStyle.italic" />
                    <span>下划线</span>
                    <ElSwitch v-model="currentTocStyle.underline" />
                  </div>
                </div>
              </div>
            </ElTabPane>

            <ElTabPane label="摘要格式" name="abstract">
              <div class="template-tab-section">
                <div class="template-editor-inline">
                  <span class="template-label">摘要语言</span>
                  <ElRadioGroup v-model="currentAbstractLang" size="small">
                    <ElRadioButton
                      v-for="item in abstractLangOptions"
                      :key="item.value"
                      :label="item.value"
                    >
                      {{ item.label }}
                    </ElRadioButton>
                  </ElRadioGroup>
                </div>
                <div class="template-subtitle">摘要标题</div>
                <ElForm
                  :model="currentAbstractStyle.title"
                  label-width="96px"
                  class="template-grid-form"
                >
                  <ElFormItem label="字体">
                    <ElSelect v-model="currentAbstractStyle.title.fontFamily">
                      <ElOption
                        v-for="option in fontFamilyOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="字号">
                    <ElSelect v-model="currentAbstractStyle.title.fontSize">
                      <ElOption
                        v-for="option in fontSizeOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="对齐方式">
                    <ElSelect v-model="currentAbstractStyle.title.alignment">
                      <ElOption
                        v-for="option in alignmentOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="行距类型">
                    <ElSelect
                      v-model="currentAbstractStyle.title.lineHeightType"
                      @change="syncStyleLineHeight(currentAbstractStyle.title)"
                    >
                      <ElOption
                        v-for="option in lineHeightTypeOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem
                    v-if="currentAbstractStyle.title.lineHeightType === 'multiple'"
                    label="行距倍数"
                  >
                    <ElInputNumber
                      v-model="currentAbstractStyle.title.lineHeightMultiple"
                      :min="0.5"
                      :max="10"
                      :step="0.1"
                      controls-position="right"
                      @change="syncStyleLineHeight(currentAbstractStyle.title)"
                    />
                  </ElFormItem>
                  <ElFormItem
                    v-if="
                      currentAbstractStyle.title.lineHeightType === 'fixed' ||
                      currentAbstractStyle.title.lineHeightType === 'minimum'
                    "
                    label="行距值 (磅)"
                  >
                    <ElInputNumber
                      v-model="currentAbstractStyle.title.lineHeightValue"
                      :min="1"
                      :max="100"
                      controls-position="right"
                      @change="syncStyleLineHeight(currentAbstractStyle.title)"
                    />
                  </ElFormItem>
                  <ElFormItem label="段前间距">
                    <ElInputNumber
                      v-model="currentAbstractStyle.title.spaceBefore"
                      :min="0"
                      :max="100"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="段前单位">
                    <ElSelect v-model="currentAbstractStyle.title.spaceBeforeUnit">
                      <ElOption
                        v-for="option in spacingUnitOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="段后间距">
                    <ElInputNumber
                      v-model="currentAbstractStyle.title.spaceAfter"
                      :min="0"
                      :max="100"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="段后单位">
                    <ElSelect v-model="currentAbstractStyle.title.spaceAfterUnit">
                      <ElOption
                        v-for="option in spacingUnitOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                </ElForm>
                <div class="template-switch-row">
                  <span>加粗</span>
                  <ElSwitch v-model="currentAbstractStyle.title.bold" />
                  <span>斜体</span>
                  <ElSwitch v-model="currentAbstractStyle.title.italic" />
                  <span>下划线</span>
                  <ElSwitch v-model="currentAbstractStyle.title.underline" />
                </div>

                <div class="template-subtitle">摘要正文</div>
                <ElForm
                  :model="currentAbstractStyle.body"
                  label-width="96px"
                  class="template-grid-form"
                >
                  <ElFormItem label="字体">
                    <ElSelect v-model="currentAbstractStyle.body.fontFamily">
                      <ElOption
                        v-for="option in fontFamilyOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="字号">
                    <ElSelect v-model="currentAbstractStyle.body.fontSize">
                      <ElOption
                        v-for="option in fontSizeOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="对齐方式">
                    <ElSelect v-model="currentAbstractStyle.body.alignment">
                      <ElOption
                        v-for="option in alignmentOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="行距类型">
                    <ElSelect
                      v-model="currentAbstractStyle.body.lineHeightType"
                      @change="syncStyleLineHeight(currentAbstractStyle.body)"
                    >
                      <ElOption
                        v-for="option in lineHeightTypeOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem
                    v-if="currentAbstractStyle.body.lineHeightType === 'multiple'"
                    label="行距倍数"
                  >
                    <ElInputNumber
                      v-model="currentAbstractStyle.body.lineHeightMultiple"
                      :min="0.5"
                      :max="10"
                      :step="0.1"
                      controls-position="right"
                      @change="syncStyleLineHeight(currentAbstractStyle.body)"
                    />
                  </ElFormItem>
                  <ElFormItem
                    v-if="
                      currentAbstractStyle.body.lineHeightType === 'fixed' ||
                      currentAbstractStyle.body.lineHeightType === 'minimum'
                    "
                    label="行距值 (磅)"
                  >
                    <ElInputNumber
                      v-model="currentAbstractStyle.body.lineHeightValue"
                      :min="1"
                      :max="100"
                      controls-position="right"
                      @change="syncStyleLineHeight(currentAbstractStyle.body)"
                    />
                  </ElFormItem>
                  <ElFormItem label="首行缩进">
                    <ElInputNumber
                      v-model="currentAbstractStyle.body.firstLineIndent"
                      :min="0"
                      :max="10"
                      :step="0.5"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="缩进单位">
                    <ElSelect v-model="currentAbstractStyle.body.indentUnit">
                      <ElOption
                        v-for="option in indentUnitOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="段前间距">
                    <ElInputNumber
                      v-model="currentAbstractStyle.body.spaceBefore"
                      :min="0"
                      :max="100"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="段前单位">
                    <ElSelect v-model="currentAbstractStyle.body.spaceBeforeUnit">
                      <ElOption
                        v-for="option in spacingUnitOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="段后间距">
                    <ElInputNumber
                      v-model="currentAbstractStyle.body.spaceAfter"
                      :min="0"
                      :max="100"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="段后单位">
                    <ElSelect v-model="currentAbstractStyle.body.spaceAfterUnit">
                      <ElOption
                        v-for="option in spacingUnitOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                </ElForm>
                <div class="template-switch-row">
                  <span>加粗</span>
                  <ElSwitch v-model="currentAbstractStyle.body.bold" />
                  <span>斜体</span>
                  <ElSwitch v-model="currentAbstractStyle.body.italic" />
                  <span>下划线</span>
                  <ElSwitch v-model="currentAbstractStyle.body.underline" />
                </div>
              </div>
            </ElTabPane>

            <ElTabPane label="页眉页脚" name="headerFooter">
              <div class="template-tab-section">
                <div class="template-subtitle">页眉</div>
                <ElForm
                  :model="templateEditorForm.visualConfig.headerFooter.header"
                  label-width="96px"
                  class="template-grid-form"
                >
                  <ElFormItem label="页眉内容">
                    <ElInput
                      v-model="templateEditorForm.visualConfig.headerFooter.header.content"
                    />
                  </ElFormItem>
                  <ElFormItem label="字体">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.headerFooter.header.fontFamily"
                    >
                      <ElOption
                        v-for="option in fontFamilyOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="字号">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.headerFooter.header.fontSize"
                      :min="6"
                      :max="24"
                      :step="0.5"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="对齐方式">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.headerFooter.header.alignment"
                    >
                      <ElOption
                        v-for="option in alignmentOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="线条样式">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.headerFooter.header.lineStyle"
                    >
                      <ElOption
                        v-for="option in headerLineStyleOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="线条宽度">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.headerFooter.header.lineWidth"
                      :min="0.5"
                      :max="5"
                      :step="0.5"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="顶部距离 (cm)">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.headerFooter.header.topMargin"
                      :min="0.5"
                      :max="6"
                      :step="0.1"
                      controls-position="right"
                    />
                  </ElFormItem>
                </ElForm>
                <div class="template-switch-row">
                  <span>加粗</span>
                  <ElSwitch v-model="templateEditorForm.visualConfig.headerFooter.header.bold" />
                  <span>斜体</span>
                  <ElSwitch v-model="templateEditorForm.visualConfig.headerFooter.header.italic" />
                  <span>下划线</span>
                  <ElSwitch
                    v-model="templateEditorForm.visualConfig.headerFooter.header.underline"
                  />
                  <span>显示页眉横线</span>
                  <ElSwitch
                    v-model="templateEditorForm.visualConfig.headerFooter.header.showUnderline"
                  />
                </div>

                <div class="template-subtitle">页脚</div>
                <ElForm
                  :model="templateEditorForm.visualConfig.headerFooter.footer"
                  label-width="96px"
                  class="template-grid-form"
                >
                  <ElFormItem label="页码样式">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.headerFooter.footer.pageNumberFormat"
                    >
                      <ElOption
                        v-for="option in pageNumberFormatOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="对齐方式">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.headerFooter.footer.alignment"
                    >
                      <ElOption
                        v-for="option in alignmentOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="字体">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.headerFooter.footer.fontFamily"
                    >
                      <ElOption
                        v-for="option in fontFamilyOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="字号">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.headerFooter.footer.fontSize"
                      :min="6"
                      :max="24"
                      :step="0.5"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="底部距离 (cm)">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.headerFooter.footer.bottomMargin"
                      :min="0.5"
                      :max="6"
                      :step="0.1"
                      controls-position="right"
                    />
                  </ElFormItem>
                </ElForm>
                <div class="template-switch-row">
                  <span>显示页码</span>
                  <ElSwitch
                    v-model="templateEditorForm.visualConfig.headerFooter.footer.showPageNumber"
                  />
                </div>
              </div>
            </ElTabPane>

            <ElTabPane label="表格图表" name="tableFigure">
              <div class="template-tab-section">
                <div class="template-subtitle">表题样式</div>
                <ElForm
                  :model="templateEditorForm.visualConfig.tableFigure.tableTitle"
                  label-width="96px"
                  class="template-grid-form"
                >
                  <ElFormItem label="字体">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.tableFigure.tableTitle.fontFamily"
                    >
                      <ElOption
                        v-for="option in fontFamilyOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="字号">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.tableFigure.tableTitle.fontSize"
                      :min="6"
                      :max="36"
                      :step="0.5"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="对齐方式">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.tableFigure.tableTitle.alignment"
                    >
                      <ElOption
                        v-for="option in alignmentOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                </ElForm>
                <div class="template-switch-row">
                  <span>表题加粗</span>
                  <ElSwitch v-model="templateEditorForm.visualConfig.tableFigure.tableTitle.bold" />
                </div>

                <div class="template-subtitle">图题样式</div>
                <ElForm
                  :model="templateEditorForm.visualConfig.tableFigure.figureTitle"
                  label-width="96px"
                  class="template-grid-form"
                >
                  <ElFormItem label="字体">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.tableFigure.figureTitle.fontFamily"
                    >
                      <ElOption
                        v-for="option in fontFamilyOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="字号">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.tableFigure.figureTitle.fontSize"
                      :min="6"
                      :max="36"
                      :step="0.5"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="对齐方式">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.tableFigure.figureTitle.alignment"
                    >
                      <ElOption
                        v-for="option in alignmentOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                </ElForm>
                <div class="template-switch-row">
                  <span>图题加粗</span>
                  <ElSwitch
                    v-model="templateEditorForm.visualConfig.tableFigure.figureTitle.bold"
                  />
                </div>

                <div class="template-subtitle">表格内容</div>
                <ElForm
                  :model="templateEditorForm.visualConfig.tableFigure.tableContent"
                  label-width="96px"
                  class="template-grid-form"
                >
                  <ElFormItem label="字体">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.tableFigure.tableContent.fontFamily"
                    >
                      <ElOption
                        v-for="option in fontFamilyOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="字号">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.tableFigure.tableContent.fontSize"
                      :min="6"
                      :max="36"
                      :step="0.5"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="对齐方式">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.tableFigure.tableContent.alignment"
                    >
                      <ElOption
                        v-for="option in alignmentOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="表头背景">
                    <ElSelect
                      v-model="
                        templateEditorForm.visualConfig.tableFigure.tableContent.headerBackground
                      "
                    >
                      <ElOption
                        v-for="option in tableHeaderBgOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                </ElForm>
                <div class="template-switch-row">
                  <span>表头加粗</span>
                  <ElSwitch
                    v-model="templateEditorForm.visualConfig.tableFigure.tableContent.headerBold"
                  />
                </div>
              </div>
            </ElTabPane>

            <ElTabPane label="致谢格式" name="acknowledgement">
              <div class="template-tab-section">
                <div class="template-subtitle">致谢标题</div>
                <ElForm
                  :model="templateEditorForm.visualConfig.acknowledgement.title"
                  label-width="96px"
                  class="template-grid-form"
                >
                  <ElFormItem label="字体">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.acknowledgement.title.fontFamily"
                    >
                      <ElOption
                        v-for="option in fontFamilyOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="字号">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.acknowledgement.title.fontSize"
                    >
                      <ElOption
                        v-for="option in fontSizeOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="对齐方式">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.acknowledgement.title.alignment"
                    >
                      <ElOption
                        v-for="option in alignmentOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="行距类型">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.acknowledgement.title.lineHeightType"
                      @change="
                        syncStyleLineHeight(templateEditorForm.visualConfig.acknowledgement.title)
                      "
                    >
                      <ElOption
                        v-for="option in lineHeightTypeOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem
                    v-if="
                      templateEditorForm.visualConfig.acknowledgement.title.lineHeightType ===
                      'multiple'
                    "
                    label="行距倍数"
                  >
                    <ElInputNumber
                      v-model="
                        templateEditorForm.visualConfig.acknowledgement.title.lineHeightMultiple
                      "
                      :min="0.5"
                      :max="10"
                      :step="0.1"
                      controls-position="right"
                      @change="
                        syncStyleLineHeight(templateEditorForm.visualConfig.acknowledgement.title)
                      "
                    />
                  </ElFormItem>
                  <ElFormItem
                    v-if="
                      templateEditorForm.visualConfig.acknowledgement.title.lineHeightType ===
                        'fixed' ||
                      templateEditorForm.visualConfig.acknowledgement.title.lineHeightType ===
                        'minimum'
                    "
                    label="行距值 (磅)"
                  >
                    <ElInputNumber
                      v-model="
                        templateEditorForm.visualConfig.acknowledgement.title.lineHeightValue
                      "
                      :min="1"
                      :max="100"
                      controls-position="right"
                      @change="
                        syncStyleLineHeight(templateEditorForm.visualConfig.acknowledgement.title)
                      "
                    />
                  </ElFormItem>
                  <ElFormItem label="段前间距">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.acknowledgement.title.spaceBefore"
                      :min="0"
                      :max="100"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="段前单位">
                    <ElSelect
                      v-model="
                        templateEditorForm.visualConfig.acknowledgement.title.spaceBeforeUnit
                      "
                    >
                      <ElOption
                        v-for="option in spacingUnitOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="段后间距">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.acknowledgement.title.spaceAfter"
                      :min="0"
                      :max="100"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="段后单位">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.acknowledgement.title.spaceAfterUnit"
                    >
                      <ElOption
                        v-for="option in spacingUnitOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                </ElForm>
                <div class="template-switch-row">
                  <span>加粗</span>
                  <ElSwitch v-model="templateEditorForm.visualConfig.acknowledgement.title.bold" />
                  <span>斜体</span>
                  <ElSwitch
                    v-model="templateEditorForm.visualConfig.acknowledgement.title.italic"
                  />
                  <span>下划线</span>
                  <ElSwitch
                    v-model="templateEditorForm.visualConfig.acknowledgement.title.underline"
                  />
                </div>

                <div class="template-subtitle">致谢正文</div>
                <ElForm
                  :model="templateEditorForm.visualConfig.acknowledgement.body"
                  label-width="96px"
                  class="template-grid-form"
                >
                  <ElFormItem label="字体">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.acknowledgement.body.fontFamily"
                    >
                      <ElOption
                        v-for="option in fontFamilyOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="字号">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.acknowledgement.body.fontSize"
                    >
                      <ElOption
                        v-for="option in fontSizeOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="对齐方式">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.acknowledgement.body.alignment"
                    >
                      <ElOption
                        v-for="option in alignmentOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="行距类型">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.acknowledgement.body.lineHeightType"
                      @change="
                        syncStyleLineHeight(templateEditorForm.visualConfig.acknowledgement.body)
                      "
                    >
                      <ElOption
                        v-for="option in lineHeightTypeOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem
                    v-if="
                      templateEditorForm.visualConfig.acknowledgement.body.lineHeightType ===
                      'multiple'
                    "
                    label="行距倍数"
                  >
                    <ElInputNumber
                      v-model="
                        templateEditorForm.visualConfig.acknowledgement.body.lineHeightMultiple
                      "
                      :min="0.5"
                      :max="10"
                      :step="0.1"
                      controls-position="right"
                      @change="
                        syncStyleLineHeight(templateEditorForm.visualConfig.acknowledgement.body)
                      "
                    />
                  </ElFormItem>
                  <ElFormItem
                    v-if="
                      templateEditorForm.visualConfig.acknowledgement.body.lineHeightType ===
                        'fixed' ||
                      templateEditorForm.visualConfig.acknowledgement.body.lineHeightType ===
                        'minimum'
                    "
                    label="行距值 (磅)"
                  >
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.acknowledgement.body.lineHeightValue"
                      :min="1"
                      :max="100"
                      controls-position="right"
                      @change="
                        syncStyleLineHeight(templateEditorForm.visualConfig.acknowledgement.body)
                      "
                    />
                  </ElFormItem>
                  <ElFormItem label="首行缩进">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.acknowledgement.body.firstLineIndent"
                      :min="0"
                      :max="10"
                      :step="0.5"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="缩进单位">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.acknowledgement.body.indentUnit"
                    >
                      <ElOption
                        v-for="option in indentUnitOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="段前间距">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.acknowledgement.body.spaceBefore"
                      :min="0"
                      :max="100"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="段前单位">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.acknowledgement.body.spaceBeforeUnit"
                    >
                      <ElOption
                        v-for="option in spacingUnitOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="段后间距">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.acknowledgement.body.spaceAfter"
                      :min="0"
                      :max="100"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="段后单位">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.acknowledgement.body.spaceAfterUnit"
                    >
                      <ElOption
                        v-for="option in spacingUnitOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                </ElForm>
                <div class="template-switch-row">
                  <span>加粗</span>
                  <ElSwitch v-model="templateEditorForm.visualConfig.acknowledgement.body.bold" />
                  <span>斜体</span>
                  <ElSwitch v-model="templateEditorForm.visualConfig.acknowledgement.body.italic" />
                  <span>下划线</span>
                  <ElSwitch
                    v-model="templateEditorForm.visualConfig.acknowledgement.body.underline"
                  />
                </div>
              </div>
            </ElTabPane>

            <ElTabPane label="参考文献" name="references">
              <div class="template-tab-section">
                <div class="template-subtitle">参考文献标题</div>
                <ElForm
                  :model="templateEditorForm.visualConfig.references.title"
                  label-width="96px"
                  class="template-grid-form"
                >
                  <ElFormItem label="字体">
                    <ElSelect v-model="templateEditorForm.visualConfig.references.title.fontFamily">
                      <ElOption
                        v-for="option in fontFamilyOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="字号">
                    <ElSelect v-model="templateEditorForm.visualConfig.references.title.fontSize">
                      <ElOption
                        v-for="option in fontSizeOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="对齐方式">
                    <ElSelect v-model="templateEditorForm.visualConfig.references.title.alignment">
                      <ElOption
                        v-for="option in alignmentOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="行距类型">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.references.title.lineHeightType"
                      @change="
                        syncStyleLineHeight(templateEditorForm.visualConfig.references.title)
                      "
                    >
                      <ElOption
                        v-for="option in lineHeightTypeOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem
                    v-if="
                      templateEditorForm.visualConfig.references.title.lineHeightType === 'multiple'
                    "
                    label="行距倍数"
                  >
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.references.title.lineHeightMultiple"
                      :min="0.5"
                      :max="10"
                      :step="0.1"
                      controls-position="right"
                      @change="
                        syncStyleLineHeight(templateEditorForm.visualConfig.references.title)
                      "
                    />
                  </ElFormItem>
                  <ElFormItem
                    v-if="
                      templateEditorForm.visualConfig.references.title.lineHeightType === 'fixed' ||
                      templateEditorForm.visualConfig.references.title.lineHeightType === 'minimum'
                    "
                    label="行距值 (磅)"
                  >
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.references.title.lineHeightValue"
                      :min="1"
                      :max="100"
                      controls-position="right"
                      @change="
                        syncStyleLineHeight(templateEditorForm.visualConfig.references.title)
                      "
                    />
                  </ElFormItem>
                  <ElFormItem label="段前间距">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.references.title.spaceBefore"
                      :min="0"
                      :max="100"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="段前单位">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.references.title.spaceBeforeUnit"
                    >
                      <ElOption
                        v-for="option in spacingUnitOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="段后间距">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.references.title.spaceAfter"
                      :min="0"
                      :max="100"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="段后单位">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.references.title.spaceAfterUnit"
                    >
                      <ElOption
                        v-for="option in spacingUnitOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                </ElForm>
                <div class="template-switch-row">
                  <span>加粗</span>
                  <ElSwitch v-model="templateEditorForm.visualConfig.references.title.bold" />
                  <span>斜体</span>
                  <ElSwitch v-model="templateEditorForm.visualConfig.references.title.italic" />
                  <span>下划线</span>
                  <ElSwitch v-model="templateEditorForm.visualConfig.references.title.underline" />
                </div>

                <div class="template-subtitle">参考文献正文</div>
                <ElForm
                  :model="templateEditorForm.visualConfig.references.body"
                  label-width="96px"
                  class="template-grid-form"
                >
                  <ElFormItem label="字体">
                    <ElSelect v-model="templateEditorForm.visualConfig.references.body.fontFamily">
                      <ElOption
                        v-for="option in fontFamilyOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="字号">
                    <ElSelect v-model="templateEditorForm.visualConfig.references.body.fontSize">
                      <ElOption
                        v-for="option in fontSizeOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="对齐方式">
                    <ElSelect v-model="templateEditorForm.visualConfig.references.body.alignment">
                      <ElOption
                        v-for="option in alignmentOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="行距类型">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.references.body.lineHeightType"
                      @change="syncStyleLineHeight(templateEditorForm.visualConfig.references.body)"
                    >
                      <ElOption
                        v-for="option in lineHeightTypeOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem
                    v-if="
                      templateEditorForm.visualConfig.references.body.lineHeightType === 'multiple'
                    "
                    label="行距倍数"
                  >
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.references.body.lineHeightMultiple"
                      :min="0.5"
                      :max="10"
                      :step="0.1"
                      controls-position="right"
                      @change="syncStyleLineHeight(templateEditorForm.visualConfig.references.body)"
                    />
                  </ElFormItem>
                  <ElFormItem
                    v-if="
                      templateEditorForm.visualConfig.references.body.lineHeightType === 'fixed' ||
                      templateEditorForm.visualConfig.references.body.lineHeightType === 'minimum'
                    "
                    label="行距值 (磅)"
                  >
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.references.body.lineHeightValue"
                      :min="1"
                      :max="100"
                      controls-position="right"
                      @change="syncStyleLineHeight(templateEditorForm.visualConfig.references.body)"
                    />
                  </ElFormItem>
                  <ElFormItem label="段前间距">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.references.body.spaceBefore"
                      :min="0"
                      :max="100"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="段前单位">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.references.body.spaceBeforeUnit"
                    >
                      <ElOption
                        v-for="option in spacingUnitOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="段后间距">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.references.body.spaceAfter"
                      :min="0"
                      :max="100"
                      controls-position="right"
                    />
                  </ElFormItem>
                  <ElFormItem label="段后单位">
                    <ElSelect
                      v-model="templateEditorForm.visualConfig.references.body.spaceAfterUnit"
                    >
                      <ElOption
                        v-for="option in spacingUnitOptions"
                        :key="option.value"
                        :label="option.label"
                        :value="option.value"
                      />
                    </ElSelect>
                  </ElFormItem>
                  <ElFormItem label="悬挂缩进">
                    <ElInputNumber
                      v-model="templateEditorForm.visualConfig.references.body.hangingIndent"
                      :min="0"
                      :max="10"
                      :step="0.5"
                      controls-position="right"
                    />
                  </ElFormItem>
                </ElForm>
                <div class="template-switch-row">
                  <span>加粗</span>
                  <ElSwitch v-model="templateEditorForm.visualConfig.references.body.bold" />
                  <span>斜体</span>
                  <ElSwitch v-model="templateEditorForm.visualConfig.references.body.italic" />
                  <span>下划线</span>
                  <ElSwitch v-model="templateEditorForm.visualConfig.references.body.underline" />
                </div>
              </div>
            </ElTabPane>

            <ElTabPane label="高级配置" name="raw">
              <div class="template-tab-section">
                <div class="form-tip"
                  >这里展示合并后的模板 JSON（只读），用于核对结构是否完整。</div
                >
                <ElInput
                  :model-value="templateEditorMergedConfigText"
                  type="textarea"
                  :rows="16"
                  readonly
                />
              </div>
            </ElTabPane>
          </ElTabs>
        </div>

        <div class="template-editor-preview">
          <div class="template-preview-title">实时预览</div>
          <div class="template-paper" :style="previewPaperStyle(templateEditorForm.visualConfig)">
            <div
              class="template-preview-line"
              :style="
                previewTextStyle(templateEditorForm.visualConfig.headings.level1, {
                  noIndent: true,
                  pageBreakBefore: templateEditorForm.visualConfig.headings.level1.pageBreakBefore
                })
              "
            >
              {{ previewHeadingText(templateEditorForm.visualConfig, 'level1') }}
            </div>
            <div
              class="template-preview-line"
              :style="
                previewTextStyle(templateEditorForm.visualConfig.headings.level2, {
                  noIndent: true,
                  pageBreakBefore: templateEditorForm.visualConfig.headings.level2.pageBreakBefore
                })
              "
            >
              {{ previewHeadingText(templateEditorForm.visualConfig, 'level2') }}
            </div>
            <div
              class="template-preview-line"
              :style="
                previewTextStyle(templateEditorForm.visualConfig.headings.level3, {
                  noIndent: true,
                  pageBreakBefore: templateEditorForm.visualConfig.headings.level3.pageBreakBefore
                })
              "
            >
              {{ previewHeadingText(templateEditorForm.visualConfig, 'level3') }}
            </div>
            <div
              class="template-preview-line"
              :style="previewTextStyle(templateEditorForm.visualConfig.body)"
            >
              这是正文示例。通过左侧参数调节可实时查看排版变化，效果会用于论文大纲和正文生成。
            </div>
            <div
              class="template-preview-line"
              :style="
                previewTextStyle(templateEditorForm.visualConfig.references.body, {
                  noIndent: true,
                  hangingIndent: templateEditorForm.visualConfig.references.body.hangingIndent
                })
              "
            >
              [1] 李某某. 研究方法与应用[J]. 学术期刊, 2026(2): 1-10.
            </div>
          </div>
          <div class="template-editor-preview-summary">
            <div
              >编号：{{
                numberingStyleLabel(templateEditorForm.visualConfig.titleNumberingStyle)
              }}</div
            >
            <div>正文：{{ styleBrief(templateEditorForm.visualConfig.body) }}</div>
            <div>
              前置顺序：{{
                templateEditorForm.visualConfig.additional.frontMatterOrder === 'abstract_toc'
                  ? '摘要 → 目录 → 正文'
                  : '目录 → 摘要 → 正文'
              }}
            </div>
            <div
              >页眉：{{ templateEditorForm.visualConfig.headerFooter.header.content || '-' }}</div
            >
          </div>
        </div>
      </div>

      <template #footer>
        <ElSpace>
          <ElButton @click="templateEditorVisible = false">取消</ElButton>
          <ElButton type="primary" :loading="templateSaving" @click="saveTemplateEditor">
            保存
          </ElButton>
        </ElSpace>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import {
    computed,
    inject,
    onBeforeUnmount,
    onMounted,
    reactive,
    ref,
    type CSSProperties
  } from 'vue'
  import {
    ElMessage,
    ElMessageBox,
    type UploadFile,
    type UploadFiles,
    type UploadInstance,
    type UploadUserFile
  } from 'element-plus'
  import { Loading, UploadFilled, View } from '@element-plus/icons-vue'

  import {
    createYylwTemplate,
    deleteYylwTemplateCover,
    fetchYylwHistory,
    fetchYylwPrice,
    fetchYylwTemplateDetail,
    fetchYylwTemplateList,
    generateYylwOutline,
    generateYylwTitles,
    parseYylwTemplateFormat,
    parseYylwProposal,
    queryYylwStatus,
    submitYylwPaper,
    uploadYylwTemplateCover,
    updateYylwTemplate
  } from '@/api/lwxd/yylwapi'
  import { fetchHypzList } from '@/api/xtgl/sppz/hypzapi'

  import { yylwStoreKey, type YylwPageStore } from '../store'
  import {
    buildDefaultMajorOptions,
    extractMajorOptionsFromHypzRow,
    type MajorOption
  } from './paper/majorCatalog'
  import {
    buildCustomOutline,
    getChapterNumber,
    getSectionNumber,
    getSubsectionNumber,
    parseOutlineFromResponse,
    type CustomNumbering,
    type NumberingStyle,
    type OutlineChapter
  } from './paper/outlineUtils'

  interface TemplateRecord {
    id?: string | number
    template_id?: string | number
    name?: string
    config?: Record<string, any> | string | null
    isPublic?: boolean
    is_public?: boolean
    source?: string
    userId?: number | null
    user_id?: number | null
    updated_at?: string
    updatedAt?: string
    _rowKey?: string
    [key: string]: any
  }

  type TextAlign = 'left' | 'center' | 'right' | 'justify'
  type TemplateHeadingLevel = 'level1' | 'level2' | 'level3'
  type TemplateAbstractLang = 'chinese' | 'english'
  type TemplateLineHeightType = '1' | '1.5' | '2' | 'multiple' | 'fixed' | 'minimum'
  type TemplateSpacingUnit = '磅' | '行' | '厘米'
  type TemplateIndentUnit = '字符' | '厘米' | '磅'

  interface TemplateTextStyle {
    fontFamily: string
    fontSize: number
    bold: boolean
    italic: boolean
    underline: boolean
    alignment: TextAlign
    color: string
    lineHeight: number
    lineHeightType: TemplateLineHeightType
    lineHeightValue: number
    lineHeightMultiple: number
    lineSpacing: number
    firstLineIndent: number
    indentUnit: TemplateIndentUnit
    beforeSpacing: number
    afterSpacing: number
    spaceBefore: number
    spaceAfter: number
    spaceBeforeUnit: TemplateSpacingUnit
    spaceAfterUnit: TemplateSpacingUnit
  }

  interface TemplateHeadingStyle extends TemplateTextStyle {
    pageBreakBefore: boolean
  }

  interface TemplateCoverConfig {
    documentPath: string | null
    screenshotPath: string | null
    originalFilename: string | null
    placeholders: {
      title: string
      name: string
      major: string
    }
  }

  interface TemplateHeaderStyle {
    content: string
    fontFamily: string
    fontSize: number
    bold: boolean
    italic: boolean
    underline: boolean
    alignment: TextAlign
    showUnderline: boolean
    lineStyle: 'solid' | 'dashed' | 'double'
    lineWidth: number
    topMargin: number
  }

  interface TemplateFooterStyle {
    showPageNumber: boolean
    pageNumberFormat: string
    alignment: TextAlign
    bottomMargin: number
    fontFamily: string
    fontSize: number
  }

  interface TemplateTocStyle extends TemplateTextStyle {
    indent: number
  }

  interface TemplateVisualConfig {
    cover: TemplateCoverConfig
    margins: {
      preset: 'normal' | 'narrow' | 'moderate' | 'wide' | 'custom'
      top: number
      bottom: number
      left: number
      right: number
    }
    titleNumberingStyle: NumberingStyle
    customNumbering: {
      level1: string
      level2: string
      level3: string
    }
    headings: Record<TemplateHeadingLevel, TemplateHeadingStyle>
    body: TemplateTextStyle
    tableOfContents: {
      title: TemplateTocStyle
      level1: TemplateTocStyle
      level2: TemplateTocStyle
      level3: TemplateTocStyle
    }
    abstract: Record<
      TemplateAbstractLang,
      {
        title: TemplateTextStyle
        body: TemplateTextStyle
      }
    >
    headerFooter: {
      header: TemplateHeaderStyle
      footer: TemplateFooterStyle
    }
    tableFigure: {
      tableTitle: Pick<TemplateTextStyle, 'fontFamily' | 'fontSize' | 'bold' | 'alignment'>
      figureTitle: Pick<TemplateTextStyle, 'fontFamily' | 'fontSize' | 'bold' | 'alignment'>
      tableContent: Pick<TemplateTextStyle, 'fontFamily' | 'fontSize' | 'alignment'> & {
        headerBold: boolean
        headerBackground: 'light' | 'none'
      }
    }
    acknowledgement: {
      title: TemplateTextStyle
      body: TemplateTextStyle
    }
    references: {
      title: TemplateTextStyle
      body: TemplateTextStyle & { hangingIndent: number }
    }
    additional: {
      autoNumbering: boolean
      toc: boolean
      tocDepth: number
      customRules: string
      frontMatterOrder: 'toc_abstract' | 'abstract_toc'
      frontMatterPageNumber: 'roman' | 'arabic'
    }
  }

  interface TemplateEditorForm {
    id: string
    name: string
    isPublic: boolean
    visualConfig: TemplateVisualConfig
  }

  interface TemplatePreviewState {
    id: string
    name: string
    source: string
    isPublic: boolean
    canEdit: boolean
    config: Record<string, any> | null
    configText: string
    visualConfig: TemplateVisualConfig
    raw: TemplateRecord | null
  }

  interface PaperTaskRow {
    id?: number
    task_id: string
    title: string
    status: string
    progress: number
    message?: string
    task_type?: string
    with_taskbook?: boolean
    with_proposal?: boolean
    task_book_path?: string
    proposal_path?: string
    result_url?: string
    created_at?: string
    updated_at?: string
    updatedAt?: string
    download_expired?: boolean
    taskbook_download_expired?: boolean
    proposal_download_expired?: boolean
    [key: string]: any
  }

  const WORD_COUNT_OPTIONS = [3000, 5000, 6000, 8000, 10000, 12000, 15000, 20000]

  const s = inject(yylwStoreKey) as YylwPageStore | undefined
  if (!s) throw new Error('Yylw store missing')

  // 任务列表由统一的“任务列表卡片”展示，这里关闭本页内重复的“生成任务”卡片。
  const showInlineRecords = false
  const paperForm = s.paperForm as Record<string, any>
  const priceInfo = s.priceInfo as Record<string, any>
  const focusTaskListByType = s.focusTaskListByType as
    | ((taskType: string) => Promise<void>)
    | undefined
  const downloadTaskFile = s.downloadTaskFile as (
    payload: Record<string, any>,
    fallbackFileName: string
  ) => Promise<boolean>

  const proposalUploadRef = ref<UploadInstance>()

  const majorLoading = ref(false)
  const majorSearchText = ref('')
  const majorOptions = ref<MajorOption[]>(buildDefaultMajorOptions())

  const proposalFile = ref<File | null>(null)
  const proposalParsing = ref(false)
  const proposalError = ref('')

  const titleGenerating = ref(false)
  const generatedTitles = ref<string[]>([])
  const titleDialogVisible = ref(false)

  const outlineGenerating = ref(false)
  const outlineLevelDialogVisible = ref(false)
  const paperOutlineGenerated = ref(false)
  const outlineChapters = ref<OutlineChapter[]>([])

  const paperSubmitting = ref(false)
  const paperTasks = ref<PaperTaskRow[]>([])
  const syncingTaskId = ref('')

  const templateDialogVisible = ref(false)
  const templateLoading = ref(false)
  const templateKeyword = ref('')
  const templateFilter = ref<'all' | 'public' | 'personal'>('all')
  const templateList = ref<TemplateRecord[]>([])
  const selectedTemplateId = ref('')
  const selectedTemplate = ref<TemplateRecord | null>(null)
  const templateDetailLoading = ref(false)
  const templatePreviewVisible = ref(false)
  const templatePreviewState = ref<TemplatePreviewState>({
    id: '',
    name: '',
    source: '',
    isPublic: false,
    canEdit: false,
    config: null,
    configText: '{}',
    visualConfig: createDefaultTemplateVisualConfig(),
    raw: null
  })
  const templateEditorVisible = ref(false)
  const templateEditorMode = ref<'create' | 'edit'>('create')
  const templateEditorTab = ref<
    | 'cover'
    | 'margins'
    | 'headings'
    | 'body'
    | 'toc'
    | 'abstract'
    | 'headerFooter'
    | 'tableFigure'
    | 'acknowledgement'
    | 'references'
    | 'raw'
  >('cover')
  const headingEditorLevel = ref<TemplateHeadingLevel>('level1')
  const currentTocLevel = ref<TemplateHeadingLevel>('level1')
  const currentAbstractLang = ref<TemplateAbstractLang>('chinese')
  const templateEditorLoading = ref(false)
  const templateSaving = ref(false)
  const isUploadingCover = ref(false)
  const isParsingFormat = ref(false)
  const coverFileList = ref<UploadUserFile[]>([])
  const formatFileList = ref<UploadUserFile[]>([])
  const templateEditorRawConfig = ref<Record<string, any>>({})
  const templateEditorForm = reactive<TemplateEditorForm>({
    id: '',
    name: '',
    isPublic: false,
    visualConfig: createDefaultTemplateVisualConfig()
  })

  const pollTimerMap = new Map<string, number>()
  const removeTimerMap = new Map<string, number>()

  const servicePrices = reactive({
    paper: 1.2,
    taskbook: 5,
    proposal: 5,
    reduce_aigc: 8
  })
  const userRate = ref(1)

  function safeText(value: unknown) {
    return value == null ? '' : String(value).trim()
  }

  function toNumber(value: unknown, fallback = 0) {
    const n = Number(value)
    return Number.isFinite(n) ? n : fallback
  }

  const fontFamilyOptions = [
    { label: '黑体', value: 'SimHei, 黑体, "Microsoft YaHei", sans-serif' },
    { label: '宋体', value: 'SimSun, 宋体, STSong, serif' },
    { label: '楷体', value: 'KaiTi, 楷体, STKaiti, serif' },
    { label: '仿宋', value: 'FangSong, 仿宋, STFangsong, serif' },
    { label: '仿宋_GB2312', value: 'FangSong_GB2312, 仿宋_GB2312, FangSong, serif' },
    { label: '隶书', value: 'LiSu, 隶书, STLiti, serif' },
    { label: '微软雅黑', value: 'Microsoft YaHei, 微软雅黑, sans-serif' },
    { label: 'Times New Roman', value: 'Times New Roman, serif' },
    { label: 'Arial', value: 'Arial, sans-serif' }
  ] as const

  const fontSizeOptions: Array<{ label: string; value: number }> = [
    { value: 42, label: '初号 (42)' },
    { value: 36, label: '小初 (36)' },
    { value: 26, label: '一号 (26)' },
    { value: 24, label: '小一 (24)' },
    { value: 22, label: '二号 (22)' },
    { value: 18, label: '小二 (18)' },
    { value: 16, label: '三号 (16)' },
    { value: 15, label: '小三 (15)' },
    { value: 14, label: '四号 (14)' },
    { value: 12, label: '小四 (12)' },
    { value: 10.5, label: '五号 (10.5)' },
    { value: 9, label: '小五 (9)' }
  ]

  const alignmentOptions: Array<{ label: string; value: TextAlign }> = [
    { label: '左对齐', value: 'left' },
    { label: '居中', value: 'center' },
    { label: '右对齐', value: 'right' },
    { label: '两端对齐', value: 'justify' }
  ]

  const lineHeightTypeOptions: Array<{ label: string; value: TemplateLineHeightType }> = [
    { label: '单倍行距', value: '1' },
    { label: '1.5 倍行距', value: '1.5' },
    { label: '2 倍行距', value: '2' },
    { label: '多倍行距', value: 'multiple' },
    { label: '固定值', value: 'fixed' },
    { label: '最小值', value: 'minimum' }
  ]

  const spacingUnitOptions: Array<{ label: string; value: TemplateSpacingUnit }> = [
    { label: '磅', value: '磅' },
    { label: '行', value: '行' },
    { label: '厘米', value: '厘米' }
  ]

  const indentUnitOptions: Array<{ label: string; value: TemplateIndentUnit }> = [
    { label: '字符', value: '字符' },
    { label: '厘米', value: '厘米' },
    { label: '磅', value: '磅' }
  ]

  const abstractLangOptions: Array<{ label: string; value: TemplateAbstractLang }> = [
    { label: '中文摘要', value: 'chinese' },
    { label: '英文摘要', value: 'english' }
  ]

  const numberingStyleOptions: Array<{ label: string; value: NumberingStyle }> = [
    { label: '第X章（默认）', value: 'chapter' },
    { label: '一、二、三', value: 'chinese' },
    { label: '1. 2. 3.', value: 'number' },
    { label: '1、2、3、', value: 'number_chinese' },
    { label: '自定义', value: 'custom' }
  ]

  const headingLevelOptions: Array<{ label: string; value: TemplateHeadingLevel }> = [
    { label: '一级标题', value: 'level1' },
    { label: '二级标题', value: 'level2' },
    { label: '三级标题', value: 'level3' }
  ]
  const tocLevelOptions: Array<{ label: string; value: TemplateHeadingLevel }> = [
    { label: '一级目录', value: 'level1' },
    { label: '二级目录', value: 'level2' },
    { label: '三级目录', value: 'level3' }
  ]

  const marginPresets: Record<
    TemplateVisualConfig['margins']['preset'],
    TemplateVisualConfig['margins']
  > = {
    normal: { preset: 'normal', top: 2.54, right: 2.54, bottom: 2.54, left: 2.54 },
    narrow: { preset: 'narrow', top: 1.27, right: 1.27, bottom: 1.27, left: 1.27 },
    moderate: { preset: 'moderate', top: 2.54, right: 1.91, bottom: 2.54, left: 1.91 },
    wide: { preset: 'wide', top: 2.54, right: 5.08, bottom: 2.54, left: 5.08 },
    custom: { preset: 'custom', top: 2.54, right: 2.54, bottom: 2.54, left: 2.54 }
  }

  const pageNumberFormatOptions = [
    { label: '第 {n} 页', value: '第 {n} 页' },
    { label: '{n}', value: '{n}' },
    { label: '- {n} -', value: '- {n} -' },
    { label: 'Page {n}', value: 'Page {n}' }
  ]

  const headerLineStyleOptions = [
    { label: '实线', value: 'solid' },
    { label: '虚线', value: 'dashed' },
    { label: '双线', value: 'double' }
  ]

  const tableHeaderBgOptions = [
    { label: '浅灰底纹', value: 'light' },
    { label: '透明', value: 'none' }
  ]

  function asRecord(value: unknown): Record<string, any> {
    if (!value || typeof value !== 'object' || Array.isArray(value)) return {}
    return value as Record<string, any>
  }

  function pickRecord(...values: unknown[]) {
    for (const value of values) {
      if (value && typeof value === 'object' && !Array.isArray(value)) {
        return value as Record<string, any>
      }
    }
    return {}
  }

  function toBool(value: unknown, fallback = false) {
    if (typeof value === 'boolean') return value
    if (value === 1 || value === '1') return true
    if (value === 0 || value === '0') return false
    const text = safeText(value).toLowerCase()
    if (['true', 'yes', 'on', 'y'].includes(text)) return true
    if (['false', 'no', 'off', 'n'].includes(text)) return false
    return fallback
  }

  function clampNumber(value: unknown, min: number, max: number, fallback: number) {
    const n = toNumber(value, NaN)
    if (!Number.isFinite(n)) return fallback
    return Math.min(max, Math.max(min, n))
  }

  function deepCloneRecord<T>(source: T): T {
    const base = source ?? ({} as T)
    try {
      if (typeof structuredClone === 'function') {
        return structuredClone(base)
      }
      return JSON.parse(JSON.stringify(base))
    } catch {
      return JSON.parse(JSON.stringify(base ?? {}))
    }
  }

  function normalizeNumberingStyle(raw: unknown): NumberingStyle {
    const style = safeText(raw)
    if (['chapter', 'chinese', 'number', 'number_chinese', 'custom'].includes(style)) {
      return style as NumberingStyle
    }
    return 'chapter'
  }

  function normalizeAlignment(raw: unknown, fallback: TextAlign): TextAlign {
    const value = safeText(raw).toLowerCase()
    if (value === 'left' || value === 'center' || value === 'right' || value === 'justify') {
      return value
    }
    return fallback
  }

  function normalizeLineHeightType(
    raw: unknown,
    fallback: TemplateLineHeightType = '1.5'
  ): TemplateLineHeightType {
    const value = safeText(raw).toLowerCase()
    const normalized = value.replace(/lines?$/, '')
    if (normalized === '1' || normalized === '1.5' || normalized === '2') return normalized
    if (normalized === 'multiple') return 'multiple'
    if (normalized === 'fixed') return 'fixed'
    if (normalized === 'minimum') return 'minimum'
    return fallback
  }

  function normalizeSpacingUnit(
    raw: unknown,
    fallback: TemplateSpacingUnit = '磅'
  ): TemplateSpacingUnit {
    const value = safeText(raw)
    if (value === '磅' || value === '行' || value === '厘米') return value
    return fallback
  }

  function normalizeIndentUnit(
    raw: unknown,
    fallback: TemplateIndentUnit = '字符'
  ): TemplateIndentUnit {
    const value = safeText(raw)
    if (value === '字符' || value === '厘米' || value === '磅') return value
    return fallback
  }

  function resolveLineHeight(
    type: TemplateLineHeightType,
    multiple: number,
    valuePt: number,
    fallback = 1.5
  ) {
    if (type === '1' || type === '1.5' || type === '2') return Number(type)
    if (type === 'multiple') return clampNumber(multiple, 0.5, 10, fallback)
    if (type === 'fixed' || type === 'minimum') {
      return clampNumber(Number((valuePt / 16).toFixed(2)), 1, 5, fallback)
    }
    return fallback
  }

  function createTextStyle(partial: Partial<TemplateTextStyle> = {}): TemplateTextStyle {
    const lineHeightType = normalizeLineHeightType(partial.lineHeightType, '1.5')
    const lineHeightMultiple = clampNumber(partial.lineHeightMultiple, 0.5, 10, 1.5)
    const lineHeightValue = clampNumber(partial.lineHeightValue, 1, 100, 24)
    const lineHeight = clampNumber(
      partial.lineHeight,
      0.5,
      5,
      resolveLineHeight(lineHeightType, lineHeightMultiple, lineHeightValue, 1.5)
    )
    const before = clampNumber(partial.spaceBefore ?? partial.beforeSpacing, 0, 100, 0)
    const after = clampNumber(partial.spaceAfter ?? partial.afterSpacing, 0, 100, 0)
    return {
      fontFamily: 'SimSun, 宋体, STSong, serif',
      fontSize: 12,
      bold: false,
      italic: false,
      underline: false,
      alignment: 'left',
      color: '#000000',
      lineHeight,
      lineHeightType,
      lineHeightValue,
      lineHeightMultiple,
      lineSpacing: lineHeight,
      firstLineIndent: 2,
      indentUnit: normalizeIndentUnit(partial.indentUnit, '字符'),
      beforeSpacing: before,
      afterSpacing: after,
      spaceBefore: before,
      spaceAfter: after,
      spaceBeforeUnit: normalizeSpacingUnit(partial.spaceBeforeUnit, '磅'),
      spaceAfterUnit: normalizeSpacingUnit(partial.spaceAfterUnit, '磅'),
      ...partial
    }
  }

  function createHeadingStyle(partial: Partial<TemplateHeadingStyle> = {}): TemplateHeadingStyle {
    return {
      ...createTextStyle({
        fontFamily: '黑体',
        fontSize: 16,
        bold: true,
        alignment: 'center',
        firstLineIndent: 0
      }),
      pageBreakBefore: false,
      ...partial
    }
  }

  function createTocStyle(partial: Partial<TemplateTocStyle> = {}): TemplateTocStyle {
    return {
      ...createTextStyle({
        fontFamily: 'SimSun, 宋体, STSong, serif',
        fontSize: 12,
        bold: false,
        italic: false,
        underline: false,
        alignment: 'left',
        lineHeightType: '1.5',
        lineHeightMultiple: 1.5,
        lineHeightValue: 24,
        firstLineIndent: 0,
        indentUnit: '字符',
        spaceBefore: 0,
        spaceAfter: 0
      }),
      indent: 0,
      ...partial
    }
  }

  function createDefaultTemplateVisualConfig(): TemplateVisualConfig {
    const defaultMargins: TemplateVisualConfig['margins'] = {
      preset: 'normal',
      top: 2.54,
      right: 2.54,
      bottom: 2.54,
      left: 2.54
    }
    return {
      cover: {
        documentPath: null,
        screenshotPath: null,
        originalFilename: null,
        placeholders: {
          title: '[题目位置]',
          name: '[姓名位置]',
          major: '[专业位置]'
        }
      },
      margins: { ...defaultMargins },
      titleNumberingStyle: 'chapter',
      customNumbering: {
        level1: '第一章',
        level2: '1.1',
        level3: '1.1.1'
      },
      headings: {
        level1: createHeadingStyle({
          fontFamily: 'SimHei, 黑体, "Microsoft YaHei", sans-serif',
          fontSize: 18,
          alignment: 'center',
          lineHeightType: '1.5',
          lineHeightValue: 24,
          lineHeightMultiple: 1.5,
          spaceBefore: 12,
          spaceAfter: 6,
          firstLineIndent: 0,
          pageBreakBefore: true
        }),
        level2: createHeadingStyle({
          fontFamily: 'SimHei, 黑体, "Microsoft YaHei", sans-serif',
          fontSize: 16,
          alignment: 'left',
          lineHeightType: '1.5',
          lineHeightValue: 24,
          lineHeightMultiple: 1.5,
          spaceBefore: 6,
          spaceAfter: 6,
          firstLineIndent: 0
        }),
        level3: createHeadingStyle({
          fontFamily: 'SimHei, 黑体, "Microsoft YaHei", sans-serif',
          fontSize: 14,
          alignment: 'left',
          lineHeightType: '1.5',
          lineHeightValue: 24,
          lineHeightMultiple: 1.5,
          spaceBefore: 0,
          spaceAfter: 0,
          firstLineIndent: 0
        })
      },
      body: createTextStyle({
        fontFamily: 'SimSun, 宋体, STSong, serif',
        fontSize: 12,
        alignment: 'justify',
        lineHeightType: '1.5',
        lineHeightValue: 24,
        lineHeightMultiple: 1.5,
        spaceBefore: 0,
        spaceAfter: 0,
        firstLineIndent: 2
      }),
      tableOfContents: {
        title: createTocStyle({
          fontFamily: 'SimHei, 黑体, "Microsoft YaHei", sans-serif',
          fontSize: 18,
          bold: true,
          alignment: 'center',
          lineHeightType: '1.5',
          lineHeightValue: 24,
          lineHeightMultiple: 1.5,
          spaceBefore: 0,
          spaceAfter: 12
        }),
        level1: createTocStyle({ indent: 0 }),
        level2: createTocStyle({ indent: 2 }),
        level3: createTocStyle({ indent: 4 })
      },
      abstract: {
        chinese: {
          title: createTextStyle({
            fontFamily: 'SimHei, 黑体, "Microsoft YaHei", sans-serif',
            fontSize: 16,
            bold: true,
            alignment: 'center',
            lineHeightType: '1.5',
            lineHeightValue: 24,
            lineHeightMultiple: 1.5,
            spaceBefore: 0,
            spaceAfter: 12,
            firstLineIndent: 0
          }),
          body: createTextStyle({
            fontFamily: 'SimSun, 宋体, STSong, serif',
            fontSize: 12,
            alignment: 'justify',
            lineHeightType: '1.5',
            lineHeightValue: 24,
            lineHeightMultiple: 1.5,
            spaceBefore: 0,
            spaceAfter: 0,
            firstLineIndent: 2
          })
        },
        english: {
          title: createTextStyle({
            fontFamily: 'Times New Roman, serif',
            fontSize: 16,
            bold: true,
            alignment: 'center',
            lineHeightType: '1.5',
            lineHeightValue: 24,
            lineHeightMultiple: 1.5,
            spaceBefore: 0,
            spaceAfter: 12,
            firstLineIndent: 0
          }),
          body: createTextStyle({
            fontFamily: 'Times New Roman, serif',
            fontSize: 12,
            alignment: 'justify',
            lineHeightType: '1.5',
            lineHeightValue: 24,
            lineHeightMultiple: 1.5,
            spaceBefore: 0,
            spaceAfter: 0,
            firstLineIndent: 0
          })
        }
      },
      headerFooter: {
        header: {
          content: '毕业论文',
          fontFamily: 'SimSun, 宋体, STSong, serif',
          fontSize: 10.5,
          bold: false,
          italic: false,
          underline: false,
          alignment: 'center',
          showUnderline: true,
          lineStyle: 'solid',
          lineWidth: 1,
          topMargin: 1.5
        },
        footer: {
          showPageNumber: true,
          pageNumberFormat: '第 {n} 页',
          alignment: 'center',
          bottomMargin: 1.75,
          fontFamily: 'SimSun, 宋体, STSong, serif',
          fontSize: 10.5
        }
      },
      tableFigure: {
        tableTitle: {
          fontFamily: 'SimHei, 黑体, "Microsoft YaHei", sans-serif',
          fontSize: 10.5,
          bold: true,
          alignment: 'center'
        },
        figureTitle: {
          fontFamily: 'SimHei, 黑体, "Microsoft YaHei", sans-serif',
          fontSize: 10.5,
          bold: true,
          alignment: 'center'
        },
        tableContent: {
          fontFamily: 'SimSun, 宋体, STSong, serif',
          fontSize: 10.5,
          alignment: 'center',
          headerBold: true,
          headerBackground: 'light'
        }
      },
      acknowledgement: {
        title: createTextStyle({
          fontFamily: 'SimHei, 黑体, "Microsoft YaHei", sans-serif',
          fontSize: 18,
          bold: true,
          alignment: 'center',
          lineHeightType: '1.5',
          lineHeightValue: 24,
          lineHeightMultiple: 1.5,
          spaceBefore: 0,
          spaceAfter: 12,
          firstLineIndent: 0
        }),
        body: createTextStyle({
          fontFamily: 'SimSun, 宋体, STSong, serif',
          fontSize: 12,
          alignment: 'justify',
          lineHeightType: '1.5',
          lineHeightValue: 24,
          lineHeightMultiple: 1.5,
          spaceBefore: 0,
          spaceAfter: 0,
          firstLineIndent: 2
        })
      },
      references: {
        title: createTextStyle({
          fontFamily: 'SimHei, 黑体, "Microsoft YaHei", sans-serif',
          fontSize: 18,
          bold: true,
          alignment: 'center',
          lineHeightType: '1.5',
          lineHeightValue: 24,
          lineHeightMultiple: 1.5,
          spaceBefore: 0,
          spaceAfter: 12,
          firstLineIndent: 0
        }),
        body: {
          ...createTextStyle({
            fontFamily: 'SimSun, 宋体, STSong, serif',
            fontSize: 10.5,
            alignment: 'left',
            lineHeightType: '1.5',
            lineHeightValue: 24,
            lineHeightMultiple: 1.5,
            spaceBefore: 0,
            spaceAfter: 0,
            firstLineIndent: 0
          }),
          hangingIndent: 2
        }
      },
      additional: {
        autoNumbering: true,
        toc: true,
        tocDepth: 3,
        customRules: '',
        frontMatterOrder: 'toc_abstract',
        frontMatterPageNumber: 'roman'
      }
    }
  }

  function parseLineHeight(source: Record<string, any>, fallback: number) {
    const type = normalizeLineHeightType(source.lineHeightType, '1.5')
    if (type === 'multiple') {
      return clampNumber(source.lineHeightMultiple, 0.5, 10, fallback)
    }
    if (type === 'fixed' || type === 'minimum') {
      const px = clampNumber(source.lineHeightValue, 1, 100, fallback * 16)
      return clampNumber(Number((px / 16).toFixed(2)), 1, 5, fallback)
    }
    if (type === '1' || type === '1.5' || type === '2') return Number(type)
    return clampNumber(source.lineHeight, 0.5, 5, fallback)
  }

  function readTextStyle(sourceRaw: unknown, fallback: TemplateTextStyle): TemplateTextStyle {
    const source = asRecord(sourceRaw)
    const lineHeightType = normalizeLineHeightType(source.lineHeightType, fallback.lineHeightType)
    const lineHeightMultiple = clampNumber(
      source.lineHeightMultiple,
      0.5,
      10,
      fallback.lineHeightMultiple
    )
    const lineHeightValue = clampNumber(source.lineHeightValue, 1, 100, fallback.lineHeightValue)
    const beforeSpacing = clampNumber(
      source.beforeSpacing ?? source.spacingBefore ?? source.spaceBefore,
      0,
      100,
      fallback.beforeSpacing
    )
    const afterSpacing = clampNumber(
      source.afterSpacing ?? source.spacingAfter ?? source.spaceAfter,
      0,
      100,
      fallback.afterSpacing
    )
    const lineHeight = clampNumber(
      parseLineHeight(
        {
          ...source,
          lineHeightType,
          lineHeightMultiple,
          lineHeightValue
        },
        fallback.lineHeight
      ),
      0.5,
      5,
      fallback.lineHeight
    )
    return {
      fontFamily:
        safeText(source.fontFamily || source.font || fallback.fontFamily) || fallback.fontFamily,
      fontSize: clampNumber(source.fontSize, 8, 72, fallback.fontSize),
      bold: toBool(source.bold, fallback.bold),
      italic: toBool(source.italic, fallback.italic),
      underline: toBool(source.underline, fallback.underline),
      alignment: normalizeAlignment(source.alignment || source.align, fallback.alignment),
      color: safeText(source.color || fallback.color) || fallback.color,
      lineHeight,
      lineHeightType,
      lineHeightValue,
      lineHeightMultiple,
      lineSpacing: lineHeight,
      firstLineIndent: clampNumber(
        source.firstLineIndent ?? source.indent ?? source.first_line_indent,
        0,
        8,
        fallback.firstLineIndent
      ),
      indentUnit: normalizeIndentUnit(source.indentUnit, fallback.indentUnit),
      beforeSpacing,
      afterSpacing,
      spaceBefore: beforeSpacing,
      spaceAfter: afterSpacing,
      spaceBeforeUnit: normalizeSpacingUnit(source.spaceBeforeUnit, fallback.spaceBeforeUnit),
      spaceAfterUnit: normalizeSpacingUnit(source.spaceAfterUnit, fallback.spaceAfterUnit)
    }
  }

  function readHeadingStyle(
    sourceRaw: unknown,
    fallback: TemplateHeadingStyle
  ): TemplateHeadingStyle {
    const source = asRecord(sourceRaw)
    return {
      ...readTextStyle(source, fallback),
      pageBreakBefore: toBool(
        source.pageBreakBefore ?? source.page_break_before,
        fallback.pageBreakBefore
      )
    }
  }

  function readTocStyle(sourceRaw: unknown, fallback: TemplateTocStyle): TemplateTocStyle {
    const source = asRecord(sourceRaw)
    return {
      ...readTextStyle(source, fallback),
      indent: clampNumber(source.indent ?? source.firstLineIndent, 0, 12, fallback.indent),
      firstLineIndent: 0
    }
  }

  function readHeaderStyle(sourceRaw: unknown, fallback: TemplateHeaderStyle): TemplateHeaderStyle {
    const source = asRecord(sourceRaw)
    const lineStyleRaw = safeText(source.lineStyle).toLowerCase()
    const lineStyle: TemplateHeaderStyle['lineStyle'] =
      lineStyleRaw === 'dashed' || lineStyleRaw === 'double' || lineStyleRaw === 'solid'
        ? lineStyleRaw
        : fallback.lineStyle
    return {
      content: safeText(source.content || fallback.content),
      fontFamily: safeText(source.fontFamily || fallback.fontFamily) || fallback.fontFamily,
      fontSize: clampNumber(source.fontSize, 6, 36, fallback.fontSize),
      bold: toBool(source.bold, fallback.bold),
      italic: toBool(source.italic, fallback.italic),
      underline: toBool(source.underline, fallback.underline),
      alignment: normalizeAlignment(source.alignment, fallback.alignment),
      showUnderline: toBool(source.showUnderline, fallback.showUnderline),
      lineStyle,
      lineWidth: clampNumber(source.lineWidth, 0.5, 5, fallback.lineWidth),
      topMargin: clampNumber(source.topMargin, 0.5, 6, fallback.topMargin)
    }
  }

  function readFooterStyle(sourceRaw: unknown, fallback: TemplateFooterStyle): TemplateFooterStyle {
    const source = asRecord(sourceRaw)
    return {
      showPageNumber: toBool(source.showPageNumber, fallback.showPageNumber),
      pageNumberFormat: safeText(source.pageNumberFormat || fallback.pageNumberFormat),
      alignment: normalizeAlignment(source.alignment, fallback.alignment),
      bottomMargin: clampNumber(source.bottomMargin, 0.5, 6, fallback.bottomMargin),
      fontFamily: safeText(source.fontFamily || fallback.fontFamily) || fallback.fontFamily,
      fontSize: clampNumber(source.fontSize, 6, 36, fallback.fontSize)
    }
  }

  function normalizeTemplateVisualConfig(
    configRaw: Record<string, any> | null
  ): TemplateVisualConfig {
    const fallback = createDefaultTemplateVisualConfig()
    const config = asRecord(configRaw)

    const cover = pickRecord(config.cover)
    const margins = pickRecord(config.margins, config.pageMargins, config.page_margin)
    const customNumbering = pickRecord(config.customNumbering, config.custom_numbering)

    const headingRoot = pickRecord(config.headings, config.headingStyles, config.heading_styles)
    const bodyRoot = pickRecord(config.body, config.paragraph, config.textBody)
    const abstractRoot = pickRecord(config.abstract, config.summary)
    const abstractChinese = pickRecord(abstractRoot.chinese, abstractRoot.cn, abstractRoot.zh)
    const abstractEnglish = pickRecord(abstractRoot.english, abstractRoot.en)
    const tocRoot = pickRecord(config.tableOfContents, config.toc)
    const headerFooterRoot = pickRecord(config.headerFooter, config.header_footer)
    const tableFigureRoot = pickRecord(config.tableFigure, config.table_figure)
    const additionalRoot = pickRecord(config.additional, config.extra, config.frontMatter)
    const acknowledgementRoot = pickRecord(
      config.acknowledgement,
      config.acknowledgment,
      config.thanks
    )
    const referencesRoot = pickRecord(config.references, config.reference, config.bibliography)

    const refsBodyFallback = fallback.references.body
    const refsBodySource = pickRecord(referencesRoot.body, referencesRoot.items)
    const refsBodyStyle = readTextStyle(refsBodySource, refsBodyFallback)

    return {
      cover: {
        documentPath: safeText(cover.documentPath) || fallback.cover.documentPath,
        screenshotPath: safeText(cover.screenshotPath) || fallback.cover.screenshotPath,
        originalFilename: safeText(cover.originalFilename) || fallback.cover.originalFilename,
        placeholders: {
          title: safeText(cover?.placeholders?.title) || fallback.cover.placeholders.title,
          name: safeText(cover?.placeholders?.name) || fallback.cover.placeholders.name,
          major: safeText(cover?.placeholders?.major) || fallback.cover.placeholders.major
        }
      },
      margins: {
        preset: (safeText(margins.preset) as TemplateVisualConfig['margins']['preset']) || 'custom',
        top: clampNumber(margins.top ?? margins.marginTop, 0.5, 6, fallback.margins.top),
        right: clampNumber(margins.right ?? margins.marginRight, 0.5, 6, fallback.margins.right),
        bottom: clampNumber(
          margins.bottom ?? margins.marginBottom,
          0.5,
          6,
          fallback.margins.bottom
        ),
        left: clampNumber(margins.left ?? margins.marginLeft, 0.5, 6, fallback.margins.left)
      },
      titleNumberingStyle: normalizeNumberingStyle(config.titleNumberingStyle),
      customNumbering: {
        level1: safeText(customNumbering.level1 || fallback.customNumbering.level1),
        level2: safeText(customNumbering.level2 || fallback.customNumbering.level2),
        level3: safeText(customNumbering.level3 || fallback.customNumbering.level3)
      },
      headings: {
        level1: readHeadingStyle(
          pickRecord(headingRoot.level1, headingRoot.h1, headingRoot['1'], config.heading1),
          fallback.headings.level1
        ),
        level2: readHeadingStyle(
          pickRecord(headingRoot.level2, headingRoot.h2, headingRoot['2'], config.heading2),
          fallback.headings.level2
        ),
        level3: readHeadingStyle(
          pickRecord(headingRoot.level3, headingRoot.h3, headingRoot['3'], config.heading3),
          fallback.headings.level3
        )
      },
      body: readTextStyle(bodyRoot, fallback.body),
      tableOfContents: {
        title: readTocStyle(
          pickRecord(tocRoot.title, tocRoot.heading),
          fallback.tableOfContents.title
        ),
        level1: readTocStyle(
          pickRecord(tocRoot.level1, tocRoot.h1, tocRoot['1']),
          fallback.tableOfContents.level1
        ),
        level2: readTocStyle(
          pickRecord(tocRoot.level2, tocRoot.h2, tocRoot['2']),
          fallback.tableOfContents.level2
        ),
        level3: readTocStyle(
          pickRecord(tocRoot.level3, tocRoot.h3, tocRoot['3']),
          fallback.tableOfContents.level3
        )
      },
      abstract: {
        chinese: {
          title: readTextStyle(
            pickRecord(abstractChinese.title, abstractChinese.heading),
            fallback.abstract.chinese.title
          ),
          body: readTextStyle(
            pickRecord(abstractChinese.body, abstractChinese.content),
            fallback.abstract.chinese.body
          )
        },
        english: {
          title: readTextStyle(
            pickRecord(abstractEnglish.title, abstractEnglish.heading),
            fallback.abstract.english.title
          ),
          body: readTextStyle(
            pickRecord(abstractEnglish.body, abstractEnglish.content),
            fallback.abstract.english.body
          )
        }
      },
      headerFooter: {
        header: readHeaderStyle(pickRecord(headerFooterRoot.header), fallback.headerFooter.header),
        footer: readFooterStyle(pickRecord(headerFooterRoot.footer), fallback.headerFooter.footer)
      },
      tableFigure: {
        tableTitle: {
          fontFamily:
            safeText(tableFigureRoot?.tableTitle?.fontFamily) ||
            fallback.tableFigure.tableTitle.fontFamily,
          fontSize: clampNumber(
            tableFigureRoot?.tableTitle?.fontSize,
            6,
            36,
            fallback.tableFigure.tableTitle.fontSize
          ),
          bold: toBool(tableFigureRoot?.tableTitle?.bold, fallback.tableFigure.tableTitle.bold),
          alignment: normalizeAlignment(
            tableFigureRoot?.tableTitle?.alignment,
            fallback.tableFigure.tableTitle.alignment
          )
        },
        figureTitle: {
          fontFamily:
            safeText(tableFigureRoot?.figureTitle?.fontFamily) ||
            fallback.tableFigure.figureTitle.fontFamily,
          fontSize: clampNumber(
            tableFigureRoot?.figureTitle?.fontSize,
            6,
            36,
            fallback.tableFigure.figureTitle.fontSize
          ),
          bold: toBool(tableFigureRoot?.figureTitle?.bold, fallback.tableFigure.figureTitle.bold),
          alignment: normalizeAlignment(
            tableFigureRoot?.figureTitle?.alignment,
            fallback.tableFigure.figureTitle.alignment
          )
        },
        tableContent: {
          fontFamily:
            safeText(tableFigureRoot?.tableContent?.fontFamily) ||
            fallback.tableFigure.tableContent.fontFamily,
          fontSize: clampNumber(
            tableFigureRoot?.tableContent?.fontSize,
            6,
            36,
            fallback.tableFigure.tableContent.fontSize
          ),
          alignment: normalizeAlignment(
            tableFigureRoot?.tableContent?.alignment,
            fallback.tableFigure.tableContent.alignment
          ),
          headerBold: toBool(
            tableFigureRoot?.tableContent?.headerBold,
            fallback.tableFigure.tableContent.headerBold
          ),
          headerBackground:
            safeText(tableFigureRoot?.tableContent?.headerBackground) === 'none' ? 'none' : 'light'
        }
      },
      acknowledgement: {
        title: readTextStyle(
          pickRecord(acknowledgementRoot.title, acknowledgementRoot.heading),
          fallback.acknowledgement.title
        ),
        body: readTextStyle(
          pickRecord(acknowledgementRoot.body, acknowledgementRoot.content),
          fallback.acknowledgement.body
        )
      },
      references: {
        title: readTextStyle(
          pickRecord(referencesRoot.title, referencesRoot.heading),
          fallback.references.title
        ),
        body: {
          ...refsBodyStyle,
          hangingIndent: clampNumber(
            refsBodySource.hangingIndent ?? refsBodySource.hanging_indent,
            0,
            8,
            refsBodyFallback.hangingIndent
          )
        }
      },
      additional: {
        autoNumbering: toBool(additionalRoot.autoNumbering, fallback.additional.autoNumbering),
        toc: toBool(additionalRoot.toc, fallback.additional.toc),
        tocDepth: clampNumber(additionalRoot.tocDepth, 1, 6, fallback.additional.tocDepth),
        customRules: safeText(additionalRoot.customRules || fallback.additional.customRules),
        frontMatterOrder:
          safeText(additionalRoot.frontMatterOrder) === 'abstract_toc'
            ? 'abstract_toc'
            : 'toc_abstract',
        frontMatterPageNumber:
          safeText(additionalRoot.frontMatterPageNumber) === 'arabic' ? 'arabic' : 'roman'
      }
    }
  }

  function toPlainTextStyle(style: TemplateTextStyle) {
    const lineHeight = resolveStyleLineHeight(style)
    const spaceBefore = clampNumber(style.spaceBefore ?? style.beforeSpacing, 0, 100, 0)
    const spaceAfter = clampNumber(style.spaceAfter ?? style.afterSpacing, 0, 100, 0)
    return {
      fontFamily: style.fontFamily,
      fontSize: style.fontSize,
      bold: style.bold,
      italic: style.italic,
      underline: style.underline,
      alignment: style.alignment,
      color: style.color,
      lineHeight,
      lineSpacing: lineHeight,
      lineHeightType: style.lineHeightType,
      lineHeightValue: style.lineHeightValue,
      lineHeightMultiple: style.lineHeightMultiple,
      firstLineIndent: style.firstLineIndent,
      indentUnit: style.indentUnit,
      beforeSpacing: spaceBefore,
      afterSpacing: spaceAfter,
      spaceBefore,
      spaceAfter,
      spaceBeforeUnit: style.spaceBeforeUnit,
      spaceAfterUnit: style.spaceAfterUnit
    }
  }

  function toPlainHeadingStyle(style: TemplateHeadingStyle) {
    return {
      ...toPlainTextStyle(style),
      pageBreakBefore: style.pageBreakBefore
    }
  }

  function toPlainTocStyle(style: TemplateTocStyle) {
    return {
      ...toPlainTextStyle(style),
      indent: style.indent
    }
  }

  function deepMergeConfig(target: Record<string, any>, source: Record<string, any>) {
    const result = deepCloneRecord(target || {})
    Object.keys(source || {}).forEach((key) => {
      const sourceValue = source[key]
      const targetValue = result[key]
      if (
        sourceValue &&
        typeof sourceValue === 'object' &&
        !Array.isArray(sourceValue) &&
        targetValue &&
        typeof targetValue === 'object' &&
        !Array.isArray(targetValue)
      ) {
        result[key] = deepMergeConfig(targetValue, sourceValue)
      } else {
        result[key] = sourceValue
      }
    })
    return result
  }

  function buildTemplateConfigPayload(
    baseConfig: Record<string, any>,
    visualConfig: TemplateVisualConfig
  ) {
    const payload = deepCloneRecord<Record<string, any>>(baseConfig || {})
    payload.cover = deepCloneRecord(visualConfig.cover)
    payload.titleNumberingStyle = visualConfig.titleNumberingStyle
    payload.customNumbering = { ...visualConfig.customNumbering }
    payload.margins = { ...visualConfig.margins }
    payload.headings = {
      ...pickRecord(payload.headings),
      level1: toPlainHeadingStyle(visualConfig.headings.level1),
      level2: toPlainHeadingStyle(visualConfig.headings.level2),
      level3: toPlainHeadingStyle(visualConfig.headings.level3)
    }
    payload.body = toPlainTextStyle(visualConfig.body)
    payload.tableOfContents = {
      ...pickRecord(payload.tableOfContents),
      title: toPlainTocStyle(visualConfig.tableOfContents.title),
      level1: toPlainTocStyle(visualConfig.tableOfContents.level1),
      level2: toPlainTocStyle(visualConfig.tableOfContents.level2),
      level3: toPlainTocStyle(visualConfig.tableOfContents.level3)
    }
    payload.abstract = {
      ...pickRecord(payload.abstract),
      chinese: {
        title: toPlainTextStyle(visualConfig.abstract.chinese.title),
        body: toPlainTextStyle(visualConfig.abstract.chinese.body)
      },
      english: {
        title: toPlainTextStyle(visualConfig.abstract.english.title),
        body: toPlainTextStyle(visualConfig.abstract.english.body)
      }
    }
    payload.abstract.zh = deepCloneRecord(payload.abstract.chinese)
    payload.abstract.en = deepCloneRecord(payload.abstract.english)
    payload.headerFooter = {
      ...pickRecord(payload.headerFooter),
      header: deepCloneRecord(visualConfig.headerFooter.header),
      footer: deepCloneRecord(visualConfig.headerFooter.footer)
    }
    payload.tableFigure = {
      ...pickRecord(payload.tableFigure),
      tableTitle: deepCloneRecord(visualConfig.tableFigure.tableTitle),
      figureTitle: deepCloneRecord(visualConfig.tableFigure.figureTitle),
      tableContent: deepCloneRecord(visualConfig.tableFigure.tableContent)
    }
    payload.acknowledgement = {
      ...pickRecord(payload.acknowledgement),
      title: toPlainTextStyle(visualConfig.acknowledgement.title),
      body: toPlainTextStyle(visualConfig.acknowledgement.body)
    }
    payload.references = {
      ...pickRecord(payload.references),
      title: toPlainTextStyle(visualConfig.references.title),
      body: {
        ...toPlainTextStyle(visualConfig.references.body),
        hangingIndent: visualConfig.references.body.hangingIndent
      }
    }
    payload.additional = {
      ...pickRecord(payload.additional),
      ...deepCloneRecord(visualConfig.additional)
    }
    return payload
  }

  const currentHeadingStyle = computed<TemplateHeadingStyle>(
    () => templateEditorForm.visualConfig.headings[headingEditorLevel.value]
  )
  const currentTocStyle = computed<TemplateTocStyle>(
    () => templateEditorForm.visualConfig.tableOfContents[currentTocLevel.value]
  )
  const currentAbstractStyle = computed(
    () => templateEditorForm.visualConfig.abstract[currentAbstractLang.value]
  )

  const templateEditorMergedConfigText = computed(() =>
    configToText(
      buildTemplateConfigPayload(templateEditorRawConfig.value, templateEditorForm.visualConfig)
    )
  )

  function alignmentLabel(value: TextAlign) {
    return alignmentOptions.find((option) => option.value === value)?.label || '左对齐'
  }

  function styleBrief(style: TemplateTextStyle) {
    const trait: string[] = []
    if (style.bold) trait.push('加粗')
    if (style.italic) trait.push('斜体')
    if (style.underline) trait.push('下划线')
    const traitText = trait.length > 0 ? ` / ${trait.join('、')}` : ''
    return `${style.fontFamily} ${style.fontSize}pt / ${alignmentLabel(style.alignment)} / 行距${resolveStyleLineHeight(style)}${traitText}`
  }

  function numberingStyleLabel(style: NumberingStyle) {
    return numberingStyleOptions.find((option) => option.value === style)?.label || '第X章（默认）'
  }

  function applyMarginPreset(type: TemplateVisualConfig['margins']['preset']) {
    const preset = marginPresets[type]
    if (!preset) return
    templateEditorForm.visualConfig.margins.preset = type
    templateEditorForm.visualConfig.margins.top = preset.top
    templateEditorForm.visualConfig.margins.right = preset.right
    templateEditorForm.visualConfig.margins.bottom = preset.bottom
    templateEditorForm.visualConfig.margins.left = preset.left
  }

  function setMarginCustom() {
    templateEditorForm.visualConfig.margins.preset = 'custom'
  }

  function resolveStyleLineHeight(style: TemplateTextStyle) {
    return resolveLineHeight(
      style.lineHeightType,
      style.lineHeightMultiple,
      style.lineHeightValue,
      style.lineHeight
    )
  }

  function syncStyleLineHeight(style: TemplateTextStyle) {
    const lineHeight = resolveStyleLineHeight(style)
    style.lineHeight = lineHeight
    style.lineSpacing = lineHeight
    style.beforeSpacing = style.spaceBefore
    style.afterSpacing = style.spaceAfter
  }

  function syncTocStyleLineHeight(style: TemplateTocStyle) {
    syncStyleLineHeight(style)
    style.firstLineIndent = 0
  }

  function indentCss(value: number, unit: TemplateIndentUnit) {
    if (unit === '厘米') return `${value}cm`
    if (unit === '磅') return `${value}pt`
    return `${value}em`
  }

  function spacingCss(value: number, unit: TemplateSpacingUnit) {
    if (unit === '行') return `${value}em`
    if (unit === '厘米') return `${value}cm`
    return `${value}pt`
  }

  function previewPaperStyle(config: TemplateVisualConfig): CSSProperties {
    return {
      paddingTop: `${config.margins.top}cm`,
      paddingRight: `${config.margins.right}cm`,
      paddingBottom: `${config.margins.bottom}cm`,
      paddingLeft: `${config.margins.left}cm`
    }
  }

  function previewTextStyle(
    style: TemplateTextStyle,
    options: { noIndent?: boolean; hangingIndent?: number; pageBreakBefore?: boolean } = {}
  ): CSSProperties {
    const noIndent = !!options.noIndent
    const hangingIndent = clampNumber(options.hangingIndent, 0, 8, 0)
    const lineHeight = resolveStyleLineHeight(style)
    const before = clampNumber(style.spaceBefore ?? style.beforeSpacing, 0, 100, 0)
    const after = clampNumber(style.spaceAfter ?? style.afterSpacing, 0, 100, 0)
    const indent = indentCss(style.firstLineIndent, style.indentUnit)
    return {
      fontFamily: style.fontFamily,
      fontSize: `${style.fontSize}pt`,
      fontWeight: style.bold ? 700 : 400,
      fontStyle: style.italic ? 'italic' : 'normal',
      textDecoration: style.underline ? 'underline' : 'none',
      color: style.color,
      textAlign: style.alignment,
      lineHeight: String(lineHeight),
      marginTop: spacingCss(before, style.spaceBeforeUnit),
      marginBottom: spacingCss(after, style.spaceAfterUnit),
      textIndent: hangingIndent > 0 ? `-${hangingIndent}em` : noIndent ? '0em' : indent,
      paddingLeft: hangingIndent > 0 ? `${hangingIndent}em` : undefined,
      breakBefore: options.pageBreakBefore ? 'page' : undefined
    }
  }

  function previewHeadingText(config: TemplateVisualConfig, level: TemplateHeadingLevel) {
    if (level === 'level1') {
      return `${getChapterNumber(0, config.titleNumberingStyle, config.customNumbering)} 绪论`
    }
    if (level === 'level2') {
      return `${getSectionNumber(0, 0, config.titleNumberingStyle, config.customNumbering)} 研究背景`
    }
    return `${getSubsectionNumber(0, 0, 0, config.titleNumberingStyle, config.customNumbering)} 问题提出`
  }

  function unwrapData<T = Record<string, any>>(payload: any): T {
    if (payload && typeof payload === 'object' && 'data' in payload) {
      const data = payload.data
      return (data ?? payload) as T
    }
    return (payload ?? {}) as T
  }

  function cloneDefaultValue<T>(value: T) {
    if (Array.isArray(value)) return [...value] as T
    if (value && typeof value === 'object') return { ...(value as Record<string, any>) } as T
    return value
  }

  const paperFormDefaults: Record<string, any> = {
    title: '',
    subject_type: 'auto',
    sub_category: '',
    word_count: 6000,
    major: '',
    requirements: '',
    custom_outline: '',
    enable_chart: true,
    enable_table: true,
    enable_appendix: false,
    enable_citation: false,
    custom_references: '',
    generate_task_book: false,
    generate_proposal: false,
    reduce_aigc: false,
    template_config: null
  }

  function ensurePaperDefaults(forceReset = false) {
    Object.entries(paperFormDefaults).forEach(([key, value]) => {
      if (
        forceReset ||
        paperForm[key] === undefined ||
        paperForm[key] === null ||
        (typeof paperForm[key] === 'number' && !Number.isFinite(paperForm[key]))
      ) {
        paperForm[key] = cloneDefaultValue(value)
      }
    })
    if (!WORD_COUNT_OPTIONS.includes(toNumber(paperForm.word_count, 0))) {
      paperForm.word_count = 6000
    }
  }

  function normalizeServiceKey(raw: unknown) {
    const key = safeText(raw).toLowerCase()
    if (!key) return ''
    if (key === 'task_book') return 'taskbook'
    if (key === 'aigc' || key === 'reduceaigc' || key === 'reduce-aigc') return 'reduce_aigc'
    if (key === 'paper' || key === 'taskbook' || key === 'proposal' || key === 'reduce_aigc') {
      return key
    }
    return ''
  }

  function applyPriceRows(rows: any[]) {
    rows.forEach((row) => {
      const serviceKey = normalizeServiceKey(
        row?.service_type || row?.serviceType || row?.service_key
      )
      if (!serviceKey) return
      const price = toNumber(row?.base_price ?? row?.basePrice ?? row?.price, NaN)
      if (!Number.isFinite(price) || price < 0) return
      ;(servicePrices as any)[serviceKey] = price
    })
  }

  async function loadPriceInfo() {
    const data = unwrapData(await fetchYylwPrice())
    const rate = toNumber(data.userRate ?? data.addprice, 1)
    userRate.value = rate > 0 ? rate : 1
    const rows = Array.isArray(data.priceConfig) ? data.priceConfig : []
    priceInfo.balance = toNumber(data.balance, 0)
    priceInfo.userRate = userRate.value
    priceInfo.priceConfig = rows
    applyPriceRows(rows)
  }

  function addonPriceText(key: 'taskbook' | 'proposal' | 'reduce_aigc') {
    const price = toNumber((servicePrices as any)[key], 0) * userRate.value
    return price.toFixed(2)
  }

  const paperPrice = computed(() => {
    const wordCount = Math.max(1000, toNumber(paperForm.word_count, 6000))
    let total = (wordCount / 1000) * servicePrices.paper
    if (paperForm.generate_task_book) total += servicePrices.taskbook
    if (paperForm.generate_proposal) total += servicePrices.proposal
    if (paperForm.reduce_aigc) total += servicePrices.reduce_aigc
    total *= userRate.value
    return total.toFixed(2)
  })

  const proposalUploadLabel = computed(() =>
    proposalFile.value ? proposalFile.value.name : '点击上传开题报告（.docx）'
  )

  const selectedTemplateName = computed(() => safeText(selectedTemplate.value?.name))
  const selectedTemplateConfig = computed<Record<string, any>>(() =>
    asRecord(parseTemplateConfig(selectedTemplate.value))
  )

  const titleNumberingStyle = computed<NumberingStyle>(() => {
    return normalizeNumberingStyle(selectedTemplateConfig.value.titleNumberingStyle)
  })

  const customNumbering = computed<CustomNumbering>(() => {
    const custom = pickRecord(selectedTemplateConfig.value.customNumbering)
    if (Object.keys(custom).length > 0) {
      return custom as CustomNumbering
    }
    return {}
  })

  const filteredTemplates = computed(() => {
    let list = templateList.value.slice()
    if (templateFilter.value === 'public') {
      list = list.filter((item) => {
        const anonymousOwner = item.userId == null && item.user_id == null
        return isTemplatePublic(item) || anonymousOwner || safeText(item.source) === 'remote'
      })
    } else if (templateFilter.value === 'personal') {
      list = list.filter((item) => canEditTemplate(item))
    }

    if (templateKeyword.value) {
      const keyword = templateKeyword.value.toLowerCase()
      list = list.filter((item) => safeText(item.name).toLowerCase().includes(keyword))
    }

    list.forEach((item) => {
      item._rowKey = templateIdOf(item)
    })

    list.sort((a, b) => {
      const aid = templateIdOf(a)
      const bid = templateIdOf(b)
      if (aid === 'template-default-001') return -1
      if (bid === 'template-default-001') return 1
      return bid.localeCompare(aid)
    })

    return list
  })

  function templateIdOf(item: TemplateRecord) {
    return safeText(item.id || item.template_id)
  }

  function isTemplatePublic(row: TemplateRecord) {
    const raw: unknown = row.isPublic ?? row.is_public
    if (raw === true || raw === 1 || raw === '1') return true
    const text = safeText(raw).toLowerCase()
    return text === 'true' || text === 'yes' || text === 'public' || text === '公开'
  }

  function templateVisibilityText(isPublic: boolean) {
    return isPublic ? '公共' : '个人'
  }

  function canEditTemplate(row: TemplateRecord) {
    const source = safeText(row.source).toLowerCase()
    if (source === 'remote') return false
    const userId: unknown = row.userId ?? row.user_id
    return userId != null && safeText(userId) !== ''
  }

  function asTemplateRecord(source: unknown): TemplateRecord {
    if (!source || typeof source !== 'object' || Array.isArray(source)) return {}
    return source as TemplateRecord
  }

  function mergeTemplatePayload(payload: any, fallback?: TemplateRecord) {
    const root = asTemplateRecord(unwrapData(payload))
    const nestedData = asTemplateRecord(root.data)
    const merged: TemplateRecord = {}
    ;[
      fallback,
      root,
      nestedData,
      asTemplateRecord(root.template),
      asTemplateRecord(root.item),
      asTemplateRecord(root.record),
      asTemplateRecord(nestedData.template),
      asTemplateRecord(nestedData.item),
      asTemplateRecord(nestedData.record)
    ].forEach((part) => {
      if (part) Object.assign(merged, part)
    })
    const id = safeText(merged.template_id || merged.id)
    if (id) {
      merged.id = id
      merged.template_id = id
    }
    return merged
  }

  function parseTemplateConfig(template: TemplateRecord | null) {
    if (!template) return null
    const raw =
      template.config ??
      template.template_config ??
      template.config_json ??
      template.templateConfig ??
      null
    if (!raw) return null
    if (typeof raw === 'string') {
      try {
        return JSON.parse(raw)
      } catch {
        return null
      }
    }
    if (typeof raw === 'object') {
      return raw
    }
    return null
  }

  function configToText(config: Record<string, any> | null) {
    if (!config || typeof config !== 'object') return '{}'
    try {
      return JSON.stringify(config, null, 2)
    } catch {
      return '{}'
    }
  }

  function hydrateTemplateRecord(payload: any, fallback?: TemplateRecord) {
    const merged = mergeTemplatePayload(payload, fallback)
    const config = parseTemplateConfig(merged)
    if (config) merged.config = config
    return merged
  }

  function replaceTemplateInList(next: TemplateRecord) {
    const id = templateIdOf(next)
    if (!id) return
    const index = templateList.value.findIndex((item) => templateIdOf(item) === id)
    if (index >= 0) {
      templateList.value.splice(index, 1, { ...templateList.value[index], ...next })
      return
    }
    templateList.value.unshift(next)
  }

  async function fetchTemplateDetailRecord(templateId: string, fallback?: TemplateRecord) {
    const data = await fetchYylwTemplateDetail(templateId)
    return hydrateTemplateRecord(data, fallback)
  }

  function fillTemplatePreviewState(template: TemplateRecord) {
    const config = parseTemplateConfig(template)
    templatePreviewState.value = {
      id: templateIdOf(template),
      name: safeText(template.name || template.title || template.template_name),
      source: safeText(template.source || '-'),
      isPublic: isTemplatePublic(template),
      canEdit: canEditTemplate(template),
      config,
      configText: configToText(config),
      visualConfig: normalizeTemplateVisualConfig(config),
      raw: template
    }
  }

  function fillTemplateEditorForm(template: TemplateRecord) {
    const config = parseTemplateConfig(template)
    templateEditorForm.id = templateIdOf(template)
    templateEditorForm.name = safeText(template.name || template.title || template.template_name)
    templateEditorForm.isPublic = isTemplatePublic(template)
    templateEditorRawConfig.value = deepCloneRecord<Record<string, any>>(asRecord(config))
    templateEditorForm.visualConfig = normalizeTemplateVisualConfig(config)
    templateEditorTab.value = 'cover'
    headingEditorLevel.value = 'level1'
    currentTocLevel.value = 'level1'
    currentAbstractLang.value = 'chinese'
    coverFileList.value = []
    formatFileList.value = []
    isUploadingCover.value = false
    isParsingFormat.value = false
  }

  function applyTemplate(template: TemplateRecord | null, silent = false) {
    selectedTemplate.value = template
    selectedTemplateId.value = template ? templateIdOf(template) : ''
    const config = parseTemplateConfig(template)
    paperForm.template_config = config
    if (!silent && template) {
      ElMessage.success(`已选择模板：${safeText(template.name)}`)
    }
  }

  async function loadTemplates() {
    templateLoading.value = true
    try {
      const list = await fetchYylwTemplateList({ keyword: templateKeyword.value || undefined })
      templateList.value = (Array.isArray(list) ? list : [])
        .map((item) => hydrateTemplateRecord(item))
        .filter((item) => !!templateIdOf(item))

      if (!selectedTemplate.value && templateList.value.length > 0) {
        const defaultTemplate =
          templateList.value.find((item) => templateIdOf(item) === 'template-default-001') ||
          templateList.value[0]
        applyTemplate(defaultTemplate, true)
      }
    } finally {
      templateLoading.value = false
    }
  }

  function openTemplateDialog() {
    templateDialogVisible.value = true
    if (templateList.value.length === 0) {
      void loadTemplates()
    }
  }

  function handleTemplateRowClick(row: TemplateRecord) {
    selectedTemplateId.value = templateIdOf(row)
  }

  async function confirmTemplateSelection() {
    const template = templateList.value.find(
      (item) => templateIdOf(item) === selectedTemplateId.value
    )
    if (!template) {
      ElMessage.warning('请先选择模板')
      return
    }
    const id = templateIdOf(template)
    let next = template
    if (!parseTemplateConfig(template) && id) {
      templateDetailLoading.value = true
      try {
        next = await fetchTemplateDetailRecord(id, template)
        replaceTemplateInList(next)
      } catch {
        ElMessage.warning('模板详情加载失败，将使用当前模板摘要信息')
      } finally {
        templateDetailLoading.value = false
      }
    }
    applyTemplate(next)
    templateDialogVisible.value = false
  }

  function templateVisibility(row: TemplateRecord) {
    return templateVisibilityText(isTemplatePublic(row))
  }

  async function openTemplatePreview(row: TemplateRecord) {
    const base = hydrateTemplateRecord(row, row)
    fillTemplatePreviewState(base)
    templatePreviewVisible.value = true

    const id = templateIdOf(base)
    if (!id) return
    templateDetailLoading.value = true
    try {
      const detail = await fetchTemplateDetailRecord(id, base)
      replaceTemplateInList(detail)
      fillTemplatePreviewState(detail)
    } catch {
      ElMessage.warning('模板详情加载失败，已展示模板摘要信息')
    } finally {
      templateDetailLoading.value = false
    }
  }

  function applyPreviewTemplate() {
    const record = templatePreviewState.value.raw
    if (!record) {
      ElMessage.warning('暂无可用模板')
      return
    }
    applyTemplate(record)
    templatePreviewVisible.value = false
  }

  function openEditorFromPreview() {
    const record = templatePreviewState.value.raw
    if (!record) return
    templatePreviewVisible.value = false
    void openTemplateEditor(record)
  }

  async function openTemplateEditor(row: TemplateRecord | null) {
    if (!row) {
      templateEditorMode.value = 'create'
      templateEditorForm.id = ''
      templateEditorForm.name = ''
      templateEditorForm.isPublic = false
      templateEditorRawConfig.value = {}
      templateEditorForm.visualConfig = createDefaultTemplateVisualConfig()
      templateEditorTab.value = 'cover'
      headingEditorLevel.value = 'level1'
      currentTocLevel.value = 'level1'
      currentAbstractLang.value = 'chinese'
      coverFileList.value = []
      formatFileList.value = []
      isUploadingCover.value = false
      isParsingFormat.value = false
      templateEditorVisible.value = true
      return
    }

    if (!canEditTemplate(row)) {
      ElMessage.warning('该模板为公共模板，仅支持预览')
      return
    }

    const base = hydrateTemplateRecord(row, row)
    templateEditorMode.value = 'edit'
    fillTemplateEditorForm(base)
    templateEditorVisible.value = true

    const id = templateIdOf(base)
    if (!id) return
    templateEditorLoading.value = true
    try {
      const detail = await fetchTemplateDetailRecord(id, base)
      replaceTemplateInList(detail)
      fillTemplateEditorForm(detail)
      if (templatePreviewVisible.value && templatePreviewState.value.id === id) {
        fillTemplatePreviewState(detail)
      }
    } catch {
      ElMessage.warning('模板详情加载失败，已回填基础信息')
    } finally {
      templateEditorLoading.value = false
    }
  }

  function extractParsedTemplateConfig(source: any): Record<string, any> {
    return asRecord(
      source?.config ||
        source?.templateConfig ||
        source?.template_config ||
        source?.parsedConfig ||
        source?.result ||
        source?.data?.config ||
        source?.data?.template_config
    )
  }

  async function handleCoverUploadChange(file: UploadFile, uploadFiles: UploadFiles) {
    coverFileList.value = uploadFiles.slice(-1) as UploadUserFile[]
    const rawFile = file.raw as File | undefined
    if (!rawFile) return
    if (!templateEditorForm.id) {
      ElMessage.warning('请先保存模板后再上传封面文档')
      coverFileList.value = []
      return
    }
    isUploadingCover.value = true
    try {
      const source = unwrapData(await uploadYylwTemplateCover(templateEditorForm.id, rawFile))
      const filename = safeText(source.filename || source.originalFilename || rawFile.name)
      const path = safeText(source.path || source.documentPath || source.coverPath)
      templateEditorForm.visualConfig.cover.originalFilename = filename || rawFile.name
      if (path) {
        templateEditorForm.visualConfig.cover.documentPath = path
      }
      ElMessage.success('封面文档上传成功')
    } finally {
      isUploadingCover.value = false
      coverFileList.value = []
    }
  }

  async function deleteTemplateCoverFile() {
    if (!templateEditorForm.id) {
      templateEditorForm.visualConfig.cover.originalFilename = null
      templateEditorForm.visualConfig.cover.documentPath = null
      return
    }
    await deleteYylwTemplateCover(templateEditorForm.id)
    templateEditorForm.visualConfig.cover.originalFilename = null
    templateEditorForm.visualConfig.cover.documentPath = null
    ElMessage.success('已删除封面文档')
  }

  async function handleFormatUploadChange(file: UploadFile, uploadFiles: UploadFiles) {
    formatFileList.value = uploadFiles.slice(-1) as UploadUserFile[]
    const rawFile = file.raw as File | undefined
    if (!rawFile) return
    if (!templateEditorForm.id) {
      ElMessage.warning('请先保存模板后再解析格式')
      formatFileList.value = []
      return
    }
    isParsingFormat.value = true
    try {
      const source = unwrapData(await parseYylwTemplateFormat(templateEditorForm.id, rawFile))
      const parsedConfig = extractParsedTemplateConfig(source)
      if (Object.keys(parsedConfig).length === 0) {
        ElMessage.warning('未解析到可用格式，已保留当前模板配置')
        return
      }
      const currentConfig = buildTemplateConfigPayload(
        templateEditorRawConfig.value,
        templateEditorForm.visualConfig
      )
      const mergedConfig = deepMergeConfig(currentConfig, parsedConfig)
      templateEditorRawConfig.value = deepCloneRecord(mergedConfig)
      templateEditorForm.visualConfig = normalizeTemplateVisualConfig(mergedConfig)
      ElMessage.success('格式解析完成，已自动回填模板参数')
    } finally {
      isParsingFormat.value = false
      formatFileList.value = []
    }
  }

  async function saveTemplateEditor() {
    if (templateSaving.value) return
    const name = safeText(templateEditorForm.name)
    if (!name) {
      ElMessage.warning('请先填写模板名称')
      return
    }

    const configPayload = buildTemplateConfigPayload(
      templateEditorRawConfig.value,
      templateEditorForm.visualConfig
    )

    templateSaving.value = true
    try {
      if (templateEditorMode.value === 'create') {
        const created = await createYylwTemplate({
          name,
          config: configPayload,
          isPublic: templateEditorForm.isPublic
        })
        const next = hydrateTemplateRecord(created, {
          id: safeText(created?.id || created?.template_id),
          template_id: safeText(created?.template_id || created?.id),
          name,
          isPublic: templateEditorForm.isPublic,
          is_public: templateEditorForm.isPublic,
          config: configPayload
        })
        replaceTemplateInList(next)
        applyTemplate(next, true)
        selectedTemplateId.value = templateIdOf(next)
        ElMessage.success('模板创建成功')
      } else {
        const id = safeText(templateEditorForm.id)
        if (!id) {
          ElMessage.warning('缺少模板ID，无法保存')
          return
        }
        const updated = await updateYylwTemplate(id, {
          name,
          config: configPayload,
          isPublic: templateEditorForm.isPublic
        })
        const next = hydrateTemplateRecord(updated, {
          id,
          template_id: id,
          name,
          isPublic: templateEditorForm.isPublic,
          is_public: templateEditorForm.isPublic,
          config: configPayload
        })
        replaceTemplateInList(next)
        if (selectedTemplateId.value === id) {
          applyTemplate(next, true)
        }
        if (templatePreviewVisible.value && templatePreviewState.value.id === id) {
          fillTemplatePreviewState(next)
        }
        ElMessage.success('模板更新成功')
      }
      templateEditorVisible.value = false
    } catch {
      // Global HTTP interceptor already shows backend message.
    } finally {
      templateSaving.value = false
    }
  }

  async function loadMajorsFromHypz() {
    majorLoading.value = true
    try {
      const optionMap = new Map<string, MajorOption>()

      const primary = await fetchHypzList({ page: 1, size: 200, pt: 'yylw', status: '0' })
      const records = Array.isArray(primary.records) ? primary.records : []
      records.forEach((row) => {
        extractMajorOptionsFromHypzRow(row as unknown as Record<string, unknown>).forEach(
          (item) => {
            optionMap.set(`${item.category}|${item.value}|${item.label}`, item)
          }
        )
      })

      if (optionMap.size === 0) {
        const fallback = await fetchHypzList({ page: 1, size: 200, pt: 'yylw' })
        const fallbackRecords = Array.isArray(fallback.records) ? fallback.records : []
        fallbackRecords.forEach((row) => {
          extractMajorOptionsFromHypzRow(row as unknown as Record<string, unknown>).forEach(
            (item) => {
              optionMap.set(`${item.category}|${item.value}|${item.label}`, item)
            }
          )
        })
      }

      majorOptions.value =
        optionMap.size > 0 ? Array.from(optionMap.values()) : buildDefaultMajorOptions()
    } catch {
      majorOptions.value = buildDefaultMajorOptions()
    } finally {
      majorLoading.value = false
    }
  }

  function searchMajors(queryString: string, cb: (items: MajorOption[]) => void) {
    const q = safeText(queryString).toLowerCase()
    if (!q) {
      cb(majorOptions.value)
      return
    }
    cb(majorOptions.value.filter((item) => item.searchText.includes(q)))
  }

  function handleMajorSelect(item: Record<string, any>) {
    const category = safeText(item?.category)
    const value = safeText(item?.value)
    const label = safeText(item?.label)
    if (!label) return
    paperForm.subject_type = category
    paperForm.sub_category = value
    paperForm.major = label
    majorSearchText.value = label
  }

  async function handleGenerateTitles() {
    const major = safeText(majorSearchText.value || paperForm.major)
    if (!major) {
      ElMessage.warning('请先选择或输入专业方向')
      return
    }

    titleGenerating.value = true
    try {
      const source = unwrapData(await generateYylwTitles({ major, count: 5 }))
      const list = Array.isArray(source.titles)
        ? source.titles.map((item: unknown) => safeText(item)).filter(Boolean)
        : []
      generatedTitles.value = list
      if (list.length === 0) {
        ElMessage.warning('未返回可用题目，请重试')
        return
      }
      titleDialogVisible.value = true
    } catch (error: any) {
      ElMessage.error(error?.message || '生成题目失败，请稍后重试')
    } finally {
      titleGenerating.value = false
    }
  }

  function selectTitle(title: string) {
    paperForm.title = safeText(title)
    titleDialogVisible.value = false
  }

  function openOutlineLevelModal() {
    if (!safeText(paperForm.title)) {
      ElMessage.warning('请先输入论文标题')
      return
    }
    outlineLevelDialogVisible.value = true
  }

  function normalizeOutlineChapters(chapters: OutlineChapter[]) {
    return chapters.map((chapter) => ({
      chapter_title: safeText(chapter.chapter_title),
      chapter_desc: safeText(chapter.chapter_desc),
      sections: Array.isArray(chapter.sections)
        ? chapter.sections.map((section) => ({
            section_title: safeText(section.section_title),
            section_desc: safeText(section.section_desc),
            subsections: Array.isArray(section.subsections)
              ? section.subsections.map((subsection) => ({
                  subsection_title: safeText(subsection.subsection_title),
                  subsection_desc: safeText(subsection.subsection_desc)
                }))
              : []
          }))
        : []
    }))
  }

  function applyGeneratedOutline(chapters: OutlineChapter[]) {
    outlineChapters.value = normalizeOutlineChapters(chapters)
    paperForm.custom_outline = buildCustomOutline(
      outlineChapters.value,
      titleNumberingStyle.value,
      customNumbering.value
    )
    paperOutlineGenerated.value = outlineChapters.value.length > 0
  }

  function buildLocalFallbackOutline(level: 2 | 3, title: string): OutlineChapter[] {
    const chapterSeeds = [
      {
        title: '绪论',
        sections: ['研究背景与意义', '研究目标与内容']
      },
      {
        title: '文献综述与理论基础',
        sections: ['国内外研究现状', '理论基础与分析框架']
      },
      {
        title: '研究设计与实施方案',
        sections: ['研究方法与数据来源', '实施步骤与技术路线']
      },
      {
        title: '结果分析与讨论',
        sections: ['结果展示', '结果讨论']
      },
      {
        title: '结论与展望',
        sections: ['研究结论', '不足与后续展望']
      }
    ]
    return chapterSeeds.map((chapter, chapterIndex) => ({
      chapter_title: chapterIndex === 0 && title ? `${title}研究框架` : chapter.title,
      chapter_desc: '',
      sections: chapter.sections.map((section) => ({
        section_title: section,
        section_desc: '',
        subsections:
          level === 3
            ? [
                { subsection_title: `${section}（要点一）`, subsection_desc: '' },
                { subsection_title: `${section}（要点二）`, subsection_desc: '' }
              ]
            : []
      }))
    }))
  }

  async function handleGenerateOutline(level: 2 | 3) {
    outlineLevelDialogVisible.value = false
    const title = safeText(paperForm.title)
    if (!title) {
      ElMessage.warning('请先输入论文标题')
      return
    }

    outlineGenerating.value = true
    try {
      const payload = {
        ...paperForm,
        title,
        major: safeText(majorSearchText.value || paperForm.major),
        outline_level: level,
        title_format: titleNumberingStyle.value
      }
      const source = unwrapData(await generateYylwOutline(payload))
      const chapters = parseOutlineFromResponse(source)

      if (chapters.length === 0) {
        applyGeneratedOutline(buildLocalFallbackOutline(level, title))
        ElMessage.warning('上游未返回可用大纲，已自动生成本地大纲，请确认后继续')
        return
      }

      applyGeneratedOutline(chapters)
      ElMessage.success('大纲生成成功')
    } catch {
      applyGeneratedOutline(buildLocalFallbackOutline(level, title))
      ElMessage.warning('上游生成异常，已自动切换为本地大纲，请检查后继续')
    } finally {
      outlineGenerating.value = false
    }
  }

  function chapterNo(index: number) {
    return getChapterNumber(index, titleNumberingStyle.value, customNumbering.value)
  }

  function sectionNo(chapterIndex: number, sectionIndex: number) {
    return getSectionNumber(
      chapterIndex,
      sectionIndex,
      titleNumberingStyle.value,
      customNumbering.value
    )
  }

  function subsectionNo(chapterIndex: number, sectionIndex: number, subsectionIndex: number) {
    return getSubsectionNumber(
      chapterIndex,
      sectionIndex,
      subsectionIndex,
      titleNumberingStyle.value,
      customNumbering.value
    )
  }

  function addChapter() {
    outlineChapters.value.push({
      chapter_title: '新章节',
      chapter_desc: '',
      sections: [{ section_title: '新小节', section_desc: '', subsections: [] }]
    })
    paperOutlineGenerated.value = true
  }

  async function removeChapter(index: number) {
    try {
      await ElMessageBox.confirm('确定删除这个章节吗？', '提示', {
        type: 'warning',
        confirmButtonText: '确定',
        cancelButtonText: '取消'
      })
      outlineChapters.value.splice(index, 1)
      paperOutlineGenerated.value = outlineChapters.value.length > 0
    } catch {
      // user cancelled
    }
  }

  function addSection(chapterIndex: number) {
    outlineChapters.value[chapterIndex].sections.push({
      section_title: '新小节',
      section_desc: '',
      subsections: []
    })
  }

  async function removeSection(chapterIndex: number, sectionIndex: number) {
    const sections = outlineChapters.value[chapterIndex].sections
    if (sections.length <= 1) {
      ElMessage.warning('每个章节至少保留一个小节')
      return
    }
    try {
      await ElMessageBox.confirm('确定删除这个小节吗？', '提示', {
        type: 'warning',
        confirmButtonText: '确定',
        cancelButtonText: '取消'
      })
      sections.splice(sectionIndex, 1)
    } catch {
      // user cancelled
    }
  }

  function addSubsection(chapterIndex: number, sectionIndex: number) {
    outlineChapters.value[chapterIndex].sections[sectionIndex].subsections.push({
      subsection_title: '新三级标题',
      subsection_desc: ''
    })
  }

  async function removeSubsection(
    chapterIndex: number,
    sectionIndex: number,
    subsectionIndex: number
  ) {
    try {
      await ElMessageBox.confirm('确定删除这个三级标题吗？', '提示', {
        type: 'warning',
        confirmButtonText: '确定',
        cancelButtonText: '取消'
      })
      outlineChapters.value[chapterIndex].sections[sectionIndex].subsections.splice(
        subsectionIndex,
        1
      )
    } catch {
      // user cancelled
    }
  }

  async function handleProposalUploadChange(uploadFile: UploadFile) {
    const raw = uploadFile.raw as File | undefined
    if (!raw) return

    if (!raw.name.toLowerCase().endsWith('.docx')) {
      proposalError.value = '仅支持 .docx 格式的开题报告'
      return
    }
    if (raw.size > 10 * 1024 * 1024) {
      proposalError.value = '文件大小不能超过 10MB'
      return
    }

    proposalFile.value = raw
    proposalError.value = ''
    await parseProposalFile(raw)
  }

  function clearProposalFile() {
    proposalFile.value = null
    proposalError.value = ''
    paperForm.custom_references = ''
    proposalUploadRef.value?.clearFiles()
  }

  async function parseProposalFile(file: File) {
    proposalParsing.value = true
    proposalError.value = ''
    paperForm.custom_references = ''

    try {
      const source = unwrapData(await parseYylwProposal(file))

      const title = safeText(source.title)
      if (title) {
        paperForm.title = title
      }

      const wordCount = toNumber(source.word_count ?? source.wordCount, 0)
      if (wordCount >= 1000) {
        paperForm.word_count = wordCount
      }

      const subjectType = safeText(source.subject_type || source.subjectType)
      const subCategory = safeText(source.sub_category || source.subCategory)
      if (subjectType) {
        paperForm.subject_type = subjectType
      }
      if (subCategory) {
        paperForm.sub_category = subCategory
        const hit = majorOptions.value.find(
          (item) => item.category === paperForm.subject_type && item.value === subCategory
        )
        if (hit) {
          majorSearchText.value = hit.label
          paperForm.major = hit.label
        }
      }

      const parsedOutline = parseOutlineFromResponse(source)
      if (parsedOutline.length > 0) {
        outlineChapters.value = parsedOutline
        paperOutlineGenerated.value = true
      }

      const references = safeText(source.references)
      if (references) {
        paperForm.custom_references = references
      }

      ElMessage.success('开题报告解析成功，已自动回填可识别字段')
    } catch (error: any) {
      proposalError.value = error?.message || '解析失败，请稍后重试'
      ElMessage.error(proposalError.value)
    } finally {
      proposalParsing.value = false
    }
  }

  function normalizeTask(row: Record<string, any>): PaperTaskRow {
    const status = safeText(row.status).toLowerCase() || 'pending'
    const taskId = safeText(row.task_id || row.taskId || row.id)

    return {
      ...row,
      task_id: taskId,
      title: safeText(row.title) || '论文任务',
      status,
      progress: Math.max(
        0,
        Math.min(
          100,
          toNumber(row.progress, status === 'completed' || status === 'failed' ? 100 : 0)
        )
      ),
      with_taskbook:
        row.with_taskbook === true || row.withTaskbook === true || Number(row.with_taskbook) === 1,
      with_proposal:
        row.with_proposal === true || row.withProposal === true || Number(row.with_proposal) === 1,
      download_expired:
        row.download_expired === true ||
        row.downloadExpired === true ||
        Number(row.download_expired) === 1,
      taskbook_download_expired:
        row.taskbook_download_expired === true ||
        row.taskbookDownloadExpired === true ||
        Number(row.taskbook_download_expired) === 1,
      proposal_download_expired:
        row.proposal_download_expired === true ||
        row.proposalDownloadExpired === true ||
        Number(row.proposal_download_expired) === 1,
      result_url: safeText(row.result_url || row.resultUrl)
    }
  }

  function stopPolling(taskId: string) {
    const timer = pollTimerMap.get(taskId)
    if (timer) {
      window.clearInterval(timer)
      pollTimerMap.delete(taskId)
    }
  }

  function scheduleAutoRemove(task: PaperTaskRow) {
    const taskId = task.task_id
    if (!taskId) return

    const prev = removeTimerMap.get(taskId)
    if (prev) {
      window.clearTimeout(prev)
      removeTimerMap.delete(taskId)
    }

    const updatedAt = safeText(task.updated_at || task.updatedAt || task.created_at)
    const baseTime = updatedAt ? new Date(updatedAt).getTime() : Date.now()
    const elapsed = Date.now() - baseTime
    const delay = Math.max(0, 5 * 60 * 1000 - elapsed)

    const timer = window.setTimeout(() => {
      const index = paperTasks.value.findIndex((item) => item.task_id === taskId)
      if (index >= 0) {
        paperTasks.value.splice(index, 1)
      }
      removeTimerMap.delete(taskId)
    }, delay)
    removeTimerMap.set(taskId, timer)
  }

  async function pollTaskStatus(task: PaperTaskRow) {
    if (!task.task_id) return
    const source = unwrapData(
      await queryYylwStatus({ id: task.id, taskId: task.task_id, task_id: task.task_id })
    )
    const nextStatus = safeText(source.status || task.status).toLowerCase()
    const nextProgress = Math.max(0, Math.min(100, toNumber(source.progress, task.progress)))

    const target = paperTasks.value.find((item) => item.task_id === task.task_id)
    if (!target) return

    target.status = nextStatus || target.status
    target.progress = nextProgress
    target.message = safeText(source.message || source.syncMsg || target.message)

    const nextUrl = safeText(source.downloadUrl || source.resultUrl || target.result_url)
    if (nextUrl) {
      target.result_url = nextUrl
    }

    if (nextStatus === 'completed' || nextStatus === 'failed') {
      stopPolling(task.task_id)
      scheduleAutoRemove(target)
    }
  }

  function startPolling(task: PaperTaskRow) {
    if (!task.task_id || pollTimerMap.has(task.task_id)) return

    const run = async () => {
      try {
        await pollTaskStatus(task)
      } catch {
        // keep polling for transient failures
      }
    }

    void run()
    const timer = window.setInterval(() => {
      void run()
    }, 8000)
    pollTimerMap.set(task.task_id, timer)
  }

  async function loadPaperTasks() {
    try {
      const source = unwrapData(await fetchYylwHistory('paper'))
      const items = Array.isArray(source.items)
        ? source.items
        : Array.isArray(source.list)
          ? source.list
          : Array.isArray(source.data?.items)
            ? source.data.items
            : Array.isArray(source.data)
              ? source.data
              : []

      const normalized = (items as Record<string, any>[])
        .map((item) => normalizeTask(item))
        .filter((item) => !!item.task_id)
        .filter((item) => !item.download_expired)

      paperTasks.value = normalized

      const activeTaskIds = new Set(normalized.map((item) => item.task_id))
      Array.from(pollTimerMap.keys()).forEach((taskId) => {
        if (!activeTaskIds.has(taskId)) {
          stopPolling(taskId)
        }
      })

      normalized.forEach((task) => {
        if (task.status === 'completed' || task.status === 'failed') {
          scheduleAutoRemove(task)
        } else {
          startPolling(task)
        }
      })
    } catch (error: any) {
      ElMessage.error(error?.message || '加载任务失败')
    }
  }

  async function syncTask(task: PaperTaskRow) {
    if (!task.task_id) return

    syncingTaskId.value = task.task_id
    try {
      await pollTaskStatus(task)
      ElMessage.success('任务状态已同步')
    } catch (error: any) {
      ElMessage.error(error?.message || '同步状态失败')
    } finally {
      syncingTaskId.value = ''
    }
  }

  async function downloadPaper(task: PaperTaskRow) {
    try {
      const title = safeText(task.title) || '论文'
      await downloadTaskFile(
        {
          id: task.id || undefined,
          taskId: task.task_id,
          task_id: task.task_id,
          fileType: 'paper',
          file_type: 'paper'
        },
        `${title}.docx`
      )
    } catch (error: any) {
      ElMessage.error(error?.message || '下载论文失败')
    }
  }

  async function downloadAddon(task: PaperTaskRow, type: 'taskbook' | 'proposal') {
    try {
      const fallbackName = `${safeText(task.title) || (type === 'taskbook' ? '任务书' : '开题报告')}.docx`
      await downloadTaskFile(
        {
          id: task.id || undefined,
          taskId: task.task_id,
          task_id: task.task_id,
          fileType: type,
          file_type: type
        },
        fallbackName
      )
    } catch (error: any) {
      ElMessage.error(error?.message || '下载文件失败')
    }
  }

  async function submitPaperOrder() {
    const title = safeText(paperForm.title)
    if (!title) {
      ElMessage.warning('请先输入论文标题')
      return
    }

    if (outlineChapters.value.length > 0) {
      paperForm.custom_outline = buildCustomOutline(
        outlineChapters.value,
        titleNumberingStyle.value,
        customNumbering.value
      )
    }

    paperForm.title = title
    paperForm.major = safeText(majorSearchText.value || paperForm.major)

    const selectedConfig = parseTemplateConfig(selectedTemplate.value)
    if (selectedConfig) {
      paperForm.template_config = selectedConfig
    }

    paperSubmitting.value = true
    try {
      const source = unwrapData(await submitYylwPaper({ ...paperForm }))
      const taskId = safeText(source.taskId || source.task_id)
      const deductAmount = safeText(source.deductAmount || source.deduct_amount)

      ElMessage.success(
        taskId
          ? `提交成功，任务ID：${taskId}${deductAmount ? `，扣费 ¥${deductAmount}` : ''}，请在任务列表查看进度`
          : '提交成功'
      )

      if (showInlineRecords && taskId) {
        const newTask: PaperTaskRow = {
          id: toNumber(source.id, 0) || undefined,
          task_id: taskId,
          title,
          status: 'pending',
          progress: 0,
          with_taskbook: !!paperForm.generate_task_book,
          with_proposal: !!paperForm.generate_proposal,
          created_at: new Date().toISOString(),
          updated_at: new Date().toISOString(),
          result_url: ''
        }
        paperTasks.value.unshift(newTask)
        startPolling(newTask)
      }

      if (typeof focusTaskListByType === 'function') {
        await focusTaskListByType('paper')
      } else if (typeof s?.refreshAll === 'function') {
        await s.refreshAll()
      }
    } catch (error: any) {
      ElMessage.error(error?.message || '提交失败，请稍后重试')
    } finally {
      paperSubmitting.value = false
    }
  }

  function resetPaperForm() {
    ensurePaperDefaults(true)
    majorSearchText.value = ''
    proposalFile.value = null
    proposalError.value = ''
    proposalUploadRef.value?.clearFiles()
    outlineChapters.value = []
    paperOutlineGenerated.value = false
    paperForm.custom_outline = ''
    paperForm.custom_references = ''
  }

  function statusTagType(status: string) {
    const s = safeText(status).toLowerCase()
    if (s.includes('completed') || s.includes('success')) return 'success'
    if (s.includes('failed') || s.includes('error')) return 'danger'
    if (s.includes('processing') || s.includes('running')) return 'warning'
    return 'info'
  }

  function statusText(status: string) {
    const s = safeText(status).toLowerCase()
    if (s === 'completed' || s === 'success') return '已完成'
    if (s === 'failed' || s === 'error') return '失败'
    if (s === 'processing' || s === 'running') return '生成中'
    if (s === 'pending') return '排队中'
    return safeText(status) || '未知'
  }

  function progressStatus(status: string) {
    const s = safeText(status).toLowerCase()
    if (s === 'completed' || s === 'success') return 'success'
    if (s === 'failed' || s === 'error') return 'exception'
    return undefined
  }

  function formatTime(value: unknown) {
    const text = safeText(value)
    if (!text) return '-'
    const date = new Date(text)
    if (Number.isNaN(date.getTime())) return text
    return date.toLocaleString('zh-CN', { hour12: false })
  }

  onMounted(async () => {
    ensurePaperDefaults(false)
    majorSearchText.value = safeText(paperForm.major)

    const jobs: Promise<any>[] = [loadMajorsFromHypz(), loadPriceInfo(), loadTemplates()]
    if (showInlineRecords) jobs.push(loadPaperTasks())
    await Promise.all(jobs)
  })

  onBeforeUnmount(() => {
    Array.from(pollTimerMap.keys()).forEach((taskId) => stopPolling(taskId))
    Array.from(removeTimerMap.values()).forEach((timer) => window.clearTimeout(timer))
    removeTimerMap.clear()
  })
</script>

<style scoped lang="scss">
  .paper-tab {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .paper-editor-row {
    align-items: stretch;
  }

  .editor-col {
    display: flex;
  }

  .paper-settings-card,
  .paper-outline-card {
    width: 100%;
  }

  .card-header-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
  }

  .card-title {
    font-weight: 600;
  }

  .muted-text {
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }

  .title-row {
    width: 100%;
    display: grid;
    grid-template-columns: 1fr auto;
    gap: 8px;
  }

  .major-option-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }

  .major-label {
    font-weight: 500;
  }

  .major-category {
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .form-tip {
    margin-top: 6px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
    line-height: 1.5;
  }

  .proposal-upload-wrap {
    width: 100%;
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .proposal-file-row {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .success-text {
    color: var(--el-color-success);
    font-size: 12px;
  }

  .error-text {
    color: var(--el-color-danger);
    font-size: 12px;
  }

  .switch-group {
    width: 100%;
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .switch-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    line-height: 1.4;
  }

  .outline-empty-wrap {
    min-height: 360px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 10px;
  }

  .outline-loading-icon {
    font-size: 34px;
    color: var(--el-color-primary);
  }

  .outline-loading-text {
    color: var(--el-text-color-secondary);
    margin: 0;
  }

  .outline-editor {
    max-height: 620px;
    overflow: auto;
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 8px;
    padding: 12px;
    background: var(--el-fill-color-extra-light);
  }

  .outline-toolbar {
    margin-bottom: 12px;
  }

  .chapter-card {
    border: 1px solid var(--el-border-color);
    border-radius: 8px;
    background: #fff;
    padding: 12px;
    margin-bottom: 12px;
  }

  .chapter-number {
    color: var(--el-color-primary);
    font-weight: 600;
    white-space: nowrap;
  }

  .chapter-action,
  .section-action {
    text-align: right;
  }

  .section-list {
    margin-left: 20px;
    margin-top: 10px;
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .section-item {
    border-left: 2px solid var(--el-border-color-lighter);
    padding-left: 10px;
  }

  .subsection-list {
    margin-top: 8px;
    margin-left: 16px;
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .paper-task-card :deep(.el-progress-bar__outer) {
    border-radius: 3px;
  }

  .title-list {
    max-height: 380px;
    overflow: auto;
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .title-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 8px;
    padding: 10px 12px;
    cursor: pointer;
    transition: all 0.15s ease;
  }

  .title-item:hover {
    border-color: var(--el-color-primary-light-5);
    background: var(--el-color-primary-light-9);
  }

  .outline-level-body {
    color: var(--el-text-color-regular);
    line-height: 1.7;
  }

  .template-toolbar {
    display: grid;
    grid-template-columns: 1fr 130px auto;
    gap: 10px;
    margin-bottom: 12px;
  }

  .template-icon-action {
    font-size: 16px;
  }

  .template-preview-wrap {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .template-meta-grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 10px;
  }

  .template-meta-item {
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 8px;
    background: var(--el-fill-color-extra-light);
    padding: 8px 10px;
    display: flex;
    flex-direction: column;
    gap: 4px;
  }

  .template-meta-label {
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }

  .template-meta-value {
    color: var(--el-text-color-primary);
    font-size: 13px;
    font-weight: 600;
    word-break: break-all;
  }

  .template-preview-layout {
    display: grid;
    grid-template-columns: 1.3fr 1fr;
    gap: 12px;
    align-items: start;
  }

  .template-preview-card {
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 10px;
    background: #fff;
    padding: 12px;
    min-width: 0;
  }

  .template-preview-title {
    margin-bottom: 8px;
    font-size: 13px;
    color: var(--el-text-color-secondary);
    font-weight: 600;
  }

  .template-paper {
    min-height: 460px;
    border: 1px dashed var(--el-border-color);
    border-radius: 8px;
    background: #fff;
    box-shadow: inset 0 0 0 1px rgba(64, 158, 255, 0.05);
    overflow: auto;
  }

  .template-preview-line {
    color: var(--el-text-color-primary);
  }

  .template-summary-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
    margin-bottom: 12px;
  }

  .template-summary-item {
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 8px;
    background: var(--el-fill-color-extra-light);
    padding: 8px 10px;
    display: grid;
    gap: 4px;
  }

  .template-summary-item span {
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }

  .template-summary-item strong {
    color: var(--el-text-color-primary);
    font-size: 13px;
    font-weight: 600;
    word-break: break-word;
  }

  .template-editor-shell {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 340px;
    gap: 14px;
  }

  .template-editor-main {
    min-width: 0;
  }

  .template-editor-basic {
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 10px;
    background: var(--el-fill-color-extra-light);
    padding: 12px;
    margin-bottom: 12px;
  }

  .template-editor-tabs {
    min-height: 540px;
  }

  .template-tab-section {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .template-panel {
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 8px;
    background: var(--el-fill-color-extra-light);
    padding: 10px 12px;
  }

  .template-uploaded-file {
    margin: 8px 0 10px;
    border: 1px solid var(--el-color-success-light-5);
    background: var(--el-color-success-light-9);
    border-radius: 8px;
    padding: 8px 10px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }

  .template-editor-inline {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-wrap: wrap;
  }

  .template-label {
    font-size: 13px;
    color: var(--el-text-color-regular);
    font-weight: 600;
  }

  .template-grid-form {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 4px 10px;
  }

  .template-grid-form.compact {
    grid-template-columns: 1fr;
  }

  .custom-numbering-grid {
    grid-template-columns: 1fr;
  }

  .template-switch-row {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
    padding: 8px 10px;
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 8px;
    background: var(--el-fill-color-extra-light);
  }

  .template-subtitle {
    font-size: 13px;
    font-weight: 600;
    color: var(--el-text-color-regular);
    margin-top: 2px;
  }

  .template-editor-preview {
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 10px;
    background: var(--el-fill-color-extra-light);
    padding: 12px;
    min-width: 0;
  }

  .template-editor-preview .template-paper {
    min-height: 420px;
    background: #fff;
  }

  .template-editor-preview-summary {
    margin-top: 10px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
    display: flex;
    flex-direction: column;
    gap: 4px;
  }

  .template-preview-json {
    :deep(textarea) {
      font-family: var(--el-font-family-monospace, ui-monospace, SFMono-Regular, Menlo, monospace);
    }
  }

  .template-grid-form :deep(.el-form-item) {
    margin-bottom: 10px;
  }

  @media (max-width: 992px) {
    .card-header-row {
      flex-direction: column;
      align-items: flex-start;
    }

    .title-row {
      grid-template-columns: 1fr;
    }

    .outline-editor {
      max-height: none;
    }

    .section-list {
      margin-left: 0;
    }

    .template-toolbar {
      grid-template-columns: 1fr;
    }

    .template-meta-grid {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .template-preview-layout {
      grid-template-columns: 1fr;
    }

    .template-editor-shell {
      grid-template-columns: 1fr;
    }

    .template-grid-form {
      grid-template-columns: 1fr;
    }
  }

  @media (max-width: 768px) {
    .switch-row {
      align-items: flex-start;
      flex-direction: column;
      gap: 6px;
    }

    .template-meta-grid {
      grid-template-columns: 1fr;
    }
  }
</style>
