import request from '@/utils/http'

const base = '/api/xtgl/xtxx/btzy'

export interface BtzyStats {
  cpu: number
  load: {
    load1: number
    load5: number
    load15: number
    cores: number
  }
  fz: number
  mem: {
    total: number
    used: number
    avail: number
    percent: number
  }
  disk: {
    total: number
    used: number
    free: number
    percent: number
  }
  net: {
    iface: string
    rx_total: number
    tx_total: number
    rx_speed: number
    tx_speed: number
    established: number
    listening: number
  }
  mysql: {
    healthy: boolean
    pool: number
    idle: number
    used: number
    overflow: number
    threads_running: number
    threads_connected: number
    aborted_connects: number
    note: string
  }
  redis: {
    connected: boolean
    keys: number
    used_memory: number
    hit_rate: number
    clients: number
    version: string
  }
  app: {
    pid: number
    threads: number
    connections: number | null
    files: number | null
    mem_percent: number | null
  }
  sys: {
    cpu_model: string
    kernel: string
    os: string
    arch: string
    java_version: string
    mysql_version: string
    redis_version: string
    nginx_version: string
    mem_total: string
    hostname: string
    uptime: string
  }
  ip: {
    public: string
    client: string
    route_src: string
    local: string
  }
  ts: number
}

export function fetchBtzyStats() {
  return request.get<BtzyStats>({
    url: `${base}/stats`,
    showErrorMessage: false
  })
}

// 兼容旧占位命名
export function fetch_btzyapi_list() {
  return fetchBtzyStats()
}
