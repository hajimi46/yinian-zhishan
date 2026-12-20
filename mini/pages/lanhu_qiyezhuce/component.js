// 企业注册
const api = require('../../utils/api.js');
const { uploadImage } = require('../../utils/request.js');

Page({
  data: {
    logoUrl: '',
    name: '',
    companyType: '',
    contact: '',
    phone: '',
    code: '',
    agreed: false,
    counting: 0,
    timer: null,
  },

  onUnload: function () {
    if (this.data.timer) clearInterval(this.data.timer);
  },

  onBack: function () {
    wx.navigateBack();
  },

  chooseLogo: function () {
    var that = this;
    wx.chooseImage({
      count: 1,
      sizeType: ['compressed'],
      sourceType: ['album', 'camera'],
      success: function (res) {
        var src = res.tempFilePaths[0];
        if (wx.compressImage) {
          wx.compressImage({
            src: src,
            quality: 70,
            success: function (c) {
              that.setData({ logoUrl: c.tempFilePath || src });
            },
            fail: function () {
              that.setData({ logoUrl: src });
            },
          });
        } else {
          that.setData({ logoUrl: src });
        }
      },
      fail: function (err) {
        console.error('选择logo失败', err);
        wx.showToast({ title: '选择图片失败，请重试', icon: 'none' });
      },
    });
  },

  onName: function (e) {
    this.setData({ name: e.detail.value });
  },
  clearName: function () {
    this.setData({ name: '' });
  },

  onCompanyType: function (e) {
    this.setData({ companyType: e.detail.value });
  },
  clearCompanyType: function () {
    this.setData({ companyType: '' });
  },

  onContact: function (e) {
    this.setData({ contact: e.detail.value });
  },
  clearContact: function () {
    this.setData({ contact: '' });
  },

  onPhone: function (e) {
    this.setData({ phone: e.detail.value });
  },
  clearPhone: function () {
    this.setData({ phone: '' });
  },

  onCode: function (e) {
    this.setData({ code: e.detail.value });
  },

  getCode: function () {
    if (this.data.counting > 0) return;
    var phone = this.data.phone;
    if (!/^1\d{10}$/.test(phone)) {
      wx.showToast({ title: '请输入正确的手机号', icon: 'none' });
      return;
    }
    var that = this;
    wx.showToast({ title: '测试验证码：6', icon: 'none', duration: 3000 });
    that.setData({ counting: 60 });
    var timer = setInterval(function () {
      var n = that.data.counting - 1;
      that.setData({ counting: n });
      if (n <= 0) clearInterval(timer);
    }, 1000);
    that.setData({ timer: timer });
  },

  toggleAgree: function () {
    this.setData({ agreed: !this.data.agreed });
  },

  showAgreement: function () {
    wx.showModal({
      title: '共建协议',
      content: '欢迎企业加入一念之善公益助老平台。注册即表示贵单位同意遵守平台共建规则，依法开展志愿服务，如实填写企业信息。',
      showCancel: false,
    });
  },

  onRegister: function () {
    var d = this.data;
    if (!d.name.trim()) {
      wx.showToast({ title: '请输入企业名称', icon: 'none' });
      return;
    }
    if (!d.companyType.trim()) {
      wx.showToast({ title: '请输入企业类型', icon: 'none' });
      return;
    }
    if (!d.contact.trim()) {
      wx.showToast({ title: '请输入联系人姓名', icon: 'none' });
      return;
    }
    if (!/^1\d{10}$/.test(d.phone)) {
      wx.showToast({ title: '请输入正确的手机号', icon: 'none' });
      return;
    }
    if (!d.code) {
      wx.showToast({ title: '请输入验证码', icon: 'none' });
      return;
    }
    // Dev backdoor: test code "6" / "666666" passes without a paid SMS service.
    if (d.code.trim() !== '6' && d.code.trim() !== '666666') {
      wx.showToast({ title: '验证码不正确（测试码：6）', icon: 'none' });
      return;
    }
    if (!d.agreed) {
      wx.showToast({ title: '请先阅读并同意共建协议', icon: 'none' });
      return;
    }
    var that = this;
    var doRegister = function (logo) {
      wx.showLoading({ title: '注册中' });
      api.registerEnterprise({
        name: d.name.trim(), companyType: d.companyType.trim(),
        contact: d.contact.trim(), phone: d.phone, logo: logo,
      }).then(function () {
        wx.hideLoading();
        wx.showToast({ title: '注册成功，待审核', icon: 'success' });
        setTimeout(function () { wx.navigateBack(); }, 800);
      }).catch(function () { wx.hideLoading(); });
    };
    if (d.logoUrl && d.logoUrl.indexOf('http') !== 0) {
      wx.showLoading({ title: '上传标志' });
      uploadImage(d.logoUrl).then(function (url) { wx.hideLoading(); doRegister(url); })
        .catch(function () { wx.hideLoading(); doRegister(''); });
    } else {
      doRegister(d.logoUrl || '');
    }
  },
});
