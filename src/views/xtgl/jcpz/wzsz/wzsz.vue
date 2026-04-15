<template>
  <div class="wzsz-page" v-loading="loading">
    <ElCard shadow="never" class="content-card">
      <ElTabs v-model="activeTab">
        <ElTabPane label="网站配置" name="site">
          <ElForm label-position="top">
            <ElRow :gutter="16">
              <ElCol :xs="24" :md="12">
                <ElFormItem label="站点名称">
                  <ElInput v-model.trim="form.sitename" placeholder="请输入站点名称" />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem label="SEO 关键字">
                  <ElInput v-model.trim="form.keywords" placeholder="请输入 SEO 关键字" />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24">
                <ElFormItem label="SEO 描述">
                  <ElInput v-model.trim="form.description" placeholder="请输入 SEO 描述" />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem label="登录 LOGO">
                  <ElInput v-model.trim="form.logo" placeholder="请输入登录 LOGO 地址" />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem label="顶部 LOGO">
                  <ElInput v-model.trim="form.hlogo" placeholder="请输入顶部 LOGO 地址" />
                </ElFormItem>
              </ElCol>
            </ElRow>

            <div class="switch-grid">
              <div class="switch-item">
                <span>水印开关</span>
                <ElSwitch v-model="form.sykg" />
              </div>
            </div>
          </ElForm>
        </ElTabPane>

        <ElTabPane label="公告" name="notice">
          <ElForm label-position="top">
            <div class="switch-grid">
              <div class="switch-item">
                <span>弹窗公告开关</span>
                <ElSwitch v-model="form.tcggkg" />
              </div>
            </div>
            <ElFormItem label="弹窗公告">
              <ElInput
                v-model="form.tcgonggao"
                type="textarea"
                :rows="4"
                placeholder="请输入弹窗公告"
              />
            </ElFormItem>
          </ElForm>
        </ElTabPane>

        <ElTabPane label="代理配置" name="agent">
          <ElForm label-position="top">
            <div class="switch-grid">
              <div class="switch-item">
                <span>上级迁移</span>
                <ElSwitch v-model="form.sjqykg" />
              </div>
              <div class="switch-item">
                <span>邀请码注册</span>
                <ElSwitch v-model="form.user_yqzc" />
              </div>
              <div class="switch-item">
                <span>后台开户</span>
                <ElSwitch v-model="form.user_htkh" />
              </div>
              <div class="switch-item">
                <span>顶级用户是否可平开</span>
                <ElSwitch v-model="form.agent_flat_open_enabled" />
              </div>
              <div class="switch-item">
                <span>注册是否需要验证码</span>
                <ElSwitch v-model="form.register_need_vercode" />
              </div>
              <div class="switch-item">
                <span>登录滑块验证开关</span>
                <ElSwitch v-model="form.login_slider_verify_enabled" />
              </div>
              <div class="switch-item">
                <span>数字验证码开关</span>
                <ElSwitch v-model="form.login_digit_verify_enabled" />
              </div>
            </div>

            <ElRow :gutter="16">
              <ElCol :xs="24" :md="12">
                <ElFormItem label="开通价">
                  <ElInputNumber
                    v-model="form.user_ktmoney"
                    class="w-full"
                    :min="0"
                    :precision="2"
                    controls-position="right"
                    placeholder="请输入开通价"
                  />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem label="顶级用户 addprice">
                  <ElInputNumber
                    v-model="form.agent_top_addprice"
                    class="w-full"
                    :min="0"
                    :precision="2"
                    controls-position="right"
                    placeholder="请输入顶级用户 addprice"
                  />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem label="平开额外扣费">
                  <ElInputNumber
                    v-model="form.agent_flat_open_extra_fee"
                    class="w-full"
                    :min="0"
                    :precision="2"
                    controls-position="right"
                    placeholder="请输入平开额外扣费"
                  />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem label="开通 APIKey 最低限额">
                  <ElInputNumber
                    v-model="form.apikeyzd"
                    class="w-full"
                    :min="0"
                    :precision="2"
                    controls-position="right"
                    placeholder="例如 300，达到则免费开通"
                  />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem label="开通费用">
                  <ElInputNumber
                    v-model="form.apikeyfy"
                    class="w-full"
                    :min="0"
                    :precision="2"
                    controls-position="right"
                    placeholder="例如 10，余额不足阈值时扣费"
                  />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem label="同一 IP 当天注册次数">
                  <ElInputNumber
                    v-model="form.register_ip_day_limit"
                    class="w-full"
                    :min="0"
                    :step="1"
                    :precision="0"
                    controls-position="right"
                    placeholder="请输入同一 IP 当天注册次数"
                  />
                </ElFormItem>
              </ElCol>
            </ElRow>
          </ElForm>
        </ElTabPane>

        <ElTabPane label="支付配置" name="pay">
          <ElForm label-position="top">
            <div class="switch-grid">
              <div class="switch-item">
                <span>QQ支付</span>
                <ElSwitch v-model="form.is_qqpay" />
              </div>
              <div class="switch-item">
                <span>微信支付</span>
                <ElSwitch v-model="form.is_wxpay" />
              </div>
              <div class="switch-item">
                <span>支付宝</span>
                <ElSwitch v-model="form.is_alipay" />
              </div>
            </div>

            <ElRow :gutter="16">
              <ElCol :xs="24" :md="8">
                <ElFormItem label="易支付 API">
                  <ElInput v-model.trim="form.epay_api" placeholder="请输入易支付 API 地址" />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="8">
                <ElFormItem label="商户 ID">
                  <ElInput v-model.trim="form.epay_pid" placeholder="请输入商户 ID" />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="8">
                <ElFormItem label="商户 Key">
                  <ElInput v-model.trim="form.epay_key" placeholder="请输入商户 Key" />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="8">
                <ElFormItem label="最低充值">
                  <ElInputNumber
                    v-model="form.zdpay"
                    class="w-full"
                    :min="0"
                    :precision="2"
                    controls-position="right"
                  />
                </ElFormItem>
              </ElCol>
            </ElRow>
          </ElForm>
        </ElTabPane>

        <ElTabPane label="分类配置" name="category">
          <ElForm label-position="top">
            <div class="switch-grid">
              <div class="switch-item">
                <span>分类开关</span>
                <ElSwitch v-model="form.flkg" />
              </div>
            </div>

            <ElRow :gutter="16">
              <ElCol :xs="24" :md="12">
                <ElFormItem label="分类类型">
                  <ElSelect v-model="form.fllx" class="w-full" placeholder="请选择分类类型">
                    <ElOption label="侧边栏分类" value="0" />
                    <ElOption label="下单页选择框分类" value="1" />
                    <ElOption label="下单页单选框分类" value="2" />
                    <ElOption label="暗网分类" value="2022" />
                    <ElOption label="暗网侧边栏分类" value="9527" />
                  </ElSelect>
                </ElFormItem>
              </ElCol>
            </ElRow>
          </ElForm>
        </ElTabPane>

        <ElTabPane label="API 配置" name="api">
          <ElForm label-position="top">
            <div class="switch-grid">
              <div class="switch-item">
                <span>API 开关</span>
                <ElSwitch v-model="form.settings" />
              </div>
            </div>

            <ElRow :gutter="16">
              <ElCol :xs="24" :md="12">
                <ElFormItem label="扣费上限(%)">
                  <ElInputNumber
                    v-model="form.api_proportion"
                    class="w-full"
                    :min="0"
                    :precision="2"
                    controls-position="right"
                  />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem label="查课 API 限制">
                  <ElInputNumber
                    v-model="form.api_ck"
                    class="w-full"
                    :min="0"
                    :precision="2"
                    controls-position="right"
                  />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem label="下单 API 限制">
                  <ElInputNumber
                    v-model="form.api_xd"
                    class="w-full"
                    :min="0"
                    :precision="2"
                    controls-position="right"
                  />
                </ElFormItem>
              </ElCol>
            </ElRow>
          </ElForm>
        </ElTabPane>

        <ElTabPane label="在线商城" name="shop">
          <ElForm label-position="top">
            <div class="switch-grid">
              <div class="switch-item">
                <span>是否可提现</span>
                <ElSwitch v-model="form.online_ktx" />
              </div>
              <div class="switch-item">
                <span>是否启用在线商城</span>
                <ElSwitch v-model="form.online_qykg" />
              </div>
            </div>

            <ElRow :gutter="16">
              <ElCol :xs="24" :md="12">
                <ElFormItem label="最低余额可使用在线商城">
                  <ElInputNumber
                    v-model="form.online_zdye"
                    class="w-full"
                    :min="0"
                    :precision="2"
                    controls-position="right"
                  />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem label="提现手续费(%)">
                  <ElInputNumber
                    v-model="form.online_txsxf"
                    class="w-full"
                    :min="0"
                    :max="100"
                    :precision="2"
                    controls-position="right"
                  />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24">
                <ElFormItem label="商城令牌密钥（public_shop_token_secret）">
                  <ElInput
                    v-model.trim="form.public_shop_token_secret"
                    type="password"
                    show-password
                    placeholder="至少 16 位，建议 32 位以上随机字符串"
                  >
                    <template #append>
                      <ElButton @click="generateShopTokenSecret">生成新密钥</ElButton>
                    </template>
                  </ElInput>
                  <div class="hint-text">
                    用于签发游客 shop_token/query_token。修改密钥后，已发放令牌会立即失效。
                  </div>
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem label="shop_token 有效期（秒）">
                  <ElInputNumber
                    v-model="form.public_shop_token_ttl_sec"
                    class="w-full"
                    :min="600"
                    :step="300"
                    :precision="0"
                    controls-position="right"
                  />
                  <div class="hint-text">
                    建议 1800-7200 秒，当前约 {{ formatSeconds(form.public_shop_token_ttl_sec) }}
                  </div>
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem label="query_token 有效期（秒）">
                  <ElInputNumber
                    v-model="form.public_query_token_ttl_sec"
                    class="w-full"
                    :min="1800"
                    :step="600"
                    :precision="0"
                    controls-position="right"
                  />
                  <div class="hint-text">
                    建议 86400-259200 秒，当前约
                    {{ formatSeconds(form.public_query_token_ttl_sec) }}
                  </div>
                  <div class="hint-text">
                    <ElButton text type="primary" @click="resetTokenTtlDefaults"
                      >恢复推荐值（2小时 / 3天）</ElButton
                    >
                  </div>
                </ElFormItem>
              </ElCol>
            </ElRow>
          </ElForm>
        </ElTabPane>

        <ElTabPane label="AI 配置" name="ai">
          <ElForm label-position="top">
            <div class="switch-grid">
              <div class="switch-item">
                <span class="label-with-tip">
                  AI客服
                  <ElTooltip content="开启后，普通用户发消息可触发AI自动回复" placement="top">
                    <ElIcon class="label-tip-icon"><QuestionFilled /></ElIcon>
                  </ElTooltip>
                </span>
                <ElSwitch v-model="form.ai_kefu_kg" />
              </div>
              <div class="switch-item">
                <span class="label-with-tip">
                  自动恢复
                  <ElTooltip
                    content="开启：人工接管后，用户再次发言会恢复AI。关闭：需人工持续处理。"
                    placement="top"
                  >
                    <ElIcon class="label-tip-icon"><QuestionFilled /></ElIcon>
                  </ElTooltip>
                </span>
                <ElSwitch v-model="form.ai_auto_resume_kg" />
              </div>
            </div>

            <ElRow :gutter="16">
              <ElCol :xs="24" :md="12">
                <ElFormItem>
                  <template #label>
                    <span class="label-with-tip">
                      供应商
                      <ElTooltip content="选择AI平台：DeepSeek / 豆包 / 自定义" placement="top">
                        <ElIcon class="label-tip-icon"><QuestionFilled /></ElIcon>
                      </ElTooltip>
                    </span>
                  </template>
                  <ElSelect v-model="form.ai_provider" class="w-full">
                    <ElOption label="DeepSeek" value="deepseek" />
                    <ElOption label="豆包" value="doubao" />
                    <ElOption label="自定义" value="custom" />
                  </ElSelect>
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem>
                  <template #label>
                    <span class="label-with-tip">
                      通用模型
                      <ElTooltip content="填写后优先使用此模型，不填则用平台模型" placement="top">
                        <ElIcon class="label-tip-icon"><QuestionFilled /></ElIcon>
                      </ElTooltip>
                    </span>
                  </template>
                  <ElInput v-model.trim="form.ai_model" placeholder="可留空" />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem>
                  <template #label>
                    <span class="label-with-tip">
                      DeepSeek密钥
                      <ElTooltip content="配置键 ai_deepseek，填写平台API Key" placement="top">
                        <ElIcon class="label-tip-icon"><QuestionFilled /></ElIcon>
                      </ElTooltip>
                    </span>
                  </template>
                  <ElInput v-model.trim="form.ai_deepseek" placeholder="请输入密钥" />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem>
                  <template #label>
                    <span class="label-with-tip">
                      豆包密钥
                      <ElTooltip content="配置键 ai_doubao，填写豆包/Ark API Key" placement="top">
                        <ElIcon class="label-tip-icon"><QuestionFilled /></ElIcon>
                      </ElTooltip>
                    </span>
                  </template>
                  <ElInput v-model.trim="form.ai_doubao" placeholder="请输入密钥" />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem>
                  <template #label>
                    <span class="label-with-tip">
                      DeepSeek模型
                      <ElTooltip
                        content="配置键 ai_deepseek_model，例如 deepseek-chat"
                        placement="top"
                      >
                        <ElIcon class="label-tip-icon"><QuestionFilled /></ElIcon>
                      </ElTooltip>
                    </span>
                  </template>
                  <ElInput v-model.trim="form.ai_deepseek_model" placeholder="例如 deepseek-chat" />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem>
                  <template #label>
                    <span class="label-with-tip">
                      豆包模型
                      <ElTooltip
                        content="配置键 ai_doubao_model，例如 doubao-seed-1-6-250615"
                        placement="top"
                      >
                        <ElIcon class="label-tip-icon"><QuestionFilled /></ElIcon>
                      </ElTooltip>
                    </span>
                  </template>
                  <ElInput
                    v-model.trim="form.ai_doubao_model"
                    placeholder="例如 doubao-seed-1-6-250615"
                  />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem>
                  <template #label>
                    <span class="label-with-tip">
                      DeepSeek地址
                      <ElTooltip
                        content="配置键 ai_deepseek_base_url，例如 https://api.deepseek.com/v1"
                        placement="top"
                      >
                        <ElIcon class="label-tip-icon"><QuestionFilled /></ElIcon>
                      </ElTooltip>
                    </span>
                  </template>
                  <ElInput v-model.trim="form.ai_deepseek_base_url" placeholder="请输入地址" />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem>
                  <template #label>
                    <span class="label-with-tip">
                      豆包地址
                      <ElTooltip
                        content="配置键 ai_doubao_base_url，例如 https://ark.cn-beijing.volces.com"
                        placement="top"
                      >
                        <ElIcon class="label-tip-icon"><QuestionFilled /></ElIcon>
                      </ElTooltip>
                    </span>
                  </template>
                  <ElInput v-model.trim="form.ai_doubao_base_url" placeholder="请输入地址" />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem>
                  <template #label>
                    <span class="label-with-tip">
                      直连地址
                      <ElTooltip
                        content="配置键 ai_chat_api_url，填完整接口地址后优先使用"
                        placement="top"
                      >
                        <ElIcon class="label-tip-icon"><QuestionFilled /></ElIcon>
                      </ElTooltip>
                    </span>
                  </template>
                  <ElInput v-model.trim="form.ai_chat_api_url" placeholder="可留空" />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem>
                  <template #label>
                    <span class="label-with-tip">
                      请求路径
                      <ElTooltip
                        content="配置键 ai_chat_path，会和上方地址拼接。DeepSeek默认 /chat/completions，豆包默认 /api/v3/chat/completions"
                        placement="top"
                      >
                        <ElIcon class="label-tip-icon"><QuestionFilled /></ElIcon>
                      </ElTooltip>
                    </span>
                  </template>
                  <ElInput v-model.trim="form.ai_chat_path" placeholder="例如 /chat/completions" />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem>
                  <template #label>
                    <span class="label-with-tip">
                      超时秒数
                      <ElTooltip
                        content="配置键 ai_deepseek_timeout，建议 20~60 秒"
                        placement="top"
                      >
                        <ElIcon class="label-tip-icon"><QuestionFilled /></ElIcon>
                      </ElTooltip>
                    </span>
                  </template>
                  <ElInputNumber
                    v-model="form.ai_deepseek_timeout"
                    class="w-full"
                    :min="8"
                    :max="120"
                    :precision="0"
                    controls-position="right"
                  />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem>
                  <template #label>
                    <span class="label-with-tip">
                      缓存秒数
                      <ElTooltip
                        content="配置键 ai_deepseek_cache_time，建议保持 600 秒"
                        placement="top"
                      >
                        <ElIcon class="label-tip-icon"><QuestionFilled /></ElIcon>
                      </ElTooltip>
                    </span>
                  </template>
                  <ElInputNumber
                    v-model="form.ai_deepseek_cache_time"
                    class="w-full"
                    :min="60"
                    :max="86400"
                    :precision="0"
                    controls-position="right"
                  />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem>
                  <template #label>
                    <span class="label-with-tip">
                      每条扣费
                      <ElTooltip content="配置键 ai_chat_fee，单位为余额金额" placement="top">
                        <ElIcon class="label-tip-icon"><QuestionFilled /></ElIcon>
                      </ElTooltip>
                    </span>
                  </template>
                  <ElInputNumber
                    v-model="form.ai_chat_fee"
                    class="w-full"
                    :min="0"
                    :precision="2"
                    controls-position="right"
                    placeholder="请输入 AI 聊天扣费"
                  />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24">
                <ElFormItem>
                  <template #label>
                    <span class="label-with-tip">
                      提示词
                      <ElTooltip
                        content="配置键 ai_kefu_prompt，控制AI回复风格和边界"
                        placement="top"
                      >
                        <ElIcon class="label-tip-icon"><QuestionFilled /></ElIcon>
                      </ElTooltip>
                    </span>
                  </template>
                  <ElInput
                    v-model="form.ai_kefu_prompt"
                    type="textarea"
                    :rows="4"
                    placeholder="可留空，留空使用默认提示词"
                  />
                </ElFormItem>
              </ElCol>
            </ElRow>
          </ElForm>
        </ElTabPane>

        <ElTabPane label="签到 & 赠送" name="gift">
          <div class="section-card">
            <div class="section-title">签到配置</div>
            <ElForm label-position="top">
              <div class="switch-grid">
                <div class="switch-item">
                  <span>签到开关</span>
                  <ElSwitch v-model="form.qiandao_kg" />
                </div>
              </div>

              <ElRow :gutter="16">
                <ElCol :xs="24" :md="8">
                  <ElFormItem label="余额门槛">
                    <ElInputNumber
                      v-model="form.qiandao_zdmoney"
                      class="w-full"
                      :min="0"
                      :precision="2"
                      controls-position="right"
                    />
                  </ElFormItem>
                </ElCol>
                <ElCol :xs="24" :md="8">
                  <ElFormItem label="签到奖励最小值">
                    <ElInputNumber
                      v-model="form.qiandao_zs_min"
                      class="w-full"
                      :min="0"
                      :precision="2"
                      controls-position="right"
                    />
                  </ElFormItem>
                </ElCol>
                <ElCol :xs="24" :md="8">
                  <ElFormItem label="签到奖励最大值">
                    <ElInputNumber
                      v-model="form.qiandao_zs_max"
                      class="w-full"
                      :min="0"
                      :precision="2"
                      controls-position="right"
                    />
                  </ElFormItem>
                </ElCol>
              </ElRow>
            </ElForm>
          </div>

          <div class="section-card">
            <div class="section-title">在线充值与赠送</div>
            <ElForm label-position="top">
              <div class="switch-grid">
                <div class="switch-item">
                  <span>在线充值</span>
                  <ElSwitch v-model="form.zxczkg" />
                </div>
                <div class="switch-item">
                  <span>普通赠送</span>
                  <ElSwitch v-model="form.epay_zs_kg" />
                </div>
                <div class="switch-item">
                  <span>密价用户是否参与赠送</span>
                  <ElSwitch v-model="form.epay_zs_mijia" />
                </div>
                <div class="switch-item">
                  <span>质押用户是否参与赠送</span>
                  <ElSwitch v-model="form.epay_zs_zhiya" />
                </div>
                <div class="switch-item">
                  <span>活动赠送开关</span>
                  <ElSwitch v-model="form.epay_zs_hdkg" />
                </div>
              </div>

              <ElRow :gutter="16">
                <ElCol :xs="24" :md="8">
                  <ElFormItem label="最低充值">
                    <ElInputNumber
                      v-model="form.zdpay"
                      class="w-full"
                      :min="0"
                      :precision="2"
                      controls-position="right"
                    />
                  </ElFormItem>
                </ElCol>
                <ElCol :xs="24" :md="8">
                  <ElFormItem label="活动周几">
                    <ElSelect
                      v-model="form.epay_zs_hdtime"
                      class="w-full"
                      placeholder="请选择活动周几"
                    >
                      <ElOption label="周一" value="1" />
                      <ElOption label="周二" value="2" />
                      <ElOption label="周三" value="3" />
                      <ElOption label="周四" value="4" />
                      <ElOption label="周五" value="5" />
                      <ElOption label="周六" value="6" />
                      <ElOption label="周日" value="7" />
                    </ElSelect>
                  </ElFormItem>
                </ElCol>
                <ElCol :xs="24" :md="8">
                  <ElFormItem label="活动金额上限">
                    <ElInputNumber
                      v-model="form.epay_zs_hdmoney"
                      class="w-full"
                      :min="0"
                      :precision="2"
                      controls-position="right"
                    />
                  </ElFormItem>
                </ElCol>
                <ElCol :xs="24" :md="8">
                  <ElFormItem label="活动比例最小值(%)">
                    <ElInputNumber
                      v-model="form.epay_zs_hdzs_min"
                      class="w-full"
                      :min="0"
                      :precision="2"
                      controls-position="right"
                    />
                  </ElFormItem>
                </ElCol>
                <ElCol :xs="24" :md="8">
                  <ElFormItem label="活动比例最大值(%)">
                    <ElInputNumber
                      v-model="form.epay_zs_hdzs_max"
                      class="w-full"
                      :min="0"
                      :precision="2"
                      controls-position="right"
                    />
                  </ElFormItem>
                </ElCol>
                <ElCol :xs="24" :md="8">
                  <ElFormItem label="活动赠送策略">
                    <ElSelect
                      v-model="form.epay_zs_hd_mode"
                      class="w-full"
                      placeholder="请选择赠送策略"
                    >
                      <ElOption label="区间随机（按最小/最大比例）" value="random" />
                      <ElOption label="固定比例（按固定比例）" value="fixed" />
                    </ElSelect>
                  </ElFormItem>
                </ElCol>
                <ElCol :xs="24" :md="8" v-if="form.epay_zs_hd_mode === 'fixed'">
                  <ElFormItem label="固定赠送比例(%)">
                    <ElInputNumber
                      v-model="form.epay_zs_hd_fixed_percent"
                      class="w-full"
                      :min="0"
                      :precision="2"
                      controls-position="right"
                    />
                  </ElFormItem>
                </ElCol>
                <ElCol :xs="24" :md="8">
                  <ElFormItem label="活动赠送封顶(积分，0=不封顶)">
                    <ElInputNumber
                      v-model="form.epay_zs_hd_bonus_cap"
                      class="w-full"
                      :min="0"
                      :precision="2"
                      controls-position="right"
                    />
                  </ElFormItem>
                </ElCol>
              </ElRow>
            </ElForm>

            <div class="rule-editor">
              <div class="rule-header">
                <div>
                  <div class="rule-title">普通赠送规则（自动转 JSON）</div>
                  <div class="rule-tip">无需手动写 JSON，直接增删行并填写区间与赠送比例。</div>
                </div>
                <ElSpace wrap>
                  <ElButton @click="addGiftRule">新增规则</ElButton>
                  <ElButton @click="sortGiftRulesByMin">按最小值排序</ElButton>
                  <ElButton type="warning" @click="formatGiftRulesJson">格式化 JSON</ElButton>
                  <ElButton type="danger" plain @click="clearGiftRules">清空规则</ElButton>
                </ElSpace>
              </div>

              <ElTable
                :data="giftRules"
                border
                stripe
                class="rule-table"
                empty-text="暂无规则，点击“新增规则”开始"
              >
                <ElTableColumn type="index" label="#" width="60" />
                <ElTableColumn label="最小金额(min)">
                  <template #default="{ row }">
                    <ElInputNumber
                      v-model="row.min"
                      class="w-full"
                      :min="0"
                      :precision="2"
                      controls-position="right"
                    />
                  </template>
                </ElTableColumn>
                <ElTableColumn label="最大金额(max)">
                  <template #default="{ row }">
                    <ElInputNumber
                      v-model="row.max"
                      class="w-full"
                      :min="0"
                      :precision="2"
                      controls-position="right"
                    />
                  </template>
                </ElTableColumn>
                <ElTableColumn label="赠送比例(zsprice %)">
                  <template #default="{ row }">
                    <ElInputNumber
                      v-model="row.zsprice"
                      class="w-full"
                      :min="0"
                      :precision="2"
                      controls-position="right"
                    />
                  </template>
                </ElTableColumn>
                <ElTableColumn label="操作" width="100" align="center">
                  <template #default="{ $index }">
                    <ElButton link type="danger" @click="removeGiftRule($index)">删除</ElButton>
                  </template>
                </ElTableColumn>
              </ElTable>

              <ElFormItem label="自动生成的 JSON（只读）" class="json-preview">
                <ElInput :model-value="giftRulesJson" type="textarea" :rows="6" readonly />
              </ElFormItem>
            </div>
          </div>
        </ElTabPane>
      </ElTabs>

      <div class="save-footer">
        <ElButton type="primary" :loading="saving" @click="handleSave">保存</ElButton>
      </div>
    </ElCard>
  </div>
