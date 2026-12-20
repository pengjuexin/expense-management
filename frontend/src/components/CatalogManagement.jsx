import React, { useEffect, useState } from 'react';
import { Button, Card, Empty, Form, Input, Modal, Space, Table, Typography, message } from 'antd';
import { DownloadOutlined, PlusOutlined, UploadOutlined } from '@ant-design/icons';
import { reportRequestError } from '../services/api';
import { readExcelRows, downloadExcel } from '../services/spreadsheets';

export default function CatalogManagement({ itemName, fields, actions, fileInputId, scrollWidth }) {
  const emptyQuery = Object.fromEntries(fields.map(({ key }) => [key, '']));
  const [rows, setRows] = useState([]);
  const [page, setPage] = useState({ pageNum: 1, pageSize: 10, total: 0 });
  const [dialog, setDialog] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [form] = Form.useForm();
  const [query, setQuery] = useState(emptyQuery);
  const [appliedQuery, setAppliedQuery] = useState(emptyQuery);

  const importFile = async (event) => {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;
    setBusy(true);
    try {
      const table = await readExcelRows(file);
      if (table.length < 2) throw new Error('导入文件没有可导入的数据行');
      const headers = table[0].map((value) => String(value).trim().toLowerCase());
      const indexes = fields.map(({ key, aliases }) => [
        key, headers.findIndex((header) => aliases.some((alias) => header === alias.toLowerCase())),
      ]);
      const imported = table.slice(1).map((row) => Object.fromEntries(indexes.map(([key, index]) =>
        [key, index < 0 ? '' : String(row[index] || '').trim()]))).filter((row) => row.code && row.name);
      if (!imported.length) throw new Error('找不到有效数据，请检查' + itemName + '编码和名称列');
      await actions.importRows(imported);
      message.success(`成功导入 ${imported.length} 条${itemName}`);
      await load(1);
    } catch (failure) { reportRequestError(failure, itemName + '导入失败'); }
    finally { setBusy(false); }
  };

  const load = async (pageNum = page.pageNum, pageSize = page.pageSize, filters = appliedQuery) => {
    setLoading(true);
    try {
      const result = await actions.list({ pageNum, pageSize, ...filters });
      setRows(result?.records || []);
      setPage({ pageNum: result?.pageNum || pageNum, pageSize: result?.pageSize || pageSize, total: result?.total || 0 });
    }
    catch (failure) { reportRequestError(failure, itemName + '列表加载失败'); }
    finally { setLoading(false); }
  };

  useEffect(() => { load(); }, []);

  /** 打开新增/编辑弹窗；关键参数：row。 */
  const openForm = (row) => {
    form.resetFields();
    form.setFieldsValue(row || {});
    setDialog({ row });
  };

  const save = async () => {
    let values;
    try { values = await form.validateFields(); } catch { return; }
    if (rows.some((row) => row.id !== dialog.row?.id && row.code.trim().toLowerCase() === values.code.trim().toLowerCase())) {
      message.error(itemName + '编码已存在');
      return;
    }
    setBusy(true);
    try {
      await actions.save(dialog.row?.id, values);
      message.success(dialog.row ? itemName + '信息已更新' : itemName + '已新增');
      setDialog(null);
      await load();
    } catch (failure) { reportRequestError(failure, '保存失败'); }
    finally { setBusy(false); }
  };

  const deleteRow = (row) => Modal.confirm({
    title: '删除' + itemName,
    content: '确定删除' + itemName + '「' + row.name + '」吗？删除后无法恢复。',
    okText: '删除',
    cancelText: '取消',
    okButtonProps: { danger: true },
    onOk: async () => {
      setBusy(true);
      try {
        await actions.remove(row.id);
        message.success(itemName + '已删除');
        await load();
      } catch (failure) {
        reportRequestError(failure, '删除' + itemName + '失败');
        throw failure;
      } finally { setBusy(false); }
    },
  });

  const columns = [
    ...fields.map(({ key, label, columnWidth }) => ({
      title: label,
      dataIndex: key,
      width: columnWidth,
      render: key === 'code' ? (value) => <span className="catalog-code">{value}</span>
        : key === 'name' ? undefined : (value) => value || '—',
    })),
    { title: '操作', key: 'action', width: 154, render: (_, row) => <Space className="table-actions catalog-actions" size={10}>
      <Button type="link" className="catalog-action-link" onClick={() => openForm(row)}>编辑</Button>
      <Button type="link" danger className="catalog-action-link" onClick={() => deleteRow(row)}>删除</Button>
    </Space> },
  ];

  return <>
    <div className="page-heading config-page-heading">
      <Typography.Title level={3}>{itemName}管理</Typography.Title>
      <Space>
        <Button icon={<DownloadOutlined />} onClick={() => downloadExcel(itemName + '导入模板.xlsx', [fields.map(({ label }) => label)])}>下载模板</Button>
        <Button icon={<UploadOutlined />} onClick={() => document.getElementById(fileInputId)?.click()}>批量导入</Button>
        <input id={fileInputId} type="file" accept=".xlsx,.xls,.csv,.txt" hidden onChange={importFile} />
        <Button type="primary" icon={<PlusOutlined />} onClick={() => openForm()}>新增{itemName}</Button>
      </Space>
    </div>
    <Card className="document-filter-card" bordered={false}>
      <Space wrap>
        {fields.map(({ key, label, filterWidth }) => <Input key={key} allowClear placeholder={label} value={query[key]}
          onChange={(event) => setQuery((current) => ({ ...current, [key]: event.target.value }))}
          style={{ width: filterWidth }} />)}
        <Button type="primary" onClick={() => { setAppliedQuery(query); load(1, page.pageSize, query); }}>查询</Button>
        <Button onClick={() => { setQuery(emptyQuery); setAppliedQuery(emptyQuery); load(1, page.pageSize, emptyQuery); }}>重置</Button>
      </Space>
    </Card>
    <Card className="catalog-management-card" bodyStyle={{ padding: 0 }}>
      <Table rowKey="id" columns={columns} dataSource={rows} loading={loading || busy}
        pagination={{ current: page.pageNum, pageSize: page.pageSize, total: page.total, showTotal: (count) => '共 ' + count + ' 条', onChange: (pageNum, pageSize) => load(pageNum, pageSize) }} scroll={{ x: scrollWidth }}
        locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={'暂无' + itemName} /> }} />
    </Card>

    <Modal title={dialog?.row ? '编辑' + itemName : '新增' + itemName} visible={!!dialog} width={540} onCancel={() => !busy && setDialog(null)}
      onOk={save} confirmLoading={busy} cancelText="取消" okText="保存" destroyOnClose>
      <Form form={form} layout="horizontal" labelCol={{ span: 7 }} wrapperCol={{ span: 16 }}>
        {fields.map(({ key, label, maxLength, placeholder }) => <Form.Item key={key} name={key} label={label}
          rules={key === 'code' || key === 'name' ? [{ required: true, whitespace: true, message: '请填写' + label }] : undefined}>
          <Input maxLength={maxLength} placeholder={placeholder || '请输入' + label} />
        </Form.Item>)}
      </Form>
    </Modal>
  </>;
}
