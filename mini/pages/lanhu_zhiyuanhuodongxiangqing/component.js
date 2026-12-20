// 志愿活动详情
const api = require('../../utils/api.js');
const store = require('../../utils/enroll-store.js');
const { resolveImageUrl, ensureImageDisplay, showError } = require('../../utils/request.js');

Page({
  data: {
    activity: null,
    statusBarHeight: 20,
    countdownText: '不限',
    activityId: '',
    loadFailed: false,
    signedIn: false,
  },

  onLoad: function (options) {
    var sys = wx.getSystemInfoSync();
    this.setData({
      activityId: options.id || '1',
      statusBarHeight: sys.statusBarHeight || 20,
    });
  },

  onShow: function () {
    this.loadDetail();
  },

  loadDetail: function () {
    var that = this;
    api.activity(this.data.activityId).then(function (data) {
      var act = store.decorate(data);
      // Countdown from real deadline timestamp; no deadline -> 不限.
      var countdownText = '不限';
      if (act && act.deadlineTs) {
        var days = Math.max(0, Math.ceil((act.deadlineTs - Date.now()) / 86400000));
        countdownText = days + ' 天';
      }
      // 网页端上传的封面是 /api/uploads/ 相对路径 -> 拼完整地址 -> 转 base64（绕开真机 http 图片域名拦截）
      var coverUrl = act && act.cover ? resolveImageUrl(act.cover) : '';
      return ensureImageDisplay(coverUrl).then(function (displayUrl) {
        if (act) act.cover = displayUrl;
        that.setData({ activity: act, countdownText: countdownText, loadFailed: false });
      });
    }).catch(function (err) {
      showError(err);
      that.setData({ loadFailed: true });
    });
  },

  onRetry: function () {
    this.setData({ loadFailed: false });
    this.loadDetail();
  },

  onBack: function () {
    wx.navigateBack();
  },

  onNavigate: function () {
    var a = this.data.activity;
    if (!a) return;
    var lat = Number(a.lat), lng = Number(a.lng);
    if (!lat || !lng) {
      wx.showToast({ title: '该活动未设置坐标', icon: 'none' });
      return;
    }
    wx.openLocation({
      latitude: lat,
      longitude: lng,
      name: a.title || '活动地点',
      address: a.address || a.place || '',
      scale: 15,
      fail: function () {
        wx.showToast({ title: '导航暂不可用', icon: 'none' });
      },
    });
  },

  onSignin: function () {
    var act = this.data.activity;
    if (!act || !act.joinedByMe) {
      wx.showToast({ title: '请先报名活动后再签到', icon: 'none' });
      return;
    }
    if (this.data.signedIn) {
      wx.showToast({ title: '您已签到', icon: 'none' });
      return;
    }
    var that = this;
    var payload = {};
    // 尝试获取当前位置用于 500m 校验；失败则不传，由后端跳过距离校验。
    wx.getLocation({
      type: 'wgs84',
      success: function (loc) {
        payload.lat = loc.latitude;
        payload.lng = loc.longitude;
        doSignin(payload);
      },
      fail: function () { doSignin(payload); },
    });
    function doSignin(body) {
      wx.showLoading({ title: '签到中' });
      api.signin(act.id, body).then(function (res) {
        wx.hideLoading();
        wx.showToast({ title: (res && res.message) || '签到成功', icon: 'success' });
        that.setData({ signedIn: true });
      }).catch(function (err) {
        wx.hideLoading();
        showError(err);
      });
    }
  },

  // 报名 / 取消报名 / 候补 / 取消候补（走后端）
  onJoin: function () {
    var act = this.data.activity;
    if (!act || act.phase === 'ended') {
      wx.showToast({ title: '活动已结束', icon: 'none' });
      return;
    }
    var isCancel = act.joinedByMe || act.waitlistedByMe;
    var p = isCancel ? api.cancel(act.id) : api.join(act.id);
    var that = this;
    p.then(function (res) {
      wx.showToast({ title: (res && res.message) || (isCancel ? '已取消' : '报名成功'), icon: 'success' });
      that.loadDetail();
    }).catch(function (err) { showError(err); });
  },
});