</template>

<script setup lang="ts">
  import { QuestionFilled } from '@element-plus/icons-vue'
  import { ElMessage } from 'element-plus'
  import {
    fetchWzszSettings,
    fetchSaveWzszSettings,
    type WzszSettingsMap,
    type WzszSettingsSavePayload
  } from '@/api/xtgl/jcpz/wzszapi'
  import { useCfpzStore } from '@/store/modules/cfpz'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'Wzsz' })

  interface GiftRule {
    min: number
    max: number
    zsprice: number
  }

  interface WebSettingsForm {
    sitename: string
    keywords: string
    description: string
    logo: string
    hlogo: string
    notice: string
    tcgonggao: string
    tcggkg: boolean
    ai_deepseek: string
    ai_provider: string
    ai_model: string
    ai_doubao: string
    ai_doubao_model: string
    ai_doubao_base_url: string
    ai_chat_api_url: string
    ai_chat_path: string
    ai_kefu_kg: boolean
    ai_auto_resume_kg: boolean
    ai_chat_fee: number
    ai_deepseek_model: string
    ai_deepseek_base_url: string
    ai_deepseek_timeout: number
    ai_deepseek_cache_time: number
    ai_kefu_prompt: string
    tongzhidizhi: string
    user_ktmoney: number
    agent_top_addprice: number
    agent_flat_open_extra_fee: number
    apikeyzd: number
    apikeyfy: number
    register_ip_day_limit: number
    epay_api: string
    epay_pid: string
    epay_key: string
    zdpay: number
    fllx: string
    api_proportion: number
    api_ck: number
    api_xd: number
    khyue: number
    qiandao_zdmoney: number
    qiandao_zs_min: number
    qiandao_zs_max: number
    epay_zs_hdtime: string
    epay_zs_hdmoney: number
    epay_zs_hdzs_min: number
    epay_zs_hdzs_max: number
    epay_zs_hd_mode: 'random' | 'fixed'
    epay_zs_hd_fixed_percent: number
    epay_zs_hd_bonus_cap: number
    online_zdye: number
    online_txsxf: number
    public_shop_token_secret: string
    public_shop_token_ttl_sec: number
    public_query_token_ttl_sec: number
    sykg: boolean
    sjqykg: boolean
    user_yqzc: boolean
    user_htkh: boolean
    agent_flat_open_enabled: boolean
    register_need_vercode: boolean
    login_slider_verify_enabled: boolean
    login_digit_verify_enabled: boolean
    is_qqpay: boolean
    is_wxpay: boolean
    is_alipay: boolean
    flkg: boolean
    settings: boolean
    qgkg: boolean
    khkg: boolean
    qiandao_kg: boolean
    zxczkg: boolean
    epay_zs_kg: boolean
    epay_zs_mijia: boolean
    epay_zs_zhiya: boolean
    epay_zs_hdkg: boolean
    online_ktx: boolean
    online_qykg: boolean
  }

  const loading = ref(false)
  const saving = ref(false)
  const cfpzStore = useCfpzStore()
  const activeTab = ref('site')
  const prettyJson = ref(false)
  const giftRules = ref<GiftRule[]>([])

  const form = reactive<WebSettingsForm>({
    sitename: '',
    keywords: '',
    description: '',
    logo: '',
    hlogo: '',
    notice: '',
    tcgonggao: '',
    tcggkg: true,
    ai_deepseek: '',
    ai_provider: 'deepseek',
    ai_model: '',
    ai_doubao: '',
    ai_doubao_model: '',
    ai_doubao_base_url: 'https://ark.cn-beijing.volces.com',
    ai_chat_api_url: '',
    ai_chat_path: '/chat/completions',
    ai_kefu_kg: false,
    ai_auto_resume_kg: true,
    ai_chat_fee: 0,
    ai_deepseek_model: 'deepseek-chat',
    ai_deepseek_base_url: 'https://api.deepseek.com/v1',
    ai_deepseek_timeout: 20,
    ai_deepseek_cache_time: 600,
    ai_kefu_prompt: '',
    tongzhidizhi: '',
    user_ktmoney: 0,
    agent_top_addprice: 0,
    agent_flat_open_extra_fee: 0,
    apikeyzd: 300,
    apikeyfy: 10,
    register_ip_day_limit: 1,
    epay_api: '',
    epay_pid: '',
    epay_key: '',
    zdpay: 0,
    fllx: '0',
    api_proportion: 0,
    api_ck: 0,
    api_xd: 0,
    khyue: 0,
    qiandao_zdmoney: 0,
    qiandao_zs_min: 0.1,
    qiandao_zs_max: 0.5,
    epay_zs_hdtime: '4',
    epay_zs_hdmoney: 50,
    epay_zs_hdzs_min: 20,
    epay_zs_hdzs_max: 40,
    epay_zs_hd_mode: 'random',
    epay_zs_hd_fixed_percent: 20,
    epay_zs_hd_bonus_cap: 0,
    online_zdye: 10,
    online_txsxf: 0,
    public_shop_token_secret: '',
    public_shop_token_ttl_sec: 7200,
    public_query_token_ttl_sec: 259200,
    sykg: true,
    sjqykg: false,
    user_yqzc: true,
    user_htkh: true,
    agent_flat_open_enabled: false,
    register_need_vercode: true,
    login_slider_verify_enabled: true,
    login_digit_verify_enabled: false,
    is_qqpay: false,
    is_wxpay: true,
    is_alipay: true,
    flkg: true,
    settings: true,
    qgkg: false,
    khkg: true,
    qiandao_kg: true,
    zxczkg: true,
    epay_zs_kg: false,
    epay_zs_mijia: false,
    epay_zs_zhiya: false,
    epay_zs_hdkg: false,
    online_ktx: true,
    online_qykg: true
  })

  const giftRulesJson = computed(() => {
    return JSON.stringify(
      giftRules.value.map((rule) => ({
        min: normalizeNumber(rule.min),
        max: normalizeNumber(rule.max),
        zsprice: normalizeNumber(rule.zsprice)
      })),
      null,
      prettyJson.value ? 2 : 0
    )
  })

  onMounted(async () => {
    await loadSettings()
  })

  const normalizeNumber = (value: unknown, defaultValue = 0) => {
    const num = Number(value)
    if (!Number.isFinite(num)) {
      return defaultValue
    }
    return num
  }

  const normalizeInt = (value: unknown, defaultValue = 0, minValue = 0) => {
    const num = Math.trunc(normalizeNumber(value, defaultValue))
    return Math.max(num, minValue)
  }

  const toBool = (value: string | undefined, defaultValue: boolean) => {
    if (value === undefined || value === null || value === '') {
      return defaultValue
    }
    const normalized = String(value).trim().toLowerCase()
    return (
      normalized === '1' || normalized === 'true' || normalized === 'on' || normalized === 'yes'
    )
  }

  const parseRange = (value: string, withPercent = false) => {
    const cleaned = String(value || '')
      .trim()
      .replace(/\s+/g, '')
      .replace(/%/g, withPercent ? '' : '%')
    if (!cleaned) {
      return { min: 0, max: 0 }
    }

    const parts = cleaned.split('-')
    if (parts.length < 2) {
      return { min: normalizeNumber(parts[0], 0), max: 0 }
    }
    return {
      min: normalizeNumber(parts[0], 0),
      max: normalizeNumber(parts[1], 0)
    }
  }

  const buildRange = (min: number, max: number, suffix = '') => {
    return `${normalizeNumber(min)}${suffix}-${normalizeNumber(max)}${suffix}`
  }

  const createRandomSecret = (byteSize = 32) => {
    const size = normalizeInt(byteSize, 32, 16)
    if (typeof window !== 'undefined' && window.crypto?.getRandomValues) {
      const bytes = new Uint8Array(size)
      window.crypto.getRandomValues(bytes)
      return Array.from(bytes, (item) => item.toString(16).padStart(2, '0')).join('')
    }
    return Array.from({ length: size * 2 }, () => Math.floor(Math.random() * 16).toString(16)).join(
      ''
    )
  }

  const generateShopTokenSecret = () => {
    form.public_shop_token_secret = createRandomSecret(32)
    ElMessage.success('已生成新的商城令牌密钥')
  }

  const resetTokenTtlDefaults = () => {
    form.public_shop_token_ttl_sec = 7200
    form.public_query_token_ttl_sec = 259200
    ElMessage.success('已恢复推荐有效期')
  }

  const formatSeconds = (seconds: number) => {
    const safe = normalizeInt(seconds, 0, 0)
    if (!safe) return '0秒'
    const days = Math.floor(safe / 86400)
    const hours = Math.floor((safe % 86400) / 3600)
    const mins = Math.floor((safe % 3600) / 60)
    if (days > 0) return `${days}天${hours}小时`
    if (hours > 0) return `${hours}小时${mins}分钟`
    return `${mins}分钟`
  }

  const parseGiftRules = (raw: string) => {
    const text = String(raw || '').trim()
    if (!text) {
      return []
    }

    try {
      const parsed = JSON.parse(text)
      if (!Array.isArray(parsed)) {
        return []
      }

      return parsed
        .map((item) => ({
          min: normalizeNumber((item as any)?.min),
          max: normalizeNumber((item as any)?.max),
          zsprice: normalizeNumber((item as any)?.zsprice)
        }))
        .filter(
          (item) =>
            Number.isFinite(item.min) && Number.isFinite(item.max) && Number.isFinite(item.zsprice)
        )
    } catch {
      return []
    }
  }

  const applySettings = (data: WzszSettingsMap) => {
    form.sitename = data.sitename || ''
    form.keywords = data.keywords || ''
    form.description = data.description || ''
    form.logo = data.logo || ''
    form.hlogo = data.hlogo || ''
    form.notice = data.notice || ''
    form.tcgonggao = data.tcgonggao || ''
    form.tcggkg = toBool(data.tcggkg, true)
    form.ai_deepseek = data.ai_deepseek || ''
    form.ai_provider = data.ai_provider || 'deepseek'
    form.ai_model = data.ai_model || ''
    form.ai_doubao = data.ai_doubao || ''
    form.ai_doubao_model = data.ai_doubao_model || ''
    form.ai_doubao_base_url = data.ai_doubao_base_url || 'https://ark.cn-beijing.volces.com'
    form.ai_chat_api_url = data.ai_chat_api_url || ''
    form.ai_chat_path = data.ai_chat_path || '/chat/completions'
    form.ai_kefu_kg = toBool(data.ai_kefu_kg, false)
    form.ai_auto_resume_kg = toBool(data.ai_auto_resume_kg, true)
    form.ai_chat_fee = normalizeNumber(data.ai_chat_fee)
    form.ai_deepseek_model = data.ai_deepseek_model || 'deepseek-chat'
    form.ai_deepseek_base_url = data.ai_deepseek_base_url || 'https://api.deepseek.com/v1'
    form.ai_deepseek_timeout = normalizeNumber(data.ai_deepseek_timeout, 20)
    form.ai_deepseek_cache_time = normalizeNumber(data.ai_deepseek_cache_time, 600)
    form.ai_kefu_prompt = data.ai_kefu_prompt || ''
    form.tongzhidizhi = data.tongzhidizhi || ''
    form.user_ktmoney = normalizeNumber(data.user_ktmoney)
    form.agent_top_addprice = normalizeNumber(data.agent_top_addprice)
    form.agent_flat_open_extra_fee = normalizeNumber(data.agent_flat_open_extra_fee)
    form.apikeyzd = normalizeNumber(data.apikeyzd, 300)
    form.apikeyfy = normalizeNumber(data.apikeyfy, 10)
    form.register_ip_day_limit = normalizeNumber(data.register_ip_day_limit, 1)
    form.epay_api = data.epay_api || ''
    form.epay_pid = data.epay_pid || ''
    form.epay_key = data.epay_key || ''
    form.zdpay = normalizeNumber(data.zdpay)
    form.fllx = data.fllx || '0'
    form.api_proportion = normalizeNumber(data.api_proportion)
    form.api_ck = normalizeNumber(data.api_ck)
    form.api_xd = normalizeNumber(data.api_xd)
    form.khyue = normalizeNumber(data.khyue)
    form.qiandao_zdmoney = normalizeNumber(data.qiandao_zdmoney)
    form.epay_zs_hdtime = data.epay_zs_hdtime || '4'
    form.epay_zs_hdmoney = normalizeNumber(data.epay_zs_hdmoney, 50)
    form.online_zdye = normalizeNumber(data.online_zdye ?? data.shop_unlock_min_balance, 10)
    form.online_txsxf = normalizeNumber(data.online_txsxf ?? data.withdraw_fee_rate, 0)
    form.public_shop_token_secret = String(data.public_shop_token_secret || '').trim()
    form.public_shop_token_ttl_sec = normalizeInt(data.public_shop_token_ttl_sec, 7200, 600)
    form.public_query_token_ttl_sec = normalizeInt(data.public_query_token_ttl_sec, 259200, 1800)

    const qiandaoRange = parseRange(data.qiandao_zs || '', false)
    form.qiandao_zs_min = qiandaoRange.min
    form.qiandao_zs_max = qiandaoRange.max

    const activityRange = parseRange(data.epay_zs_hdzs || '', true)
    form.epay_zs_hdzs_min = activityRange.min
    form.epay_zs_hdzs_max = activityRange.max
    form.epay_zs_hd_mode = data.epay_zs_hd_mode === 'fixed' ? 'fixed' : 'random'
    form.epay_zs_hd_fixed_percent = normalizeNumber(
      data.epay_zs_hd_fixed_percent,
      activityRange.min
    )
    form.epay_zs_hd_bonus_cap = normalizeNumber(data.epay_zs_hd_bonus_cap, 0)

    const parsedRules = parseGiftRules(data.epay_zs || '')
    giftRules.value = parsedRules

    form.sykg = toBool(data.sykg, true)
    form.sjqykg = toBool(data.sjqykg, false)
    form.user_yqzc = toBool(data.user_yqzc, true)
    form.user_htkh = toBool(data.user_htkh, true)
    form.agent_flat_open_enabled = toBool(data.agent_flat_open_enabled, false)
    form.register_need_vercode = toBool(data.register_need_vercode, true)
    form.login_slider_verify_enabled = toBool(data.login_slider_verify_enabled, true)
    form.login_digit_verify_enabled = toBool(data.login_digit_verify_enabled, false)
    form.is_qqpay = toBool(data.is_qqpay, false)
    form.is_wxpay = toBool(data.is_wxpay, true)
    form.is_alipay = toBool(data.is_alipay, true)
    form.flkg = toBool(data.flkg, true)
    form.settings = toBool(data.settings, true)
    form.qgkg = toBool(data.qgkg, false)
    form.khkg = toBool(data.khkg, true)
    form.qiandao_kg = toBool(data.qiandao_kg, true)
    form.zxczkg = toBool(data.zxczkg, true)
    form.epay_zs_kg = toBool(data.epay_zs_kg, false)
    form.epay_zs_mijia = toBool(data.epay_zs_mijia, false)
    form.epay_zs_zhiya = toBool(data.epay_zs_zhiya, false)
    form.epay_zs_hdkg = toBool(data.epay_zs_hdkg, false)
    form.online_ktx = toBool(data.online_ktx ?? data.withdraw_enabled, true)
    form.online_qykg = toBool(data.online_qykg ?? data.shop_open_enabled, true)
  }

  const buildPayload = (): WzszSettingsSavePayload => {
    return {
      sitename: form.sitename,
      keywords: form.keywords,
      description: form.description,
      logo: form.logo,
      hlogo: form.hlogo,
      notice: form.notice,
      tcgonggao: form.tcgonggao,
      tcggkg: form.tcggkg ? '1' : '0',
      ai_deepseek: form.ai_deepseek,
      ai_provider: form.ai_provider,
      ai_model: form.ai_model,
      ai_doubao: form.ai_doubao,
      ai_doubao_model: form.ai_doubao_model,
      ai_doubao_base_url: form.ai_doubao_base_url,
      ai_chat_api_url: form.ai_chat_api_url,
      ai_chat_path: form.ai_chat_path,
      ai_kefu_kg: form.ai_kefu_kg ? '1' : '0',
      ai_auto_resume_kg: form.ai_auto_resume_kg ? '1' : '0',
      ai_chat_fee: String(normalizeNumber(form.ai_chat_fee)),
      ai_deepseek_model: form.ai_deepseek_model,
      ai_deepseek_base_url: form.ai_deepseek_base_url,
      ai_deepseek_timeout: String(normalizeNumber(form.ai_deepseek_timeout, 20)),
      ai_deepseek_cache_time: String(normalizeNumber(form.ai_deepseek_cache_time, 600)),
      ai_kefu_prompt: form.ai_kefu_prompt,
      tongzhidizhi: form.tongzhidizhi,
      user_ktmoney: String(normalizeNumber(form.user_ktmoney)),
      agent_top_addprice: String(normalizeNumber(form.agent_top_addprice)),
      agent_flat_open_extra_fee: String(normalizeNumber(form.agent_flat_open_extra_fee)),
      apikeyzd: String(normalizeNumber(form.apikeyzd, 300)),
      apikeyfy: String(normalizeNumber(form.apikeyfy, 10)),
      register_ip_day_limit: String(normalizeNumber(form.register_ip_day_limit, 1)),
      epay_api: form.epay_api,
      epay_pid: form.epay_pid,
      epay_key: form.epay_key,
      zdpay: String(normalizeNumber(form.zdpay)),
      zxczkg: form.zxczkg ? '1' : '0',
      fllx: form.fllx,
      api_proportion: String(normalizeNumber(form.api_proportion)),
      api_ck: String(normalizeNumber(form.api_ck)),
      api_xd: String(normalizeNumber(form.api_xd)),
      khyue: String(normalizeNumber(form.khyue)),
      qiandao_kg: form.qiandao_kg ? '1' : '0',
      qiandao_zdmoney: String(normalizeNumber(form.qiandao_zdmoney)),
      qiandao_zs: buildRange(form.qiandao_zs_min, form.qiandao_zs_max),
      epay_zs: giftRulesJson.value || '[]',
      epay_zs_kg: form.epay_zs_kg ? '1' : '0',
      epay_zs_mijia: form.epay_zs_mijia ? '1' : '0',
      epay_zs_zhiya: form.epay_zs_zhiya ? '1' : '0',
      epay_zs_hdkg: form.epay_zs_hdkg ? '1' : '0',
      epay_zs_hdtime: form.epay_zs_hdtime,
      epay_zs_hdmoney: String(normalizeNumber(form.epay_zs_hdmoney)),
      epay_zs_hdzs: buildRange(form.epay_zs_hdzs_min, form.epay_zs_hdzs_max, '%'),
      epay_zs_hd_mode: form.epay_zs_hd_mode,
      epay_zs_hd_fixed_percent: String(normalizeNumber(form.epay_zs_hd_fixed_percent)),
      epay_zs_hd_bonus_cap: String(normalizeNumber(form.epay_zs_hd_bonus_cap)),
      online_zdye: String(normalizeNumber(form.online_zdye)),
      online_txsxf: String(normalizeNumber(form.online_txsxf)),
      public_shop_token_secret: String(form.public_shop_token_secret || '').trim(),
      public_shop_token_ttl_sec: String(normalizeInt(form.public_shop_token_ttl_sec, 7200, 600)),
      public_query_token_ttl_sec: String(
        normalizeInt(form.public_query_token_ttl_sec, 259200, 1800)
      ),
      online_ktx: form.online_ktx ? '1' : '0',
      online_qykg: form.online_qykg ? '1' : '0',
      sykg: form.sykg ? '1' : '0',
      sjqykg: form.sjqykg ? '1' : '0',
      user_yqzc: form.user_yqzc ? '1' : '0',
      user_htkh: form.user_htkh ? '1' : '0',
      agent_flat_open_enabled: form.agent_flat_open_enabled ? '1' : '0',
      register_need_vercode: form.register_need_vercode ? '1' : '0',
      login_slider_verify_enabled: form.login_slider_verify_enabled ? '1' : '0',
      login_digit_verify_enabled: form.login_digit_verify_enabled ? '1' : '0',
      is_qqpay: form.is_qqpay ? '1' : '0',
      is_wxpay: form.is_wxpay ? '1' : '0',
      is_alipay: form.is_alipay ? '1' : '0',
      flkg: form.flkg ? '1' : '0',
      settings: form.settings ? '1' : '0',
      qgkg: form.qgkg ? '1' : '0',
      khkg: form.khkg ? '1' : '0'
    }
  }

  const addGiftRule = () => {
    giftRules.value.push({
      min: 0,
      max: 0,
      zsprice: 0
    })
  }

  const removeGiftRule = (index: number) => {
    giftRules.value.splice(index, 1)
  }

  const clearGiftRules = () => {
    giftRules.value = []
  }

  const sortGiftRulesByMin = () => {
    giftRules.value = [...giftRules.value].sort(
      (a, b) => normalizeNumber(a.min) - normalizeNumber(b.min)
    )
  }

  const formatGiftRulesJson = () => {
    prettyJson.value = true
    sortGiftRulesByMin()
    ElMessage.success('规则已规范化，JSON 预览已格式化')
  }

  const resolveRequestErrorMessage = (error: unknown, fallback: string) => {
    if (!isHttpError(error)) {
      return fallback
    }
    if (error.code === 401) {
      return '未登录或登录已过期，请重新登录后再试'
    }
    if (error.code === 403) {
      return '当前账号没有网站设置权限，请使用管理员账号'
    }
    if (error.code === 404) {
      return '网站设置接口不存在，请重启后端并确认已部署最新版本'
    }
    if (error.code >= 500) {
      return '后端服务异常，请稍后重试并检查后端日志'
    }
    return fallback
  }

  const loadSettings = async () => {
    loading.value = true
    try {
      const data = await fetchWzszSettings()
      applySettings(data)
      prettyJson.value = false
    } catch (error: unknown) {
      ElMessage.error(
        resolveRequestErrorMessage(error, '网站设置加载失败，请检查接口权限或后端服务')
      )
    } finally {
      loading.value = false
    }
  }

  const handleSave = async () => {
    try {
      saving.value = true
      const payload = buildPayload()
      await fetchSaveWzszSettings(payload)
      await cfpzStore.load(true).catch(() => undefined)
      ElMessage.success('网站设置保存成功')
      await loadSettings()
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '网站设置保存失败，请稍后重试'))
    } finally {
      saving.value = false
    }
  }
