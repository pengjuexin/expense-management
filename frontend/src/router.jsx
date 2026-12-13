/** 前端 URL 路径与页面组件的路由映射。 */
import React from 'react';
import { ConfigProvider, Result } from 'antd';
import zhCN from 'antd/es/locale/zh_CN';
import { Link, Redirect, Route, Router, Switch } from 'dva/router';
import Documents from './pages/Documents';
import Approvals from './pages/Approvals';
import ProjectLedger from './pages/ProjectLedger';
import Leases from './pages/Leases';
import Vouchers from './pages/Vouchers';
import Rules from './pages/Rules';
import Staff from './pages/Staff';
import Roles from './pages/Roles';
import Suppliers from './pages/Suppliers';
import ProjectManagement from './pages/ProjectManagement';
import Home from './pages/Home';
import MainLayout from './components/MainLayout';
import { pageRoutes } from './pageRoutes';

const PAGE_COMPONENTS = {
  home: Home,
  documents: (props) => <Documents {...props} key="documents" />,
  preapprovals: (props) => <Documents {...props} key="preapprovals" preapprovalOnly />,
  approvalsTodo: Approvals,
  approvalsDone: Approvals,
  approvalsHistory: Approvals,
  vouchers: Vouchers,
  projects: ProjectLedger,
  leases: Leases,
  staff: Staff,
  suppliers: Suppliers,
  projectManagement: ProjectManagement,
  roles: Roles,
  rules: Rules,
};

export default function RouterConfig({ history }) {
  return <ConfigProvider locale={zhCN}><Router history={history}>
    <MainLayout>
      <Switch>
        <Route exact path="/approvals/cc" render={() => <Redirect to="/approvals" />} />
        {pageRoutes.map(({ id, url, exact }) => {
          const Page = PAGE_COMPONENTS[id];
          return <Route key={id} exact={exact} path={url} render={(routeProps) => <Page {...routeProps} />} />;
        })}
        <Route render={() => <Result status="404" title="页面不存在" extra={<Link to="/">返回首页</Link>} />} />
      </Switch>
    </MainLayout>
  </Router></ConfigProvider>;
}
