// 志愿时长
const api = require('../../utils/api.js');

Page({
  data: {
    statusBarHeight: 20,
    totalHours: '0小时',
    records: [],
  },

  onLoad: function () {
    var sys = wx.getSystemInfoSync();
    this.setData({ statusBarHeight: sys.statusBarHeight || 20 });
  },

  onShow: function () {
    var that = this;
    api.hours().then(function (d) {
      that.setData({ totalHours: d.totalHoursText || '0小时', records: d.records || [] });
    }).catch(function () {});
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
