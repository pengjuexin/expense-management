/** 供应商管理页面。 */
import React, { useEffect, useState } from 'react';
import { Button, Card, Empty, Form, Input, Modal, Space, Table, Typography, message } from 'antd';
import { DownloadOutlined, PlusOutlined, UploadOutlined } from '@ant-design/icons';
import { api, reportRequestError } from '../services/api';
import { readExcelRows, downloadExcel } from '../services/spreadsheets';

const EMPTY_QUERY = { code: '', name: '', shortName: '', category: '', region: '', industry: '', address: '', language: '' };

export default function Suppliers() {
  const [rows, setRows] = useState([]);
  const [page, setPage] = useState({ pageNum: 1, pageSize: 10, total: 0 });
  const [dialog, setDialog] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [form] = Form.useForm();
  const [query, setQuery] = useState(EMPTY_QUERY);
  const [appliedQuery, setAppliedQuery] = useState(EMPTY_QUERY);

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
        code: ['供应商编码', '编码', 'code'], name: ['名称', '供应商名称', 'name'], shortName: ['简称', 'shortname', 'short_name'],
        category: ['分类', 'category'], region: ['地区', 'region'], industry: ['行业', 'industry'],
        address: ['办公地址', '地址', 'address'], language: ['语言', 'language'],
      };
      const imported = table.slice(1).map((row) => Object.fromEntries(Object.entries(fieldIndexes).map(([key, aliases]) => {
        const index = headers.findIndex((header) => aliases.some((alias) => header === alias.toLowerCase()));
        return [key, index < 0 ? '' : String(row[index] || '').trim()];
      }))).filter((row) => row.code && row.name);
      if (!imported.length) throw new Error('找不到有效数据，请检查供应商编码和名称列');
      for (const row of imported) await api.saveSupplier(null, row);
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

  /** 打开新增/编辑弹窗；关键参数：row。 */
  const openForm = (row) => {
    form.resetFields();
    form.setFieldsValue(row || {});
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

  /** 删除供应商；关键参数：row。 */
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
    { title: '供应商编码', dataIndex: 'code', width: 130, render: (value) => <span className="catalog-code">{value}</span> },
    { title: '名称', dataIndex: 'name', width: 250 },
    { title: '简称', dataIndex: 'shortName', width: 120, render: (value) => value || '—' },
    { title: '分类', dataIndex: 'category', width: 110, render: (value) => value || '—' },
    { title: '地区', dataIndex: 'region', width: 110, render: (value) => value || '—' },
    { title: '行业', dataIndex: 'industry', width: 110, render: (value) => value || '—' },
    { title: '办公地址', dataIndex: 'address', width: 240, render: (value) => value || '—' },
    { title: '语言', dataIndex: 'language', width: 90, render: (value) => value || '—' },
    { title: '操作', key: 'action', width: 154, render: (_, row) => <Space className="table-actions catalog-actions" size={10}>
      <Button type="link" className="catalog-action-link" onClick={() => openForm(row)}>编辑</Button>
      <Button type="link" danger className="catalog-action-link" onClick={() => deleteSupplier(row)}>删除</Button>
    </Space> },
  ];

  return <>
    <div className="page-heading config-page-heading">
      <Typography.Title level={3}>供应商管理</Typography.Title>
      <Space>
        <Button icon={<DownloadOutlined />} onClick={() => downloadExcel('供应商导入模板.xlsx', [['供应商编码', '名称', '简称', '分类', '地区', '行业', '办公地址', '语言']])}>下载模板</Button>
        <Button icon={<UploadOutlined />} onClick={() => document.getElementById('supplier-import-file')?.click()}>批量导入</Button>
        <input id="supplier-import-file" type="file" accept=".xlsx,.xls,.csv,.txt" hidden onChange={importFile} />
        <Button type="primary" icon={<PlusOutlined />} onClick={() => openForm()}>新增供应商</Button>
      </Space>
    </div>
    <Card className="document-filter-card" bordered={false}>
      <Space wrap>
        <Input allowClear placeholder="供应商编码" value={query.code} onChange={(event) => setQuery((current) => ({ ...current, code: event.target.value }))} style={{ width: 150 }} />
        <Input allowClear placeholder="名称" value={query.name} onChange={(event) => setQuery((current) => ({ ...current, name: event.target.value }))} style={{ width: 180 }} />
        <Input allowClear placeholder="简称" value={query.shortName} onChange={(event) => setQuery((current) => ({ ...current, shortName: event.target.value }))} style={{ width: 130 }} />
        <Input allowClear placeholder="分类" value={query.category} onChange={(event) => setQuery((current) => ({ ...current, category: event.target.value }))} style={{ width: 120 }} />
        <Input allowClear placeholder="地区" value={query.region} onChange={(event) => setQuery((current) => ({ ...current, region: event.target.value }))} style={{ width: 120 }} />
        <Input allowClear placeholder="行业" value={query.industry} onChange={(event) => setQuery((current) => ({ ...current, industry: event.target.value }))} style={{ width: 120 }} />
        <Input allowClear placeholder="办公地址" value={query.address} onChange={(event) => setQuery((current) => ({ ...current, address: event.target.value }))} style={{ width: 200 }} />
        <Input allowClear placeholder="语言" value={query.language} onChange={(event) => setQuery((current) => ({ ...current, language: event.target.value }))} style={{ width: 100 }} />
        <Button type="primary" onClick={() => { setAppliedQuery(query); load(1, page.pageSize, query); }}>查询</Button>
        <Button onClick={() => { setQuery(EMPTY_QUERY); setAppliedQuery(EMPTY_QUERY); load(1, page.pageSize, EMPTY_QUERY); }}>重置</Button>
      </Space>
    </Card>
    <Card className="catalog-management-card" bodyStyle={{ padding: 0 }}>
      <Table rowKey="id" columns={columns} dataSource={rows} loading={loading || busy}
        pagination={{ current: page.pageNum, pageSize: page.pageSize, total: page.total, showTotal: (count) => '共 ' + count + ' 条', onChange: (pageNum, pageSize) => load(pageNum, pageSize) }} scroll={{ x: 1314 }}
        locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无供应商" /> }} />
    </Card>

    <Modal title={dialog?.row ? '编辑供应商' : '新增供应商'} visible={!!dialog} width={540} onCancel={() => !busy && setDialog(null)}
      onOk={save} confirmLoading={busy} cancelText="取消" okText="保存" destroyOnClose>
      <Form form={form} layout="horizontal" labelCol={{ span: 7 }} wrapperCol={{ span: 16 }}>
        <Form.Item name="code" label="供应商编码" rules={[{ required: true, whitespace: true, message: '请填写供应商编码' }]}><Input maxLength={40} placeholder="如 GYS006" /></Form.Item>
        <Form.Item name="name" label="名称" rules={[{ required: true, whitespace: true, message: '请填写名称' }]}><Input maxLength={100} placeholder="请输入名称" /></Form.Item>
        <Form.Item name="shortName" label="简称"><Input maxLength={60} placeholder="请输入简称" /></Form.Item>
        <Form.Item name="category" label="分类"><Input maxLength={40} placeholder="请输入分类" /></Form.Item>
        <Form.Item name="region" label="地区"><Input maxLength={40} placeholder="请输入地区" /></Form.Item>
        <Form.Item name="industry" label="行业"><Input maxLength={40} placeholder="请输入行业" /></Form.Item>
        <Form.Item name="address" label="办公地址"><Input maxLength={120} placeholder="请输入办公地址" /></Form.Item>
        <Form.Item name="language" label="语言"><Input maxLength={40} placeholder="请输入语言" /></Form.Item>
      </Form>
    </Modal>
  </>;
}
