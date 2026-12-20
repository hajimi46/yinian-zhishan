// 首页
const api = require('../../utils/api.js');
const { showError } = require('../../utils/request.js');

const covers = [
  '/images/beauty/enterprise-cover.jpg',
  '/images/lanhu_shouye/604c3f1db2294d69b75d91df86ac39c7_mergeImage.jpg',
  '/images/lanhu_shouye/e5173cc85fd0455898387d44df93e4a0_mergeImage.jpg',
];

Page({
  data: {
    currentTab: 'home',
    activeTab: 'enterprise',
    banners: [
      { image: '/images/beauty/banner-heart.jpg', title: '让爱暖冬', sub: '每一次伸手，都是一束光' },
      { image: '/images/beauty/banner-elder.jpg', title: '陪伴是最长情的告白', sub: '走进社区，温暖银发时光' },
      { image: '/images/beauty/banner-canteen.jpg', title: '一顿热饭，一份温情', sub: '爱心食堂，暖胃更暖心' },
    ],
    notice: '「餐盘边的志愿微光」活动还有1天结束，请及时签到',
    entries: [
      { key: 'activity', text: '志愿活动', icon: '/img/img/home/zyhd.png' },
      { key: 'style', text: '志愿风采', icon: '/img/img/home/zyfc.png' },
      { key: 'hours', text: '志愿时长', icon: '/img/img/home/zysc.png' },
      { key: 'cert', text: '我的证书', icon: '/img/img/zhengshu.png' },
      { key: 'love', text: '我的爱心', icon: '/img/img/loveone.png' },
    ],
    enterprises: [],
    volunteers: [],
    loadFailed: false,
    currentBanner: 0,
  },

  onLoad: function () {
    this.startBannerTimer();
    this.loadHome();
  },

  onShow: function () {
    this.startBannerTimer();
    this.loadHome();
  },

  onHide: function () {
    this.stopBannerTimer();
  },

  onUnload: function () {
    this.stopBannerTimer();
  },

  // 定时器驱动轮播（不依赖基础库 autoplay，兼容性更好）
  startBannerTimer: function () {
    this.stopBannerTimer();
    var that = this;
    this._bannerTimer = setInterval(function () {
      var n = that.data.banners.length;
      if (!n) return;
      that.setData({ currentBanner: (that.data.currentBanner + 1) % n });
    }, 4000);
  },

  stopBannerTimer: function () {
    if (this._bannerTimer) {
      clearInterval(this._bannerTimer);
      this._bannerTimer = null;
    }
  },

  loadHome: function () {
    var that = this;
    api.home().then(function (d) {
      var es = (d.enterprises || []).map(function (e, i) {
        e.cover = e.cover || covers[i % covers.length];
        return e;
      });
      that.setData({ enterprises: es, volunteers: d.volunteers || [], loadFailed: false });
    }).catch(function (err) {
      showError(err);
      that.setData({ loadFailed: true });
    });
  },

  onRetry: function () {
    this.setData({ loadFailed: false });
    this.loadHome();
  },

  onTab: function (e) {
    this.setData({ activeTab: e.currentTarget.dataset.tab });
  },

  onTabBar: function (e) {
    var url = e.currentTarget.dataset.url;
    wx.reLaunch({ url: url });
  },

  onEntryTap: function (e) {
    var key = e.currentTarget.dataset.key;
    if (key === 'activity') {
      wx.reLaunch({ url: '/pages/lanhu_zhiyuanhuodong/component' });
    } else if (key === 'style') {
      wx.navigateTo({ url: '/pages/lanhu_biaozhanggongshi/component' });
    } else if (key === 'hours') {
      wx.navigateTo({ url: '/pages/lanhu_hours/component' });
    } else if (key === 'cert') {
      wx.navigateTo({ url: '/pages/lanhu_cert/component' });
    } else if (key === 'love') {
      wx.navigateTo({ url: '/pages/lanhu_love/component' });
    }
  },

  goEnterprise: function (e) {
    wx.navigateTo({
      url: '/pages/lanhu_qiyexiangqing/component?id=' + e.currentTarget.dataset.id,
    });
  },

  // 用户手动滑动后同步当前索引，让定时器从新位置接着轮播
  onBannerChange: function (e) {
    var cur = e.detail && e.detail.current;
    if (typeof cur === 'number' && cur !== this.data.currentBanner) {
      this.setData({ currentBanner: cur });
    }
  },

  goActivityDetail: function () {
    wx.reLaunch({ url: '/pages/lanhu_zhiyuanhuodong/component' });
  },
});
