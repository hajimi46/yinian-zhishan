// 我的信息
const app = getApp();
const api = require('../../utils/api.js');
const auth = require('../../utils/auth.js');
const { uploadImage, resolveImageUrl, ensureImageDisplay, showError } = require('../../utils/request.js');

// 字段配置：对应设计图的 8 个信息项。type 决定编辑时用什么控件。
const FIELD_DEFS = [
  { key: 'name', label: '姓名', type: 'input' },
  { key: 'gender', label: '性别', type: 'gender' },
  { key: 'age', label: '年龄', type: 'readonly' },
  { key: 'identity', label: '身份', type: 'picker', options: ['志愿者', '受助老人', '社区工作者', '爱心企业员工', '学生', '其他'] },
  { key: 'birth', label: '出生日期', type: 'date' },
  { key: 'jobType', label: '职业类型', type: 'picker', options: ['企业员工', '公务员/事业单位', '自由职业', '退休人员', '学生', '其他'] },
  { key: 'company', label: '所在公司', type: 'input' },
  { key: 'phone', label: '联系电话', type: 'input' },
];

const DEFAULT_AVATAR = '/img/img/morentouxiang.png';

// 由出生日期计算年龄（只读展示，避免与手动输入冲突）
function calcAge(birth) {
  if (!birth) return '';
  var parts = String(birth).split('-');
  if (parts.length < 3) return '';
  var by = Number(parts[0]), bm = Number(parts[1]), bd = Number(parts[2]);
  if (!by || !bm || !bd) return '';
  var now = new Date();
  var age = now.getFullYear() - by;
  if (now.getMonth() + 1 < bm || (now.getMonth() + 1 === bm && now.getDate() < bd)) age--;
  return age >= 0 && age < 150 ? String(age) : '';
}

