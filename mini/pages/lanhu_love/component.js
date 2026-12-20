// 我的爱心
const api = require('../../utils/api.js');

Page({
  data: {
    statusBarHeight: 20,
    list: [],
  },

  onLoad: function () {
    var sys = wx.getSystemInfoSync();
    this.setData({ statusBarHeight: sys.statusBarHeight || 20 });
  },

  onShow: function () {
    // 从后端读取本人捐赠记录（含审核状态），提交后立即刷新
    var that = this;
    api.love().then(function (list) {
      that.setData({ list: list || [] });
    }).catch(function () {});
  },

  // 去录入
  onGoEntry: function () {
    wx.navigateTo({ url: '/pages/lanhu_loveentry/component' });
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
