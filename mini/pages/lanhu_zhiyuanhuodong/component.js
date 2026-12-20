// 志愿活动列表
const api = require('../../utils/api.js');
const store = require('../../utils/enroll-store.js');
const { resolveImageUrl, ensureImageDisplay, showError } = require('../../utils/request.js');

const FILTERS = [
  { key: 'all', label: '全部' },
  { key: 'notstarted', label: '未开始' },
  { key: 'ongoing', label: '进行中' },
  { key: 'ended', label: '已结束' },
];

Page({
  data: {
    currentTab: 'activity',
    statusBarHeight: 20,
    filters: FILTERS,
    activeFilter: 'all',
    keyword: '',
    onlyJoined: false,
    activities: [],
    remoteActivities: [],
    loadFailed: false,
  },

  onLoad: function () {
    var sys = wx.getSystemInfoSync();
    this.setData({ statusBarHeight: sys.statusBarHeight || 20 });
  },

  onShow: function () {
    this.loadActivities();
  },

  // 从后端加载活动（含本人报名状态）
  loadActivities: function () {
    var that = this;
    api.activities().then(function (list) {
      list = list || [];
      // 封面转成可显示地址（上传图为 http，需转 base64 绕开真机域名拦截）
      var jobs = list.map(function (a) {
        var url = a.cover ? resolveImageUrl(a.cover) : '';
        return ensureImageDisplay(url).then(function (u) { a.cover = u; });
      });
      return Promise.all(jobs).then(function () {
        that.setData({ remoteActivities: list, loadFailed: false }, that.applyFilter);
      });
    }).catch(function (err) {
      showError(err);
      that.setData({ remoteActivities: [], activities: [], loadFailed: true });
    });
  },

  onRetry: function () {
    this.setData({ loadFailed: false });
    this.loadActivities();
  },

  applyFilter: function () {
    var filter = this.data.activeFilter;
    var keyword = this.data.keyword;
    var onlyJoined = this.data.onlyJoined;
    var all = store.getAll(this.data.remoteActivities);
    var list = all.filter(function (a) {
      if (filter !== 'all' && a.phase !== filter) return false;
      if (onlyJoined && !(a.joinedByMe || a.waitlistedByMe)) return false;
      if (keyword && a.title.indexOf(keyword) === -1) return false;
      return true;
    });
    this.setData({ activities: list });
  },

  onFilter: function (e) {
    this.setData({ activeFilter: e.currentTarget.dataset.key }, this.applyFilter);
  },

  onKeyword: function (e) {
    this.setData({ keyword: e.detail.value }, this.applyFilter);
  },

  onSearch: function () {
    this.applyFilter();
    wx.hideKeyboard();
    wx.showToast({ title: '共找到 ' + this.data.activities.length + ' 个活动', icon: 'none' });
  },

  toggleJoined: function () {
    this.setData({ onlyJoined: !this.data.onlyJoined }, this.applyFilter);
  },

  // 卡片点击进详情
  onCardTap: function (e) {
    wx.navigateTo({
      url: '/pages/lanhu_zhiyuanhuodongxiangqing/component?id=' + e.currentTarget.dataset.id,
    });
  },

  // 按钮：报名 / 取消报名 / 候补 / 取消候补（走后端）
  onAction: function (e) {
    var id = e.currentTarget.dataset.id;
    var cur = store.getById(id, this.data.remoteActivities);
    if (!cur) return;
    var that = this;
    var isCancel = cur.joinedByMe || cur.waitlistedByMe;
    var p = isCancel ? api.cancel(id) : api.join(id);
    p.then(function (res) {
      wx.showToast({ title: (res && res.message) || (isCancel ? '已取消' : '报名成功'), icon: 'success' });
      that.loadActivities();
    }).catch(function (err) { showError(err); });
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
