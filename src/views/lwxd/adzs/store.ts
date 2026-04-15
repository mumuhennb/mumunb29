import type { InjectionKey } from 'vue'

export interface AdzsPageStore {
  [key: string]: any
}

export const adzsStoreKey: InjectionKey<AdzsPageStore> = Symbol('adzsStore')
