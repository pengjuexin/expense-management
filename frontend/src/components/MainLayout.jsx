/** 应用主布局、侧边导航和本地身份切换。 */
import React, { useEffect, useMemo, useRef, useState } from 'react';
import { connect } from 'dva';
import { Link, withRouter } from 'dva/router';
import { groups } from '../navigation';
import { api } from '../services/api';

const DEV_LOCAL = process.env.NODE_ENV === 'development' && window.location.hostname === 'localhost';
const DEFAULT_DEV_ACTOR = 'demo.applicant';
const INACTIVE_MEMBER_STATUS = ['0', '离职', 'inactive', 'disabled'];
/** 悬停切换延迟与人员列表分批渲染数量：避免光标划过组织树时频繁重绘大量人员行导致卡顿。 */
const ORG_HOVER_DELAY = 80;
const PEOPLE_PAGE_SIZE = 60;

/** 离职或停用的角色成员不进入本地身份切换列表。 */
function isActiveRoleMember(member) {
  const status = member?.status;
  return status === null || status === undefined || status === ''
    || !INACTIVE_MEMBER_STATUS.includes(String(status).trim().toLowerCase());
}

/** 组织架构节点规范化，保留部门/门店层级。 */
function normalizeDeptNode(dept) {
  return {
    id: dept?.id || '',
    name: dept?.name || '',
    children: (dept?.children || []).map(normalizeDeptNode),
  };
}

/** 角色成员关联的员工档案：优先 staffId，其次兼容 userId。 */
function resolveMemberStaff(staffById, member) {
  for (const key of [member?.staffId, member?.userId]) {
    if (key && staffById[key]) return staffById[key];
  }
  return null;
}

/** 按组织架构组装本地可选身份：每个人员合并其全部角色，并按部门/门店归属到组织树节点。 */
function buildIdentityData(roles, staffRows, organization) {
  const root = {
    id: organization?.root?.id || 'organization-root',
    name: organization?.root?.name || '组织架构',
    children: (organization?.accounts || []).map((account) => ({
      id: account.id,
      name: account.name,
      children: (account.departments || []).map(normalizeDeptNode),
    })),
  };
  const orgNameById = {};
  const orgIdsByName = {};
  const parentById = {};
  (function indexOrg(node) {
    orgNameById[node.id] = node.name;
    (orgIdsByName[node.name] = orgIdsByName[node.name] || []).push(node.id);
    (node.children || []).forEach((child) => {
      parentById[child.id] = node.id;
      indexOrg(child);
    });
  })(root);
  const staffById = {};
  (staffRows || []).forEach((staff) => { if (staff?.id) staffById[staff.id] = staff; });

  const peopleByUserId = new Map();
  const actorIdByAlias = {};
  (roles || []).filter((role) => role.enabled !== false).forEach((role) => {
    (role.members || []).filter(isActiveRoleMember).forEach((member) => {
      const staff = resolveMemberStaff(staffById, member);
      // 同一人员拥有多个角色时，不同角色成员记录可能分别用 userId / staffId 标识；
      // 本地身份统一用员工档案 ID 合并全部角色，避免同一员工出现两次、待办按错误 ID 过滤。
      const userId = staff?.id || member.staffId || member.userId;
      if (!userId) return;
      [member.userId, member.staffId, userId].filter(Boolean)
        .forEach((alias) => { actorIdByAlias[alias] = userId; });
      let orgId = staff?.orgId || '';
      if (!orgId && member.department && orgIdsByName[member.department]?.length === 1) {
        orgId = orgIdsByName[member.department][0];
      }
      let person = peopleByUserId.get(userId);
      if (!person) {
        person = {
          userId,
          name: staff?.name || member.name || userId,
          orgId,
          orgName: staff?.orgName || member.department || orgNameById[orgId] || '',
          roles: [],
          aliases: [],
        };
        peopleByUserId.set(userId, person);
      }
      const roleName = role.name || role.code || role.id;
      if (roleName && !person.roles.includes(roleName)) person.roles.push(roleName);
      [member.userId, member.staffId, userId].filter(Boolean).forEach((alias) => {
        if (!person.aliases.includes(alias)) person.aliases.push(alias);
      });
    });
  });

  const directByOrgId = {};
  const knownOrgIds = new Set(Object.keys(orgNameById));
  peopleByUserId.forEach((person) => {
    const orgId = knownOrgIds.has(person.orgId) ? person.orgId : root.id;
    person.orgId = orgId;
    if (!person.orgName) person.orgName = orgNameById[orgId] || '';
    (directByOrgId[orgId] = directByOrgId[orgId] || []).push(person);
  });
  const people = [...peopleByUserId.values()].sort((a, b) => a.name.localeCompare(b.name, 'zh-CN'));
  const subtreeByOrgId = {};
  (function collect(node) {
    const seen = new Set();
    const list = [];
    const pushAll = (items) => (items || []).forEach((person) => {
      if (seen.has(person.userId)) return;
      seen.add(person.userId);
      list.push(person);
    });
    pushAll(directByOrgId[node.id]);
    (node.children || []).forEach((child) => pushAll(collect(child)));
    list.sort((a, b) => a.name.localeCompare(b.name, 'zh-CN'));
    subtreeByOrgId[node.id] = list;
    return list;
  })(root);
  return { root, people, subtreeByOrgId, orgNameById, parentById, actorIdByAlias };
}

