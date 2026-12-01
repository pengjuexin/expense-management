/** 项目源码模块：实现文件名所示的页面、组件或基础功能。 */
import React from 'react';
import { ConfigProvider, Result } from 'antd';
import zhCN from 'antd/es/locale/zh_CN';
import { Link, Redirect, Route, Router, Switch } from 'dva/router';
import Documents from './pages/Documents';
import Approvals from './pages/Approvals';
import ProjectLedger from './pages/ProjectLedger';
import Leases from './pages/Leases';
import Operations, { modules } from './pages/Operations';
import Vouchers from './pages/Vouchers';
import Rules from './pages/Rules';
import Staff from './pages/Staff';
import Roles from './pages/Roles';
import Accounts from './pages/Accounts';
import Suppliers from './pages/Suppliers';
import ProjectManagement from './pages/ProjectManagement';
import Home from './pages/Home';
import MainLayout from './components/MainLayout';
import { groups } from './navigation';

const titles = Object.fromEntries(groups.flatMap((group) => group.items));
export default function RouterConfig({ history }) {
  return <ConfigProvider locale={zhCN}><Router history={history}>
    <MainLayout>
      <Switch>
        <Route exact path="/" component={Home} />
        <Route exact path="/documents" render={() => <Documents key="documents" />} />
        <Route exact path="/preapprovals" render={() => <Documents key="preapprovals" preapprovalOnly />} />
        <Route exact path="/approvals/cc" render={() => <Redirect to="/approvals" />} />
        <Route path="/approvals" component={Approvals} />
        <Route exact path="/projects" component={ProjectLedger} />
        <Route exact path="/leases" component={Leases} />
        <Route exact path="/settings/rules" component={Rules} />
        <Route exact path="/settings/staff" component={Staff} />
        <Route exact path="/settings/roles" component={Roles} />
        <Route exact path="/settings/accounts" component={Accounts} />
        <Route exact path="/settings/suppliers" component={Suppliers} />
        <Route exact path="/settings/projects" component={ProjectManagement} />
        <Route exact path="/finance/vouchers" component={Vouchers} />
        {Object.entries(modules).filter(([path]) => path !== '/leases' && path !== '/finance/vouchers').map(([path,config]) =>
          <Route key={path} exact path={path} render={() => <Operations key={path} config={config} title={titles[path]} />} />)}
        <Route render={() => <Result status="404" title="页面不存在" extra={<Link to="/">返回首页</Link>} />} />
      </Switch>
    </MainLayout>
  </Router></ConfigProvider>;
}
