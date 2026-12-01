/** 项目源码模块：实现文件名所示的页面、组件或基础功能。 */
import dva, { createBrowserHistory } from 'dva';
import 'antd/dist/antd.css';
import './styles.less';
import { reportRequestError } from './services/api';
import documents from './models/documents';
import RouterConfig from './router';

// Ant Design tables can trigger this harmless browser layout-cycle warning while
// resizing. Filter only this known warning so the dev overlay does not obscure
// otherwise usable pages.
window.addEventListener('error', (event) => {
  if (event.message !== 'ResizeObserver loop completed with undelivered notifications.') return;
  event.preventDefault();
  event.stopImmediatePropagation();
}, true);

const app = dva({ history: createBrowserHistory(), onError(error) { reportRequestError(error); } });
app.model(documents);
app.router(RouterConfig);
app.start('#root');
