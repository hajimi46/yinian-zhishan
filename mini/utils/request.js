// utils/request.js
// 统一 wx.request 封装：自动带 token、解析 R{code,message,data}、错误提示、401 跳登录。
const { BASE_URL } = require('./config.js');
const auth = require('./auth.js');

// 已知图片字段：这些字段的值若是 /api/uploads/... 相对路径，需要拼成完整地址。
var IMAGE_KEYS = ['cover', 'avatar', 'logo', 'image', 'images', 'pic', 'pictures', 'photos', 'img'];

// 递归规范化响应数据中的图片路径，避免每个页面各自处理。
function resolveImagesInData(value) {
  if (value == null || typeof value !== 'object') return value;
  if (Array.isArray(value)) {
    for (var i = 0; i < value.length; i++) value[i] = resolveImagesInData(value[i]);
    return value;
  }
  for (var k in value) {
    if (!Object.prototype.hasOwnProperty.call(value, k)) continue;
    var v = value[k];
    if (typeof v === 'string' && IMAGE_KEYS.indexOf(k) !== -1) {
      value[k] = resolveImageUrl(v);
    } else if (Array.isArray(v) && IMAGE_KEYS.indexOf(k) !== -1) {
      value[k] = v.map(function (item) { return resolveImageUrl(item); });
    } else if (typeof v === 'object') {
      resolveImagesInData(v);
    }
  }
  return value;
}

// 登录态失效统一处理：并发请求只清一次缓存、只跳一次登录页
var forceLogoutPending = false;
function forceLogout(message) {
  if (forceLogoutPending) return;
  forceLogoutPending = true;
  auth.clear();
  wx.showToast({ title: message, icon: 'none' });
  setTimeout(function () {
    wx.reLaunch({
      url: '/pages/lanhu_denglu/component',
      complete: function () { forceLogoutPending = false; },
    });
  }, 800);
}

function request(path, options) {
  options = options || {};
  var method = options.method || 'GET';
  var data = options.data || {};
  var needAuth = options.auth !== false;
  var header = { 'Content-Type': 'application/json' };
  if (needAuth) {
    var token = auth.getToken();
    if (token) header['Authorization'] = 'Bearer ' + token;
  }
  return new Promise(function (resolve, reject) {
    wx.request({
      url: BASE_URL + path,
      method: method,
      data: data,
      header: header,
      timeout: 10000,
      success: function (res) {
        var body = res.data;
        if (!body || typeof body.code === 'undefined') {
          wx.showToast({ title: '服务异常，请检查网络', icon: 'none' });
          reject(new Error('bad response'));
          return;
        }
        if (body.code === 0) {
          resolve(resolveImagesInData(body.data));
          return;
        }
        // 业务错误
        if (body.code === 1001 && needAuth) {
          forceLogout('登录已过期，请重新登录');
        } else if (body.code === 1006 || body.code === 1008 || body.code === 1009) {
          // 账号状态类错误（停用/待审核/未通过）：已登录场景清理登录态并跳登录页；
          // 登录页等未鉴权请求（auth:false）交给调用方弹窗提示，避免被 hideLoading/跳转盖掉。
          if (needAuth) {
            var statusMsg = body.code === 1006 ? '账号已被停用，请联系管理员'
              : body.code === 1008 ? '账号待审核，请等待管理员审核通过后登录'
              : '注册申请未通过，请联系管理员';
            forceLogout(statusMsg);
          }
        } else if (!options.silent) {
          wx.showToast({ title: body.message || '操作失败', icon: 'none' });
        }
        var err = new Error(body.message || 'error');
        err.code = body.code;
        err.type = 'business';
        reject(err);
      },
      fail: function (e) {
        if (!options.silent) {
          wx.showToast({ title: '网络异常，请检查后端服务与网络', icon: 'none', duration: 3000 });
        }
        var err = new Error('network error');
        err.type = 'network';
        reject(err);
      },
    });
  });
}

