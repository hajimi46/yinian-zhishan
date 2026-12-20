// 个人注册
const app = getApp();
const api = require('../../utils/api.js');
const auth = require('../../utils/auth.js');
const { uploadImage } = require('../../utils/request.js');

Page({
  data: {
    avatarUrl: '',
    name: '',
    birth: '',
    gender: 'male',
    identity: '',
    identityIndex: -1,
    identityOptions: ['志愿者', '受助老人', '社区工作者', '爱心企业员工', '学生', '其他'],
    jobType: '',
    jobIndex: -1,
    jobOptions: ['企业员工', '公务员/事业单位', '自由职业', '退休人员', '学生', '其他'],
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

  chooseAvatar: function () {
    var that = this;
    wx.chooseImage({
      count: 1,
      sizeType: ['compressed'],
      sourceType: ['album', 'camera'],
      success: function (res) {
        var src = res.tempFilePaths[0];
        // 跳到裁剪页框选正方形区域，避免头像被拉伸变形
        wx.navigateTo({
          url: '/pages/avatar-crop/component?src=' + encodeURIComponent(src),
          events: {
            cropDone: function (data) {
              if (data && data.path) that.setData({ avatarUrl: data.path });
            },
          },
          success: function (nav) {
            if (nav && nav.eventChannel) nav.eventChannel.emit('cropInit', { src: src });
          },
        });
      },
      fail: function (err) {
        console.error('选择头像失败', err);
        wx.showToast({ title: '选择图片失败，请重试', icon: 'none' });
      },
    });
  },

  // 兼容旧基础库：eventChannel 不可用时从全局读取裁剪结果
  onShow: function () {
    var cropped = app.globalData && app.globalData.croppedAvatar;
    if (cropped) {
      app.globalData.croppedAvatar = null;
      this.setData({ avatarUrl: cropped });
    }
  },

  onName: function (e) {
    this.setData({ name: e.detail.value });
  },
  clearName: function () {
    this.setData({ name: '' });
  },

  onBirth: function (e) {
    this.setData({ birth: e.detail.value });
  },

  onGender: function (e) {
    this.setData({ gender: e.currentTarget.dataset.gender });
  },

  onIdentity: function (e) {
    var i = Number(e.detail.value);
    this.setData({ identityIndex: i, identity: this.data.identityOptions[i] });
  },

  onJob: function (e) {
    var i = Number(e.detail.value);
    this.setData({ jobIndex: i, jobType: this.data.jobOptions[i] });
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
      title: '相关条款',
      content: '欢迎注册一念之善公益助老平台。注册即表示您同意遵守平台规则，依法参与志愿服务，如实填写个人信息。',
      showCancel: false,
    });
  },

  onRegister: function () {
    var d = this.data;
    if (!d.name.trim()) {
      wx.showToast({ title: '请输入姓名', icon: 'none' });
      return;
    }
    if (!d.birth) {
      wx.showToast({ title: '请选择出生年月', icon: 'none' });
      return;
    }
    if (!d.identity) {
      wx.showToast({ title: '请选择身份', icon: 'none' });
      return;
    }
    if (!d.jobType) {
      wx.showToast({ title: '请选择职业类型', icon: 'none' });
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
      wx.showToast({ title: '请先阅读并同意相关条款', icon: 'none' });
      return;
    }
    var genderText = d.gender === 'male' ? '男' : '女';
    // 注意：注册时还没有 token，而 /mp/upload 需要鉴权。
    // 因此先注册拿到 token，再上传头像并写回资料，否则头像会上传失败、只能用空头像注册。
    wx.showLoading({ title: '注册中' });
    api.registerPersonal({
      phone: d.phone, name: d.name.trim(), gender: genderText,
      birth: d.birth, identity: d.identity, jobType: d.jobType,
    }).then(function (res) {
      auth.setToken(res.token);
      auth.setProfile(res.profile);
      // 注册成功后已有 token，此时上传头像才不会被鉴权拦截
      if (!d.avatarUrl) return null;
      wx.showLoading({ title: '上传头像' });
      return uploadImage(d.avatarUrl).then(function (url) {
        return api.updateProfile({ avatar: url });
      }).then(function (p) {
        if (p) auth.setProfile(p);
      }).catch(function () {
        wx.showToast({ title: '头像上传失败，可在个人资料中重传', icon: 'none' });
      });
    }).then(function () {
      wx.hideLoading();
      wx.showToast({ title: '注册成功', icon: 'success' });
      setTimeout(function () { wx.reLaunch({ url: '/pages/lanhu_shouye/component' }); }, 700);
    }).catch(function () { wx.hideLoading(); });
  },
});
