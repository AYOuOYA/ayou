import axios from 'axios'
import { ElMessage } from 'element-plus'

// 创建axios实例
const service = axios.create({
    baseURL: '/api',
    timeout: 5000 // 请求超时时间
})

// 请求拦截器
service.interceptors.request.use(
    config => {
        // 这里可以统一添加 token 等 Header
        return config
    },
    error => {
        console.log(error)
        return Promise.reject(error)
    }
)

// 响应拦截器
service.interceptors.response.use(
    response => {
        const res = response.data
        const config = response.config // 获取请求的配置信息

        // 1. 如果 code 不是 200，统一抛错提示
        if (res.code !== 200 && res.code !== '200') {
            ElMessage.error(res.msg || '请求失败')
            return Promise.reject(new Error(res.msg || '请求失败'))
        }

        // 2. 如果 code 是 200
        else {

            if (config.method !== 'get' && res.msg) {
                ElMessage.success(res.msg)
            }

            return res
        }
    },
    error => {
        console.log('err' + error)
        // 处理超时或断网情况
        let message = error.message
        if (message === 'Network Error') {
            message = '后端服务连接异常'
        } else if (message.includes('timeout')) {
            message = '请求接口超时'
        }
        ElMessage.error(message || '服务器错误')
        return Promise.reject(error)
    }
)

export default service