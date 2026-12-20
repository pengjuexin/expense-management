/** 账套管理页面。 */
import React, { useEffect, useMemo, useState } from 'react';
import { Button, Card, Input, Table, Tag, Typography, message } from 'antd';
import { ApartmentOutlined, SyncOutlined } from '@ant-design/icons';
import { api, reportRequestError } from '../services/api';
import OrganizationTreeNodes, { buildOrganizationTree, expandedKeysOf, organizationPath } from '../components/OrganizationTreeNodes';

/** 实现此模块的界面或数据处理逻辑；关键参数：node、keyword。 */
function containsMatch(node, keyword) {
  if (!keyword) return true;
  return [node.name, node.code].some((value) => String(value || '').toLowerCase().includes(keyword))
    || node.children.some((child) => containsMatch(child, keyword));
}

export default function Accounts() {
  const [accounts, setAccounts] = useState([]);
  const [organizationRoot, setOrganizationRoot] = useState(null);
  const [selectedKey, setSelectedKey] = useState('');
  const [expanded, setExpanded] = useState(new Set());
  const [query, setQuery] = useState('');
  const [loading, setLoading] = useState(true);
  const [syncing, setSyncing] = useState(false);

  /** 读取或请求数据；无输入参数。 */
  const load = async () => {
    setLoading(true);
    try {
      const organization = await api.listOrganizationTree() || {};
      const items = organization.accounts || [];
      setOrganizationRoot(organization.root || null);
      setAccounts(items);
      setExpanded(expandedKeysOf(organization.root, items));
    } catch (failure) {
      reportRequestError(failure, '组织架构加载失败');
    } finally {
      setLoading(false);
    }
  };
  useEffect(() => { load(); }, []);

  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const sync = async () => {
    setSyncing(true);
    try {
      const result = await api.syncOrganizationTree();
      const items = result?.accounts || [];
      setOrganizationRoot(result?.root || null);
      setAccounts(items);
      setExpanded(expandedKeysOf(result?.root, items));
      message.success('已同步本地测试组织数据：' + (result?.accountCount || 0) + ' 个账套、' + (result?.departmentCount || 0) + ' 个部门');
    } catch (failure) {
      reportRequestError(failure, '组织架构同步失败');
    } finally {
      setSyncing(false);
    }
  };

  const { roots, byKey } = useMemo(() => buildOrganizationTree(accounts, organizationRoot), [accounts, organizationRoot]);
  useEffect(() => {
    if (!roots.length) {
      if (selectedKey) setSelectedKey('');
      return;
    }
    if (!selectedKey || !byKey.has(selectedKey)) {
      const firstAccount = roots[0].kind === 'root' ? roots[0].children[0] : roots[0];
      setSelectedKey((firstAccount?.children[0] || firstAccount || roots[0]).key);
    }
  }, [roots, byKey, selectedKey]);

  const selected = byKey.get(selectedKey);
  const selectedParent = selected?.parentKey ? byKey.get(selected.parentKey) : null;
  const selectedPath = useMemo(() => organizationPath(selected, byKey), [selected, byKey]);

  const totalOrganizationCount = useMemo(() => {
    let count = 0;
    /** 实现此模块的界面或数据处理逻辑；关键参数：node。 */
    const countNodes = (node) => { if (node.kind === 'department') count += 1; node.children.forEach(countNodes); };
    roots.forEach(countNodes);
    return count;
  }, [roots]);

  /** 实现此模块的界面或数据处理逻辑；关键参数：node。 */
  const pickNode = (node) => {
    setSelectedKey(node.key);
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

  const tableColumns = [
    { title: '组织编码', dataIndex: 'code', width: 140, render: (value) => value || '—' },
    { title: '组织名称', dataIndex: 'name', width: 220, render: (value, row) => <span><Button type="link" className="organization-name-link" onClick={() => pickNode(row)}>{value}</Button>{row.note && <Tag className="organization-note-tag">{row.note}</Tag>}</span> },
    { title: '所属账套', dataIndex: 'accountName', width: 160, render: (value) => value || '—' },
    { title: '费用分类', dataIndex: 'category', width: 131, render: (value) => value || '—' },
    { title: '下级', key: 'children', width: 90, render: (_, row) => row.children.length ? row.children.length + ' 个' : '—' },
  ];

  return <>
    <div className="page-heading config-page-heading organization-page-heading">
      <div>
        <Typography.Title level={3}>组织管理</Typography.Title>
      </div>
      <Button type="primary" icon={<SyncOutlined />} loading={syncing} onClick={sync}>同步</Button>
    </div>
    <div className="organization-management-layout">
      <Card className="organization-tree-card" bodyStyle={{ padding: 0 }}>
        <div className="organization-tree-card-head">
          <span><ApartmentOutlined /> 组织架构</span>
          <Typography.Text type="secondary">{accounts.length} 个账套 · {totalOrganizationCount} 个节点</Typography.Text>
        </div>
        <Input className="organization-tree-search" placeholder="搜索账套 / 部门 / 门店" allowClear value={query} onChange={(event) => setQuery(event.target.value)} />
        <div className="organization-tree-body">
          {loading ? <div className="organization-tree-state">加载中…</div> : roots.length ? <OrganizationTreeNodes nodes={roots} matches={(node) => containsMatch(node, query.trim().toLowerCase())}
              searching={!!query.trim()} expanded={expanded} selectedKey={selectedKey} onSelect={pickNode} onToggle={toggleExpanded} /> : <div className="organization-tree-state">暂无组织数据</div>}
        </div>
      </Card>

      <div className="organization-detail-column">
        {selected ? <>
          <Card className="organization-info-card" bodyStyle={{ padding: 0 }}>
            <div className="organization-info-heading">
              <div className="organization-info-heading-main">
                <Typography.Text strong>{selected.name}</Typography.Text>
                <Typography.Text type="secondary">{selectedPath.map((node) => node.name).join(' / ')}</Typography.Text>
              </div>
            </div>
            <div className="organization-info-grid">
              <div><label>组织名称</label><strong>{selected.name}</strong></div>
              <div><label>组织编码</label><strong>{selected.code || '—'}</strong></div>
              <div><label>所属账套</label><strong>{selected.kind === 'account' ? selected.name : selected.accountName || '—'}</strong></div>
              <div><label>费用分类</label><strong>{selected.kind === 'account' ? '—' : selected.category || '—'}</strong></div>
              <div><label>上级组织</label><strong>{selectedParent?.name || '—'}</strong></div>
              <div><label>下级组织</label><strong>{selected.children.length} 个</strong></div>
            </div>
          </Card>
          <Card className="organization-children-card" title={<span>下级组织 <Typography.Text type="secondary">共 {selected.children.length} 个</Typography.Text></span>} bodyStyle={{ padding: 0 }}>
            <Table rowKey="key" size="middle" columns={tableColumns} dataSource={selected.children} pagination={false} loading={loading}
              childrenColumnName="__organizationChildren" scroll={{ x: 600 }} locale={{ emptyText: '该组织暂无下级' }} />
          </Card>
        </> : <Card className="organization-empty-card"><div>{loading ? '加载中…' : '请选择组织节点查看详情'}</div></Card>}
      </div>
    </div>
  </>;
}
