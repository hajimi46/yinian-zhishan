// 我的
const api = require('../../utils/api.js');
const auth = require('../../utils/auth.js');
const { resolveImageUrl, ensureImageDisplay, showError } = require('../../utils/request.js');

const DEFAULT_AVATAR = '/img/img/morentouxiang.png';

Page({
  data: {
    currentTab: 'my',
    user: auth.getProfile() || {},
    avatar: DEFAULT_AVATAR,
    menus: [
      { key: 'kefu', text: '小程序客服', icon: '/img/img/my/kefu.png' },
      { key: 'agreement', text: '用户协议', icon: '/img/img/my/xieyi.png' },
      { key: 'privacy', text: '隐私政策', icon: '/img/img/my/info.png' },
    ],
  },

  onLoad: function () {},

  onShow: function () {
    // 从后端刷新本人资料
    var that = this;
    api.profile().then(function (p) {
      that.setData({ user: p });
      auth.setProfile(p);
      return ensureImageDisplay(resolveImageUrl(p.avatar || DEFAULT_AVATAR));
    }).then(function (displayUrl) {
      that.setData({ avatar: displayUrl || DEFAULT_AVATAR });
    }).catch(function (err) { showError(err); });
  },

  onMenu: function (e) {
    var key = e.currentTarget.dataset.key;
    if (key === 'kefu') {
      wx.showToast({ title: '客服功能即将开放', icon: 'none' });
    } else if (key === 'agreement') {
      wx.showModal({
        title: '用户协议',
        content: '欢迎使用一念之善公益助老平台。本平台用于志愿服务报名、签到与爱心记录，请遵守相关规则，共同参与公益。',
        showCancel: false,
      });
    } else if (key === 'privacy') {
      wx.showModal({
        title: '隐私政策',
        content: '我们仅收集提供服务所必需的信息，不会将您的个人信息用于本平台之外的用途。',
        showCancel: false,
      });
    }
  },

  onLogout: function () {
    var that = this;
    wx.showModal({
      title: '提示',
      content: '确定要退出登录吗？',
      success: function (res) {
        if (res.confirm) {
          auth.clear();
          wx.reLaunch({ url: '/pages/lanhu_denglu/component' });
        }
      },
    });
  },

  onEditProfile: function () {
    wx.navigateTo({ url: '/pages/lanhu_wodexinxi/component' });
  },

  onTabBar: function (e) {
    wx.reLaunch({ url: e.currentTarget.dataset.url });
  },
});
