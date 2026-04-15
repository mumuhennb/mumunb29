export interface PlatformOption {
  value: string
  label: string
}

export interface SchoolOption {
  id: string
  name: string
}

export const platformOptions: PlatformOption[] = [
  { value: '1', label: '工学云' },
  { value: '2', label: '校友邦' },
  { value: '3', label: '黔职通' },
  { value: '4', label: '职校家园' },
  { value: '5', label: '习讯云' },
  { value: '6', label: '江西职教' },
  { value: '7', label: '学习通' },
  { value: '8', label: '慧职教' },
  { value: '9', label: '广西职业' },
  { value: '10', label: '云实习助理' },
  { value: '11', label: '习行(学生版)' },
  { value: '12', label: '湄洲湾实习' },
  { value: '13', label: '校企益邦' },
  { value: '14', label: '博行' },
  { value: '15', label: 'C30在线' },
  { value: '16', label: '智慧教服' },
  { value: '17', label: '畅想智行' },
  { value: '20', label: '渤海职业' },
  { value: '21', label: '甘肃卫生职业' },
  { value: '22', label: '泸州职业' },
  { value: '23', label: '数智三职' },
  { value: '24', label: '泉州职业(智慧泉海)' },
  { value: '25', label: 'I鳄院' },
  { value: '26', label: '四川机电' },
  { value: '27', label: '石家庄职业技术学院' },
  { value: '28', label: '苏州职业技术大学' },
  { value: '29', label: '惠通江职' },
  { value: '30', label: '深圳信息' }
]

export const schoolOptionsByType: Record<string, SchoolOption[]> = {
  '5': [
    { id: '10001', name: '示例学校-习讯云-A' },
    { id: '10002', name: '示例学校-习讯云-B' }
  ],
  '8': [
    { id: '20001', name: '示例学校-慧职教-A' },
    { id: '20002', name: '示例学校-慧职教-B' }
  ],
  '10': [
    { id: '30001', name: '示例学校-云实习助理-A' },
    { id: '30002', name: '示例学校-云实习助理-B' }
  ],
  '11': [
    { id: '40001', name: '示例学校-习行-A' },
    { id: '40002', name: '示例学校-习行-B' }
  ],
  '13': [
    { id: '50001', name: '示例学校-校企益邦-A' },
    { id: '50002', name: '示例学校-校企益邦-B' }
  ],
  '17': [
    { id: '60001', name: '示例学校-畅想智行-A' },
    { id: '60002', name: '示例学校-畅想智行-B' }
  ]
}

export function getSchoolOptionsByType(type: string): SchoolOption[] {
  return schoolOptionsByType[type] || []
}