const ICONS = [
  <><path d="M4 2h6l2 2v10H4z" /><path d="M6.5 7h3M6.5 9.5h3" /></>,
  <><path d="M3 5l1.4 1.4L7 4M3 11l1.4 1.4L7 10M9 5.5h4M9 11.5h4" /></>,
  <><path d="M3 3h10v10H3zM5.5 6h5M5.5 8.5h5M5.5 11h3" /></>,
  <><path d="M2 13h12M4 13V6l4-3 4 3v7M7 13v-3h2v3" /></>,
  <><path d="M3 5h10M3 8h10M3 11h10" /><circle cx="6" cy="5" r="1.2" /><circle cx="10" cy="8" r="1.2" /><circle cx="6" cy="11" r="1.2" /></>,
];

/** 实现此模块的界面或数据处理逻辑；关键参数：{ children、location、dispatch、todoCount }。 */
function MainLayout({ children, location, dispatch, todoCount }) {
  const [identityData, setIdentityData] = useState(null);
  const [switcherOpen, setSwitcherOpen] = useState(false);
  const [hoveredOrgId, setHoveredOrgId] = useState('');
  const [peopleLimit, setPeopleLimit] = useState(PEOPLE_PAGE_SIZE);
  const [searchKeyword, setSearchKeyword] = useState('');
  const hoverTimerRef = useRef(null);
  useEffect(() => {
    if (!DEV_LOCAL) return undefined;
    let cancelled = false;
    Promise.all([
      api.listRolesWithMembers().catch(() => []),
      api.listStaffOptions().catch(() => []),
      api.listOrganizationTree().catch(() => null),
    ]).then(([roles, staffRows, organization]) => {
      if (cancelled) return;
      const data = buildIdentityData(roles, staffRows, organization);
      setIdentityData(data);
      const storedActor = sessionStorage.getItem('devActor') || DEFAULT_DEV_ACTOR;
      const canonicalActor = storedActor === DEFAULT_DEV_ACTOR ? null : data.actorIdByAlias?.[storedActor];
      if (canonicalActor && canonicalActor !== storedActor) {
        // 旧版按历史 userId 保存的身份迁移为人员统一标识（员工档案 ID），保证多角色全部生效。
        const person = data.people.find((item) => item.userId === canonicalActor);
        sessionStorage.setItem('devActor', canonicalActor);
        if (person) sessionStorage.setItem('devActorName', person.name);
        sessionStorage.setItem('devActorIdentity', 'staff:' + canonicalActor);
        window.location.reload();
        return;
      }
      const validActor = storedActor === DEFAULT_DEV_ACTOR || data.people.some((item) => item.userId === storedActor);
      if (!validActor) {
        sessionStorage.setItem('devActor', DEFAULT_DEV_ACTOR);
        sessionStorage.removeItem('devActorName');
        sessionStorage.removeItem('devActorIdentity');
        window.location.reload();
      }
    }).catch(() => { /* 请求层已提示错误，身份选择器保留默认选项 */ });
    return () => { cancelled = true; };
  }, []);
  useEffect(() => {
    if (location.pathname !== '/') dispatch({ type: 'documents/loadTodos' });
  }, [dispatch, location.pathname]);

  const sourcePath = location.state?.returnPath;
  const activePath = sourcePath === '/' ? sourcePath : location.pathname;
  const activeGroup = groups.find((group) => group.items.some((item) => item.url === activePath));
  const storedActor = sessionStorage.getItem('devActor') || DEFAULT_DEV_ACTOR;
  const selectedPerson = identityData?.people.find((item) => item.userId === storedActor || (item.aliases || []).includes(storedActor)) || null;
  const currentIdentityLabel = storedActor === DEFAULT_DEV_ACTOR
    ? '开发申请人'
    : (selectedPerson
      ? selectedPerson.name + ' · ' + selectedPerson.roles.join('/')
      : (sessionStorage.getItem('devActorName') || storedActor));

  /** 清除待执行的悬停切换定时器。 */
  const clearHoverTimer = () => {
    if (hoverTimerRef.current) {
      clearTimeout(hoverTimerRef.current);
      hoverTimerRef.current = null;
    }
  };
  useEffect(() => () => clearHoverTimer(), []);
  /** 延迟切换当前悬停机构，光标快速划过多个节点时只处理停留的节点。 */
  const scheduleHover = (orgId) => {
    clearHoverTimer();
    hoverTimerRef.current = setTimeout(() => {
      hoverTimerRef.current = null;
      setHoveredOrgId(orgId);
    }, ORG_HOVER_DELAY);
  };
  /** 打开身份面板时保持组织架构默认收起，由鼠标悬停逐级展开。 */
  const openSwitcher = () => {
    setSwitcherOpen(true);
  };
  /** 关闭面板并复位展开状态，下次打开时仍为默认收起。 */
  const closeSwitcher = () => {
    clearHoverTimer();
    setSwitcherOpen(false);
    setHoveredOrgId('');
    setPeopleLimit(PEOPLE_PAGE_SIZE);
    setSearchKeyword('');
  };
  /** 切换本地身份：保存人员 userId 和姓名，刷新页面使各页面按新身份重新加载。 */
  const changeDevActor = (userId) => {
    if (userId === DEFAULT_DEV_ACTOR) {
      sessionStorage.setItem('devActor', DEFAULT_DEV_ACTOR);
      sessionStorage.removeItem('devActorName');
      sessionStorage.removeItem('devActorIdentity');
    } else {
      const person = identityData?.people.find((item) => item.userId === userId);
      if (!person) return;
      sessionStorage.setItem('devActor', person.userId);
      sessionStorage.setItem('devActorName', person.name);
      sessionStorage.setItem('devActorIdentity', 'staff:' + person.userId);
    }
    setSwitcherOpen(false);
    window.location.reload();
  };

  /** 仅展开当前悬停节点及其上级路径，其余分支保持收起。 */
  const expandedOrgIds = useMemo(() => {
    const expanded = new Set();
    if (!identityData || !hoveredOrgId) return expanded;
    let currentId = hoveredOrgId;
    let guard = 0;
    while (currentId && guard < 64) {
      expanded.add(currentId);
      currentId = identityData.parentById?.[currentId];
      guard += 1;
    }
    return expanded;
  }, [identityData, hoveredOrgId]);

  useEffect(() => {
    setPeopleLimit(PEOPLE_PAGE_SIZE);
  }, [hoveredOrgId]);
  /** 模糊搜索人员：按姓名、账号、部门/门店、角色匹配，多个空格分隔的关键词需同时命中。 */
  const searchTerms = useMemo(() => searchKeyword.trim().toLowerCase().split(/\s+/).filter(Boolean), [searchKeyword]);
  const searching = searchTerms.length > 0;
  const searchResults = useMemo(() => {
    if (!identityData || !searching) return [];
    return identityData.people.filter((person) => {
      const haystack = [person.name, person.userId, person.orgName, ...(person.aliases || []), ...person.roles]
        .filter(Boolean).join(' ').toLowerCase();
      return searchTerms.every((term) => haystack.includes(term));
    });
  }, [identityData, searching, searchTerms]);
  useEffect(() => {
    setPeopleLimit(PEOPLE_PAGE_SIZE);
  }, [searchKeyword]);
  const hoveredPeople = identityData && hoveredOrgId ? (identityData.subtreeByOrgId[hoveredOrgId] || []) : [];
  const hoveredName = identityData && hoveredOrgId ? (identityData.orgNameById[hoveredOrgId] || '') : '';
  const shownPeople = searching ? searchResults : hoveredPeople;
  const visiblePeople = shownPeople.slice(0, peopleLimit);
  /** 人员列表滚动到底部附近时分批追加渲染，避免一次性渲染数百行。 */
  const handlePeopleScroll = (event) => {
    const target = event.currentTarget;
    if (peopleLimit >= shownPeople.length) return;
    if (target.scrollTop + target.clientHeight >= target.scrollHeight - 60) {
      setPeopleLimit((current) => Math.min(shownPeople.length, current + PEOPLE_PAGE_SIZE));
    }
  };
  const selectOrg = (orgId) => {
    clearHoverTimer();
    setHoveredOrgId(orgId);
  };
  /** 递归展示组织架构树：节点默认收起，鼠标悬停后展开对应下属机构并展示其下人员及角色。 */
  const renderOrgNode = (node, depth = 0) => {
    const hasChildren = (node.children || []).length > 0;
    const expanded = hasChildren && expandedOrgIds.has(node.id);
    const personCount = identityData?.subtreeByOrgId?.[node.id]?.length || 0;
    return <React.Fragment key={node.id}>
      <button type="button" className={'dev-org-node' + (hoveredOrgId === node.id ? ' active' : '')}
        style={{ paddingLeft: 6 + depth * 13 }} title={node.name} aria-expanded={hasChildren ? expanded : undefined}
        onMouseEnter={() => scheduleHover(node.id)} onFocus={() => selectOrg(node.id)} onClick={() => selectOrg(node.id)}>
        <span className="dev-org-caret">{hasChildren ? (expanded ? '▾' : '▸') : '·'}</span>
        <span className="dev-org-node-name">{node.name}</span>
        {personCount > 0 && <span className="dev-org-node-count">{personCount}</span>}
      </button>
      {expanded && node.children.map((child) => renderOrgNode(child, depth + 1))}
    </React.Fragment>;
  };

  return <div className="app-shell">
    <div className="prototype-top-strip" />
    <header className="prototype-header">
      <Link to="/" className="prototype-brand">
        <span className="prototype-brand-mark">费</span>
        <span><b>费控报销</b><small>EXPENSE CONTROL</small></span>
      </Link>
      {DEV_LOCAL &&
        <div className="dev-actor-switch" onMouseLeave={(event) => {
          if (document.activeElement && event.currentTarget.contains(document.activeElement)) return;
          closeSwitcher();
        }}>
          <span>本地身份</span>
          <button type="button" className="dev-actor-trigger" aria-label="开发环境用户" aria-expanded={switcherOpen}
            onMouseEnter={openSwitcher} onFocus={openSwitcher}
            onClick={() => (switcherOpen ? closeSwitcher() : openSwitcher())}>
            <span className="dev-actor-trigger-name">{currentIdentityLabel}</span>
            <span className="dev-actor-caret">▾</span>
          </button>
          {switcherOpen && <div className="dev-identity-panel" role="dialog" aria-label="本地身份选择">
            {!identityData
              ? <div className="dev-identity-empty" style={{ flex: 1 }}>正在加载组织架构…</div>
              : <>
                <div className="dev-identity-orgs">
                  <button type="button" className={'dev-identity-default' + (storedActor === DEFAULT_DEV_ACTOR ? ' active' : '')}
                    onClick={() => changeDevActor(DEFAULT_DEV_ACTOR)}>
                    <span>开发申请人</span><small>默认</small>
                  </button>
                  <div className="dev-identity-org-tree">{renderOrgNode(identityData.root, 0)}</div>
                </div>
                <div className="dev-identity-people">
                  <div className="dev-identity-search">
                    <input type="text" value={searchKeyword} placeholder="搜索姓名 / 账号 / 部门 / 角色"
                      aria-label="搜索人员" onChange={(event) => setSearchKeyword(event.target.value)} />
                    {searchKeyword && <button type="button" className="dev-identity-search-clear" aria-label="清空搜索"
                      onClick={() => setSearchKeyword('')}>×</button>}
                  </div>
                  <div className="dev-identity-people-head">
                    <b>{searching ? '搜索结果' : (hoveredOrgId ? (hoveredName || '部门/门店') : '人员')}</b>
                    <span>{searching || hoveredOrgId ? shownPeople.length + ' 人' : ''}</span>
                  </div>
                  {searching || hoveredOrgId ? <>
                    <div className="dev-identity-people-list" onScroll={handlePeopleScroll}>
                      {shownPeople.length ? visiblePeople.map((person) => <button type="button" key={person.userId}
                        className={'dev-identity-person' + (person.userId === storedActor ? ' active' : '')}
                        onClick={() => changeDevActor(person.userId)}>
                        <span className="dev-identity-person-main"><b>{person.name}</b><small>{person.orgName}</small></span>
                        <span className="dev-identity-person-roles">{person.roles.map((roleName) => <em key={roleName}>{roleName}</em>)}</span>
                      </button>) : <div className="dev-identity-empty">
                        {searching ? '未找到匹配的人员' : '该组织下暂无已分配角色的人员'}
                      </div>}
                      {visiblePeople.length < shownPeople.length && <div className="dev-identity-more">
                        已显示 {visiblePeople.length} / {shownPeople.length} 人，继续向下滚动加载更多
                      </div>}
                    </div>
                  </> : <div className="dev-identity-empty">鼠标移至左侧部门或门店查看其下人员，或在上方搜索人员</div>}
                </div>
              </>}
          </div>}
        </div>}
    </header>
    <div className="prototype-workspace">
      <aside className="prototype-sidenav" aria-label="业务导航">
        {groups.map((group, index) => <div key={group.key}
          className={'prototype-nav-item' + (activeGroup?.key === group.key ? ' active' : '')}>
          <svg viewBox="0 0 16 16" aria-hidden="true">{ICONS[index]}</svg>
          <span>{group.title}</span>
          {group.key === 'approval' && <i className="nav-count">{todoCount}</i>}
          <div className="prototype-flyout">
            {group.items.map(({ id, url, label }) => <Link key={id} to={url}
              className={'prototype-flyout-item' + (url === activePath ? ' active' : '')}
              onClick={(event) => event.currentTarget.blur()}
              >{label}</Link>)}
          </div>
        </div>)}
      </aside>
      <main className="app-content">{children}</main>
    </div>
  </div>;
}

export default connect(({ documents }) => ({ todoCount: documents.todos.length }))(withRouter(MainLayout));
