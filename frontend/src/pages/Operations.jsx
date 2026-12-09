/** 运营管理页面。 */
import React, { useEffect, useState } from 'react';
import { Button, Card, Descriptions, Form, Input, Modal, Space, Table, Typography, message } from 'antd';
import { reportRequestError, request } from '../services/api';
import { formatCnyAmount } from '../formatters';

const documents = [['documentNo','单据编号'],['summary','事由'],['applicantName','申请人'],['status','状态'],['updatedAt','更新时间']];
const finance = [['documentNo','单据编号'],['summary','事由'],['amount','金额'],['status','状态']];
const AMOUNT_FIELDS = new Set(['amount', 'totalAmount', 'budget', 'committed', 'paid', 'available']);
export const modules = {
  '/finance/review': { api:'/finance/reviews', columns:finance, actions:[['approve','复核通过'],['return','退回',true]] },
  '/finance/payments': { api:'/finance/payments', columns:[...finance,['payeeName','收款方'],['channel','渠道']], actions:[['submit','提交付款'],['query','查询结果']] },
  '/finance/vouchers': { api:'/finance/vouchers', columns:[...finance,['voucherNo','凭证编号'],['accountSetCode','账套']], actions:[['push','推送 U9'],['query','查询推送结果']] },
};

/** 实现此模块的界面或数据处理逻辑；关键参数：value。 */
const display = (value) => value == null ? '—' : typeof value === 'object' ? JSON.stringify(value) : String(value);
/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
const getId = (row) => row.id ?? row.documentNo ?? row.code ?? row.contractNo;
/** 实现此模块的界面或数据处理逻辑；关键参数：api、id。 */
const endpoint = (api, id) => api + '/' + encodeURIComponent(id);

export default function Operations({ config, title }) {
  const [list, setList] = useState([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState({ pageNum: 1, pageSize: 10 });
  const [query, setQuery] = useState('');
  const [appliedQuery, setAppliedQuery] = useState('');
  const [loading, setLoading] = useState(true);
  const [revision, setRevision] = useState(0);
  const [dialog, setDialog] = useState(null);
  const [busy, setBusy] = useState(false);
  const [form] = Form.useForm();
  /** 读取或请求数据；无输入参数。 */
  const load = () => setRevision((value) => value + 1);
  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    const params = new URLSearchParams({ pageNum: page.pageNum, pageSize: page.pageSize });
    if (appliedQuery.trim()) params.set('keyword', appliedQuery.trim());
    request(config.api + '?' + params.toString(), { signal: controller.signal })
      .then((data) => {
        if (controller.signal.aborted) return;
        const rows = Array.isArray(data) ? data : data?.records || data?.items;
        if (!Array.isArray(rows)) throw new Error('接口返回了无效的列表数据');
        setList(rows);
        setTotal(Array.isArray(data) ? rows.length : Number(data?.total || 0));
      })
      .catch((failure) => { if (!controller.signal.aborted) { setList([]); setTotal(0); reportRequestError(failure, '列表加载失败'); } })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [config.api, revision, page.pageNum, page.pageSize, appliedQuery]);

  /** 实现此模块的界面或数据处理逻辑；关键参数：mode、row、action。 */
  const start = (mode, row, action) => {
    form.resetFields();
    if (mode === 'edit') form.setFieldsValue(row);
    setDialog({ mode, row, action });
  };
  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const commit = async () => {
    let values;
    try { values = dialog.mode === 'delete' ? {} : await form.validateFields(); }
    catch { return; }
    setBusy(true);
    const actionMode = dialog.mode === 'action';
    const base = dialog.row ? endpoint(config.api, getId(dialog.row)) : config.api;
    const path = actionMode ? base + '/actions' : base;
    const method = dialog.mode === 'delete' ? 'DELETE' : dialog.mode === 'edit' ? 'PUT' : 'POST';
    try {
      const body = actionMode ? { ...values, action: dialog.action[0], actionKey: dialog.actionKey || crypto.randomUUID() } : values;
      if (actionMode && !dialog.actionKey) setDialog({ ...dialog, actionKey: body.actionKey });
      await request(path, { method, body: method === 'DELETE' ? undefined : JSON.stringify(body) });
      message.success('操作已完成');
      setDialog(null);
      load();
    } catch (failure) { reportRequestError(failure); }
    finally { setBusy(false); }
  };
  const columns = config.columns.map(([key, label]) => ({
    title: label,
    dataIndex: key,
    render: (value) => AMOUNT_FIELDS.has(key) ? formatCnyAmount(value) : display(value),
  }));
  columns.push({ title:'操作', key:'action', render:(_, row) => <Space className="table-actions" size={8} wrap>
    <Button type="link" onClick={() => start('view',row)}>查看</Button>
    {config.editable && <><Button type="link" onClick={() => start('edit',row)}>编辑</Button>
      <Button type="link" danger onClick={() => start('delete',row)}>删除</Button></>}
    {config.actions?.map((action) => <Button key={action[0]} type="link" onClick={() => start('action',row,action)}>{action[1]}</Button>)}
  </Space> });
  return <>
    <div className="page-heading"><Typography.Title level={3}>{title}</Typography.Title>
      <Space><Input.Search placeholder="搜索当前列表" allowClear value={query} onChange={(event)=>setQuery(event.target.value)}
          onSearch={(value) => { setAppliedQuery(value); setPage((current) => ({ ...current, pageNum: 1 })); }} />
        <Button onClick={load}>刷新</Button>
        {config.editable && <Button type="primary" disabled={loading} onClick={()=>start('create')}>新增</Button>}
      </Space>
    </div>
    <Card bodyStyle={{padding:0}}>
      <Table loading={loading} scroll={{x:702}} rowKey={getId} columns={columns} dataSource={list}
        pagination={{ current: page.pageNum, pageSize: page.pageSize, total, showTotal: (count) => '共 ' + count + ' 条',
          onChange: (pageNum, pageSize) => setPage({ pageNum, pageSize }) }} />
    </Card>
    <Modal open={!!dialog} width={480} title={dialog?.action?.[1] || ({view:'详情',edit:'编辑',create:'新增',delete:'确认删除'})[dialog?.mode]}
      onCancel={() => !busy && setDialog(null)} confirmLoading={busy} onOk={commit} cancelText="取消" footer={dialog?.mode === 'view' ? null : undefined}>
      {dialog?.mode === 'view' && <Descriptions column={1} bordered size="small">
        {config.columns.map(([key,label])=><Descriptions.Item key={key} label={label}>
          {AMOUNT_FIELDS.has(key) ? formatCnyAmount(dialog.row[key]) : display(dialog.row[key])}
        </Descriptions.Item>)}
      </Descriptions>}
      {dialog?.mode === 'delete' && <p>确认删除 {getId(dialog.row)}？</p>}
      <Form form={form} layout="vertical">
        {dialog?.mode === 'action' && <Form.Item name="comment" label="说明" rules={[{required:!!dialog.action[2],message:'请填写说明'}]}><Input.TextArea maxLength={500}/></Form.Item>}
        {['edit','create'].includes(dialog?.mode) && config.columns.map(([key,label]) =>
          <Form.Item key={key} name={key} label={label} rules={[{required: key === 'code' || key === 'name'}]}><Input maxLength={160}/></Form.Item>)}
      </Form>
    </Modal>
  </>;
}
