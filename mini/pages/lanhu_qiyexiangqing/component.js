// 企业详情
const api = require('../../utils/api.js');

Page({
  data: {
    enterprise: null,
    volunteers: [],
  },

  onLoad: function (options) {
    this.eid = options.id || '';
  },

  onShow: function () {
    var that = this;
    api.enterprise(this.eid).then(function (d) {
      that.setData({ enterprise: d.enterprise, volunteers: d.volunteers || [] });
    }).catch(function () {});
  },

  onBack: function () {
    wx.navigateBack();
  },

  onMoreVolunteers: function () {
    wx.showToast({ title: '已经是全部志愿者', icon: 'none' });
  },

  onCall: function () {
    wx.showModal({
      title: '联系企业',
      content: '管理员电话：161716287162',
      confirmText: '拨打',
      success: function (res) {
        if (res.confirm) {
          wx.makePhoneCall({ phoneNumber: '161716287162' });
        }
      },
    });
  },
});
