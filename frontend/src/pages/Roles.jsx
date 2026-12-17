/** 角色与权限配置页面。 */
import React, { useEffect, useMemo, useState } from 'react';
import { Button, Card, Checkbox, Dropdown, Empty, Form, Input, Menu, Modal, Radio, Space, Switch, Table, Tag, Tree, Typography, message } from 'antd';
import { MoreOutlined, PlusOutlined, TeamOutlined } from '@ant-design/icons';
import { api, reportRequestError } from '../services/api';

/** 实现此模块的界面或数据处理逻辑；关键参数：rows、keyword、root。 */
function toTree(rows, keyword = '', root = null) {
  const groups = new Map();
  const byId = new Map();
  (rows || []).forEach((row) => {
    if (keyword && !row.name.toLowerCase().includes(keyword.toLowerCase()) && !String(row.code || '').toLowerCase().includes(keyword.toLowerCase())) return;
    byId.set(row.id, { title: row.name, key: row.id, children: [] });
    if (!groups.has(row.accountSetCode)) groups.set(row.accountSetCode, { title: row.accountSetName, key: 'book:' + row.accountSetCode, selectable: false, children: [] });
  });
  (rows || []).forEach((row) => {
    const item = byId.get(row.id);
    if (!item) return;
    const parent = (row.parentId && byId.get(row.parentId)) || groups.get(row.accountSetCode);
    if (parent) parent.children.push(item);
  });
  const groupNodes = [...groups.values()].filter((group) => group.children.length);
  if (!root) return groupNodes;
  return [{ title: root.name, key: root.id, selectable: false, children: groupNodes }];
}

/** 实现此模块的界面或数据处理逻辑；关键参数：{ value、onChange、treeData }。 */
function ScopeEditor({ value, onChange, treeData }) {
  const [search, setSearch] = useState('');
  const scope = value || { type: 'department', departments: [] };
  /** 实现此模块的界面或数据处理逻辑；关键参数：patch。 */
  const set = (patch) => onChange({ ...scope, ...patch });
  /** 实现此模块的界面或数据处理逻辑；关键参数：items。 */
  const filterTree = (items) => (items || []).map((item) => ({ ...item, children: filterTree(item.children) }))
    .filter((item) => !search.trim() || String(item.title).toLowerCase().includes(search.trim().toLowerCase()) || item.children?.length);
  const rootKey = treeData?.[0] && !String(treeData[0].key).startsWith('book:') ? treeData[0].key : null;
  return <>
    <Radio.Group value={scope.type} onChange={(event) => set({ type: event.target.value })} className="role-scope-options">
      <Radio value="department">本部门 + 本门店 <Tag>默认</Tag></Radio>
      <Radio value="children">所在组织及下级组织</Radio>
      <Radio value="selected">指定组织</Radio>
      <Radio value="organization">全部组织</Radio>
    </Radio.Group>
    {scope.type === 'selected' && <div className="role-org-section">
      <Input allowClear value={search} placeholder="输入门店或部门" onChange={(event) => setSearch(event.target.value)} />
      <div className="role-org-picker"><Tree checkable selectable={false} defaultExpandAll treeData={filterTree(treeData)} checkedKeys={scope.departments || []}
        onCheck={(keys) => set({ departments: keys.filter((key) => !String(key).startsWith('book:') && key !== rootKey) })} /></div>
      <small>已选 <b>{scope.departments?.length || 0}</b> 个组织</small>
    </div>}
    <div className="role-scope-help">默认“本部门 + 本门店”：只处理本人所在部门或门店的单据；“所在组织及下级组织”：可处理本组织及全部下级；“指定组织”：手动选择门店或部门。</div>
  </>;
}

const EMPTY_MEMBER_QUERY = { name: '', department: '' };
const personOrgLabel = (person) => person.orgName || person.orgId || '';

