<template>
  <div class="flex w-full h-screen">
    <LoginLeftView />

    <div class="relative flex-1">
      <AuthTopBar />

      <div class="policy-page">
        <div class="policy-content">
          <div class="policy-header">
            <h2>免责说明使用条款</h2>
            <p>请在注册前认真阅读以下内容</p>
          </div>

          <ElScrollbar class="policy-scroll">
            <div class="policy-section-list">
              <ElCard
                v-for="section in sections"
                :key="section.title"
                class="policy-card"
                shadow="hover"
              >
                <template #header>
                  <div class="policy-card-title">
                    <span class="bar"></span>
                    <span>{{ section.title }}</span>
                  </div>
                </template>
                <div class="policy-card-content">
                  <p v-for="(line, idx) in section.lines" :key="`${section.title}-${idx}`">
                    {{ line }}
                  </p>
                  <ElAlert
                    v-if="section.important"
                    class="policy-alert"
                    type="warning"
                    :closable="false"
                    show-icon
                    :title="section.important"
                  />
                </div>
              </ElCard>
            </div>
          </ElScrollbar>

          <div class="policy-actions">
            <ElButton type="primary" size="large" @click="goRegister">返回注册</ElButton>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
  defineOptions({ name: 'PrivacyPolicy' })

  interface PolicySection {
    title: string
    lines: string[]
    important?: string
  }

  const router = useRouter()

  const sections: PolicySection[] = [
    {
      title: '使用条款',
      lines: [
        '使用条款适用于本网站。您使用本网站，即表示您同意本使用条款；如果您不同意，请勿使用本网站。',
        '在法律允许范围内，本网站保留自行决定任何时候变更本使用条款内容的权利，您有责任定期查看本使用条款的变更。',
        '您在变更信息发布之后继续使用本网站，即表示您同意且接受该变更。'
      ]
    },
    {
      title: '退款说明',
      lines: [
        '如订单中途出现问题，不是中途改密码、顶号、恶意提交、嫌弃慢、官方更新等用户行为导致的情况，订单退款需反馈上级并与货源方协商。',
        '协商后通常在 24 小时内自动退款；若货源方不退款，本站也无法执行退款。'
      ],
      important:
        '货源方突发情况（不限于跑步、强国、打卡、网课等）导致的问题，退款将暂时退到冻结余额，待货源方恢复后解冻；若货源方跑路或余额无法消耗，本站无法提前解冻或倒贴赔款。'
    },
    {
      title: '渠道说明',
      lines: [
        '所有渠道来源于用户推荐或共同收集的公开项目，仅提供渠道信息，不做背书担保。',
        '使用有风险，选择需谨慎。请根据您对项目的理解决定是否提交，默认提交即视为您接受相关风险。'
      ]
    },
    {
      title: '免责声明',
      lines: [
        '本网站出于个人兴趣爱好，结合互联网热心朋友分享搭建。',
        '利用本网站所做出的任何行为，与本站无关。本站坚决杜绝违法犯罪行为，发现后有权封禁并删除账号。',
        '因使用本网站引致的任何意外、疏忽、合约毁坏、诽谤、版权或知识产权侵犯及其造成的任何损失，本站概不负责。'
      ],
      important: '若有问题：请自己受着，没有解决方案。'
    },
    {
      title: '网站信息及说明',
      lines: [
        '本网站在其所在地进行管理及运营。尽管全球可访问本网站，但并非所有在本网站提及的功能、产品或服务都适用于所有地区。',
        '若您在所在地之外访问本网站，属于您个人决定，且需自行遵守当地适用法律。'
      ]
    },
    {
      title: '账户安全',
      lines: [
        '您可能需要注册/登录账号后才能使用部分功能或服务。',
        '您需自行对账户信息（包括密码）保密，并对该账户下发生的全部行为负责。'
      ]
    }
  ]

  const goRegister = () => {
    router.push({ name: 'Register' })
  }
</script>

<style scoped>
  .policy-page {
    position: absolute;
    inset: 0;
    padding: 28px 22px 18px;
  }

  .policy-content {
    max-width: 980px;
    height: 100%;
    margin: 0 auto;
    background: var(--el-bg-color-page);
    border: 1px solid var(--el-border-color-light);
    border-radius: 12px;
    display: flex;
    flex-direction: column;
    overflow: hidden;
  }

  .policy-header {
    padding: 22px 26px 12px;
    border-bottom: 1px solid var(--el-border-color-lighter);
  }

  .policy-header h2 {
    margin: 0;
    font-size: 24px;
    font-weight: 700;
    color: var(--el-text-color-primary);
  }

  .policy-header p {
    margin: 8px 0 0;
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }

  .policy-scroll {
    flex: 1;
  }

  .policy-section-list {
    padding: 18px 22px 6px;
  }

  .policy-card {
    margin-bottom: 14px;
    border-radius: 10px;
  }

  .policy-card-title {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 16px;
    font-weight: 700;
    color: var(--el-color-primary);
  }

  .policy-card-title .bar {
    width: 4px;
    height: 16px;
    border-radius: 4px;
    background: var(--el-color-primary);
  }

  .policy-card-content p {
    margin: 0 0 10px;
    line-height: 1.8;
    color: var(--el-text-color-regular);
    font-size: 14px;
  }

  .policy-alert {
    margin-top: 6px;
  }

  .policy-actions {
    position: sticky;
    bottom: 0;
    border-top: 1px solid var(--el-border-color-lighter);
    background: var(--el-bg-color-page);
    padding: 14px 22px 16px;
    display: flex;
    justify-content: center;
  }

  @media (max-width: 768px) {
    .policy-page {
      padding: 10px;
    }

    .policy-header {
      padding: 16px 14px 10px;
    }

    .policy-header h2 {
      font-size: 20px;
    }

    .policy-section-list {
      padding: 12px 10px 2px;
    }

    .policy-actions {
      padding: 10px;
    }

    .policy-actions :deep(.el-button) {
      width: 100%;
    }
  }
</style>
