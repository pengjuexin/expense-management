/** 项目源码模块：实现文件名所示的页面、组件或基础功能。 */
import React, { useEffect, useRef, useState } from 'react';
import { connect } from 'dva';
import { Empty, message, Modal, Table } from 'antd';
import ApplicationFlow from '../components/ApplicationFlow';
import { api, reportRequestError } from '../services/api';
import { formatCnyAmount } from '../formatters';

const TYPE_NAME = {
  PREAPPROVAL: '事前审批', ADVANCE: '预付款', LOAN: '借支', REIMBURSEMENT: '报销',
};

const money = formatCnyAmount;

/** 实现此模块的界面或数据处理逻辑；关键参数：value。 */
function dateParts(value) {
  if (!value) return ['—', ''];
  const raw = String(value).replace('T', ' ');
  return [raw.slice(0, 10), raw.slice(11, 16)];
}

/** 实现此模块的界面或数据处理逻辑；关键参数：{ dispatch、list、todos、loading、history }。 */
function Home({ dispatch, list, todos, loading, history }) {
  const flowRef = useRef(null);
  const [showReport, setShowReport] = useState(false);
  const [myPage, setMyPage] = useState(1);
  const [todoPage, setTodoPage] = useState(1);
  const [deletingId, setDeletingId] = useState(null);
  const pageSize = 10;
  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const refresh = () => {
    dispatch({ type: 'documents/loadDocuments' });
    dispatch({ type: 'documents/loadTodos' });
  };
  useEffect(() => { refresh(); }, [dispatch]);

  useEffect(() => {
    const lastPage = Math.max(1, Math.ceil(list.length / pageSize));
    if (myPage > lastPage) setMyPage(lastPage);
  }, [list.length, myPage]);
  useEffect(() => {
    const lastPage = Math.max(1, Math.ceil(todos.length / pageSize));
    if (todoPage > lastPage) setTodoPage(lastPage);
  }, [todos.length, todoPage]);

  /** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
  const deleteDraft = (row) => {
    const rowKey = row.documentType + '-' + row.documentId;
    Modal.confirm({
      title: '删除草稿',
      content: '确定删除「' + (row.summary || row.documentNo) + '」吗？删除后无法恢复。',
      okText: '删除',
      cancelText: '取消',
      okButtonProps: { danger: true },
      onOk: async () => {
        setDeletingId(rowKey);
        try {
          await api.deleteDocument(row.documentType, row.documentId);
          message.success('草稿已删除');
          dispatch({ type: 'documents/loadDocuments' });
        } catch (error) {
          reportRequestError(error, '删除失败');
          throw error;
        } finally {
          setDeletingId(null);
        }
      },
    });
  };

  const myColumns = [
    { title: '类型', width: '30%', render: (_, row) => row.documentTypeName || TYPE_NAME[row.documentType] || row.documentType },
    { title: '摘要', dataIndex: 'summary', width: '34%', render: (value, row) => <div className="home-table-summary" title={value || '—'}>
      <span>{value || '—'}</span><small>提单人 {row.applicantName || '王静'}</small>
    </div> },
    { title: '金额', dataIndex: 'totalAmount', width: '18%', align: 'right', render: money },
    { title: '操作', width: '18%', render: (_, row) => <span className="home-row-actions">
      {['DRAFT', 'RETURNED'].includes(row.status)
        ? <button className="table-link" onClick={() => flowRef.current?.openDocument(row, false)}>编辑</button>
        : <button className="table-link" onClick={() => flowRef.current?.openDocument(row, true)}>查看</button>}
      {row.status === 'DRAFT' && <button className="table-link danger" disabled={deletingId === row.documentType + '-' + row.documentId}
        onClick={() => deleteDraft(row)}>删除</button>}
    </span> },
  ];
  const todoColumns = [
    { title: '类型', width: '30%', render: (_, row) => row.documentTypeName || TYPE_NAME[row.documentType] || row.documentType },
    { title: '摘要', dataIndex: 'summary', width: '34%', render: (value, row) => <div className="home-table-summary" title={value || '—'}>
      <span>{value || '—'}</span><small>提单人 {row.applicantName || '—'}</small>
    </div> },
    { title: '提报时间', width: '18%', render: (_, row) => {
      const [date, time] = dateParts(row.createdAt || row.submittedAt);
      return <div className="date-cell">{date}<small>{time}</small></div>;
    } },
    { title: '操作', width: '18%', render: (_, row) => <span className="home-row-actions">
      <button className="table-link" onClick={() => history.push('/approvals', { approvalTask: row, returnPath: '/' })}>审批</button>
    </span> },
  ];

  return <>
    {!showReport && <div className="home-dashboard">
      <section className="prototype-card shortcut-card">
        <div className="prototype-card-pad quick-title"><h3>快捷方式</h3></div>
        <div className="shortcut-action"><button className="create-main-button" onClick={() => flowRef.current?.open()}>创建报销或申请</button></div>
      </section>

      <div className="home-columns">
        <section className="prototype-card home-list-card">
          <header className="prototype-card-head">我的申请 <button className="refresh-link" onClick={refresh}>⟳ 刷新</button></header>
          <Table className="home-ant-table" tableLayout="fixed" rowKey={(row) => row.documentType + '-' + row.documentId}
            columns={myColumns} dataSource={list} loading={loading} pagination={{ current: myPage, pageSize, total: list.length,
              showSizeChanger: false, showTotal: (total) => '共 ' + total + ' 条', onChange: setMyPage }}
            locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={loading ? '正在加载…' : '暂无申请记录'} /> }} />
        </section>

        <section className="prototype-card home-list-card">
          <header className="prototype-card-head">待我审批 <button className="refresh-link" onClick={refresh}>⟳ 刷新</button></header>
          <Table className="home-ant-table" tableLayout="fixed" rowKey={(row) => row.taskId || row.id || row.documentId}
            columns={todoColumns} dataSource={todos} loading={loading} pagination={{ current: todoPage, pageSize, total: todos.length,
              showSizeChanger: false, showTotal: (total) => '共 ' + total + ' 条', onChange: setTodoPage }}
            locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={loading ? '正在加载…' : '暂无待审批事项'} /> }} />
        </section>
      </div>
    </div>}
    <ApplicationFlow ref={flowRef} onPageChange={setShowReport} onComplete={refresh} />
  </>;
}

export default connect(({ documents }) => ({
  list: documents.list, todos: documents.todos, loading: documents.loading,
}))(Home);
