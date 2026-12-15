/** 部门及人员管理页面。 */
import React, { useEffect, useMemo, useState } from 'react';
import { Button, Card, Empty, Input, Table, Typography, message } from 'antd';
import { ApartmentOutlined, DownOutlined, DownloadOutlined, RightOutlined, SyncOutlined } from '@ant-design/icons';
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
const DEFAULT_PAGE_SIZE = 10;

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
  const [nameQuery, setNameQuery] = useState('');
  const [keyword, setKeyword] = useState('');
  const [refreshToken, setRefreshToken] = useState(0);
  const [orgLoading, setOrgLoading] = useState(true);
  const [staffLoading, setStaffLoading] = useState(false);
  const [syncing, setSyncing] = useState(false);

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
    if (scopeIds.length) params.departmentIds = scopeIds.join(',');
    return params;
  }, [page, pageSize, keyword, scopeIds]);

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

  /** 转换或呈现数据；关键参数：nodes、depth。 */
  const renderTreeNodes = (nodes, depth = 0) => nodes.map((node) => {
    const hasChildren = node.children.length > 0;
    const isOpen = expanded.has(node.key);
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
    { title: '状态', dataIndex: 'empSts', width: 100, render: (value) => statusLabelOf(value) }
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
    departmentNameOf(row, departmentsById), statusLabelOf(row.empSts),
  ]);

  return <>
    <div className="page-heading config-page-heading">
      <Typography.Title level={3}>部门与人员管理</Typography.Title>
      <div className="staff-page-actions">
        <Button icon={<DownloadOutlined />} onClick={() => downloadExcel('员工信息.xlsx', [
          ['员工ID', '企业名称', '工号', '姓名', '部门', '状态'],
          ...exportRows,
        ])}>导出</Button>
        <Button type="primary" icon={<SyncOutlined />} loading={syncing} onClick={sync}>同步</Button>
      </div>
    </div>
    <div className="organization-management-layout staff-organization-layout">
      <Card className="organization-tree-card staff-organization-tree-card" bodyStyle={{ padding: 0 }}>
        <div className="organization-tree-card-head">
          <span><ApartmentOutlined /> 组织架构</span>
          <Typography.Text type="secondary">{accounts.length} 个账套 · {departments.length} 个部门</Typography.Text>
        </div>
        <Input className="organization-tree-search" placeholder="搜索员工姓名" allowClear value={nameQuery}
          onChange={(event) => setNameQuery(event.target.value)} />
        <div className="organization-tree-body">
          {orgLoading ? <div className="organization-tree-state">加载中…</div>
            : roots.length ? renderTreeNodes(roots)
              : <div className="organization-tree-state">暂无组织数据</div>}
        </div>
      </Card>

      <div className="organization-detail-column staff-employee-column">
        <Card className="organization-children-card staff-employee-card"
          title={<span>{selected ? selected.name + '员工' : '员工列表'} <Typography.Text type="secondary">共 {total} 人</Typography.Text></span>}
          bodyStyle={{ padding: 0 }}>
          {selected && <div className="staff-selected-path">{selectedPath.map((node) => node.name).join(' / ')}</div>}
          <Table className="staff-table" rowKey={(row) => row.id || row.staffId} size="middle" columns={columns}
            dataSource={rows} loading={staffLoading || syncing} scroll={{ x: 920 }}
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
              description={keyword ? '没有匹配的员工' : '当前组织下没有员工'} /> }} />
        </Card>
      </div>
    </div>
  </>;
}
