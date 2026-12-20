// 详情录入
const api = require('../../utils/api.js');
const { uploadImage } = require('../../utils/request.js');

// 取当前本地日期/时间，作为默认值（yyyy-MM-dd / HH:mm）
function nowParts() {
  var d = new Date();
  var p = function (n) { return n < 10 ? '0' + n : '' + n; };
  return {
    date: d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()),
    time: p(d.getHours()) + ':' + p(d.getMinutes()),
  };
}

Page({
  data: {
    statusBarHeight: 20,
    places: [],
    placeIndex: -1,
    placeText: '',
    activityDate: '',
    activityTime: '',
    item: '',
    amount: '',
    imagePath: '',
    imageUrl: '',
  },

  onLoad: function () {
    var sys = wx.getSystemInfoSync();
    var n = nowParts();
    this.setData({
      statusBarHeight: sys.statusBarHeight || 20,
      activityDate: n.date,
      activityTime: n.time,
    });
    // 地点候选项从后端真实活动地点读取
    var that = this;
    api.places().then(function (list) {
      that.setData({ places: list || [] });
    }).catch(function () {});
  },

  onPlaceChange: function (e) {
    var idx = e.detail.value;
    this.setData({
      placeIndex: idx,
      placeText: this.data.places[idx],
    });
  },

  onActivityDate: function (e) {
    this.setData({ activityDate: e.detail.value });
  },

  onActivityTime: function (e) {
    this.setData({ activityTime: e.detail.value });
  },

  onItemInput: function (e) {
    this.setData({ item: e.detail.value });
  },

  onAmountInput: function (e) {
    this.setData({ amount: e.detail.value });
  },

  // 上传物品图片
  onChooseImage: function () {
    var that = this;
    wx.chooseImage({
      count: 1,
      sizeType: ['compressed'],
      sourceType: ['album', 'camera'],
      success: function (res) {
        var path = res.tempFilePaths[0];
        that.setData({ imagePath: path });
        wx.showLoading({ title: '上传中' });
        uploadImage(path).then(function (url) {
          wx.hideLoading();
          that.setData({ imageUrl: url });
        }).catch(function () { wx.hideLoading(); });
      },
    });
  },

  // 提交录入到后端（落库为待审核，管理端捐赠审核可见）
  onSubmit: function () {
    var d = this.data;
    if (d.placeIndex < 0) {
      wx.showToast({ title: '请选择活动地点', icon: 'none' });
      return;
    }
    if (!d.item.trim()) {
      wx.showToast({ title: '请输入捐赠物品', icon: 'none' });
      return;
    }
    if (!d.amount.trim()) {
      wx.showToast({ title: '请输入捐赠金额', icon: 'none' });
      return;
    }
    if (!d.activityDate || !d.activityTime) {
      wx.showToast({ title: '请选择活动时间', icon: 'none' });
      return;
    }
    var that = this;
    wx.showLoading({ title: '提交中' });
    api.submitLove({
      place: d.placeText,
      item: d.item.trim(),
      amount: d.amount.trim(),
      image: d.imageUrl,
      activityTime: d.activityDate + ' ' + d.activityTime,
    }).then(function () {
      wx.hideLoading();
      wx.showToast({ title: '提交成功，待审核', icon: 'success' });
      setTimeout(function () { wx.navigateBack(); }, 800);
    }).catch(function () { wx.hideLoading(); });
  },

  onBack: function () {
    wx.navigateBack();
  },
});