</script>

<style scoped lang="scss">
  .wzsz-page {
    padding-bottom: 8px;
  }

  .content-card {
    :deep(.el-card__body) {
      padding-top: 12px;
      padding-bottom: 0;
    }

    :deep(.el-input-number) {
      width: 100%;
    }
  }

  .save-footer {
    position: sticky;
    bottom: 0;
    z-index: 10;
    margin-top: 12px;
    padding: 12px 0;
    border-top: 1px solid var(--el-border-color-lighter);
    background: var(--el-bg-color);
    display: flex;
    justify-content: flex-end;
  }

  .switch-grid {
    margin-bottom: 14px;
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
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
    box-sizing: border-box;
  }

  .hint-text {
    margin-top: 6px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
    line-height: 1.5;
  }

  .label-with-tip {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    line-height: 1;
  }

  .label-tip-icon {
    color: var(--el-text-color-secondary);
    cursor: pointer;
    font-size: 14px;
  }

  .label-tip-icon:hover {
    color: var(--el-color-primary);
  }

  .section-card {
    margin-bottom: 16px;
    padding: 14px;
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 10px;
    background: var(--el-bg-color-overlay);
  }

  .section-card:last-child {
    margin-bottom: 0;
  }

  .section-title {
    margin-bottom: 12px;
    font-size: 14px;
    font-weight: 600;
    color: var(--el-text-color-primary);
  }

  .rule-editor {
    margin-top: 8px;
  }

  .rule-header {
    margin-bottom: 10px;
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 10px;
    flex-wrap: wrap;
  }

  .rule-title {
    font-size: 14px;
    font-weight: 600;
    line-height: 1.4;
  }

  .rule-tip {
    margin-top: 4px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }

  .rule-table {
    width: 100%;
  }

  .json-preview {
    margin-top: 12px;
    margin-bottom: 0;
  }

  @media (max-width: 768px) {
    .switch-grid {
      grid-template-columns: 1fr;
    }
  }
</style>
