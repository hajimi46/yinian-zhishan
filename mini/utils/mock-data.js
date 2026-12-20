// utils/mock-data.js
// 一念之善 · 本地演示数据
// 所有页面统一从此处读取；后续接入云数据库时，只需替换本文件的数据来源，页面无需改动。

const enterprises = [
  {
    id: 'e1',
    name: '青岛建筑材料有限公司',
    desc: '青岛建材有限公司成立于2003年，是一个贸易型企业，总部位于山东省青岛市崂山区高科园装饰城',
    hours: 350,
    loves: 54,
    amount: 20000,
  },
  {
    id: 'e2',
    name: '青岛保温有限公司',
    desc: '青岛保温有限公司成立于2005年，专注建筑保温材料研发与施工，长期参与社区助老志愿服务。',
    hours: 280,
    loves: 42,
    amount: 15600,
  },
  {
    id: 'e3',
    name: '青岛绿色建材科技有限公司',
    desc: '以绿色环保建材为核心业务，积极投身公益事业，连续多年获评爱心企业称号。',
    hours: 196,
    loves: 31,
    amount: 9800,
  },
];

const activities = [
  {
    id: 'a1',
    title: '餐盘边的志愿微光',
    deadline: '2025-09-10',
    time: '2025年9月11日 10:00-12:00',
    place: '山东省青岛市崂山区依山伴城社区便民食堂',
    joined: 20,
    quota: 40,
    phase: 'notstarted',
    joinedByMe: false,
    content: '协助整理餐盘、擦餐桌、引导取餐秩序，为就餐者提供便利',
    meaning: '用志愿行动减轻食堂负担，传递互助温暖，营造文明就餐氛围',
  },
  {
    id: 'a2',
    title: '周末助老陪伴行动',
    deadline: '2025-09-20',
    time: '2025年9月21日 09:00-11:30',
    place: '青岛市崂山区依山伴城社区党群服务中心',
    joined: 30,
    quota: 30,
    phase: 'notstarted',
    joinedByMe: false,
    content: '陪伴独居老人聊天、读报，协助测量血压，记录生活需求',
    meaning: '用陪伴驱散孤独，让老人感受到社区的关怀与温度',
  },
  {
    id: 'a3',
    title: '便民食堂秩序引导',
    deadline: '2025-08-25',
    time: '2025年8月26日 10:00-12:00',
    place: '青岛市崂山区便民食堂',
    joined: 25,
    quota: 25,
    phase: 'ongoing',
    joinedByMe: true,
    content: '引导就餐秩序，帮助老人取餐、落座，维护就餐环境',
    meaning: '营造文明有序的就餐氛围，让助老服务落到实处',
  },
  {
    id: 'a4',
    title: '夏日送清凉志愿服务',
    deadline: '2025-07-15',
    time: '2025年7月16日 14:00-16:00',
    place: '青岛市崂山区社区广场',
    joined: 36,
    quota: 36,
    phase: 'ended',
    joinedByMe: true,
    content: '为户外工作者和老人发放防暑物资，宣传防暑知识',
    meaning: '在炎热夏季传递一份清凉与关爱',
  },
];

const volunteers = [
  { name: '王某某', hours: '350小时', loves: '54次' },
  { name: '李某某', hours: '312小时', loves: '48次' },
  { name: '张某某', hours: '286小时', loves: '41次' },
  { name: '刘某某', hours: '240小时', loves: '36次' },
  { name: '陈某某', hours: '198小时', loves: '29次' },
];

const commendations = {
  enterprise: [
    { name: '青岛建筑材料有限公司', desc: '成立于2003年的贸易型企业，长期支持社区助老公益', hours: 350, times: 54, amount: 20000 },
    { name: '青岛保温有限公司', desc: '专注建筑保温材料，积极参与志愿服务', hours: 280, times: 42, amount: 15600 },
    { name: '青岛绿色建材科技有限公司', desc: '绿色环保建材企业，连续多年获评爱心企业', hours: 196, times: 31, amount: 9800 },
  ],
  volunteer: [
    { name: '王某某', desc: '累计服务350小时，热心助老', hours: 350, times: 54, amount: 3200 },
    { name: '李某某', desc: '累计服务312小时，积极组织志愿活动', hours: 312, times: 48, amount: 2800 },
    { name: '张某某', desc: '累计服务286小时，服务态度优良', hours: 286, times: 41, amount: 2100 },
  ],
};

const user = {
  name: '把酒话东风',
  gender: '男',
  age: '35',
  identity: '志愿者',
  birth: '1990-01-01',
  jobType: '企业员工',
  company: '青岛建筑材料有限公司',
  phone: '13800138000',
  hours: 350,
  loves: 54,
  amount: 20000,
};

// 活动缩略图：复用工程内现成的志愿者实拍图
const activityCovers = [
  '/images/lanhu_zhiyuanhuodong/05d7651e43324ec1b7686e7a706866ff_mergeImage.png',
  '/images/lanhu_zhiyuanhuodong/57b085aa3d50439fb4ea810fe36fc1ca_mergeImage.png',
  '/images/lanhu_zhiyuanhuodong/37c0936e8f5b4967af4e9032062811de_mergeImage.png',
  '/images/lanhu_zhiyuanhuodong/05d7651e43324ec1b7686e7a706866ff_mergeImage.png',
];
activities.forEach(function (a, i) {
  a.cover = activityCovers[i % activityCovers.length];
});

// 志愿时长：累计 + 签到记录
const totalHoursText = '12小时40分钟';
const hoursRecords = [
  { title: '餐盘边的志愿微光', signTime: '2025年9月11日9:00', duration: '3小时25分钟' },
  { title: '高龄老人健康守护工程', signTime: '2025年9月13日9:23', duration: '2小时' },
  { title: '山野好物计划', signTime: '2025年9月11日9:00', duration: '3小时' },
  { title: '餐盘边的志愿微光', signTime: '2025年9月11日9:00', duration: '1小时15分钟' },
  { title: '高龄老人健康守护工程', signTime: '2025年9月11日9:00', duration: '3小时' },
];

// 我的证书
const certificates = [
  { title: '餐盘边的志愿微光', date: '2025.9.16' },
  { title: '流浪汪救援行动', date: '2025.9.16' },
  { title: '高龄老人健康守护工程', date: '2025.9.16' },
  { title: '山野好物计划', date: '2025.9.16' },
];

// 我的爱心（捐赠记录）
const loveRecords = [
  { title: '餐盘边的志愿微光', status: '未审核', activityTime: '2025年9月11日 10:00-12:00', item: '一袋大米', amount: '100元' },
];
// 录入地点候选项
const placeOptions = [
  '山东省青岛市崂山区依山伴城社区便民食堂',
  '青岛市崂山区依山伴城社区党群服务中心',
  '青岛市崂山区社区广场',
];

module.exports = {
  enterprises,
  activities,
  volunteers,
  commendations,
  user,
  totalHoursText,
  hoursRecords,
  certificates,
  loveRecords,
  placeOptions,
};
