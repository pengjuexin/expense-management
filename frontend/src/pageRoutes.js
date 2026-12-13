/** 页面 URL 与菜单定义的唯一来源。 */
export const PAGE_URLS = Object.freeze({
  home: '/',
  documents: '/documents',
  preapprovals: '/preapprovals',
  approvalsTodo: '/approvals',
  approvalsDone: '/approvals/done',
  approvalsHistory: '/approvals/history',
  vouchers: '/finance/vouchers',
  projects: '/projects',
  leases: '/leases',
  staff: '/settings/staff',
  suppliers: '/settings/suppliers',
  projectManagement: '/settings/projects',
  roles: '/settings/roles',
  rules: '/settings/rules',
});

/** 每个可导航页面对应一个明确的 URL 和菜单项。 */
export const pageRoutes = [
  { id: 'home', url: PAGE_URLS.home, label: '首页', group: 'apply', exact: true },
  { id: 'documents', url: PAGE_URLS.documents, label: '我的申请单', group: 'apply', exact: true },
  { id: 'preapprovals', url: PAGE_URLS.preapprovals, label: '事前审批', group: 'apply', exact: true },
  { id: 'approvalsTodo', url: PAGE_URLS.approvalsTodo, label: '我的待办', group: 'approval', exact: true },
  { id: 'approvalsDone', url: PAGE_URLS.approvalsDone, label: '我的已办', group: 'approval', exact: true },
  { id: 'approvalsHistory', url: PAGE_URLS.approvalsHistory, label: '审批历史', group: 'approval', exact: true },
  { id: 'vouchers', url: PAGE_URLS.vouchers, label: '凭证推送', group: 'finance', exact: true },
  { id: 'projects', url: PAGE_URLS.projects, label: '项目台账', group: 'ledger', exact: true },
  { id: 'leases', url: PAGE_URLS.leases, label: '租房管理', group: 'ledger', exact: true },
  { id: 'staff', url: PAGE_URLS.staff, label: '部门与人员管理', group: 'settings', exact: true },
  { id: 'suppliers', url: PAGE_URLS.suppliers, label: '供应商管理', group: 'settings', exact: true },
  { id: 'projectManagement', url: PAGE_URLS.projectManagement, label: '项目管理', group: 'settings', exact: true },
  { id: 'roles', url: PAGE_URLS.roles, label: '角色管理', group: 'settings', exact: true },
  { id: 'rules', url: PAGE_URLS.rules, label: '业务管理', group: 'settings', exact: true },
];

const groupDefinitions = [
  { key: 'apply', title: '我的申请' },
  { key: 'approval', title: '审批中心' },
  { key: 'finance', title: '凭证管理' },
  { key: 'ledger', title: '台账' },
  { key: 'settings', title: '配置管理' },
];

export const navigationGroups = groupDefinitions.map((group) => ({
  ...group,
  items: pageRoutes.filter((route) => route.group === group.key)
    .map(({ id, url, label }) => ({ id, url, label })),
}));
