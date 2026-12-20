// utils/api.js
// 小程序端接口集合：全部对应后端 /api/mp/**。
const { request } = require('./request.js');

const api = {
  // 认证：登录即自动注册/绑定后台志愿者档案
  checkPhone: function (phone) { return request('/mp/check-phone?phone=' + encodeURIComponent(phone), { auth: false }); },
  login: function (data) { return request('/mp/login', { method: 'POST', data: data, auth: false }); },
  registerPersonal: function (data) { return request('/mp/register/personal', { method: 'POST', data: data, auth: false }); },
  registerEnterprise: function (data) { return request('/mp/register/enterprise', { method: 'POST', data: data, auth: false }); },
  profile: function () { return request('/mp/profile'); },
  updateProfile: function (data) { return request('/mp/profile', { method: 'POST', data: data }); },

  // 活动
  activities: function () { return request('/mp/activities', { silent: true }); },
  activity: function (id) { return request('/mp/activities/' + id, { silent: true }); },
  join: function (id) { return request('/mp/activities/' + id + '/join', { method: 'POST', data: {} }); },
  cancel: function (id) { return request('/mp/activities/' + id + '/cancel', { method: 'POST', data: {} }); },
  signin: function (id, data) { return request('/mp/activities/' + id + '/signin', { method: 'POST', data: data || {} }); },

  // 我的
  hours: function () { return request('/mp/hours'); },
  certificates: function () { return request('/mp/certificates'); },
  love: function () { return request('/mp/love'); },
  submitLove: function (data) { return request('/mp/love', { method: 'POST', data: data }); },

  // 首页 / 榜单
  home: function () { return request('/mp/home', { silent: true }); },
  commendations: function () { return request('/mp/commendations', { silent: true }); },
  enterprise: function (id) { return request('/mp/enterprises/' + id, { silent: true }); },
  places: function () { return request('/mp/places', { silent: true }); },
};

module.exports = api;
