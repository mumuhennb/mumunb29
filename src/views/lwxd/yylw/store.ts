import type { InjectionKey } from 'vue'

export interface YylwPageStore {
  [key: string]: any
}

export const yylwStoreKey: InjectionKey<YylwPageStore> = Symbol('yylwStore')
