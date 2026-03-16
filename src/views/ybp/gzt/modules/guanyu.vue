<template>
  <div class="art-card p-5 flex-b mb-5 max-sm:mb-4">
    <div>
      <h2 class="text-2xl font-medium">关于项目</h2>
      <p class="text-g-700 mt-1">{{ sysName }} 是一个聚焦效率的业务管理工作台</p>
      <p class="text-g-700 mt-1">当前为第1步前端迁移版：先保证流程可运行，后续再切后端新接口</p>

      <div class="flex flex-wrap gap-3.5 max-w-150 mt-9">
        <div class="gy-link" v-for="it in links" :key="it.label" @click="go(it.url)">
          <span class="text-g-700">{{ it.label }}</span>
          <ArtSvgIcon icon="ri:arrow-right-s-line" class="text-lg text-g-600" />
        </div>
      </div>
    </div>
    <img class="w-75 max-md:!hidden" src="@imgs/draw/draw1.png" alt="draw1" />
  </div>
</template>

<script setup lang="ts">
  import AppConfig from '@/config'
  import { WEB_LINKS } from '@/utils/constants'

  const sysName = AppConfig.systemInfo.name
  const links = [
    { label: '项目官网', url: WEB_LINKS.DOCS },
    { label: '文档', url: WEB_LINKS.INTRODUCE },
    { label: 'Github', url: WEB_LINKS.GITHUB_HOME },
    { label: '哔哩哔哩', url: WEB_LINKS.BILIBILI }
  ]

  const go = (url: string) => {
    window.open(url, '_blank', 'noopener,noreferrer')
  }
</script>

<style scoped>
  .gy-link {
    display: flex;
    width: 240px;
    height: 50px;
    cursor: pointer;
    border: 1px solid var(--art-border-color);
    border-radius: 10px;
    background: var(--art-main-bg-color);
    align-items: center;
    justify-content: space-between;
    padding: 0 14px;
    transition: 0.3s;
  }

  .gy-link:hover {
    transform: translateY(-4px);
  }

  @media (width <= 768px) {
    .gy-link {
      width: 100%;
    }
  }
</style>
