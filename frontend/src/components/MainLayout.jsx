/** 应用主布局和侧边导航。 */
import React, { useEffect, useState } from 'react';
import { connect } from 'dva';
import { Link, withRouter } from 'dva/router';
import { groups } from '../navigation';
import { api } from '../services/api';

const DEV_LOCAL = process.env.NODE_ENV === 'development' && window.location.hostname === 'localhost';
const DEFAULT_DEV_ACTOR = 'demo.applicant';
const INACTIVE_MEMBER_STATUS = ['0', '离职', 'inactive', 'disabled'];

/** 离职或停用的角色成员不进入本地身份切换列表。 */
function isActiveRoleMember(member) {
  const status = member?.status;
  return status === null || status === undefined || status === '' || !INACTIVE_MEMBER_STATUS.includes(String(status).toLowerCase());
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
  const [devIdentities, setDevIdentities] = useState([]);
  useEffect(() => {
    if (!DEV_LOCAL) return undefined;
    let cancelled = false;
    api.listRolesWithMembers().then((roles) => {
      if (cancelled) return;
      const options = [];
      (roles || []).filter((role) => role.enabled !== false).forEach((role) => {
        (role.members || []).filter(isActiveRoleMember).forEach((member) => {
          const userId = member.userId || member.memberId;
          if (!userId) return;
          options.push({ key: role.id + ':' + userId, userId, name: member.name || userId, roleName: role.name || role.code || '' });
        });
      });
      setDevIdentities(options);
      const storedActor = sessionStorage.getItem('devActor') || DEFAULT_DEV_ACTOR;
      const validActor = storedActor === DEFAULT_DEV_ACTOR || options.some((item) => item.userId === storedActor);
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
  const storedIdentity = sessionStorage.getItem('devActorIdentity') || '';
  const storedActor = sessionStorage.getItem('devActor') || DEFAULT_DEV_ACTOR;
  const selectedIdentity = devIdentities.some((item) => item.key === storedIdentity)
    ? storedIdentity
    : (devIdentities.find((item) => item.userId === storedActor)?.key || DEFAULT_DEV_ACTOR);
  /** 切换本地身份：保存成员 userId 和姓名，刷新页面使各页面按新身份重新加载。 */
  const changeDevActor = (event) => {
    const value = event.target.value;
    if (value === DEFAULT_DEV_ACTOR) {
      sessionStorage.setItem('devActor', DEFAULT_DEV_ACTOR);
      sessionStorage.removeItem('devActorName');
      sessionStorage.removeItem('devActorIdentity');
    } else {
      const identity = devIdentities.find((item) => item.key === value);
      if (!identity) return;
      sessionStorage.setItem('devActor', identity.userId);
      sessionStorage.setItem('devActorName', identity.name);
      sessionStorage.setItem('devActorIdentity', identity.key);
    }
    window.location.reload();
  };
  return <div className="app-shell">
    <div className="prototype-top-strip" />
    <header className="prototype-header">
      <Link to="/" className="prototype-brand">
        <span className="prototype-brand-mark">费</span>
        <span><b>费控报销</b><small>EXPENSE CONTROL</small></span>
      </Link>
      {DEV_LOCAL &&
        <div className="dev-actor-switch">
          <span>本地身份</span>
          <select aria-label="开发环境用户" value={selectedIdentity} onChange={changeDevActor}>
            <option value={DEFAULT_DEV_ACTOR}>开发申请人</option>
            {devIdentities.map((identity) => <option key={identity.key} value={identity.key}>{identity.name}-{identity.roleName}</option>)}
          </select>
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
              >{label}</Link>)}
          </div>
        </div>)}
      </aside>
      <main className="app-content">{children}</main>
    </div>
  </div>;
}

export default connect(({ documents }) => ({ todoCount: documents.todos.length }))(withRouter(MainLayout));
