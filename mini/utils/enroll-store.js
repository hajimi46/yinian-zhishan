// utils/enroll-store.js
// 报名状态展示层：根据活动数据计算状态文案与按钮样式。
// 联通后 joined/joinedByMe/waitlistedByMe 等真实状态由后端返回，本文件只负责展示计算，不再写本地缓存。

// 根据活动真实状态计算展示字段
function decorate(base) {
  var joined = base.joined || 0;
  var quota = base.quota || 0;
  var joinedByMe = !!base.joinedByMe;
  var waitlistedByMe = !!base.waitlistedByMe;
  var full = quota > 0 && joined >= quota;
  var ended = base.phase === 'ended';

  var statusText, btnText, btnStyle;
  if (ended) {
    statusText = '已结束'; btnText = '已结束'; btnStyle = 'done';
  } else if (joinedByMe) {
    statusText = '报名成功'; btnText = '取消报名'; btnStyle = 'cancel';
  } else if (waitlistedByMe) {
    statusText = '候补中'; btnText = '取消候补'; btnStyle = 'cancel';
  } else if (full) {
    statusText = '已满员'; btnText = '候补报名'; btnStyle = 'waitlist';
  } else {
    statusText = '未报名'; btnText = '立即报名'; btnStyle = 'primary';
  }

  return Object.assign({}, base, {
    joined: joined,
    // Real waitlist count from backend; no longer faked from own status.
    waitlist: base.waitlist || 0,
    full: full,
    joinedByMe: joinedByMe,
    waitlistedByMe: waitlistedByMe,
    statusText: statusText,
    btnText: btnText,
    btnStyle: btnStyle,
  });
}

function getById(id, activities) {
  var base = activities.filter(function (a) { return String(a.id) === String(id); })[0];
  return base ? decorate(base) : null;
}

function getAll(activities) {
  return activities.map(decorate);
}

module.exports = {
  getAll, getById, decorate,
};
