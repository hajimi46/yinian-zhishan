// 表彰公示
const api = require('../../utils/api.js');

Page({
  data: {
    activeTab: 'enterprise',
    list: [],
    all: { enterprise: [], volunteer: [] },
  },

  onLoad: function () {
    this.load();
  },

  load: function () {
    var that = this;
    api.commendations().then(function (d) {
      var all = { enterprise: d.enterprise || [], volunteer: d.volunteer || [] };
      that.setData({ all: all, list: all[that.data.activeTab] });
    }).catch(function () {});
  },

  onBack: function () {
    wx.navigateBack();
  },

  onTab: function (e) {
    var tab = e.currentTarget.dataset.tab;
    this.setData({ activeTab: tab, list: this.data.all[tab] || [] });
  },

  onItemTap: function (e) {
    var tab = this.data.activeTab;
    if (tab === 'enterprise') {
      var idx = e.currentTarget.dataset.index;
      var item = this.data.list[idx || 0];
      wx.navigateTo({ url: '/pages/lanhu_qiyexiangqing/component?id=' + (item ? item.id : '') });
    } else {
      wx.showToast({ title: '志愿者详情即将开放', icon: 'none' });
    }
  },
});
