/** 项目源码模块：实现文件名所示的页面、组件或基础功能。 */
import { api, reportRequestError } from '../services/api';

export default {
  namespace: 'documents',
  state: { list: [], todos: [], loading: false },
  effects: {
    *loadDocuments({ payload }, { call, put }) {
      yield put({ type: 'setLoading', payload: true });
      try {
        const list = yield call(api.listDocuments, payload || {});
        yield put({ type: 'setDocuments', payload: list || [] });
      } catch (error) {
        reportRequestError(error);
      } finally {
        yield put({ type: 'setLoading', payload: false });
      }
    },
    *loadTodos(_, { call, put }) {
      try {
        const todos = yield call(api.listTodos);
        yield put({ type: 'setTodos', payload: todos || [] });
      } catch (error) {
        reportRequestError(error);
      }
    },
  },
  reducers: {
    setDocuments(state, { payload }) { return { ...state, list: payload }; },
    setTodos(state, { payload }) { return { ...state, todos: payload }; },
    setLoading(state, { payload }) { return { ...state, loading: payload }; },
  },
};