// 上传图片：把本地临时路径上传到后端，返回可访问 URL
// 上传图片：先压缩再上传，避免手机原图过大触发 413
function uploadImage(filePath) {
  var token = auth.getToken();
  return new Promise(function (resolve, reject) {
    // 先尝试微信官方压缩接口（压缩到长边 1280、质量 80），失败则用原图兜底
    var doUpload = function (path) {
      wx.uploadFile({
        url: BASE_URL + '/mp/upload',
        filePath: path,
        name: 'file',
        header: token ? { 'Authorization': 'Bearer ' + token } : {},
        success: function (res) {
          var body = {};
          try { body = JSON.parse(res.data); } catch (e) {}
          if (res.statusCode === 413 || (body.code && body.message && (body.message.indexOf('MB') >= 0 || body.message.indexOf('过大') >= 0))) {
            wx.showToast({ title: '图片过大，请重新选择', icon: 'none' });
            reject(new Error('image too large'));
            return;
          }
          if (body.code === 0) resolve(body.data.url);
          else { wx.showToast({ title: body.message || '上传失败', icon: 'none' }); reject(new Error('upload fail')); }
        },
        fail: function (e) { wx.showToast({ title: '上传失败，请检查网络', icon: 'none' }); reject(e); },
      });
    };
    if (typeof wx.compressImage === 'function') {
      wx.compressImage({
        src: filePath,
        quality: 80,
        compressedWidth: 1280,
        success: function (r) { doUpload(r.tempFilePath || filePath); },
        fail: function () { doUpload(filePath); }, // 压缩失败用原图兜底
      });
    } else {
      doUpload(filePath);
    }
  });
}

// 把后端返回的图片路径规范化为可直接显示的地址。
// 后端返回的是相对路径（如 /api/uploads/2026/11/xx.png），小程序 <image> 会当成包内路径导致空白，
// 需拼成完整 http 地址。已经是 http(s)/本地临时路径的保持不变。
function resolveImageUrl(url) {
  if (!url) return '';
  // 已经是完整地址 / 本地临时路径 / 包内路径，保持原样
  if (/^https?:\/\//i.test(url) || url.indexOf('data:') === 0 || url.indexOf('wxfile://') === 0 || url.indexOf('http://tmp') === 0) {
    return url;
  }
  // 只有后端上传返回的 /api/uploads/... 才需要拼服务器地址；
  // /img/... 是小程序包内静态图片，必须保持相对路径，否则会 404。
  if (url.indexOf('/api/uploads/') === 0 || url.indexOf('api/uploads/') === 0) {
    var root = BASE_URL.replace(/\/api\/?$/, '');
    if (url.charAt(0) !== '/') url = '/' + url;
    return root + url;
  }
  return url;
}

// 把网络图片下载并转成 base64 data URI，绕开真机 <image> 对局域网 http 图片的域名拦截。
// - 包内路径(/images/ /img/)、data:、https: 直接返回原值（生产环境 https 合法域名无需转换）。
// - http:// 的上传图片 -> wx.request 下载(arraybuffer) -> base64。
function ensureImageDisplay(url) {
  return new Promise(function (resolve) {
    if (!url) { resolve(''); return; }
    // 包内路径 / data URI / https（生产合法域名）：无需转换
    if (url.indexOf('data:') === 0 || url.indexOf('/images/') === 0 || url.indexOf('/img/') === 0 || /^https:\/\//i.test(url)) {
      resolve(url);
      return;
    }
    if (!/^http:\/\//i.test(url)) { resolve(url); return; }
    wx.request({
      url: url,
      responseType: 'arraybuffer',
      success: function (res) {
        if (res.statusCode === 200 && res.data) {
          var ext = 'png';
          var m = url.match(/\.(png|jpe?g|gif|webp)(\?|$)/i);
          if (m) { ext = m[1].toLowerCase(); if (ext === 'jpeg') ext = 'jpg'; }
          try {
            var b64 = wx.arrayBufferToBase64(res.data);
            resolve('data:image/' + ext + ';base64,' + b64);
          } catch (e) { resolve(url); }
        } else {
          resolve(url);
        }
      },
      fail: function () { resolve(url); },
    });
  });
}

// 统一错误提示：网络类固定文案，业务类用后端 message。供各页面 catch 调用，避免静默吞错。
function showError(err) {
  var msg = (err && err.type === 'network') ? '网络异常，请检查后端服务与网络'
    : (err && err.message) ? err.message : '操作失败，请重试';
  wx.showToast({ title: msg, icon: 'none', duration: 2500 });
}

// 供页面复用的通用失败态处理器工厂：把对应 data 字段置为加载失败，供 wxml 渲染重试入口。
function makeErrorHandler(page, failedKey) {
  return function (err) {
    showError(err);
    if (failedKey) {
      var patch = {};
      patch[failedKey] = true;
      page.setData(patch);
    }
  };
}

module.exports = { request, uploadImage, resolveImageUrl, ensureImageDisplay, showError, makeErrorHandler, BASE_URL };
