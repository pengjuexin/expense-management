/** 项目资料维护页面。 */
import React, { useEffect, useMemo, useState } from 'react';
import { Button, Card, Empty, Form, Input, Modal, Select, Space, Table, Tag, Typography, message } from 'antd';
import { DownloadOutlined, PlusOutlined, UploadOutlined } from '@ant-design/icons';
import moment from 'moment';
import { api, reportRequestError } from '../services/api';
import DateField from '../components/DateField';
import { readExcelRows, downloadExcel } from '../services/spreadsheets';

const PROJECT_STATUSES = ['启用', '停用'];
const statusColor = { 启用: 'green', 停用: 'default' };
/** 实现此模块的界面或数据处理逻辑；关键参数：value。 */
const projectStatus = (value) => ['停用', '已暂停', '已完成'].includes(value) ? '停用' : '启用';

export default function ProjectManagement() {
  const [rows, setRows] = useState([]);
  const [page, setPage] = useState({ pageNum: 1, pageSize: 10, total: 0 });
  const [departmentOptions, setDepartmentOptions] = useState([]);
  const [dialog, setDialog] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [form] = Form.useForm();
  const [query, setQuery] = useState({ keyword: '', department: '', status: '' });
  const [appliedQuery, setAppliedQuery] = useState({ keyword: '', department: '', status: '' });

  const importFile = async (event) => {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;
    setBusy(true);
    try {
      const table = await readExcelRows(file);
      if (table.length < 2) throw new Error('导入文件没有可导入的数据行');
      const headers = table[0].map((value) => String(value).trim().toLowerCase());
      const aliases = { code: ['项目编码', '编码', 'code'], name: ['项目名称', '名称', 'name'], dept: ['所属部门', '部门', 'dept'], owner: ['项目负责人', '负责人', 'owner'], start: ['开始日期', 'start'], end: ['结束日期', 'end'], status: ['状态', 'status'] };
      const imported = table.slice(1).map((row) => Object.fromEntries(Object.entries(aliases).map(([key, names]) => {
        const index = headers.findIndex((header) => names.some((name) => header === name.toLowerCase()));
        return [key, index < 0 ? '' : String(row[index] || '').trim()];
      }))).filter((row) => row.code && row.name);
      if (!imported.length) throw new Error('找不到有效数据，请检查项目编码和名称列');
      for (const row of imported) await api.saveManagedProject(null, { ...row, status: row.status || '启用' });
      message.success(`成功导入 ${imported.length} 条项目`);
      await load(1);
    } catch (failure) { reportRequestError(failure, '项目导入失败'); }
    finally { setBusy(false); }
  };

  /** 读取或请求数据；无输入参数。 */
  const load = async (pageNum = page.pageNum, pageSize = page.pageSize, filters = appliedQuery) => {
    setLoading(true);
    try {
      const [result, departments] = await Promise.all([api.listManagedProjects({ pageNum, pageSize, ...filters }), api.listDepartments()]);
      const projectRows = result?.records || [];
      setPage({ pageNum: result?.pageNum || pageNum, pageSize: result?.pageSize || pageSize, total: result?.total || 0 });
      setRows(projectRows);
      setDepartmentOptions([...new Set([...(departments || []).map((item) => item.name), ...projectRows.map((item) => item.dept)].filter(Boolean))]);
    } catch (failure) { reportRequestError(failure, '项目列表加载失败'); }
    finally { setLoading(false); }
  };

  useEffect(() => { load(); }, []);

  /** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
  const openForm = (row) => {
    form.resetFields();
    form.setFieldsValue(row ? {
      ...row,
      start: row.start ? moment(row.start) : null,
      end: row.end ? moment(row.end) : null,
      status: projectStatus(row.status),
    } : { dept: departmentOptions[0], status: '启用', start: null, end: null });
    setDialog({ row });
  };

  /** 提交或保存数据；无输入参数。 */
  const save = async () => {
    let values;
    try { values = await form.validateFields(); } catch { return; }
    values = {
      ...values,
      start: values.start?.format('YYYY-MM-DD') || '',
      end: values.end?.format('YYYY-MM-DD') || '',
    };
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

  /** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
  const toggleStatus = async (row) => {
    setBusy(true);
    try {
      const { id, ...values } = row;
      values.status = projectStatus(row.status) === '启用' ? '停用' : '启用';
      await api.saveManagedProject(id, values);
      message.success(values.status === '启用' ? '项目已启用' : '项目已停用');
      await load();
    } catch (failure) { reportRequestError(failure, '状态更新失败'); }
    finally { setBusy(false); }
  };

  /** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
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
    { title: '项目编码', dataIndex: 'code', width: 113, render: (value) => <span className="catalog-code">{value}</span> },
    { title: '项目名称', dataIndex: 'name', width: 234 },
    { title: '所属部门', dataIndex: 'dept', width: 153, render: (value) => value || '—' },
    { title: '项目负责人', dataIndex: 'owner', width: 117, render: (value) => value || '—' },
    { title: '开始日期', dataIndex: 'start', width: 122, render: (value) => value || '—' },
    { title: '结束日期', dataIndex: 'end', width: 122, render: (value) => value || '—' },
    { title: '状态', dataIndex: 'status', width: 90, render: (value) => {
      const normalizedStatus = projectStatus(value);
      return <Tag color={statusColor[normalizedStatus]}>{normalizedStatus}</Tag>;
    } },
    { title: '操作', key: 'action', width: 154, render: (_, row) => {
      const enabled = projectStatus(row.status) === '启用';
      return <Space className="table-actions catalog-actions" size={10}>
        <Button type="link" className="catalog-action-link" onClick={() => openForm(row)}>编辑</Button>
        <Button type="link" className={'catalog-action-link' + (enabled ? ' catalog-action-danger' : '')} onClick={() => toggleStatus(row)}>{enabled ? '停用' : '启用'}</Button>
        <Button type="link" danger className="catalog-action-link" onClick={() => deleteProject(row)}>删除</Button>
      </Space>;
    } },
  ];

  const departmentSelectOptions = useMemo(() => departmentOptions.map((value) => ({ value, label: value })), [departmentOptions]);

  return <>
    <div className="page-heading config-page-heading">
      <Typography.Title level={3}>项目管理</Typography.Title>
      <Space>
        <Button icon={<DownloadOutlined />} onClick={() => downloadExcel('项目导入模板.xlsx', [['项目编码', '项目名称', '所属部门', '项目负责人', '开始日期', '结束日期', '状态']])}>下载模板</Button>
        <Button icon={<UploadOutlined />} onClick={() => document.getElementById('project-import-file')?.click()}>批量导入</Button>
        <input id="project-import-file" type="file" accept=".xlsx,.xls,.csv,.txt" hidden onChange={importFile} />
        <Button type="primary" icon={<PlusOutlined />} onClick={() => openForm()}>新增项目</Button>
      </Space>
    </div>
    <Card className="document-filter-card" bordered={false}>
      <Space wrap><Input allowClear placeholder="按编码、名称或负责人查询" value={query.keyword} onChange={(event) => setQuery((current) => ({ ...current, keyword: event.target.value }))} style={{ width: 280 }} />
        <Select allowClear placeholder="所属部门" value={query.department || undefined} onChange={(department) => setQuery((current) => ({ ...current, department: department || '' }))} options={departmentSelectOptions} style={{ width: 180 }} />
        <Select allowClear placeholder="项目状态" value={query.status || undefined} onChange={(status) => setQuery((current) => ({ ...current, status: status || '' }))} options={PROJECT_STATUSES.map((value) => ({ value, label: value }))} style={{ width: 140 }} />
        <Button type="primary" onClick={() => { setAppliedQuery(query); load(1, page.pageSize, query); }}>查询</Button>
        <Button onClick={() => { const empty = { keyword: '', department: '', status: '' }; setQuery(empty); setAppliedQuery(empty); load(1, page.pageSize, empty); }}>重置</Button></Space>
    </Card>
    <Card className="catalog-management-card" bodyStyle={{ padding: 0 }}>
      <Table rowKey="id" columns={columns} dataSource={rows} loading={loading || busy}
        pagination={{ current: page.pageNum, pageSize: page.pageSize, total: page.total, showTotal: (count) => '共 ' + count + ' 条', onChange: (pageNum, pageSize) => load(pageNum, pageSize) }} scroll={{ x: 1105 }}
        locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无项目" /> }} />
    </Card>

    <Modal title={dialog?.row ? '编辑项目' : '新增项目'} visible={!!dialog} width={540} onCancel={() => !busy && setDialog(null)}
      onOk={save} confirmLoading={busy} cancelText="取消" okText="保存" destroyOnClose>
      <Form form={form} layout="horizontal" labelCol={{ span: 7 }} wrapperCol={{ span: 16 }} initialValues={{ status: '启用' }}>
        <Form.Item name="code" label="项目编码" rules={[{ required: true, whitespace: true, message: '请填写项目编码' }]}><Input maxLength={40} placeholder="如 XM006" /></Form.Item>
        <Form.Item name="name" label="项目名称" rules={[{ required: true, whitespace: true, message: '请填写项目名称' }]}><Input maxLength={100} placeholder="请输入项目名称" /></Form.Item>
        <Form.Item name="dept" label="所属部门"><Select allowClear showSearch optionFilterProp="label" options={departmentSelectOptions} /></Form.Item>
        <Form.Item name="owner" label="项目负责人"><Input maxLength={50} placeholder="请输入负责人" /></Form.Item>
        <Form.Item name="start" label="开始日期"><DateField style={{ width: '100%' }} placeholder="请选择开始日期" /></Form.Item>
        <Form.Item name="end" label="结束日期"><DateField style={{ width: '100%' }} placeholder="请选择结束日期" /></Form.Item>
        <Form.Item name="status" label="状态"><Select options={PROJECT_STATUSES.map((value) => ({ value }))} /></Form.Item>
      </Form>
    </Modal>
  </>;
}
