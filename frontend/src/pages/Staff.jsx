/** 部门及人员管理页面。 */
import React, { useEffect, useMemo, useState } from 'react';
import { Button, Card, Empty, Input, Table, Typography, message } from 'antd';
import { ApartmentOutlined, DownOutlined, DownloadOutlined, RightOutlined, SyncOutlined } from '@ant-design/icons';
import { api, reportRequestError } from '../services/api';
import { downloadExcel } from '../services/spreadsheets';

/** 实现此模块的界面或数据处理逻辑；关键参数：accounts。 */
function buildOrganizationTree(accounts) {
  const departments = [];
  const roots = (accounts || []).map((account) => ({
    ...account,
    key: 'account:' + account.id,
    kind: 'account',
    parentKey: null,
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

  const byKey = new Map();
  /** 实现此模块的界面或数据处理逻辑；关键参数：nodes。 */
  const index = (nodes) => nodes.forEach((node) => { byKey.set(node.key, node); index(node.children); });
  index(roots);
  return { roots, departments, byKey };
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row、departmentsById。 */
function departmentNameOf(row, departmentsById) {
  return row.department || row.departmentName || departmentsById.get(String(row.departmentId))?.name || '';
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function rowNameOf(row) {
  return row.name || row.staffName || '';
}

function staffIdOf(row) {
  return row.staffId || row.id || '';
}

/** 状态展示：1 在职、0 离职，兼容历史中文值。 */
function statusLabelOf(row) {
  const status = String(row.status ?? '');
  return status === '0' || status === '离职' ? '离职' : '在职';
}

export default function Staff() {
  const [rows, setRows] = useState([]);
  const [accounts, setAccounts] = useState([]);
  const [selectedKey, setSelectedKey] = useState('');
  const [expanded, setExpanded] = useState(new Set());
  const [nameQuery, setNameQuery] = useState('');
  const [page, setPage] = useState({ pageNum: 1, pageSize: 10, total: 0 });
  const [loading, setLoading] = useState(true);
  const [syncing, setSyncing] = useState(false);
  const [exporting, setExporting] = useState(false);

  useEffect(() => {
    api.listOrganizationTree().then((organization) => {
      setAccounts(organization || []);
      setExpanded(new Set((organization || []).map((item) => 'account:' + item.id)));
    }).catch((failure) => reportRequestError(failure, '组织架构加载失败'));
  }, []);

  const { roots, departments, byKey } = useMemo(() => buildOrganizationTree(accounts), [accounts]);
  const departmentsById = useMemo(() => new Map(departments.map((item) => [String(item.id), item])), [departments]);

  useEffect(() => {
    if (!roots.length) {
      if (selectedKey) setSelectedKey('');
      return;
    }
    if (!selectedKey || !byKey.has(selectedKey)) {
      setSelectedKey((roots[0].children[0] || roots[0]).key);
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

  const selectedDepartmentIds = useMemo(() => {
    if (selected?.kind !== 'department') return new Set();
    /** 实现此模块的界面或数据处理逻辑；关键参数：parentId。 */
    const descendants = (parentId) => departments
      .filter((item) => String(item.parentId || '') === String(parentId))
      .flatMap((item) => [String(item.id), ...descendants(item.id)]);
    return new Set([String(selected.id), ...descendants(selected.id)]);
  }, [departments, selected]);

  const scopedDepartments = useMemo(() => {
    if (selected?.kind === 'account') return departments.filter((item) => item.accountCode === selected.accountCode);
    if (selected?.kind === 'department') return departments.filter((item) => selectedDepartmentIds.has(String(item.id)));
    return [];
  }, [departments, selected, selectedDepartmentIds]);

  const staffFilters = () => ({
    keyword: nameQuery,
    accountSetCode: selected?.kind === 'account' ? selected.accountCode : '',
    departmentIds: scopedDepartments.map((item) => item.id).join(','),
    departmentNames: scopedDepartments.map((item) => item.name).join(','),
  });

  const loadStaff = async (pageNum = page.pageNum, pageSize = page.pageSize) => {
    setLoading(true);
    try {
      const result = await api.listStaff({ pageNum, pageSize, ...staffFilters() });
      setRows(result?.records || []);
      setPage({ pageNum: result?.pageNum || pageNum, pageSize: result?.pageSize || pageSize, total: result?.total || 0 });
    } catch (failure) {
      setRows([]);
      reportRequestError(failure, '部门与人员数据加载失败');
    } finally { setLoading(false); }
  };

  useEffect(() => { loadStaff(1, page.pageSize); }, [nameQuery, selectedKey, scopedDepartments]);
  /** 实现此模块的界面或数据处理逻辑；关键参数：node。 */
  const pickNode = (node) => {
    setSelectedKey(node.key);
    setPage((current) => ({ ...current, pageNum: 1 }));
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
    { title: '序号', key: 'index', width: 72, render: (_, __, index) => index + 1 },
    { title: '工号', key: 'staffId', width: 132, render: (_, row) => staffIdOf(row) || '—' },
    { title: '姓名', dataIndex: 'name', width: 130, render: (_, row) => rowNameOf(row) || '—' },
    { title: '部门', dataIndex: 'department', width: 180, render: (_, row) => departmentNameOf(row, departmentsById) || '—' },
    { title: '岗位', dataIndex: 'position', width: 140, render: (value, row) => value || row.positionName || '—' },
    { title: '手机号码', dataIndex: 'mobile', width: 140, render: (value, row) => value || row.phone || '—' },
    { title: '卡号', dataIndex: 'cardNo', width: 140, render: (value) => value || '—' },
    { title: '状态', dataIndex: 'status', width: 70, render: (value) => statusLabelOf(value) || '—' }
  ];

  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const sync = async () => {
    setSyncing(true);
    try {
      const result = await api.syncStaff();
      await loadStaff(1, page.pageSize);
      message.success('已同步本地测试人员数据，共 ' + (result?.staffCount || 0) + ' 人');
    } catch (failure) {
      reportRequestError(failure, '人员数据同步失败');
    } finally {
      setSyncing(false);
    }
  };

  const exportStaff = async () => {
    setExporting(true);
    try {
      const first = await api.listStaff({ pageNum: 1, pageSize: 100, ...staffFilters() });
      const allRows = [...(first?.records || [])];
      const pageCount = Math.ceil((first?.total || 0) / 100);
      if (pageCount > 1) {
        const pages = await Promise.all(Array.from({ length: pageCount - 1 }, (_, index) =>
          api.listStaff({ pageNum: index + 2, pageSize: 100, ...staffFilters() })));
        pages.forEach((result) => allRows.push(...(result?.records || [])));
      }
      downloadExcel('员工信息.xlsx', [
        ['工号', '姓名', '部门', '岗位', '手机号', '卡号', '状态'],
        ...allRows.map((row) => [
          staffIdOf(row), rowNameOf(row), departmentNameOf(row, departmentsById), row.position || row.positionName || '',
          row.mobile || row.phone || '', row.cardNo || '', statusLabelOf(row),
        ]),
      ]);
    } catch (failure) {
      reportRequestError(failure, '员工信息导出失败');
    } finally {
      setExporting(false);
    }
  };

  return <>
    <div className="page-heading config-page-heading">
      <Typography.Title level={3}>部门与人员管理</Typography.Title>
      <div className="staff-page-actions">
        <Button icon={<DownloadOutlined />} loading={exporting} onClick={exportStaff}>导出</Button>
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
          onChange={(event) => { setNameQuery(event.target.value); setPage((current) => ({ ...current, pageNum: 1 })); }} />
        <div className="organization-tree-body">
          {loading ? <div className="organization-tree-state">加载中…</div>
            : roots.length ? renderTreeNodes(roots)
              : <div className="organization-tree-state">暂无组织数据</div>}
        </div>
      </Card>

      <div className="organization-detail-column staff-employee-column">
        <Card className="organization-children-card staff-employee-card"
          title={<span>{selected ? selected.name + '员工' : '员工列表'} <Typography.Text type="secondary">共 {page.total} 人</Typography.Text></span>}
          bodyStyle={{ padding: 0 }}>
          {selected && <div className="staff-selected-path">{selectedPath.map((node) => node.name).join(' / ')}</div>}
          <Table className="staff-table" rowKey={(row) => row.id || row.staffId} size="middle" columns={columns}
            dataSource={rows} loading={loading || syncing} scroll={{ x: 892 }}
            pagination={{ current: page.pageNum, pageSize: page.pageSize, total: page.total, showTotal: (total) => '共 ' + total + ' 条', onChange: (pageNum, pageSize) => loadStaff(pageNum, pageSize) }}
            locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE}
              description={nameQuery ? '没有匹配的员工' : '当前组织下没有员工'} /> }} />
        </Card>
      </div>
    </div>
  </>;
}
