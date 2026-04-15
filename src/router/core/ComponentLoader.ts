import { h } from 'vue'

export class ComponentLoader {
  private static readonly IMPORT_RETRY_COUNT = 1
  private static readonly RETRY_DELAY_MS = 120
  private modules: Record<string, () => Promise<any>>

  constructor() {
    // Dynamically import all vue components under views.
    this.modules = import.meta.glob([
      '../../views/**/*.vue',
      '!../../views/**/*.preview.vue'
    ])
  }

  /**
   * Load route component with tolerant path normalization.
   */
  load(componentPath: string, fallbackPath = ''): () => Promise<any> {
    const normalizedComponentPath = this.normalizePath(componentPath)
    const normalizedFallbackPath = this.normalizePath(fallbackPath)
    const candidates = this.buildCandidates(normalizedComponentPath, normalizedFallbackPath)

    for (const candidate of candidates) {
      const module = this.modules[candidate]
      if (module) {
        return this.createResilientLoader(module, candidate, componentPath, fallbackPath)
      }
    }

    console.error(
      `[ComponentLoader] Component not found: componentPath="${componentPath}" fallbackPath="${fallbackPath}" candidates=${candidates.join(', ')}`
    )

    return this.createErrorComponent(componentPath, fallbackPath)
  }

  /**
   * Load layout component.
   */
  loadLayout(): () => Promise<any> {
    return () => import('@/views/index/index.vue')
  }

  /**
   * Load iframe component.
   */
  loadIframe(): () => Promise<any> {
    return () => import('@/views/system/iframe/index.vue')
  }

  /**
   * Create route error component when view cannot be resolved.
   */
  private createErrorComponent(componentPath: string, fallbackPath: string): () => Promise<any> {
    return () =>
      Promise.resolve({
        render() {
          const text = `Component not found: ${componentPath || '[empty]'}${fallbackPath ? ` (fallback: ${fallbackPath})` : ''}`
          return h(
            'div',
            {
              class: 'route-error',
              style: 'padding: 16px; color: #f56c6c; line-height: 1.5;'
            },
            text
          )
        }
      })
  }

  /**
   * Wrap module loader with retry to tolerate transient import failures.
   */
  private createResilientLoader(
    loader: () => Promise<any>,
    candidatePath: string,
    componentPath: string,
    fallbackPath: string
  ): () => Promise<any> {
    return async () => {
      let lastError: unknown
      const maxAttempts = ComponentLoader.IMPORT_RETRY_COUNT + 1

      for (let attempt = 1; attempt <= maxAttempts; attempt++) {
        try {
          return await loader()
        } catch (error) {
          lastError = error
          if (attempt < maxAttempts) {
            console.warn(
              `[ComponentLoader] Failed to import component (${attempt}/${maxAttempts}), retrying: ${candidatePath}`,
              error
            )
            await this.delay(ComponentLoader.RETRY_DELAY_MS)
          }
        }
      }

      console.error(
        `[ComponentLoader] Component import failed after ${maxAttempts} attempts: componentPath="${componentPath}" fallbackPath="${fallbackPath}" candidate="${candidatePath}"`,
        lastError
      )

      return this.createLoadFailedComponent(componentPath, fallbackPath, candidatePath)
    }
  }

  /**
   * Create a visible route component for async import failures.
   */
  private createLoadFailedComponent(
    componentPath: string,
    fallbackPath: string,
    candidatePath: string
  ): any {
    return {
      render() {
        const text = `Component load failed: ${componentPath || '[empty]'}${fallbackPath ? ` (fallback: ${fallbackPath})` : ''} [candidate: ${candidatePath}]`
        return h(
          'div',
          {
            class: 'route-error',
            style: 'padding: 16px; color: #f56c6c; line-height: 1.5;'
          },
          text
        )
      }
    }
  }

  /**
   * Normalize component path.
   */
  private normalizePath(path: string): string {
    if (!path) {
      return ''
    }

    let normalized = path.trim()
    if (!normalized) {
      return ''
    }

    normalized = normalized.split('?')[0].split('#')[0]
    normalized = normalized.replace(/\\/g, '/')
    normalized = normalized.replace(/\/{2,}/g, '/')
    normalized = normalized.replace(/\.vue$/i, '')
    normalized = normalized.replace(/\/+$/, '')

    if (!normalized) {
      return ''
    }

    if (!normalized.startsWith('/')) {
      normalized = `/${normalized}`
    }

    return normalized
  }

  /**
   * Build candidate import keys for route component matching.
   */
  private buildCandidates(componentPath: string, fallbackPath: string): string[] {
    const candidates = new Set<string>()

    const pushCandidate = (path: string) => {
      if (!path) {
        return
      }

      candidates.add(`../../views${path}.vue`)
      candidates.add(`../../views${path}/index.vue`)

      if (path.endsWith('/index')) {
        const basePath = path.slice(0, -'/index'.length)
        if (basePath) {
          candidates.add(`../../views${basePath}.vue`)
          candidates.add(`../../views${basePath}/index.vue`)
        }
      }
    }

    pushCandidate(componentPath)
    if (fallbackPath && fallbackPath !== componentPath) {
      pushCandidate(fallbackPath)
    }

    return [...candidates]
  }

  private delay(ms: number): Promise<void> {
    return new Promise((resolve) => setTimeout(resolve, ms))
  }
}
