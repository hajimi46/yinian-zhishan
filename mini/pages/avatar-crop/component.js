// 头像裁剪：拖动 + 双指缩放 + 固定九宫格方框，导出正方形图片
// 性能：加载时预压缩大图 -> 每帧画的是小图；touch 用 16ms 节流 -> 一帧最多重绘一次；
//       画布只覆盖裁剪区附近 -> 每帧填充面积小；复用 context -> 不重复创建。
const app = getApp();

Page({
  data: {
    winW: 375,
    winH: 667,
    statusBarHeight: 20,
    outSize: 400,
    cropSize: 280,
    canvasSize: 320, // 画布边长 = 裁剪框 + 80（四周各留 40）
  },

  onLoad: function (options) {
    var sys = wx.getSystemInfoSync();
    var cropSize = Math.round(Math.min(sys.windowWidth * 0.76, 420));
    var canvasSize = cropSize + 80;
    this.setData({
      winW: sys.windowWidth,
      winH: sys.windowHeight,
      statusBarHeight: sys.statusBarHeight || 20,
      cropSize: cropSize,
      canvasSize: canvasSize,
    });
    // 画布居中；裁剪框在画布内的左上角 = pad，正好也是屏幕中心
    this.pad = (canvasSize - cropSize) / 2;
    this.cropLeft = this.pad;
    this.cropTop = this.pad;
    // 画布左上角相对页面的偏移（触摸坐标兜底用）
    this.offsetX = (sys.windowWidth - canvasSize) / 2;
    this.offsetY = (sys.windowHeight - canvasSize) / 2;

    var that = this;
    var ch = this.getOpenerEventChannel && this.getOpenerEventChannel();
    if (ch && ch.on) {
      ch.on('cropInit', function (data) { that.loadImage(data && data.src); });
    }
    if (options && options.src) {
      this.loadImage(decodeURIComponent(options.src));
    }
  },

  onReady: function () {
    this.ctx = wx.createCanvasContext('cropCanvas', this);
  },

  onUnload: function () {
    if (this.drawTimer) { clearTimeout(this.drawTimer); this.drawTimer = null; }
  },

  // 加载图片：先把大图压到裁剪所需尺寸，之后每帧绘制的都是小图（性能关键）
  loadImage: function (src) {
    if (!src || this.loading || this.imgPath) return;
    this.loading = true;
    var that = this;
    wx.getImageInfo({
      src: src,
      success: function (info) {
        var cropSize = that.data.cropSize;
        var targetMax = Math.max(720, cropSize * 2.5);
        var maxSide = Math.max(info.width, info.height);
        if (maxSide > targetMax && wx.compressImage) {
          wx.compressImage({
            src: src,
            quality: 85,
            compressedWidth: Math.round(info.width * targetMax / maxSide),
            success: function (c) { that.setupImage(c.tempFilePath || src); },
            fail: function () { that.setupImage(src); },
          });
        } else {
          that.setupImage(src);
        }
      },
      fail: function () {
        that.loading = false;
        wx.showToast({ title: '图片读取失败', icon: 'none' });
      },
    });
  },

  setupImage: function (path) {
    var that = this;
    wx.getImageInfo({
      src: path,
      success: function (info) {
        that.imgPath = path;
        that.imgW = info.width;
        that.imgH = info.height;
        var S = that.data.cropSize;
        that.minScale = Math.max(S / info.width, S / info.height);
        that.maxScale = that.minScale * 4;
        that.scale = that.minScale;
        that.x = that.cropLeft + (S - info.width * that.scale) / 2;
        that.y = that.cropTop + (S - info.height * that.scale) / 2;
        that.constrain();
        if (!that.ctx) that.ctx = wx.createCanvasContext('cropCanvas', that);
        that.scheduleDraw();
      },
      fail: function () {
        that.loading = false;
        wx.showToast({ title: '图片处理失败', icon: 'none' });
      },
    });
  },

  // 限制：图片始终盖住裁剪框，缩放不小于刚好盖满
  constrain: function () {
    if (!this.imgW) return;
    var S = this.data.cropSize;
    if (this.scale < this.minScale) this.scale = this.minScale;
    if (this.scale > this.maxScale) this.scale = this.maxScale;
    var w = this.imgW * this.scale;
    var h = this.imgH * this.scale;
    var L = this.cropLeft, T = this.cropTop;
    if (w <= S) this.x = L + (S - w) / 2;
    else this.x = Math.min(L, Math.max(L + S - w, this.x));
    if (h <= S) this.y = T + (S - h) / 2;
    else this.y = Math.min(T, Math.max(T + S - h, this.y));
  },

  // 16ms 节流：高频 touchmove 合并，一帧最多重绘一次，画的是最新坐标
  scheduleDraw: function () {
    if (this.drawTimer) return;
    var that = this;
    this.drawTimer = setTimeout(function () {
      that.drawTimer = null;
      that.draw();
    }, 16);
  },

  draw: function () {
    if (!this.imgPath || !this.ctx) return;
    var ctx = this.ctx;
    var CS = this.data.canvasSize;
    var L = this.cropLeft, T = this.cropTop, S = this.data.cropSize;
    ctx.clearRect(0, 0, CS, CS);
    ctx.drawImage(this.imgPath, this.x, this.y, this.imgW * this.scale, this.imgH * this.scale);
    // 裁剪框外半透明遮罩（四块）
    ctx.setFillStyle('rgba(0,0,0,0.55)');
    ctx.fillRect(0, 0, CS, T);
    ctx.fillRect(0, T + S, CS, CS - T - S);
    ctx.fillRect(0, T, L, S);
    ctx.fillRect(L + S, T, CS - L - S, S);
    // 白色边框
    ctx.setStrokeStyle('#ffffff');
    ctx.setLineWidth(2);
    ctx.strokeRect(L, T, S, S);
    // 九宫格线
    ctx.setStrokeStyle('rgba(255,255,255,0.45)');
    ctx.setLineWidth(1);
    ctx.beginPath();
    ctx.moveTo(L + S / 3, T); ctx.lineTo(L + S / 3, T + S);
    ctx.moveTo(L + S * 2 / 3, T); ctx.lineTo(L + S * 2 / 3, T + S);
    ctx.moveTo(L, T + S / 3); ctx.lineTo(L + S, T + S / 3);
    ctx.moveTo(L, T + S * 2 / 3); ctx.lineTo(L + S, T + S * 2 / 3);
    ctx.stroke();
    ctx.draw();
  },

  // 触摸点 -> 画布内坐标（优先用 canvas 事件提供的 x/y，兜底用 clientX/clientY 减偏移）
  point: function (t) {
    var px = (typeof t.x === 'number') ? t.x : (t.clientX - this.offsetX);
    var py = (typeof t.y === 'number') ? t.y : (t.clientY - this.offsetY);
    return { x: px, y: py };
  },

  onTouchStart: function (e) {
    if (!this.imgPath) return;
    var ts = e.touches;
    if (ts.length === 1) {
      this.mode = 'drag';
      var p = this.point(ts[0]);
      this.lastX = p.x; this.lastY = p.y;
    } else if (ts.length >= 2) {
      this.mode = 'zoom';
      var a = this.point(ts[0]), b = this.point(ts[1]);
      this.startDist = this.dist(a, b);
      this.startScale = this.scale;
      var mid = { x: (a.x + b.x) / 2, y: (a.y + b.y) / 2 };
      this.anchorImgX = (mid.x - this.x) / this.scale;
      this.anchorImgY = (mid.y - this.y) / this.scale;
    }
  },

  onTouchMove: function (e) {
    if (!this.imgPath) return;
    var ts = e.touches;
    if (this.mode === 'drag' && ts.length === 1) {
      var p = this.point(ts[0]);
      this.x += p.x - this.lastX;
      this.y += p.y - this.lastY;
      this.lastX = p.x; this.lastY = p.y;
    } else if (this.mode === 'zoom' && ts.length >= 2) {
      var a = this.point(ts[0]), b = this.point(ts[1]);
      var d = this.dist(a, b);
      if (this.startDist > 0) {
        this.scale = this.startScale * (d / this.startDist);
        var mid = { x: (a.x + b.x) / 2, y: (a.y + b.y) / 2 };
        this.x = mid.x - this.anchorImgX * this.scale;
        this.y = mid.y - this.anchorImgY * this.scale;
      }
    } else {
      return;
    }
    this.constrain();
    this.scheduleDraw();
  },

  onTouchEnd: function (e) {
    if (e.touches.length === 0) {
      this.mode = '';
    } else if (e.touches.length === 1) {
      this.mode = 'drag';
      var p = this.point(e.touches[0]);
      this.lastX = p.x; this.lastY = p.y;
    }
  },

  dist: function (a, b) {
    var dx = a.x - b.x, dy = a.y - b.y;
    return Math.sqrt(dx * dx + dy * dy);
  },

  onCancel: function () {
    wx.navigateBack();
  },

  onConfirm: function () {
    if (!this.imgPath) {
      wx.showToast({ title: '图片尚未加载完成', icon: 'none' });
      return;
    }
    var that = this;
    wx.showLoading({ title: '处理中' });
    var outSize = this.data.outSize;
    var S = this.data.cropSize;
    // 裁剪框对应的图片源区域（图片坐标相对画布左上角，裁剪框左上角为 cropLeft/cropTop）
    var sx = (this.cropLeft - this.x) / this.scale;
    var sy = (this.cropTop - this.y) / this.scale;
    var sw = S / this.scale;
    var ctx = wx.createCanvasContext('cropExport', this);
    ctx.drawImage(this.imgPath, sx, sy, sw, sw, 0, 0, outSize, outSize);
    ctx.draw(false, function () {
      wx.canvasToTempFilePath({
        canvasId: 'cropExport',
        x: 0, y: 0,
        width: outSize, height: outSize,
        destWidth: outSize, destHeight: outSize,
        fileType: 'jpg',
        quality: 0.9,
        success: function (res) {
          wx.hideLoading();
          var ch = that.getOpenerEventChannel && that.getOpenerEventChannel();
          if (ch && ch.emit) {
            ch.emit('cropDone', { path: res.tempFilePath });
            wx.navigateBack();
          } else {
            app.globalData.croppedAvatar = res.tempFilePath;
            wx.navigateBack();
          }
        },
        fail: function () {
          wx.hideLoading();
          wx.showToast({ title: '裁剪失败，请重试', icon: 'none' });
        },
      }, that);
    });
  },
});
