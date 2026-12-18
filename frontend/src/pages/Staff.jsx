/** 部门及人员管理页面。 */
import React, { useEffect, useMemo, useState } from 'react';
import { Button, Card, Empty, Input, Modal, Popconfirm, Select, Table, Tag, Typography, message } from 'antd';
import {
  ApartmentOutlined, DeleteOutlined, DownOutlined, DownloadOutlined, EditOutlined,
  PlusOutlined, RightOutlined, SyncOutlined,
} from '@ant-design/icons';
import { api, reportRequestError } from '../services/api';
import { downloadExcel } from '../services/spreadsheets';

/** 实现此模块的界面或数据处理逻辑；关键参数：accounts。 */
function buildOrganizationTree(accounts, root) {
  const departments = [];
  const rootKey = root ? 'root:' + root.id : null;
  const accountNodes = (accounts || []).map((account) => ({
    ...account,
    key: 'account:' + account.id,
    kind: 'account',
    parentKey: rootKey,
    accountId: account.id,
    accountName: account.name,
    accountCode: account.code,
    children: (account.departments || []).map((department) => mapDepartment(department, account, 'account:' + account.id)),
  }));

  /** 实现此模块的界面或数据处理逻辑；关键参数：department、account、parentKey、parentId。 */
  function mapDepartment(department, account, parentKey, parentId = null) {
    const node = {
      ...department,
      key: 'department:' + account.id + ':' + department.id,
      kind: 'department',
      parentKey,
      parentId,
      accountId: account.id,
      accountName: account.name,
      accountCode: account.code,
      children: [],
    };
    departments.push(node);
    node.children = (department.children || []).map((child) => mapDepartment(child, account, node.key, department.id));
    return node;
  }

  const roots = root ? [{
    ...root,
    key: rootKey,
    kind: 'root',
    parentKey: null,
    accountId: null,
    accountName: '',
    accountCode: '',
    children: accountNodes,
  }] : accountNodes;
  const byKey = new Map();
  /** 实现此模块的界面或数据处理逻辑；关键参数：nodes。 */
  const index = (nodes) => nodes.forEach((node) => { byKey.set(node.key, node); index(node.children); });
  index(roots);
  return { roots, departments, byKey };
}

/** 默认展开根节点和全部账套。 */
function expandedKeysOf(root, accounts) {
  const keys = (accounts || []).map((item) => 'account:' + item.id);
  if (root) keys.unshift('root:' + root.id);
  return new Set(keys);
}

const EMP_STATUS_LABELS = { '1': '放弃入职', '2': '待入职', '3': '试用', '4': '正式', '5': '已离职', '6': '已删除' };
const EMP_STATUS_COLORS = { '1': 'default', '2': 'gold', '3': 'blue', '4': 'green', '5': 'default', '6': 'red' };
const DEFAULT_PAGE_SIZE = 10;
const DEPARTMENT_FEE_CATEGORIES = ['管理部门', '销售部门', '制造部门'];
const PAYMENT_ACCOUNT_TYPES = [
  { value: '100201', label: '基本账户' },
  { value: '100202', label: '一般账户' },
  { value: '100203', label: '其他账户' },
];
const EMP_STATUS_OPTIONS = Object.entries(EMP_STATUS_LABELS).map(([value, label]) => ({ value, label }));

function updateDepartmentCategory(departments, departmentId, category) {
  return (departments || []).map((department) => department.id === departmentId
    ? { ...department, category }
    : { ...department, children: updateDepartmentCategory(department.children, departmentId, category) });
}

/** 员工所属部门名称：优先接口返回的 orgName，回退到机构字典。 */
function departmentNameOf(row, departmentsById) {
  return row.orgName || departmentsById.get(String(row.orgId))?.name || '';
}

function rowNameOf(row) {
  return row.name || '';
}

function staffIdOf(row) {
  return row.empNo || row.id || '';
}

/** 员工状态展示：1 放弃入职、2 待入职、3 试用、4 正式、5 已离职、6 已删除。 */
function statusLabelOf(empSts) {
  const value = String(empSts ?? '');
  return EMP_STATUS_LABELS[value] || value || '—';
}