export default function Roles() {
  const [roles, setRoles] = useState([]);
  const [staff, setStaff] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [organizationRoot, setOrganizationRoot] = useState(null);
  const [staffLoaded, setStaffLoaded] = useState(false);
  const [departmentsLoaded, setDepartmentsLoaded] = useState(false);
  const [activeId, setActiveId] = useState('');
  const [members, setMembers] = useState([]);
  const [selected, setSelected] = useState([]);
  const [query, setQuery] = useState(EMPTY_MEMBER_QUERY);
  const [assignName, setAssignName] = useState('');
  const [assignDept, setAssignDept] = useState('');
  const [assignSelected, setAssignSelected] = useState([]);
  const [dialog, setDialog] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [form] = Form.useForm();
  const [assignForm] = Form.useForm();
  const treeData = useMemo(() => toTree(departments, '', organizationRoot), [departments, organizationRoot]);
  const active = roles.find((role) => role.id === activeId);

  /** 读取或请求数据；关键参数：preferredId。 */
  const load = async (preferredId) => {
    setLoading(true);
    try {
      const roleResult = await api.listRoles({ pageNum: 1, pageSize: 100 });
      // 角色列表接口已批量附带成员，无需再逐角色请求成员分页。
      const hydratedRoles = (roleResult?.records || []).map((role) => ({
        ...role, members: Array.isArray(role.members) ? role.members : [],
      }));
      setRoles(hydratedRoles);
      const nextId = preferredId || hydratedRoles.find((role) => role.id === activeId)?.id || hydratedRoles[0]?.id || '';
      setActiveId(nextId);
      const nextRole = hydratedRoles.find((role) => role.id === nextId);
      setMembers(nextRole?.members || []); setSelected([]);
    } catch (failure) { reportRequestError(failure, '角色和人员数据加载失败'); }
    finally { setLoading(false); }
  };
  useEffect(() => { load(); }, []);

  /** 实现此模块的界面或数据处理逻辑；关键参数：role。 */
  const selectRole = (role) => {
    setActiveId(role.id); setMembers(role.members || []); setSelected([]); setQuery(EMPTY_MEMBER_QUERY);
  };
  /** 实现此模块的界面或数据处理逻辑；关键参数：mode、role。 */
  const openRole = (mode, role) => {
    form.resetFields();
    form.setFieldsValue(role ? { ...role, enabled: role.enabled !== false } : { enabled: true });
    setDialog({ mode, role });
  };
  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const commitRole = async () => {
    if (dialog.mode === 'delete') {
      setBusy(true);
      try { await api.deleteRole(dialog.role.id); message.success('角色已删除'); setDialog(null); await load(); }
      catch (failure) { reportRequestError(failure); } finally { setBusy(false); }
      return;
    }
    let values; try { values = await form.validateFields(); } catch { return; }
    setBusy(true);
    try {
      const result = dialog.role ? await api.updateRole(dialog.role.id, values) : await api.createRole(values);
      message.success(dialog.role ? '角色信息已更新' : '角色已创建'); setDialog(null); await load(result.id);
    } catch (failure) { reportRequestError(failure); } finally { setBusy(false); }
  };
  const loadOrgOptions = async () => {
    if (departmentsLoaded) return;
    const [departmentRows, organization] = await Promise.all([
      api.listDepartments(), api.listOrganizationTree().catch(() => null),
    ]);
    setDepartments(departmentRows || []);
    setOrganizationRoot(organization?.root || null);
    setDepartmentsLoaded(true);
  };
  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const openAssign = async () => {
    let staffRows = staff;
    try {
      const [rows] = await Promise.all([staffLoaded ? null : api.listStaffOptions(), loadOrgOptions()]);
      if (!staffLoaded) { staffRows = rows || []; setStaff(staffRows); setStaffLoaded(true); }
    } catch (failure) { reportRequestError(failure); return; }
    const current = new Set(members.map((member) => member.staffId));
    const available = staffRows.filter((person) => !['5', '6'].includes(String(person.empSts)) && !current.has(person.id));
    assignForm.resetFields();
    assignForm.setFieldsValue({ scope: { type: 'department', departments: [] } });
    setAssignName('');
    setAssignDept('');
    setAssignSelected([]);
    setDialog({ mode: 'assign', available });
  };
  /** 勾选/取消分配人员（独立于搜索与筛选状态，多次搜索不丢失已选项）。 */
  const toggleAssignPerson = (id, checked) => {
    setAssignSelected((current) => checked
      ? (current.includes(id) ? current : [...current, id])
      : current.filter((item) => item !== id));
  };
  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const commitAssign = async () => {
    let values; try { values = await assignForm.validateFields(); } catch { return; }
    if (!assignSelected.length) { message.warning('请选择至少一位人员'); return; }
    setBusy(true);
    try { await api.assignRoleMembers(activeId, { userIds: assignSelected, scope: values.scope }); message.success('已分配 ' + assignSelected.length + ' 位成员'); setDialog(null); await load(activeId); }
    catch (failure) { reportRequestError(failure); } finally { setBusy(false); }
  };
  /** 实现此模块的界面或数据处理逻辑；关键参数：member。 */
  const editScope = async (member) => {
    try { await loadOrgOptions(); }
    catch (failure) { reportRequestError(failure); return; }
    assignForm.resetFields(); assignForm.setFieldsValue({ scope: member.scope || { type: 'department', departments: [] } });
    setDialog({ mode: 'scope', member });
  };
  /** 提交或保存数据；无输入参数。 */
  const saveScope = async () => {
    let values; try { values = await assignForm.validateFields(); } catch { return; }
    setBusy(true);
    try { await api.updateRoleMember(activeId, dialog.member.memberId || dialog.member.id, { scope: values.scope }); message.success('数据范围已更新'); setDialog(null); await load(activeId); }
    catch (failure) { reportRequestError(failure); } finally { setBusy(false); }
  };
  /** 实现此模块的界面或数据处理逻辑；关键参数：ids。 */
  const removeMembers = (ids) => {
    if (!ids.length) { message.info('请先选择要删除的用户'); return; }
    Modal.confirm({ title: '删除已分配用户', content: '确认从“' + active?.name + '”中移除选中的 ' + ids.length + ' 位用户吗？', okText: '确认删除', okButtonProps: { danger: true }, cancelText: '取消', onOk: async () => {
      setBusy(true);
      try { await api.removeRoleMembers(activeId, ids); message.success('已移除 ' + ids.length + ' 位成员'); await load(activeId); }
      catch (failure) { reportRequestError(failure); }
      finally { setBusy(false); }
    } });
  };

  const assignAvailablePeople = useMemo(() => {
    const name = assignName.trim().toLowerCase();
    const dept = assignDept.trim().toLowerCase();
    return (dialog?.available || []).filter((person) =>
      String(person.name || '').toLowerCase().includes(name)
      && String(personOrgLabel(person)).toLowerCase().includes(dept));
  }, [dialog?.available, assignName, assignDept]);
  const assignSelectedPeople = useMemo(() => {
    const byId = new Map((dialog?.available || []).map((person) => [person.id, person]));
    return assignSelected.map((id) => byId.get(id)).filter(Boolean);
  }, [assignSelected, dialog?.available]);

  const visibleMembers = members.filter((member) => {
    const nameKeyword = query.name.trim().toLowerCase();
    const departmentKeyword = query.department.trim().toLowerCase();
    return String(member.name || '').toLowerCase().includes(nameKeyword)
      && String(member.department || '').toLowerCase().includes(departmentKeyword);
  });
  /** 实现此模块的界面或数据处理逻辑；关键参数：member。 */
  const scopeName = (member) => ({ department: '本部门 + 本门店', children: '所在组织及下级组织', selected: '指定组织', organization: '全部组织' }[member.scope?.type] || '本部门 + 本门店');
  const columns = [
    { title: '姓名', dataIndex: 'name', width: 140, render: (value) => <span className="role-member-name">{value}</span> },
    { title: '所属部门', dataIndex: 'department', render: (value) => value || '—' },
    { title: '管理范围', key: 'scope', width: 170, render: (_, member) => scopeName(member) },
    { title: '操作', key: 'action', width: 135, render: (_, member) => <Space className="table-actions" size={12}>
      <Button type="link" onClick={() => editScope(member)}>权限范围</Button>
      <Button type="link" danger onClick={() => removeMembers([member.memberId || member.id])}>删除</Button>
    </Space> },
  ];

  return <>
    <div className="page-heading config-page-heading"><Typography.Title level={3}>角色管理</Typography.Title></div>
    <Card className="role-management-card" title={<span className="role-panel-heading"><TeamOutlined /> 角色管理</span>} bodyStyle={{ padding: 0 }}>
      <div className="role-management-layout">
        <aside className="role-sidebar">
          <Button className="role-add-button" icon={<PlusOutlined />} onClick={() => openRole('create')}>添加角色</Button>
          <div className="role-list">
            {roles.map((role) => <div key={role.id} className={'role-list-item' + (role.id === activeId ? ' active' : '')} onClick={() => selectRole(role)}>
              <div className="role-list-item-text"><b>{role.name}</b>{role.id === activeId && <Tag color={role.enabled === false ? 'default' : 'green'}>{role.enabled === false ? '停用' : '生效'}</Tag>}</div>
              <Dropdown trigger={['click']} overlay={<Menu onClick={({ key }) => key === 'rename' ? openRole('edit', role) : setDialog({ mode: 'delete', role })}>
                <Menu.Item key="rename">重命名</Menu.Item><Menu.Item danger key="delete">删除</Menu.Item>
              </Menu>}><Button type="text" className="role-more" aria-label={'管理' + role.name} onClick={(event) => event.stopPropagation()}><MoreOutlined /></Button></Dropdown>
            </div>)}
            {!roles.length && !loading && <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="还没有角色" />}
          </div>
        </aside>
        <section className="role-content">
          {active ? <>
            <div className="role-profile">
              <div><div className="role-profile-title">{active.name} <Tag color={active.enabled === false ? 'default' : 'green'}>{active.enabled === false ? '停用' : '生效'}</Tag></div>
                <p>角色简介：{active.description || '为分配到此角色的用户配置审批权限和组织范围。'}</p></div>
              <Typography.Text type="secondary">{active.members?.length || members.length} 位成员</Typography.Text>
            </div>
            <div className="role-search-row">
              <Input allowClear placeholder="姓名" value={query.name} onChange={(event) => setQuery((current) => ({ ...current, name: event.target.value }))} style={{ width: 150 }} />
              <Input allowClear placeholder="所属部门" value={query.department} onChange={(event) => setQuery((current) => ({ ...current, department: event.target.value }))} style={{ width: 180 }} />
              <span className="role-toolbar-spacer" />
              <Button disabled={!selected.length || busy} onClick={() => removeMembers(selected)}>批量删除</Button>
              <Button type="primary" disabled={!active || busy} onClick={openAssign}>分配用户</Button>
            </div>
            <Table className="role-member-table" tableLayout="fixed" loading={loading || busy} size="middle" rowKey={(row) => row.memberId || row.id} columns={columns} dataSource={visibleMembers}
              rowSelection={{ selectedRowKeys: selected, onChange: setSelected }} pagination={{ pageSize: 8, showTotal: (total) => '共 ' + total + ' 条记录' }} locale={{ emptyText: '该角色暂未分配用户' }} />
          </> : <Empty description="请选择角色" />}
        </section>
      </div>
    </Card>

    <Modal visible={!!dialog && ['create', 'edit', 'delete'].includes(dialog.mode)} width={480} title={dialog?.mode === 'delete' ? '删除角色' : dialog?.role ? '角色设置' : '新增角色'}
      onCancel={() => !busy && setDialog(null)} onOk={commitRole} confirmLoading={busy} okButtonProps={{ danger: dialog?.mode === 'delete' }} okText={dialog?.mode === 'delete' ? '删除' : '确定'} cancelText="取消">
      {dialog?.mode === 'delete' ? <p>确认删除“{dialog.role?.name}”及其用户分配吗？</p> : <Form form={form} layout="horizontal" labelCol={{ span: 4 }} wrapperCol={{ span: 20 }}>
        <Form.Item name="name" label="角色名称" rules={[{ required: true, message: '请输入角色名称' }]}><Input maxLength={40} placeholder="请输入" /></Form.Item>
        <Form.Item name="description" label="角色简介"><Input.TextArea rows={3} maxLength={200} placeholder="请输入" /></Form.Item>
        {!dialog?.role && <Form.Item name="code" label="角色编码"><Input maxLength={40} placeholder="可留空自动生成" /></Form.Item>}
        <Form.Item name="enabled" label="生效角色" valuePropName="checked"><Switch /></Form.Item>
        <Typography.Text type="secondary" className="role-dialog-note">角色只定义权限能力，不绑定部门；保存后可在“分配用户”里选择人员并设置管理范围。</Typography.Text>
      </Form>}
    </Modal>
    <Modal className="role-assign-modal" width={700} visible={dialog?.mode === 'assign'} title={'分配用户　·　' + (active?.name || '')}
      onCancel={() => !busy && setDialog(null)} onOk={commitAssign} confirmLoading={busy} okText="确定" cancelText="取消">
      <Form form={assignForm} layout="vertical">
        {!!dialog?.available?.length && <div className="role-assign-filters">
          <Input allowClear value={assignName} placeholder="姓名" onChange={(event) => setAssignName(event.target.value)} />
          <Input allowClear value={assignDept} placeholder="所属部门" onChange={(event) => setAssignDept(event.target.value)} />
        </div>}
        <div className="role-assign-block">
          <div className="role-assign-label">选择人员（可多选）</div>
          {assignAvailablePeople.length
            ? <div className="role-user-grid">{assignAvailablePeople.map((person) => <Checkbox key={person.id}
              checked={assignSelected.includes(person.id)}
              onChange={(event) => toggleAssignPerson(person.id, event.target.checked)}>
              <b>{person.name}</b><span className="muted"> {personOrgLabel(person)}</span>
            </Checkbox>)}</div>
            : <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={dialog?.available?.length ? '没有匹配的人员' : '暂无可分配人员'} />}
        </div>
        {!!dialog?.available?.length && <div className="role-assign-block">
          <div className="role-assign-label">已选人员 <b>{assignSelectedPeople.length}</b> 人</div>
          <div className="role-assign-selected-box">
            {assignSelectedPeople.length
              ? <div className="role-assign-selected-list">{assignSelectedPeople.map((person) => <Tag key={person.id}
                closable onClose={() => toggleAssignPerson(person.id, false)}>
                <b>{person.name}</b>{personOrgLabel(person) && <span className="muted"> {personOrgLabel(person)}</span>}
              </Tag>)}</div>
              : <span className="role-assign-selected-empty">暂未选择人员</span>}
          </div>
        </div>}
        {!!dialog?.available?.length && <Form.Item name="scope" label="权限范围"><ScopeEditor treeData={treeData} /></Form.Item>}
      </Form>
      {!dialog?.available?.length && <Empty description="所有在职人员都已分配到此角色" />}
    </Modal>
    <Modal className="role-scope-modal" width={560} visible={dialog?.mode === 'scope'} title={'权限范围　·　' + (dialog?.member?.name || '') + '　·　' + (active?.name || '')}
      onCancel={() => !busy && setDialog(null)} onOk={saveScope} confirmLoading={busy} okText="保存" cancelText="取消">
      <Form form={assignForm} layout="vertical"><Form.Item name="scope" label="管理范围"><ScopeEditor treeData={treeData} /></Form.Item></Form>
    </Modal>
  </>;
}
