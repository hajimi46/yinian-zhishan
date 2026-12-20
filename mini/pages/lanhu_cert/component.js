// 我的证书
const api = require('../../utils/api.js');

Page({
  data: {
    statusBarHeight: 20,
    count: 0,
    list: [],
  },

  onLoad: function () {
    var sys = wx.getSystemInfoSync();
    this.setData({ statusBarHeight: sys.statusBarHeight || 20 });
  },

  onShow: function () {
    var that = this;
    api.certificates().then(function (list) {
      that.setData({ list: list || [], count: (list || []).length });
    }).catch(function () {});
  },

  // 查看证书功能暂不开放
  onViewCert: function () {
    wx.showToast({ title: '查看证书功能即将开放', icon: 'none' });
  },

  onBack: function () {
    var pages = getCurrentPages();
    if (pages.length > 1) {
      wx.navigateBack();
    } else {
      wx.reLaunch({ url: '/pages/lanhu_shouye/component' });
    }
  },

  onTabBar: function (e) {
    wx.reLaunch({ url: e.currentTarget.dataset.url });
  },
});
