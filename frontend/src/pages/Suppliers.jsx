/** 供应商管理页面。 */
import React, { useEffect, useState } from 'react';
import { Button, Card, Empty, Form, Input, Modal, Select, Space, Table, Tag, Typography, message } from 'antd';
import { DownloadOutlined, PlusOutlined, UploadOutlined } from '@ant-design/icons';
import { api, reportRequestError } from '../services/api';
import { readExcelRows, downloadExcel } from '../services/spreadsheets';

/** 实现此模块的界面或数据处理逻辑；关键参数：value。 */
function maskPhone(value) {
  const phone = String(value || '').replace(/\s/g, '');
  return phone.length < 7 ? String(value || '—') : phone.slice(0, 3) + '****' + phone.slice(-4);
}

/** 实现此模块的界面或数据处理逻辑；关键参数：value。 */
function maskAccount(value) {
  const account = String(value || '').replace(/\s/g, '');
  return account.length < 8 ? String(value || '—') : account.slice(0, 4) + ' **** **** ' + account.slice(-4);
}

export default function Suppliers() {
  const [rows, setRows] = useState([]);
  const [page, setPage] = useState({ pageNum: 1, pageSize: 10, total: 0 });
  const [dialog, setDialog] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [form] = Form.useForm();
  const [query, setQuery] = useState({ keyword: '', status: '' });
  const [appliedQuery, setAppliedQuery] = useState({ keyword: '', status: '' });

  const importFile = async (event) => {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;
    setBusy(true);
    try {
      const table = await readExcelRows(file);
      if (table.length < 2) throw new Error('导入文件没有可导入的数据行');
      const headers = table[0].map((value) => String(value).trim().toLowerCase());
      const fieldIndexes = {
        code: ['供应商编码', '编码', 'code'], name: ['供应商名称', '名称', 'name'], tax: ['纳税人识别号', '税号', 'tax'],
        bank: ['开户行', 'bank'], acct: ['银行账号', '账号', 'acct'], contact: ['联系人', 'contact'], phone: ['联系电话', '手机号', 'phone'], status: ['状态', 'status'],
      };
      const imported = table.slice(1).map((row) => Object.fromEntries(Object.entries(fieldIndexes).map(([key, aliases]) => {
        const index = headers.findIndex((header) => aliases.some((alias) => header === alias.toLowerCase()));
        return [key, index < 0 ? '' : String(row[index] || '').trim()];
      }))).filter((row) => row.code && row.name);
      if (!imported.length) throw new Error('找不到有效数据，请检查供应商编码和名称列');
      for (const row of imported) await api.saveSupplier(null, { ...row, status: row.status || '启用' });
      message.success(`成功导入 ${imported.length} 条供应商`);
      await load(1);
    } catch (failure) { reportRequestError(failure, '供应商导入失败'); }
    finally { setBusy(false); }
  };

  /** 读取或请求数据；无输入参数。 */
  const load = async (pageNum = page.pageNum, pageSize = page.pageSize, filters = appliedQuery) => {
    setLoading(true);
    try {
      const result = await api.listSuppliers({ pageNum, pageSize, ...filters });
      setRows(result?.records || []);
      setPage({ pageNum: result?.pageNum || pageNum, pageSize: result?.pageSize || pageSize, total: result?.total || 0 });
    }
    catch (failure) { reportRequestError(failure, '供应商列表加载失败'); }
    finally { setLoading(false); }
  };

  useEffect(() => { load(); }, []);

  /** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
  const openForm = (row) => {
    form.resetFields();
    form.setFieldsValue(row || { status: '启用' });
    setDialog({ row });
  };

  /** 提交或保存数据；无输入参数。 */
  const save = async () => {
    let values;
    try { values = await form.validateFields(); } catch { return; }
    if (rows.some((row) => row.id !== dialog.row?.id && row.code.trim().toLowerCase() === values.code.trim().toLowerCase())) {
      message.error('供应商编码已存在');
      return;
    }
    setBusy(true);
    try {
      await api.saveSupplier(dialog.row?.id, values);
      message.success(dialog.row ? '供应商信息已更新' : '供应商已新增');
      setDialog(null);
      await load();
    } catch (failure) { reportRequestError(failure, '保存失败'); }
    finally { setBusy(false); }
  };

  /** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
  const toggleStatus = async (row) => {
    setBusy(true);
    try {
      const { id, ...values } = row;
      values.status = row.status === '启用' ? '停用' : '启用';
      await api.saveSupplier(id, values);
      message.success(values.status === '启用' ? '供应商已启用' : '供应商已停用');
      await load();
    } catch (failure) { reportRequestError(failure, '状态更新失败'); }
    finally { setBusy(false); }
  };

  /** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
  const deleteSupplier = (row) => Modal.confirm({
    title: '删除供应商',
    content: '确定删除供应商「' + row.name + '」吗？删除后无法恢复。',
    okText: '删除',
    cancelText: '取消',
    okButtonProps: { danger: true },
    onOk: async () => {
      setBusy(true);
      try {
        await api.deleteSupplier(row.id);
        message.success('供应商已删除');
        await load();
      } catch (failure) {
        reportRequestError(failure, '删除供应商失败');
        throw failure;
      } finally { setBusy(false); }
    },
  });

  const columns = [
    { title: '供应商编码', dataIndex: 'code', width: 108, render: (value) => <span className="catalog-code">{value}</span> },
    { title: '供应商名称', dataIndex: 'name', width: 252 },
    { title: '纳税人识别号', dataIndex: 'tax', width: 162, render: (value) => value || '—' },
    { title: '开户行', dataIndex: 'bank', width: 108, render: (value) => value || '—' },
    { title: '银行账号', dataIndex: 'acct', width: 162, render: (value) => <span className="catalog-code">{maskAccount(value)}</span> },
    { title: '联系人', dataIndex: 'contact', width: 90, render: (value) => value || '—' },
    { title: '联系电话', dataIndex: 'phone', width: 117, render: (value) => <span className="catalog-code">{maskPhone(value)}</span> },
    { title: '状态', dataIndex: 'status', width: 81, render: (value) => <Tag color={value === '启用' ? 'green' : 'default'}>{value}</Tag> },
    { title: '操作', key: 'action', width: 154, render: (_, row) => <Space className="table-actions catalog-actions" size={10}>
      <Button type="link" className="catalog-action-link" onClick={() => openForm(row)}>编辑</Button>
      <Button type="link" className={'catalog-action-link' + (row.status === '启用' ? ' catalog-action-danger' : '')} onClick={() => toggleStatus(row)}>{row.status === '启用' ? '停用' : '启用'}</Button>
      <Button type="link" danger className="catalog-action-link" onClick={() => deleteSupplier(row)}>删除</Button>
    </Space> },
  ];

  return <>
    <div className="page-heading config-page-heading">
      <Typography.Title level={3}>供应商管理</Typography.Title>
      <Space>
        <Button icon={<DownloadOutlined />} onClick={() => downloadExcel('供应商导入模板.xlsx', [['供应商编码', '供应商名称', '纳税人识别号', '开户行', '银行账号', '联系人', '联系电话', '状态']])}>下载模板</Button>
        <Button icon={<UploadOutlined />} onClick={() => document.getElementById('supplier-import-file')?.click()}>批量导入</Button>
        <input id="supplier-import-file" type="file" accept=".xlsx,.xls,.csv,.txt" hidden onChange={importFile} />
        <Button type="primary" icon={<PlusOutlined />} onClick={() => openForm()}>新增供应商</Button>
      </Space>
    </div>
    <Card className="document-filter-card" bordered={false}>
      <Space wrap><Input allowClear placeholder="按编码、名称、税号或联系人查询" value={query.keyword} onChange={(event) => setQuery((current) => ({ ...current, keyword: event.target.value }))} style={{ width: 300 }} />
        <Select allowClear placeholder="供应商状态" value={query.status || undefined} onChange={(status) => setQuery((current) => ({ ...current, status: status || '' }))} options={['启用', '停用'].map((value) => ({ value, label: value }))} style={{ width: 150 }} />
        <Button type="primary" onClick={() => { setAppliedQuery(query); load(1, page.pageSize, query); }}>查询</Button>
        <Button onClick={() => { const empty = { keyword: '', status: '' }; setQuery(empty); setAppliedQuery(empty); load(1, page.pageSize, empty); }}>重置</Button></Space>
    </Card>
    <Card className="catalog-management-card" bodyStyle={{ padding: 0 }}>
      <Table rowKey="id" columns={columns} dataSource={rows} loading={loading || busy}
        pagination={{ current: page.pageNum, pageSize: page.pageSize, total: page.total, showTotal: (count) => '共 ' + count + ' 条', onChange: (pageNum, pageSize) => load(pageNum, pageSize) }} scroll={{ x: 1234 }}
        locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无供应商" /> }} />
    </Card>

    <Modal title={dialog?.row ? '编辑供应商' : '新增供应商'} visible={!!dialog} width={540} onCancel={() => !busy && setDialog(null)}
      onOk={save} confirmLoading={busy} cancelText="取消" okText="保存" destroyOnClose>
      <Form form={form} layout="horizontal" labelCol={{ span: 7 }} wrapperCol={{ span: 16 }} initialValues={{ status: '启用' }}>
        <Form.Item name="code" label="供应商编码" rules={[{ required: true, whitespace: true, message: '请填写供应商编码' }]}><Input maxLength={40} placeholder="如 GYS006" /></Form.Item>
        <Form.Item name="name" label="供应商名称" rules={[{ required: true, whitespace: true, message: '请填写供应商名称' }]}><Input maxLength={100} placeholder="请输入供应商名称" /></Form.Item>
        <Form.Item name="tax" label="纳税人识别号"><Input maxLength={40} /></Form.Item>
        <Form.Item name="bank" label="开户行"><Input maxLength={80} /></Form.Item>
        <Form.Item name="acct" label="银行账号"><Input maxLength={40} /></Form.Item>
        <Form.Item name="contact" label="联系人"><Input maxLength={40} /></Form.Item>
        <Form.Item name="phone" label="联系电话"><Input maxLength={30} /></Form.Item>
        <Form.Item name="status" label="状态"><Select options={['启用', '停用'].map((value) => ({ value }))} /></Form.Item>
      </Form>
    </Modal>
  </>;
}
