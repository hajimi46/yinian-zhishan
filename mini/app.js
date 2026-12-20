// app.js
const auth = require('./utils/auth.js');
const { request } = require('./utils/request.js');

App({
  globalData: {
    userInfo: null,
  },
  onLaunch() {
    // 展示本地存储能力
    const logs = wx.getStorageSync('logs') || [];
    logs.unshift(Date.now());
    wx.setStorageSync('logs', logs);

    // 已有登录态：恢复本地资料；无登录态：进入登录页
    if (auth.isLogin()) {
      this.globalData.userInfo = auth.getProfile();
    } else {
      wx.reLaunch({ url: '/pages/lanhu_denglu/component' });
    }
  },

  onShow() {
    // 从后台切回前台时立刻校验一次，然后开启前台轮询
    this.checkAccountStatus();
    this.startStatusPolling();
  },

  onHide() {
    // 进入后台停掉轮询，避免无谓请求
    this.stopStatusPolling();
  },

  /** 轻量探测：账号被停用时后端返回 1006，request.js 会清登录态并跳登录页 */
  checkAccountStatus() {
    if (!auth.isLogin()) {
      this.stopStatusPolling();
      return;
    }
    request('/mp/ping', { silent: true }).catch(function () {
      // 1001/1006 已在 request.js 统一处理；网络失败静默，等下次再试
    });
  },

  startStatusPolling() {
    this.stopStatusPolling();
    const self = this;
    this._statusTimer = setInterval(function () {
      self.checkAccountStatus();
    }, 30000);
  },

  stopStatusPolling() {
    if (this._statusTimer) {
      clearInterval(this._statusTimer);
      this._statusTimer = null;
    }
  },
});
