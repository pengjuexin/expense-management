/** 项目源码模块：实现文件名所示的页面、组件或基础功能。 */
export const groups = [
  { key: 'apply', title: '我的申请', items: [['/', '首页'], ['/documents', '我的申请单'], ['/preapprovals', '事前审批']] },
  { key: 'approval', title: '审批中心', items: [['/approvals', '我的待办'], ['/approvals/done', '我的已办'], ['/approvals/history', '审批历史']] },
  { key: 'finance', title: '凭证管理', items: [['/finance/vouchers', '凭证推送']] },
  { key: 'ledger', title: '台账', items: [['/projects', '项目台账'], ['/leases', '租房管理']] },
  { key: 'settings', title: '配置管理', items: [['/settings/staff', '部门及人员'], ['/settings/accounts', '组织管理'], ['/settings/suppliers', '供应商管理'], ['/settings/projects', '项目管理'], ['/settings/roles', '角色管理'], ['/settings/rules', '配置中心']] },
];
