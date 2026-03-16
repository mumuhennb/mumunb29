import request from '@/utils/http'

/**
 * 分类设置 - 数据类型定义
 */
export interface FlszItem {
  id: number
  sort: number
  topSort: number
  name: string
  status: string
  tjxm: number
  time: string
  tagsJson: string
  goodsCount: number
}

export interface FlszPageResponse {
  total: number
  page: number
  size: number
  list: FlszItem[]
}

export interface FlszListParams {
  page: number
  size: number
  keyword?: string
  display?: string
  recommend?: '0' | '1'
}

export interface FlszSavePayload {
  sort?: number
  name: string
  status: string
  tjxm: number
  topSort?: number
  tags?: string[]
  uid?: number
}

export interface FlszBulkPayload {
  op: 'recommend' | 'unrecommend' | 'show' | 'hide' | 'delete'
  ids: number[]
}

export interface FlszSortItem {
  id: number
  sort?: number
  topSort?: number
}

/**
 * 分类设置 - API 接口
 */

// 获取分类列表
export async function fetchFlszList(params: FlszListParams) {
  const pageData = await request.get<FlszPageResponse>({
    url: '/api/xtgl/sppz/flsz/list',
    params: {
      current: params.page,
      size: params.size,
      keyword: params.keyword,
      display: params.display,
      recommend: params.recommend
    }
  })

  return {
    records: pageData.list || [],
    total: Number(pageData.total || 0),
    current: Number(pageData.page || params.page || 1),
    size: Number(pageData.size || params.size || 15)
  }
}

// 创建分类
export async function fetchCreateFlsz(data: FlszSavePayload) {
  return request.post<number>({
    url: '/api/xtgl/sppz/flsz/save',
    data
  })
}

// 更新分类
export async function fetchUpdateFlsz(id: number, data: FlszSavePayload) {
  return request.put<boolean>({
    url: `/api/xtgl/sppz/flsz/update/${id}`,
    data
  })
}

// 删除分类
export async function fetchDeleteFlsz(id: number) {
  return request.del<boolean>({
    url: `/api/xtgl/sppz/flsz/delete/${id}`
  })
}

// 批量删除分类
export async function fetchDeleteFlszBatch(ids: number[]) {
  return request.del<boolean>({
    url: '/api/xtgl/sppz/flsz/batch-delete',
    data: { ids }
  })
}

// 批量操作（推荐/取消推荐/显示/隐藏）
export async function fetchFlszBulk(payload: FlszBulkPayload) {
  return request.post<boolean>({
    url: '/api/xtgl/sppz/flsz/bulk',
    data: payload
  })
}

// 排序/置顶保存
export async function fetchFlszSort(list: FlszSortItem[]) {
  return request.post<{ updated: number }>({
    url: '/api/xtgl/sppz/flsz/sort',
    data: { list }
  })
}

// 热度推荐
export async function fetchFlszHotRecommend(topn = 5) {
  return request.post<{ selected: number[]; count: number }>({
    url: '/api/xtgl/sppz/flsz/hot-recommend',
    data: { topn }
  })
}
