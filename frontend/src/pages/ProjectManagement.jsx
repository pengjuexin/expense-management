/** 项目资料维护页面。 */
import React, { useEffect, useState } from 'react';
import { Button, Card, Empty, Form, Input, Modal, Space, Table, Typography, message } from 'antd';
import { DownloadOutlined, PlusOutlined, UploadOutlined } from '@ant-design/icons';
import { api, reportRequestError } from '../services/api';
import { readExcelRows, downloadExcel } from '../services/spreadsheets';

const EMPTY_QUERY = { code: '', name: '', organization: '', manager: '' };

export default function ProjectManagement() {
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
      const aliases = { code: ['项目编码', '编码', 'code'], name: ['项目名称', '名称', 'name'], organization: ['组织', 'organization', 'org'], manager: ['项目经理姓名', '项目经理', 'manager'] };
      const imported = table.slice(1).map((row) => Object.fromEntries(Object.entries(aliases).map(([key, names]) => {
        const index = headers.findIndex((header) => names.some((name) => header === name.toLowerCase()));
        return [key, index < 0 ? '' : String(row[index] || '').trim()];
      }))).filter((row) => row.code && row.name);
      if (!imported.length) throw new Error('找不到有效数据，请检查项目编码和名称列');
      for (const row of imported) await api.saveManagedProject(null, row);
      message.success(`成功导入 ${imported.length} 条项目`);
      await load(1);
    } catch (failure) { reportRequestError(failure, '项目导入失败'); }
    finally { setBusy(false); }
  };

  /** 读取或请求数据；无输入参数。 */
  const load = async (pageNum = page.pageNum, pageSize = page.pageSize, filters = appliedQuery) => {
    setLoading(true);
    try {
      const result = await api.listManagedProjects({ pageNum, pageSize, ...filters });
      setRows(result?.records || []);
      setPage({ pageNum: result?.pageNum || pageNum, pageSize: result?.pageSize || pageSize, total: result?.total || 0 });
    } catch (failure) { reportRequestError(failure, '项目列表加载失败'); }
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
      message.error('项目编码已存在');
      return;
    }
    setBusy(true);
    try {
      await api.saveManagedProject(dialog.row?.id, values);
      message.success(dialog.row ? '项目信息已更新' : '项目已新增');
      setDialog(null);
      await load();
    } catch (failure) { reportRequestError(failure, '保存失败'); }
    finally { setBusy(false); }
  };

  /** 删除项目；关键参数：row。 */
  const deleteProject = (row) => Modal.confirm({
    title: '删除项目',
    content: '确定删除项目「' + row.name + '」吗？删除后无法恢复。',
    okText: '删除',
    cancelText: '取消',
    okButtonProps: { danger: true },
    onOk: async () => {
      setBusy(true);
      try {
        await api.deleteManagedProject(row.id);
        message.success('项目已删除');
        await load();
      } catch (failure) {
        reportRequestError(failure, '删除项目失败');
        throw failure;
      } finally { setBusy(false); }
    },
  });

  const columns = [
    { title: '项目编码', dataIndex: 'code', width: 150, render: (value) => <span className="catalog-code">{value}</span> },
    { title: '项目名称', dataIndex: 'name', width: 280 },
    { title: '组织', dataIndex: 'organization', width: 200, render: (value) => value || '—' },
    { title: '项目经理姓名', dataIndex: 'manager', width: 150, render: (value) => value || '—' },
    { title: '操作', key: 'action', width: 154, render: (_, row) => <Space className="table-actions catalog-actions" size={10}>
      <Button type="link" className="catalog-action-link" onClick={() => openForm(row)}>编辑</Button>
      <Button type="link" danger className="catalog-action-link" onClick={() => deleteProject(row)}>删除</Button>
    </Space> },
  ];

  return <>
    <div className="page-heading config-page-heading">
      <Typography.Title level={3}>项目管理</Typography.Title>
      <Space>
        <Button icon={<DownloadOutlined />} onClick={() => downloadExcel('项目导入模板.xlsx', [['项目编码', '项目名称', '组织', '项目经理姓名']])}>下载模板</Button>
        <Button icon={<UploadOutlined />} onClick={() => document.getElementById('project-import-file')?.click()}>批量导入</Button>
        <input id="project-import-file" type="file" accept=".xlsx,.xls,.csv,.txt" hidden onChange={importFile} />
        <Button type="primary" icon={<PlusOutlined />} onClick={() => openForm()}>新增项目</Button>
      </Space>
    </div>
    <Card className="document-filter-card" bordered={false}>
      <Space wrap>
        <Input allowClear placeholder="项目编码" value={query.code} onChange={(event) => setQuery((current) => ({ ...current, code: event.target.value }))} style={{ width: 150 }} />
        <Input allowClear placeholder="项目名称" value={query.name} onChange={(event) => setQuery((current) => ({ ...current, name: event.target.value }))} style={{ width: 220 }} />
        <Input allowClear placeholder="组织" value={query.organization} onChange={(event) => setQuery((current) => ({ ...current, organization: event.target.value }))} style={{ width: 200 }} />
        <Input allowClear placeholder="项目经理姓名" value={query.manager} onChange={(event) => setQuery((current) => ({ ...current, manager: event.target.value }))} style={{ width: 150 }} />
        <Button type="primary" onClick={() => { setAppliedQuery(query); load(1, page.pageSize, query); }}>查询</Button>
        <Button onClick={() => { setQuery(EMPTY_QUERY); setAppliedQuery(EMPTY_QUERY); load(1, page.pageSize, EMPTY_QUERY); }}>重置</Button>
      </Space>
    </Card>
    <Card className="catalog-management-card" bodyStyle={{ padding: 0 }}>
      <Table rowKey="id" columns={columns} dataSource={rows} loading={loading || busy}
        pagination={{ current: page.pageNum, pageSize: page.pageSize, total: page.total, showTotal: (count) => '共 ' + count + ' 条', onChange: (pageNum, pageSize) => load(pageNum, pageSize) }} scroll={{ x: 934 }}
        locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无项目" /> }} />
    </Card>

    <Modal title={dialog?.row ? '编辑项目' : '新增项目'} visible={!!dialog} width={540} onCancel={() => !busy && setDialog(null)}
      onOk={save} confirmLoading={busy} cancelText="取消" okText="保存" destroyOnClose>
      <Form form={form} layout="horizontal" labelCol={{ span: 7 }} wrapperCol={{ span: 16 }}>
        <Form.Item name="code" label="项目编码" rules={[{ required: true, whitespace: true, message: '请填写项目编码' }]}><Input maxLength={40} placeholder="如 XM006" /></Form.Item>
        <Form.Item name="name" label="项目名称" rules={[{ required: true, whitespace: true, message: '请填写项目名称' }]}><Input maxLength={100} placeholder="请输入项目名称" /></Form.Item>
        <Form.Item name="organization" label="组织"><Input maxLength={100} placeholder="请输入组织" /></Form.Item>
        <Form.Item name="manager" label="项目经理姓名"><Input maxLength={50} placeholder="请输入项目经理姓名" /></Form.Item>
      </Form>
    </Modal>
  </>;
}