export default function Staff() {
  const [rows, setRows] = useState([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(DEFAULT_PAGE_SIZE);
  const [accounts, setAccounts] = useState([]);
  const [organizationRoot, setOrganizationRoot] = useState(null);
  const [selectedKey, setSelectedKey] = useState('');
  const [expanded, setExpanded] = useState(new Set());
  const [organizationQuery, setOrganizationQuery] = useState('');
  const [nameQuery, setNameQuery] = useState('');
  const [keyword, setKeyword] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [refreshToken, setRefreshToken] = useState(0);
  const [orgLoading, setOrgLoading] = useState(true);
  const [staffLoading, setStaffLoading] = useState(false);
  const [syncing, setSyncing] = useState(false);
  const [editingFeeCategory, setEditingFeeCategory] = useState(false);
  const [feeCategoryDraft, setFeeCategoryDraft] = useState('');
  const [savingFeeCategory, setSavingFeeCategory] = useState(false);
  const [accountPaymentMethods, setAccountPaymentMethods] = useState([]);
  const [paymentMethodsLoading, setPaymentMethodsLoading] = useState(false);
  const [paymentMethodRefreshToken, setPaymentMethodRefreshToken] = useState(0);
  const [paymentMethodModalVisible, setPaymentMethodModalVisible] = useState(false);
  const [editingPaymentMethod, setEditingPaymentMethod] = useState(null);
  const [paymentMethodSubjectCode, setPaymentMethodSubjectCode] = useState('');
  const [paymentMethodChannelName, setPaymentMethodChannelName] = useState('');
  const [paymentMethodAccount, setPaymentMethodAccount] = useState('');
  const [savingPaymentMethod, setSavingPaymentMethod] = useState(false);

  /** 读取组织架构（账套 + 部门树）。 */
  const loadOrganization = async () => {
    setOrgLoading(true);
    try {
      const organization = await api.listOrganizationTree() || {};
      const items = organization.accounts || [];
      setOrganizationRoot(organization.root || null);
      setAccounts(items);
      setExpanded(expandedKeysOf(organization.root, items));
    } catch (failure) {
      reportRequestError(failure, '组织架构加载失败');
    } finally {
      setOrgLoading(false);
    }
  };
  useEffect(() => { loadOrganization(); }, []);

  // 关键字输入防抖，避免每敲一次就请求一次。
  useEffect(() => {
    const timer = setTimeout(() => {
      setKeyword(nameQuery.trim());
      setPage(1);
    }, 300);
    return () => clearTimeout(timer);
  }, [nameQuery]);

  const { roots, departments, byKey } = useMemo(() => buildOrganizationTree(accounts, organizationRoot), [accounts, organizationRoot]);
  const departmentsById = useMemo(() => new Map(departments.map((item) => [String(item.id), item])), [departments]);
  const matchingOrganizationKeys = useMemo(() => {
    const query = organizationQuery.trim().toLowerCase();
    const matching = new Set();
    const visit = (node) => {
      const childMatches = node.children.map(visit).some(Boolean);
      const ownMatch = !query || [node.name, node.code].some((value) => String(value || '').toLowerCase().includes(query));
      if (ownMatch || childMatches) matching.add(node.key);
      return ownMatch || childMatches;
    };
    roots.forEach(visit);
    return matching;
  }, [roots, organizationQuery]);

  useEffect(() => {
    if (!roots.length) {
      if (selectedKey) setSelectedKey('');
      return;
    }
    if (!selectedKey || !byKey.has(selectedKey)) {
      // 进入页面默认选中根节点，查询整个 root 组织下的员工。
      if (roots[0].kind === 'root') setSelectedKey(roots[0].key);
      else setSelectedKey((roots[0].children[0] || roots[0]).key);
    }
  }, [roots, byKey, selectedKey]);

  const selected = byKey.get(selectedKey);
  const selectedLeafDepartment = selected?.kind === 'department' && selected.children.length === 0;
  useEffect(() => {
    if (selected?.kind !== 'account' || !selected.code) {
      setAccountPaymentMethods([]);
      setPaymentMethodsLoading(false);
      return undefined;
    }
    let cancelled = false;
    setAccountPaymentMethods([]);
    setPaymentMethodsLoading(true);
    api.listAccountPaymentMethods(selected.code)
      .then((items) => { if (!cancelled) setAccountPaymentMethods(Array.isArray(items) ? items : []); })
      .catch((failure) => { if (!cancelled) reportRequestError(failure, '账套支付方式加载失败'); })
      .finally(() => { if (!cancelled) setPaymentMethodsLoading(false); });
    return () => { cancelled = true; };
  }, [selected?.kind, selected?.code, paymentMethodRefreshToken]);

  const openPaymentMethodEditor = (method = null) => {
    setEditingPaymentMethod(method);
    setPaymentMethodSubjectCode(method?.subjectCode || '');
    setPaymentMethodChannelName(method?.paymentChannelName || '');
    setPaymentMethodAccount(method?.auxiliaryAccount || '');
    setPaymentMethodModalVisible(true);
  };

  const savePaymentMethod = async () => {
    if (!selected?.code || !paymentMethodSubjectCode || !paymentMethodChannelName.trim() || !paymentMethodAccount.trim()) {
      message.warning('请选择账户类型，并填写银行名称/支付途径和支付账号');
      return;
    }
    setSavingPaymentMethod(true);
    try {
      const payload = {
        subjectCode: paymentMethodSubjectCode,
        paymentChannelName: paymentMethodChannelName.trim(),
        auxiliaryAccount: paymentMethodAccount.trim(),
      };
      if (editingPaymentMethod) {
        await api.updateAccountPaymentMethod(selected.code, editingPaymentMethod.paymentMethodId, payload);
        message.success('支付方式已更新');
      } else {
        await api.createAccountPaymentMethod(selected.code, payload);
        message.success('支付方式已添加');
      }
      setPaymentMethodModalVisible(false);
      setPaymentMethodRefreshToken((value) => value + 1);
    } catch (failure) {
      reportRequestError(failure, '支付方式保存失败');
    } finally {
      setSavingPaymentMethod(false);
    }
  };

  const deletePaymentMethod = async (method) => {
    if (!selected?.code) return;
    try {
      await api.deleteAccountPaymentMethod(selected.code, method.paymentMethodId);
      message.success('支付方式已删除');
      setPaymentMethodRefreshToken((value) => value + 1);
    } catch (failure) {
      reportRequestError(failure, '支付方式删除失败');
    }
  };
  useEffect(() => {
    setEditingFeeCategory(false);
    setFeeCategoryDraft(selected?.category || '');
  }, [selectedKey, selected?.category]);
  const selectedPath = useMemo(() => {
    const path = [];
    let node = selected;
    while (node) {
      path.unshift(node);
      node = node.parentKey ? byKey.get(node.parentKey) : null;
    }
    return path;
  }, [selected, byKey]);

  // 当前选中节点的员工范围：账套 = 账套自身 + 其下全部部门；部门 = 自身 + 全部下级部门。
  const scopeIds = useMemo(() => {
    if (!selected) return [];
    // 根节点不限定部门范围，后端按租户 organization_id 返回全部员工。
    if (selected.kind === 'root') return [];
    const ids = [String(selected.id)];
    if (selected.kind === 'account') {
      departments.forEach((item) => {
        if (String(item.accountId) === String(selected.id)) ids.push(String(item.id));
      });
      return ids;
    }
    /** 收集指定部门的全部下级部门。 */
    const walk = (parentId) => departments
      .filter((item) => String(item.parentId || '') === String(parentId))
      .forEach((item) => { ids.push(String(item.id)); walk(item.id); });
    walk(selected.id);
    return ids;
  }, [selected, departments]);

  // 组装服务端查询参数；分页、关键字、组织范围任一变化都会重新请求。
  const staffQuery = useMemo(() => {
    const params = { pageNum: page, pageSize };
    if (keyword) params.keyword = keyword;
    if (statusFilter) params.status = statusFilter;
    if (scopeIds.length) params.departmentIds = scopeIds.join(',');
    return params;
  }, [page, pageSize, keyword, statusFilter, scopeIds]);

  useEffect(() => {
    if (!selected) {
      setRows([]);
      setTotal(0);
      return undefined;
    }
    let cancelled = false;
    setStaffLoading(true);
    api.listStaff(staffQuery)
      .then((result) => {
        if (cancelled) return;
        setRows(result?.records || []);
        setTotal(Number(result?.total) || 0);
      })
      .catch((failure) => { if (!cancelled) reportRequestError(failure, '员工数据加载失败'); })
      .finally(() => { if (!cancelled) setStaffLoading(false); });
    return () => { cancelled = true; };
  }, [staffQuery, selected, refreshToken]);

  /** 实现此模块的界面或数据处理逻辑；关键参数：node。 */
  const pickNode = (node) => {
    setSelectedKey(node.key);
    setPage(1);
    setExpanded((current) => {
      const next = new Set(current);
      let parent = node.parentKey ? byKey.get(node.parentKey) : null;
      while (parent) {
        next.add(parent.key);
        parent = parent.parentKey ? byKey.get(parent.parentKey) : null;
      }
      return next;
    });
  };

  /** 实现此模块的界面或数据处理逻辑；关键参数：node。 */
  const toggleExpanded = (node) => setExpanded((current) => {
    const next = new Set(current);
    if (next.has(node.key)) next.delete(node.key); else next.add(node.key);
    return next;
  });

  const clearStaffFilters = () => {
    setNameQuery('');
    setKeyword('');
    setStatusFilter('');
    setPage(1);
  };

  const saveDepartmentFeeCategory = async () => {
    if (!selectedLeafDepartment || !feeCategoryDraft) {
      message.warning('请选择部门费用分类');
      return;
    }
    setSavingFeeCategory(true);
    try {
      const updated = await api.updateDepartmentFeeCategory(selected.id, feeCategoryDraft);
      const category = updated?.category || feeCategoryDraft;
      setAccounts((current) => current.map((account) => ({
        ...account,
        departments: updateDepartmentCategory(account.departments, selected.id, category),
      })));
      setFeeCategoryDraft(category);
      setEditingFeeCategory(false);
      message.success('部门费用分类已更新');
    } catch (failure) {
      reportRequestError(failure, '部门费用分类更新失败');
    } finally {
      setSavingFeeCategory(false);
    }
  };

  /** 转换或呈现数据；关键参数：nodes、depth。 */
  const renderTreeNodes = (nodes, depth = 0) => nodes.filter((node) => matchingOrganizationKeys.has(node.key)).map((node) => {
    const hasChildren = node.children.length > 0;
    const isOpen = !!organizationQuery.trim() || expanded.has(node.key);
    return <React.Fragment key={node.key}>
      <div className={'organization-tree-node' + (selectedKey === node.key ? ' is-selected' : '')}
        style={{ paddingLeft: 10 + depth * 17 }} onClick={() => pickNode(node)}>
        <button type="button" className="organization-tree-caret" aria-label={isOpen ? '收起' : '展开'}
          onClick={(event) => { event.stopPropagation(); if (hasChildren) toggleExpanded(node); }}>
          {hasChildren ? (isOpen ? <DownOutlined /> : <RightOutlined />) : null}
        </button>
        <span className="organization-node-name">{node.name}</span>
        {node.kind === 'account' && <span className="organization-node-code">{node.code}</span>}
      </div>
      {hasChildren && isOpen && <div>{renderTreeNodes(node.children, depth + 1)}</div>}
    </React.Fragment>;
  });

  const columns = [
    { title: '序号', key: 'index', width: 72, render: (_, __, index) => (page - 1) * pageSize + index + 1 },
    { title: '员工ID', dataIndex: 'id', width: 150, render: (value) => value || '—' },
    { title: '企业名称', dataIndex: 'enterpriseName', width: 160, render: (value) => value || '—' },
    { title: '工号', key: 'empNo', width: 130, render: (_, row) => staffIdOf(row) || '—' },
    { title: '姓名', dataIndex: 'name', width: 120, render: (_, row) => rowNameOf(row) || '—' },
    { title: '部门', key: 'orgName', width: 200, render: (_, row) => departmentNameOf(row, departmentsById) || '—' },
    { title: '部门类型', dataIndex: 'departmentCategory', width: 110, render: (value) => value || '—' },
    { title: '状态', dataIndex: 'empSts', width: 100, render: (value) => <Tag color={EMP_STATUS_COLORS[String(value)] || 'default'}>{statusLabelOf(value)}</Tag> }
  ];

  const paymentMethodColumns = [
    { title: '序号', key: 'index', width: 72, render: (_, __, index) => index + 1 },
    { title: '账户类型', dataIndex: 'subjectName', width: 150, render: (value) => value || '—' },
    { title: '银行名称/支付途径', dataIndex: 'paymentChannelName', width: 190, render: (value) => value || '—' },
    { title: '支付账号', dataIndex: 'auxiliaryAccount', render: (value) => value || '—' },
    { title: '操作', key: 'actions', width: 142, render: (_, method) => <div className="staff-payment-method-actions">
      <Button type="link" size="small" icon={<EditOutlined />} onClick={() => openPaymentMethodEditor(method)}>编辑</Button>
      <Popconfirm title="确定删除这条支付方式吗？" okText="删除" cancelText="取消" onConfirm={() => deletePaymentMethod(method)}>
        <Button type="link" size="small" danger icon={<DeleteOutlined />}>删除</Button>
      </Popconfirm>
    </div> },
  ];

  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const sync = async () => {
    setSyncing(true);
    try {
      const result = await api.syncStaff();
      await loadOrganization();
      setPage(1);
      setRefreshToken((current) => current + 1);
      message.success('已同步本地测试人员数据，共 ' + (result?.staffCount || 0) + ' 人');
    } catch (failure) {
      reportRequestError(failure, '人员数据同步失败');
    } finally {
      setSyncing(false);
    }
  };

  const exportRows = rows.map((row) => [
    row.id || '', row.enterpriseName || '', staffIdOf(row), rowNameOf(row),
    departmentNameOf(row, departmentsById), row.departmentCategory || '', statusLabelOf(row.empSts),
  ]);

  return <>
    <div className="page-heading config-page-heading">
      <Typography.Title level={3}>部门与人员管理</Typography.Title>
      <Button type="primary" icon={<SyncOutlined />} loading={syncing} onClick={sync}>同步人员</Button>
    </div>
    <div className="organization-management-layout staff-organization-layout">
      <Card className="organization-tree-card staff-organization-tree-card" bodyStyle={{ padding: 0 }}>
        <div className="organization-tree-card-head">
          <span><ApartmentOutlined /> 组织架构</span>
          <Typography.Text type="secondary">{accounts.length} 个账套 · {departments.length} 个部门</Typography.Text>
        </div>
        <Input className="organization-tree-search" placeholder="搜索组织、部门或编码" allowClear value={organizationQuery}
          onChange={(event) => setOrganizationQuery(event.target.value)} />
        <div className="organization-tree-body">
          {orgLoading ? <div className="organization-tree-state">加载中…</div>
            : roots.length && matchingOrganizationKeys.size ? renderTreeNodes(roots)
              : roots.length ? <div className="organization-tree-state">没有匹配的组织或部门</div>
              : <div className="organization-tree-state">暂无组织数据</div>}
        </div>
      </Card>

      <div className="organization-detail-column staff-employee-column">
        {selected && <Card className="organization-info-card staff-selected-overview-card" bodyStyle={{ padding: 0 }}>
          <div className="staff-selected-overview-heading">
            <div className="staff-selected-overview-title">
              <Typography.Text strong>{selected.name}</Typography.Text>
              <Typography.Text type="secondary">{selected.kind === 'root'
                ? '组织内全部账套与部门'
                : selectedPath.slice(0, -1).map((node) => node.name).join(' / ')}</Typography.Text>
            </div>
            <Tag color={selected.kind === 'account' ? 'geekblue' : selectedLeafDepartment ? 'blue' : 'default'}>
              {selected.kind === 'root' ? '组织' : selected.kind === 'account' ? '账套' : selectedLeafDepartment ? '末级部门' : '部门'}
            </Tag>
          </div>
          <div className="staff-selected-overview-meta">
            <div><label>组织编码</label><strong>{selected.code || '—'}</strong></div>
            <div><label>所属账套</label><strong>{selected.kind === 'account' ? selected.name : selected.accountName || '—'}</strong></div>
            {selected.children.length > 0 && <div><label>下级组织</label><strong>{selected.children.length} 个</strong></div>}
            {selectedLeafDepartment && <div className="staff-overview-fee-category">
              <label>费用分类</label>
              {editingFeeCategory ? <div className="staff-fee-category-edit">
                <Select aria-label="部门费用分类" value={feeCategoryDraft || undefined} placeholder="请选择费用分类"
                  options={DEPARTMENT_FEE_CATEGORIES.map((category) => ({ value: category, label: category }))}
                  onChange={setFeeCategoryDraft} style={{ width: 180 }} />
                <Button type="primary" size="small" loading={savingFeeCategory} onClick={saveDepartmentFeeCategory}>保存</Button>
                <Button size="small" disabled={savingFeeCategory} onClick={() => { setFeeCategoryDraft(selected.category || ''); setEditingFeeCategory(false); }}>取消</Button>
              </div> : <div className="staff-fee-category-display">
                <Tag color={selected.category ? 'blue' : 'default'}>{selected.category || '暂未配置'}</Tag>
                <Button type="link" size="small" icon={<EditOutlined />} onClick={() => setEditingFeeCategory(true)}>编辑</Button>
              </div>}
            </div>}
          </div>
        </Card>}
        {selected?.kind === 'account' && <Card className="organization-children-card staff-account-payment-card"
          title={<span>支付方式 <Typography.Text type="secondary">{accountPaymentMethods.length} 条</Typography.Text></span>}
          extra={<Button type="primary" size="small" icon={<PlusOutlined />} onClick={() => openPaymentMethodEditor()}>添加支付方式</Button>}
          bodyStyle={{ padding: 0 }}>
          <Table className="staff-payment-method-table" rowKey="paymentMethodId" size="small" columns={paymentMethodColumns}
            dataSource={accountPaymentMethods} loading={paymentMethodsLoading} pagination={false} scroll={{ x: 760 }}
            locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="该账套暂未配置支付方式" /> }} />
        </Card>}
        <Card className="organization-children-card staff-employee-card"
          title={<span>员工名单 <Typography.Text type="secondary">{keyword || statusFilter ? '筛选结果 ' : '共 '}{total} 人</Typography.Text></span>}
          bodyStyle={{ padding: 0 }}>
          <div className="staff-employee-toolbar">
            <Input allowClear value={nameQuery} placeholder="搜索姓名、工号或员工 ID"
              onChange={(event) => setNameQuery(event.target.value)} style={{ width: 280 }} />
            <Select allowClear value={statusFilter || undefined} placeholder="全部状态" options={EMP_STATUS_OPTIONS}
              onChange={(value) => { setStatusFilter(value || ''); setPage(1); }} style={{ width: 150 }} />
            <div className="staff-employee-toolbar-actions">
              <Button icon={<DownloadOutlined />} disabled={!rows.length} onClick={() => downloadExcel('员工信息.xlsx', [
                ['员工ID', '企业名称', '工号', '姓名', '部门', '部门类型', '状态'],
                ...exportRows,
              ])}>导出当前页</Button>
            </div>
          </div>
          <Table className="staff-table" rowKey={(row) => row.id || row.staffId} size="middle" columns={columns}
            dataSource={rows} loading={staffLoading || syncing} scroll={{ x: 1020 }}
            pagination={{
              current: page,
              pageSize,
              total,
              showSizeChanger: true,
              pageSizeOptions: ['10', '20', '50', '100'],
              showTotal: (count) => '共 ' + count + ' 条',
              onChange: (nextPage, nextSize) => {
                setPage(nextSize !== pageSize ? 1 : nextPage);
                setPageSize(nextSize);
              },
            }}
            locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE}
              description={keyword || statusFilter
                ? <div className="staff-empty-description">没有匹配的员工<Button type="link" size="small" onClick={clearStaffFilters}>清除筛选</Button></div>
                : selected ? '当前组织下没有员工' : '请先选择组织查看员工'} /> }} />
        </Card>
      </div>
    </div>
    <Modal visible={paymentMethodModalVisible} title={editingPaymentMethod ? '编辑支付方式' : '添加支付方式'}
      okText="保存" cancelText="取消" confirmLoading={savingPaymentMethod}
      okButtonProps={{ disabled: !paymentMethodSubjectCode || !paymentMethodChannelName.trim() || !paymentMethodAccount.trim() }}
      onCancel={() => !savingPaymentMethod && setPaymentMethodModalVisible(false)} onOk={savePaymentMethod}>
      <div className="staff-payment-method-form">
        <label><Typography.Text>账户类型</Typography.Text>
          <Select value={paymentMethodSubjectCode || undefined} placeholder="请选择账户类型"
            options={PAYMENT_ACCOUNT_TYPES} onChange={setPaymentMethodSubjectCode} />
        </label>
        <label><Typography.Text>银行名称/支付途径</Typography.Text>
          <Input maxLength={128} value={paymentMethodChannelName}
            placeholder={paymentMethodSubjectCode === '100203'
              ? '请输入支付途径，如微信、天猫'
              : '请输入银行名称，如工商银行、兴业银行'}
            onChange={(event) => setPaymentMethodChannelName(event.target.value)} />
        </label>
        <label><Typography.Text>支付账号</Typography.Text>
          <Input maxLength={128} value={paymentMethodAccount} placeholder="请输入支付账号"
            onChange={(event) => setPaymentMethodAccount(event.target.value)} />
        </label>
      </div>
    </Modal>
  </>;
}
