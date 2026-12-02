/** 报销单类型、字段和表单模型。 */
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
