import axios from 'axios'
import { ElMessage } from 'element-plus'

const API_BASE = import.meta.env.VITE_API_BASE || '/api'

/**
 * 导出下载：调用后端导出接口，直接触发浏览器下载 xlsx。
 * 文件名从 Content-Disposition 的 filename*=UTF-8'' 解析。
 */
export async function downloadExcel(path: string, params: Record<string, any> = {}) {
  try {
    const token = localStorage.getItem('accessToken')
    const res = await axios.get(API_BASE + path, {
      params,
      responseType: 'blob',
      headers: token ? { Authorization: `Bearer ${token}` } : {}
    })
    // 解析文件名
    let fileName = '导出数据.xlsx'
    const cd = res.headers['content-disposition'] || ''
    const m = /filename\*=UTF-8''([^;]+)/i.exec(cd)
    if (m) {
      try { fileName = decodeURIComponent(m[1]) } catch { fileName = m[1] }
    }
    const blob = new Blob([res.data], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = fileName
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    URL.revokeObjectURL(url)
    ElMessage.success('导出成功：' + fileName)
  } catch (e: any) {
    // 后端业务错误以 JSON 返回时，blob 里是 JSON，尝试解析提示
    if (e.response?.data instanceof Blob) {
      try {
        const text = await e.response.data.text()
        const j = JSON.parse(text)
        if (j.message) { ElMessage.error(j.message); return }
      } catch { /* ignore */ }
    }
    ElMessage.error('导出失败，请检查后端服务')
  }
}
