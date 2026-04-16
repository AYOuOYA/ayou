const { defineConfig } = require('@vue/cli-service')
module.exports = defineConfig({
  transpileDependencies: true,
  devServer: {
    port: 8081, // 前端端口改为8081
    open: true, // 启动时自动打开浏览器
    // 可选：配置代理解决跨域（推荐同时配置，避免跨域报错）
    proxy: {
      '/api': {
        target: 'http://localhost:8080', // 后端8080端口
        changeOrigin: true,
        pathRewrite: { '^/api': '' }
      }
    }
  }
})