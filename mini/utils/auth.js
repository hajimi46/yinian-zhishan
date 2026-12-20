// utils/auth.js
// 小程序登录态：token 与当前志愿者资料，统一走本地缓存。

const TOKEN_KEY = 'mp_token';
const PROFILE_KEY = 'mp_profile';
const OPENID_KEY = 'mp_openid';

function getToken() {
  try { return wx.getStorageSync(TOKEN_KEY) || ''; } catch (e) { return ''; }
}
function setToken(token) {
  try { wx.setStorageSync(TOKEN_KEY, token || ''); } catch (e) {}
}
function getProfile() {
  try { return wx.getStorageSync(PROFILE_KEY) || null; } catch (e) { return null; }
}
function setProfile(profile) {
  try { wx.setStorageSync(PROFILE_KEY, profile || null); } catch (e) {}
}
function getOpenid() {
  try { return wx.getStorageSync(OPENID_KEY) || ''; } catch (e) { return ''; }
}
function setOpenid(id) {
  try { wx.setStorageSync(OPENID_KEY, id || ''); } catch (e) {}
}
function isLogin() { return !!getToken(); }
function clear() {
  setToken(''); setProfile(null);
}
// dev 模式需要一个稳定的身份码：优先用缓存，其次用手机号，最后用时间戳生成一次并缓存
function ensureOpenid(phone) {
  var id = getOpenid();
  if (!id) {
    id = (phone && /^1\d{10}$/.test(phone)) ? phone : ('u' + Date.now());
    setOpenid(id);
  }
  return id;
}

module.exports = {
  getToken, setToken, getProfile, setProfile, getOpenid, setOpenid,
  isLogin, clear, ensureOpenid,
};
