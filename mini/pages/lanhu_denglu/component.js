// 登录
const api = require('../../utils/api.js');
const auth = require('../../utils/auth.js');
Page({
  data: {
    userType: 'personal',
    phone: '',
    code: '',
    agreed: false,
    counting: 0,
  },

  onLoad: function () {
    // 已登录则直接进入首页
    if (auth.isLogin()) {
      wx.reLaunch({ url: '/pages/lanhu_shouye/component' });
    }
  },

  onUserType: function (e) {
    this.setData({ userType: e.currentTarget.dataset.type });
  },

  onPhone: function (e) {
    this.setData({ phone: e.detail.value });
  },

  onCode: function (e) {
    this.setData({ code: e.detail.value });
  },

  getCode: function () {
    var phone = this.data.phone;
    if (!/^1\d{10}$/.test(phone)) {
      wx.showToast({ title: '请输入正确的手机号', icon: 'none' });
      return;
    }
    var that = this;
    wx.showToast({ title: '验证码已发送', icon: 'success' });
    that.setData({ counting: 60 });
    var timer = setInterval(function () {
      var n = that.data.counting - 1;
      that.setData({ counting: n });
      if (n <= 0) clearInterval(timer);
    }, 1000);
  },

  toggleAgree: function () {
    this.setData({ agreed: !this.data.agreed });
  },

  showAgreement: function () {
    wx.showModal({
      title: '一念之善服务协议',
      content: '欢迎使用一念之善公益助老平台。使用本服务即表示您同意遵守平台规则，依法参与志愿服务活动。',
      showCancel: false,
    });
  },

  goPersonalRegister: function () {
    wx.navigateTo({ url: '/pages/lanhu_gerenzhuce/component' });
  },

  goEnterpriseRegister: function () {
    wx.navigateTo({ url: '/pages/lanhu_qiyezhuce/component' });
  },

  onLogin: function () {
    var phone = this.data.phone;
    var code = this.data.code;
    if (!/^1\d{10}$/.test(phone)) {
      wx.showToast({ title: '请输入正确的手机号', icon: 'none' });
      return;
    }
    if (!code) {
      wx.showToast({ title: '请输入验证码', icon: 'none' });
      return;
    }
    if (!this.data.agreed) {
      wx.showToast({ title: '请先阅读并同意服务协议', icon: 'none' });
      return;
    }
    var that = this;
    // 前置校验：手机号未注册则引导去注册（dev 模式下后端 login 会自动建档，这里拦截以保证必须先注册）
    wx.showLoading({ title: '校验中...', mask: true });
    api.checkPhone(phone).then(function (res) {
      wx.hideLoading();
      if (!res || !res.registered) {
        wx.showModal({
          title: '手机号未注册',
          content: '该手机号尚未注册，请先完成注册再登录',
          confirmText: '去注册',
          cancelText: '取消',
          success: function (r) {
            if (r.confirm) {
              var url = that.data.userType === 'enterprise'
                ? '/pages/lanhu_qiyezhuce/component'
                : '/pages/lanhu_gerenzhuce/component';
              wx.navigateTo({ url: url });
            }
          }
        });
        return;
      }
      that.doLogin();
    }).catch(function () {
      wx.hideLoading();
      wx.showToast({ title: '无法校验手机号，请检查网络', icon: 'none', duration: 2500 });
    });
  },

  doLogin: function () {
    var phone = this.data.phone;
    var that = this;
    wx.showLoading({ title: '登录中...', mask: true });
    // 兜底：即便网络请求异常卡住，也保证 12 秒后关闭 loading，避免一直转圈
    var settled = false;
    var guard = setTimeout(function () {
      if (settled) return;
      settled = true;
      wx.hideLoading();
      wx.showToast({ title: '连接超时，请检查后端服务与 IP 配置', icon: 'none', duration: 3000 });
    }, 12000);
    function finish() {
      if (settled) return;
      settled = true;
      clearTimeout(guard);
      wx.hideLoading();
    }
    // 用手机号作为稳定身份码（dev 模式后端直接绑定后台志愿者档案）
    auth.setOpenid(phone);
    api.login({ code: phone, phone: phone }).then(function (res) {
      finish();
      auth.setToken(res.token);
      auth.setProfile(res.profile);
      wx.showToast({ title: '登录成功', icon: 'success' });
      setTimeout(function () {
        wx.reLaunch({ url: '/pages/lanhu_shouye/component' });
      }, 500);
    }).catch(function (err) {
      finish();
      if (err && (err.code === 1006 || err.code === 1008 || err.code === 1009)) {
        var tips = {
          1006: { title: '账号已被停用', content: '账号已被停用，请联系管理员' },
          1008: { title: '账号待审核', content: '账号待审核，请等待管理员审核通过后登录' },
          1009: { title: '审核未通过', content: '注册申请未通过，请联系管理员' },
        };
        var tip = tips[err.code];
        wx.showModal({
          title: tip.title,
          content: tip.content,
          showCancel: false,
          confirmText: '我知道了',
        });
      }
    });
  },
});
