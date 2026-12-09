/** 报销单类型、字段和表单模型。 */
import { api, reportRequestError } from '../services/api';

export default {
  namespace: 'documents',
  state: { list: [], todos: [], loading: false, pageNum: 1, pageSize: 10, total: 0, todoPageNum: 1, todoPageSize: 10, todoTotal: 0 },
  effects: {
    *loadDocuments({ payload }, { call, put }) {
      yield put({ type: 'setLoading', payload: true });
      try {
        const page = yield call(api.listDocuments, payload || {});
        yield put({ type: 'setDocuments', payload: page || {} });
      } catch (error) {
        reportRequestError(error);
      } finally {
        yield put({ type: 'setLoading', payload: false });
      }
    },
    *loadTodos({ payload }, { call, put }) {
      try {
        const todos = yield call(api.listApprovalRecords, 'todo', payload || { pageNum: 1, pageSize: 10 });
        yield put({ type: 'setTodos', payload: todos || {} });
      } catch (error) {
        reportRequestError(error);
      }
    },
  },
  reducers: {
    setDocuments(state, { payload }) {
      if (Array.isArray(payload)) return { ...state, list: payload, total: payload.length, pageNum: 1 };
      return { ...state, list: payload.records || [], total: payload.total || 0, pageNum: payload.pageNum || 1, pageSize: payload.pageSize || 10 };
    },
    setTodos(state, { payload }) {
      if (Array.isArray(payload)) return { ...state, todos: payload, todoTotal: payload.length, todoPageNum: 1 };
      return { ...state, todos: payload.records || [], todoTotal: payload.total || 0, todoPageNum: payload.pageNum || 1, todoPageSize: payload.pageSize || 10 };
    },
    setLoading(state, { payload }) { return { ...state, loading: payload }; },
  },
};