Page({
  data: {
    editing: false,
    avatar: DEFAULT_AVATAR,        // 用于显示的图片地址（可能是 base64）
    avatarServerPath: '',          // 提交给后端的相对路径（/api/uploads/... 或包内路径）
    statusBarHeight: 20,
    fields: [],
    genderOptions: ['男', '女'],
  },

  onLoad: function () {
    var sys = wx.getSystemInfoSync();
    this.setData({ statusBarHeight: sys.statusBarHeight || 20 });
    this.loadProfile();
  },

  onShow: function () {
    var cropped = app.globalData && app.globalData.croppedAvatar;
    if (cropped) {
      // 裁剪返回：只上传新头像，跳过 loadProfile，避免旧资料覆盖刚设置的头像
      app.globalData.croppedAvatar = null;
      this.uploadCroppedAvatar(cropped);
    } else if (this.data.fields.length) {
      this.loadProfile();
    }
  },

  loadProfile: function () {
    var that = this;
    api.profile().then(function (p) {
      var fields = FIELD_DEFS.map(function (def) {
        return {
          key: def.key,
          label: def.label,
          type: def.type,
          options: def.options || [],
          value: String(p[def.key] === undefined || p[def.key] === null ? '' : p[def.key]),
        };
      });
      // 后端返回的相对路径原样留存（供提交用），显示地址转 base64（绕开真机 http 图片拦截）
      var serverPath = p.avatar || '';
      that.setData({ fields: fields, avatarServerPath: serverPath });
      auth.setProfile(p);
      return ensureImageDisplay(resolveImageUrl(serverPath || DEFAULT_AVATAR));
    }).then(function (displayUrl) {
      that.setData({ avatar: displayUrl || DEFAULT_AVATAR });
    }).catch(function (err) { showError(err); });
  },

  onToggleEdit: function () {
    this.setData({ editing: !this.data.editing });
  },

  onInput: function (e) {
    this.updateField(e.currentTarget.dataset.key, e.detail.value);
  },

  onGender: function (e) {
    this.updateField('gender', e.currentTarget.dataset.value);
  },

  onPicker: function (e) {
    var key = e.currentTarget.dataset.key;
    var opts = e.currentTarget.dataset.options;
    this.updateField(key, opts[Number(e.detail.value)]);
  },

  onDate: function (e) {
    var birth = e.detail.value;
    var that = this;
    this.updateField('birth', birth);
    // Recalculate the read-only age field from the chosen birth date.
    var fields = this.data.fields.map(function (f) {
      return f.key === 'age' ? Object.assign({}, f, { value: calcAge(birth) }) : f;
    });
    that.setData({ fields: fields });
  },

  updateField: function (key, value) {
    var fields = this.data.fields.map(function (f) {
      return f.key === key ? Object.assign({}, f, { value: value }) : f;
    });
    this.setData({ fields: fields });
  },

  // 更换头像：选图 -> 裁剪成正方形 -> 上传 -> 自动保存 -> 显示 base64
  // 直接从头像入口进入即可，无需先点「编辑」
  onChangeAvatar: function () {
    var that = this;
    wx.chooseImage({
      count: 1,
      sizeType: ['compressed'],
      sourceType: ['album', 'camera'],
      success: function (res) {
        var src = res.tempFilePaths[0];
        wx.navigateTo({
          url: '/pages/avatar-crop/component?src=' + encodeURIComponent(src),
          events: {
            cropDone: function (data) {
              if (data && data.path) that.uploadCroppedAvatar(data.path);
            },
          },
          success: function (nav) {
            if (nav && nav.eventChannel) nav.eventChannel.emit('cropInit', { src: src });
          },
        });
      },
    });
  },

  // 上传裁剪后的正方形头像，并自动保存到资料
  uploadCroppedAvatar: function (path) {
    var that = this;
    var serverPath = '';
    that.setData({ avatar: path }); // 本地正方形图可直接显示
    wx.showLoading({ title: '上传中' });
    uploadImage(path).then(function (url) {
      wx.hideLoading();
      serverPath = url;
      // url 是后端相对路径 /api/uploads/... -> 留存供提交；显示转 base64
      that.setData({ avatarServerPath: url });
      return ensureImageDisplay(resolveImageUrl(url));
    }).then(function (displayUrl) {
      if (displayUrl) that.setData({ avatar: displayUrl });
      // 只提交头像字段：后端为部分更新，不会覆盖正在编辑但尚未保存的其它字段
      return api.updateProfile({ avatar: serverPath });
    }).then(function (p) {
      if (p) {
        auth.setProfile(p);
        that.setData({ avatarServerPath: p.avatar || '' });
      }
    }).catch(function () {
      wx.hideLoading();
      wx.showToast({ title: '头像保存失败，请重试', icon: 'none' });
    });
  },

  // 保存资料到后端
  onSave: function () {
    var profile = {};
    var that = this;
    this.data.fields.forEach(function (f) {
      // age is derived from birthDate on the backend; never submit it.
      if (f.key === 'age') return;
      profile[f.key] = String(f.value || '').trim();
    });
    if (!profile.name) {
      wx.showToast({ title: '请填写姓名', icon: 'none' });
      return;
    }
    if (profile.phone && !/^1\d{10}$/.test(profile.phone)) {
      wx.showToast({ title: '手机号格式不正确', icon: 'none' });
      return;
    }
    // 提交后端的始终是相对路径，绝不提交 base64（数据太大会被后端拒绝）
    profile.avatar = this.data.avatarServerPath || '';
    wx.showLoading({ title: '保存中' });
    api.updateProfile(profile).then(function (p) {
      wx.hideLoading();
      auth.setProfile(p);
      that.setData({ editing: false, avatarServerPath: p.avatar || '' });
      return ensureImageDisplay(resolveImageUrl(p.avatar || DEFAULT_AVATAR));
    }).then(function (displayUrl) {
      that.setData({ avatar: displayUrl || DEFAULT_AVATAR });
      wx.showToast({ title: '保存成功', icon: 'success' });
    }).catch(function () { wx.hideLoading(); });
  },

  onBack: function () {
    wx.navigateBack();
  },

  onTabBar: function (e) {
    wx.reLaunch({ url: e.currentTarget.dataset.url });
  },
});
