import React from 'react';
import { DownOutlined, RightOutlined } from '@ant-design/icons';

export function buildOrganizationTree(accounts, root) {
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
  const index = (nodes) => nodes.forEach((node) => { byKey.set(node.key, node); index(node.children); });
  index(roots);
  return { roots, departments, byKey };
}

/** 默认展开根节点和全部账套。 */
export function expandedKeysOf(root, accounts) {
  const keys = (accounts || []).map((item) => 'account:' + item.id);
  if (root) keys.unshift('root:' + root.id);
  return new Set(keys);
}

export function organizationPath(node, byKey) {
  const path = [];
  for (let current = node; current; current = byKey.get(current.parentKey)) {
    path.unshift(current);
  }
  return path;
}

export default function OrganizationTreeNodes({ nodes, depth = 0, matches, searching, expanded, selectedKey, onSelect, onToggle }) {
  return nodes.filter(matches).map((node) => {
    const hasChildren = node.children.length > 0;
    const isOpen = searching || expanded.has(node.key);
    return <React.Fragment key={node.key}>
      <div className={'organization-tree-node' + (selectedKey === node.key ? ' is-selected' : '')}
        style={{ paddingLeft: 10 + depth * 17 }} onClick={() => onSelect(node)}>
        <button type="button" className="organization-tree-caret" aria-label={isOpen ? '收起' : '展开'}
          onClick={(event) => { event.stopPropagation(); if (hasChildren) onToggle(node); }}>
          {hasChildren ? (isOpen ? <DownOutlined /> : <RightOutlined />) : null}
        </button>
        <span className="organization-node-name">{node.name}</span>
        {node.kind === 'account' && <span className="organization-node-code">{node.code}</span>}
      </div>
      {hasChildren && isOpen && <div><OrganizationTreeNodes nodes={node.children} depth={depth + 1}
        matches={matches} searching={searching} expanded={expanded} selectedKey={selectedKey}
        onSelect={onSelect} onToggle={onToggle} /></div>}
    </React.Fragment>;
  });
}
