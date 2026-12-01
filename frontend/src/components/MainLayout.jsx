/** 项目源码模块：实现文件名所示的页面、组件或基础功能。 */
import React, { useEffect } from 'react';
import { connect } from 'dva';
import { Link, withRouter } from 'dva/router';
import { groups } from '../navigation';

const ICONS = [
  <><path d="M4 2h6l2 2v10H4z" /><path d="M6.5 7h3M6.5 9.5h3" /></>,
  <><path d="M3 5l1.4 1.4L7 4M3 11l1.4 1.4L7 10M9 5.5h4M9 11.5h4" /></>,
  <><path d="M3 3h10v10H3zM5.5 6h5M5.5 8.5h5M5.5 11h3" /></>,
  <><path d="M2 13h12M4 13V6l4-3 4 3v7M7 13v-3h2v3" /></>,
  <><path d="M3 5h10M3 8h10M3 11h10" /><circle cx="6" cy="5" r="1.2" /><circle cx="10" cy="8" r="1.2" /><circle cx="6" cy="11" r="1.2" /></>,
];

/** 实现此模块的界面或数据处理逻辑；关键参数：{ children、location、dispatch、todoCount }。 */
function MainLayout({ children, location, dispatch, todoCount }) {
  useEffect(() => {
    if (location.pathname !== '/') dispatch({ type: 'documents/loadTodos' });
  }, [dispatch, location.pathname]);
  const sourcePath = location.state?.returnPath;
  const activePath = sourcePath === '/' ? sourcePath : location.pathname;
  const activeGroup = groups.find((group) => group.items.some(([path]) => path === activePath));
  return <div className="app-shell">
    <div className="prototype-top-strip" />
    <header className="prototype-header">
      <Link to="/" className="prototype-brand">
        <span className="prototype-brand-mark">费</span>
        <span><b>费控报销</b><small>EXPENSE CONTROL</small></span>
      </Link>
      {process.env.NODE_ENV === 'development' && window.location.hostname === 'localhost' &&
        <div className="dev-actor-switch">
          <span>本地身份</span>
          <select aria-label="开发环境用户" value={sessionStorage.getItem('devActor') || 'demo.applicant'} onChange={(event) => {
            sessionStorage.setItem('devActor', event.target.value);
            window.location.reload();
          }}>
            <option value="demo.applicant">开发申请人</option>
            <option value="demo.approver">开发审批人</option>
            <option value="demo.finance">开发财务</option>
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
            {group.items.map(([path, label]) => <Link key={path} to={path}
              className={'prototype-flyout-item' + (path === activePath ? ' active' : '')}
              >{label}</Link>)}
          </div>
        </div>)}
      </aside>
      <main className="app-content">{children}</main>
    </div>
  </div>;
}

export default connect(({ documents }) => ({ todoCount: documents.todos.length }))(withRouter(MainLayout));
