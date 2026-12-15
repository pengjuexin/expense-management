/** 单据、流程和关联事前审批配置页面。 */
import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Button, Card, Checkbox, Dropdown, Empty, Form, Input, InputNumber, Menu, Modal, Radio, Select, Slider, Space, Switch, Table, Tabs, Tag, Tree, Typography, message } from 'antd';
import { ArrowDownOutlined, ArrowUpOutlined, BranchesOutlined, DeleteOutlined, DownOutlined, FileTextOutlined, FolderOpenOutlined, PaperClipOutlined, PlayCircleFilled, PlusOutlined, ProfileOutlined, SettingOutlined, TeamOutlined, UserOutlined } from '@ant-design/icons';
import moment from 'moment';
import { api, reportRequestError, request } from '../services/api';
import { documentFamilies, findConfigNode, flattenConfigForms } from '../services/configSeed';
import DateField from '../components/DateField';

const componentTypes = [
  ['text', '单行文本输入'], ['textarea', '多行文本输入'], ['number', '数字输入框'], ['amount', '金额输入框'],
  ['date', '日期时间选择'], ['select', '下拉选择'], ['file', '上传附件'], ['table', '表格'],
];
const dictionaries = ['费用类型', '所属部门', '账套类别', '角色'];
const conditionFields = ['金额', '费用类型', '所属部门', '账套'];
const operators = ['大于', '大于等于', '小于', '小于等于', '等于', '不等于', '包含'];
/** 实现此模块的界面或数据处理逻辑；关键参数：family。 */
const familyLabel = (family) => documentFamilies.find((item) => item.value === family)?.label || '单据';
const ledgerSubjectName = (subject) => subject?.subjectFullName || subject?.name || '';
/** 实现此模块的界面或数据处理逻辑；关键参数：value。 */
const slug = (value) => String(value || '').toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '').slice(0, 28) || 'item';
/** 实现此模块的界面或数据处理逻辑；关键参数：name。 */
const idFor = (name) => slug(name) + '-' + Date.now().toString(36) + Math.random().toString(36).slice(2, 5);
/** 实现此模块的界面或数据处理逻辑；关键参数：{ value、className。 */
function MappingCell({ value, className = '' }) {
  const text = value == null || value === '' ? '—' : String(value);
  return <span title={text} className={'account-mapping-cell-ellipsis ' + className}>{text}</span>;
}
/** 实现此模块的界面或数据处理逻辑；关键参数：nodes、id、updater。 */
const updateNode = (nodes, id, updater) => (nodes || []).map((node) => String(node.id) === String(id)
  ? updater({ ...node }) : { ...node, ...(node.children ? { children: updateNode(node.children, id, updater) } : {}) });
/** 实现此模块的界面或数据处理逻辑；关键参数：nodes、id。 */
const removeNode = (nodes, id) => (nodes || []).filter((node) => String(node.id) !== String(id))
  .map((node) => ({ ...node, ...(node.children ? { children: removeNode(node.children, id) } : {}) }));
/** 实现此模块的界面或数据处理逻辑；关键参数：nodes、id、addition。 */
const appendTo = (nodes, id, addition) => (nodes || []).map((node) => String(node.id) === String(id)
  ? { ...node, children: [...(node.children || []), addition] } : { ...node, ...(node.children ? { children: appendTo(node.children, id, addition) } : {}) });
/** 实现此模块的界面或数据处理逻辑；关键参数：nodes、id。 */
function findNodeById(nodes, id) { return findConfigNode(nodes, id); }
/** 实现此模块的界面或数据处理逻辑；关键参数：nodes、family、parentEnabled。 */
function enabledFormOptions(nodes, family, parentEnabled = true) {
  return (nodes || []).flatMap((item) => {
    const enabled = parentEnabled && item.enabled !== false;
    if (!enabled) return [];
    if (item.kind === 'form') return item.family === family
      ? [{ value: item.formId || item.id, label: item.name }]
      : [];
    return enabledFormOptions(item.children, family, enabled);
  });
}

/** 实现此模块的界面或数据处理逻辑；关键参数：config、preapproval。 */
function normalizeGroups(config, preapproval = false) {
  const source = config?.groups?.length ? config.groups : (preapproval ? [] : [{ id: 'group-main', name: '申请信息', fields: config?.schema?.fields || [] }]);
  return source.map((group, index) => ({ ...group, id: group.id || 'group-' + index,
    fields: (group.fields || group.cols || []).map((field, fieldIndex) => ({
      ...field,
      key: field.key || field[4] || 'field_' + index + '_' + fieldIndex,
      label: field.label || field[0] || '未命名字段',
      type: ({ in: 'text', ta: 'textarea', num: 'number', amt: 'amount', sel: 'select' })[field.type || field[1]] || field.type || 'text',
      placeholder: field.placeholder || (typeof field[2] === 'string' ? field[2] : ''),
      options: field.options || (Array.isArray(field[2]) ? field[2] : []),
      required: field.required ?? field[3] ?? false,
      width: field.width || field[5] || 12,
      dataSource: field.dataSource || field[7] || 'static',
      dictionary: field.dictionary || field[8] || '费用类型',
    })),
  }));
}
/** 实现此模块的界面或数据处理逻辑；关键参数：config、family。 */
function normalizeForm(config, family) {
  const groups = normalizeGroups(config, family === 'PREAPPROVAL');
  const groupedFields = groups.flatMap((group) => group.fields);
  const groupedKeys = new Set(groupedFields.map((field) => field.key));
  const fields = [...(config.schema?.fields || []).filter((field) => !groupedKeys.has(field.key)), ...groupedFields];
  return { ...config, groups, schema: { ...(config.schema || {}), fields } };
}
/** 实现此模块的界面或数据处理逻辑；关键参数：flow。 */
function normalizeFlow(flow) {
  const nodes = flow?.nodes || [];
  return { ...flow, nodes: nodes.map((node, index) => ({ ...node, id: node.id || 'flow-node-' + index })) };
}

export default function Rules() {
  const [catalog, setCatalog] = useState([]);
  const [templates, setTemplates] = useState([]);
  const [roles, setRoles] = useState([]);
  const [ledgerSubjects, setLedgerSubjects] = useState([]);
  const [selectedId, setSelectedId] = useState('');
  const [tab, setTab] = useState('basic');
  const [search, setSearch] = useState('');
  const [dialog, setDialog] = useState(null);
  const [designer, setDesigner] = useState(null);
  const [loading, setLoading] = useState(true);
  const [savingConfig, setSavingConfig] = useState(false);
  const [dirty, setDirty] = useState(false);
  const [nameForm] = Form.useForm();
  const [mappingForm] = Form.useForm();
  const mappingAuxiliaryRef = useRef([]);
  const [designerData, setDesignerData] = useState(null);
  const [flowRoles, setFlowRoles] = useState([]);
  const [templateName, setTemplateName] = useState('');
  const [savingTemplate, setSavingTemplate] = useState(false);
  const [mappingModalVisible, setMappingModalVisible] = useState(false);
  const [editingMappingIndex, setEditingMappingIndex] = useState(null);
  const [subjectQuery, setSubjectQuery] = useState('');
  const [mappingListQuery, setMappingListQuery] = useState('');
  const saveTimer = useRef(null);
  const catalogRevision = useRef(0);
  const loaded = useRef(false);
  const selectedRef = findNodeById(catalog, selectedId);
  const node = selectedRef?.node;
  const path = selectedRef?.ancestors?.map((item) => item.name).join(' / ') || '';
  const configFamily = node?.family || selectedRef?.ancestors?.[0]?.family || selectedRef?.ancestors?.[0]?.id;
  const preapprovalFormOptions = enabledFormOptions(catalog, 'PREAPPROVAL');
  const selectedPreapprovalFormIds = Array.isArray(node?.other?.preapprovalFormIds)
    ? node.other.preapprovalFormIds
    : [];
  /** 提交或保存数据；关键参数：next。 */
  const saveCatalogImmediately = async (next) => {
    clearTimeout(saveTimer.current);
    await api.saveConfigCatalog(next);
  };

  useEffect(() => {
    let active = true;
    Promise.all([api.getConfigCatalog(), api.listConfigTemplates(), api.listRoleOptions()])
      .then(([tree, formTemplates, roleRows]) => {
        if (!active) return;
        setCatalog(tree || []); setTemplates(formTemplates || []); setRoles(roleRows || []);
        const forms = flattenConfigForms(tree || []); setSelectedId(forms[0]?.id || tree?.[0]?.id || '');
        loaded.current = true;
      })
      .catch((failure) => { if (active) reportRequestError(failure, '业务管理数据加载失败'); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; clearTimeout(saveTimer.current); };
  }, []);

  // 账簿科目（600+ 条）只在打开科目映射弹窗时按需加载，避免拖慢业务管理页打开。
  const ledgerSubjectsRef = useRef([]);
  const ledgerSubjectsPromise = useRef(null);
  /** 按需读取账簿科目并缓存；并发调用复用同一个请求。 */
  const ensureLedgerSubjects = async () => {
    if (ledgerSubjectsRef.current.length) return ledgerSubjectsRef.current;
    if (!ledgerSubjectsPromise.current) {
      ledgerSubjectsPromise.current = api.getLedgerSubjects().then((rows) => {
        const list = rows || [];
        ledgerSubjectsRef.current = list;
        setLedgerSubjects(list);
        return list;
      }).catch((failure) => {
        ledgerSubjectsPromise.current = null;
        throw failure;
      });
    }
    return ledgerSubjectsPromise.current;
  };

  useEffect(() => {
    if (!loaded.current || !dirty) return undefined;
    clearTimeout(saveTimer.current);
    const revision = catalogRevision.current;
    saveTimer.current = setTimeout(async () => {
      try {
        await saveCatalogImmediately(catalog);
        if (revision === catalogRevision.current) setDirty(false);
      } catch (failure) { reportRequestError(failure, '配置保存失败'); }
    }, 450);
    return () => clearTimeout(saveTimer.current);
  }, [catalog, dirty]);

  useEffect(() => { setMappingListQuery(''); }, [selectedId]);

  /** 提交或保存数据；关键参数：next。 */
  const saveCatalogChange = (next) => { catalogRevision.current += 1; setCatalog(next); setDirty(true); };
  /** 实现此模块的界面或数据处理逻辑；关键参数：id、updater。 */
  /** 实现此模块的界面或数据处理逻辑；关键参数：field、value。 */
  const persistNodeSettings = async (settings, updater) => {
    clearTimeout(saveTimer.current);
    catalogRevision.current += 1;
    setSavingConfig(true);
    try {
      if (dirty) { await saveCatalogImmediately(catalog); setDirty(false); }
      await api.updateConfigCatalogNodeSettings(node.id, settings);
      setCatalog(updateNode(catalog, node.id, updater));
      setDirty(false);
      return true;
    } catch (failure) { reportRequestError(failure, '节点设置保存失败'); }
    finally { setSavingConfig(false); }
  };
  const setField = (field, value) => persistNodeSettings({ [field]: value }, (current) => ({ ...current, [field]: value }));
  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const currentContainer = () => {
    if (!selectedRef) return catalog[0]?.id;
    if (node.kind !== 'form') return node.id;
    return selectedRef.ancestors.at(-2)?.id || node.family;
  };
  /** 实现此模块的界面或数据处理逻辑；关键参数：key、checked。 */
  const changeOtherOption = (key, checked) => {
    if (key === 'needDetail' && !checked && (node?.accountMappings || []).some((mapping) =>
      (mapping.auxiliaryAccounting || mapping.auxiliary || []).some((value) => value === '银行账号' || value === '银行卡'))) {
      message.warning('科目映射已勾选银行账号，请先取消该辅助核算，再关闭关联付款');
      return;
    }
    const other = { ...(node.other || {}), [key]: checked };
    if (key === 'requirePreapproval' && checked && !Array.isArray(other.preapprovalFormIds)) {
      other.preapprovalFormIds = [];
    }
    if (key === 'requirePreapproval' && !checked) other.projectBudgetControl = false;
    const patch = { [key]: checked };
    if (key === 'requirePreapproval' && !checked) patch.projectBudgetControl = false;
    return persistNodeSettings(patch, (current) => ({ ...current, other }));
  };
  /** 实现此模块的界面或数据处理逻辑；关键参数：formIds。 */
  const changePreapprovalFormIds = (formIds) => persistNodeSettings({ preapprovalFormIds: formIds }, (current) => ({
    ...current, other: { ...(current.other || {}), preapprovalFormIds: formIds },
  }));

  /** 实现此模块的界面或数据处理逻辑；关键参数：mode、target。 */
  const openNameDialog = (mode, target = node) => {
    nameForm.resetFields();
    if (mode === 'rename') nameForm.setFieldsValue({ name: target.name });
    if (mode === 'add-form') nameForm.setFieldsValue({ name: '新建表单' });
    if (mode === 'add-folder') nameForm.setFieldsValue({ name: '新建文件夹' });
    const targetPath = findNodeById(catalog, target?.id)?.ancestors || [];
    setDialog({ mode, node: target, containerId: target?.kind === 'form' ? targetPath.at(-2)?.id : target?.id });
  };
  /** 提交或保存数据；无输入参数。 */
  const submitNodeDialog = async () => {
    let values; try { values = await nameForm.validateFields(); } catch { return; }
    const mode = dialog.mode;
    if (mode === 'rename') {
      const renamed = String(values.name || '').trim();
      if (!renamed || renamed === dialog.node.name) { setDialog(null); return; }
      clearTimeout(saveTimer.current);
      setSavingConfig(true);
      try {
        if (dirty) { await saveCatalogImmediately(catalog); setDirty(false); }
        await api.renameConfigCatalogNode(dialog.node.id, renamed);
        catalogRevision.current += 1;
        setCatalog(updateNode(catalog, dialog.node.id, (current) => ({ ...current, name: renamed })));
        setDialog(null);
      } catch (failure) { reportRequestError(failure, '菜单或表单重命名失败'); }
      finally { setSavingConfig(false); }
      return;
    }
    if (mode === 'add-folder' || mode === 'add-form') {
      const parentPath = findNodeById(catalog, dialog.node?.id)?.ancestors || [];
      const familyRoot = parentPath[0];
      const family = familyRoot?.family || familyRoot?.id || node?.family;
      const newId = idFor(values.name);
      const addition = mode === 'add-folder'
        ? { id: newId, name: values.name, kind: 'folder', family, enabled: true, ownForm: true, ownFlow: true, children: [] }
        : { id: newId, name: values.name, kind: 'form', family, formId: newId, enabled: true,
          status: '已发布', ownForm: true, ownFlow: true, other: {
            needInvoice: ['REIMBURSEMENT', 'ADVANCE', 'LOAN'].includes(family),
            needDetail: ['REIMBURSEMENT', 'ADVANCE', 'LOAN'].includes(family),
            needApplicationContent: ['REIMBURSEMENT', 'ADVANCE', 'LOAN'].includes(family),
            requirePreapproval: ['REIMBURSEMENT', 'ADVANCE'].includes(family), projectBudgetControl: false,
          }, accountMappings: [] };
      saveCatalogChange(appendTo(catalog, dialog.containerId || currentContainer(), addition)); setSelectedId(newId); setTab('basic'); setDialog(null); return;
    }
  };
  /** 提交或保存数据；关键参数：targetId、kind、value。 */
  const saveOwnedConfig = async (targetId, kind, value) => {
    const target = findNodeById(catalog, targetId)?.node;
    if (!target) throw new Error('配置项不存在');
    clearTimeout(saveTimer.current);
    if (dirty) { await saveCatalogImmediately(catalog); setDirty(false); }
    const isForm = kind === 'form';
    const configId = target.formId || target.id;
    const pointerKey = isForm ? 'formConfigId' : 'flowConfigId';
    const result = await request('/admin/config/' + (isForm ? 'forms' : 'flows') + '/' + encodeURIComponent(configId) + '/publish', {
      method: 'POST', body: JSON.stringify(value),
    });
    const next = updateNode(catalog, targetId, (current) => ({
      ...current,
      [pointerKey]: result?.versionId ?? current[pointerKey],
      ...(isForm && current.kind === 'form' ? { status: '已发布' } : {}),
      formDraft: undefined,
      flowDraft: undefined,
    }));
    setCatalog(next);
  };

  /** 处理用户操作；关键参数：kind、inherit。 */
  const handleInheritance = async (kind, inherit) => {
    const ownKey = kind === 'form' ? 'ownForm' : 'ownFlow';
    const pointerKey = kind === 'form' ? 'formConfigId' : 'flowConfigId';
    setSavingConfig(true);
    try {
      const saved = await persistNodeSettings({ [ownKey]: !inherit }, (current) => ({
        ...current,
        [ownKey]: !inherit,
        ...(inherit ? { [pointerKey]: null } : {}),
      }));
      if (saved) message.success(inherit ? '已切换为继承上级配置' : '已切换为使用独立配置');
      } catch (failure) { reportRequestError(failure, '保存配置失败'); }
    finally { setSavingConfig(false); }
  };
  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const openFormDesigner = async () => {
    const raw = await api.getOwnForm(node.formId || node.id);
    setDesignerData(normalizeForm(raw, configFamily)); setDesigner({ type: 'form', nodeId: node.id, family: configFamily, isFolder: node.kind === 'folder' });
  };
  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const openFlowDesigner = async () => {
    const raw = await api.getOwnFlow(node.formId || node.id);
    setDesignerData(normalizeFlow(raw)); setDesigner({ type: 'flow', nodeId: node.id, family: configFamily });
  };
  /** 提交或保存数据；关键参数：value。 */
  const saveDesigner = async (value) => {
    const type = designer.type;
    setSavingConfig(true);
    try {
      await saveOwnedConfig(designer.nodeId, type, value);
      setDesigner(null); setDesignerData(null);
      const savedNode = findNodeById(catalog, designer.nodeId)?.node;
      const inheritanceKey = type === 'form' ? 'ownForm' : 'ownFlow';
      const inherited = savedNode?.[inheritanceKey] == null
        ? savedNode?.kind === 'folder'
        : savedNode[inheritanceKey] === false;
      message.success(inherited ? '独立配置已保存，当前仍按继承链生效' : '独立配置已保存并生效');
    } catch (failure) { reportRequestError(failure, '配置保存失败'); }
    finally { setSavingConfig(false); }
  };
  /** 提交或保存数据；关键参数：group、formId。 */
  const saveAsTemplate = async (group, formId) => {
    const clean = templateName.trim(); if (!clean) { message.warning('请输入模板名称'); return; }
    const created = { id: idFor(clean), name: clean, formId, fields: group.fields.map(({ key, ...field }) => ({ ...field })) };
    const next = [...templates, created];
    setSavingTemplate(true);
    try { await api.saveConfigTemplates(next); setTemplates(next); setTemplateName(''); setDialog(null); message.success('模板已加入分组模板库'); }
    catch (failure) { reportRequestError(failure); }
    finally { setSavingTemplate(false); }
  };
  /** 实现此模块的界面或数据处理逻辑；关键参数：template。 */
  const deleteTemplate = (template) => Modal.confirm({ title: '删除分组模板', content: '确认删除“' + template.name + '”模板吗？', okText: '删除', okButtonProps: { danger: true }, cancelText: '取消', onOk: async () => {
    const next = templates.filter((item) => item.id !== template.id);
    try { await api.saveConfigTemplates(next); setTemplates(next); message.success('模板已删除'); }
    catch (failure) { reportRequestError(failure, '模板删除失败'); }
  } });
  /** 实现此模块的界面或数据处理逻辑；关键参数：items、text。 */
  const matchesTree = (items, text) => (items || []).flatMap((item) => {
    const children = matchesTree(item.children, text);
    return item.name.toLowerCase().includes(text.toLowerCase()) || children.length ? [{ ...item, children }] : [];
  });
  const visibleTree = useMemo(() => search.trim() ? matchesTree(catalog, search.trim()) : catalog, [catalog, search]);
  /** 实现此模块的界面或数据处理逻辑；关键参数：items。 */
  const treeData = (items) => (items || []).map((item) => ({ key: item.id, title: <div className="config-tree-title">
    <span className="config-tree-name">{item.kind === 'form' ? <FileTextOutlined /> : <FolderOpenOutlined />}{item.name}</span>
    {item.enabled === false && <Tag className="config-tree-disabled">停用</Tag>}
    <Dropdown trigger={['click']} overlay={<Menu onClick={({ key }) => {
      setSelectedId(item.id);
      if (key === 'add-folder') openNameDialog('add-folder', item);
      else if (key === 'add-form') openNameDialog('add-form', item);
      else if (key === 'rename') openNameDialog('rename', item);
      else if (key === 'delete') Modal.confirm({ title: '删除配置项', content: '确认删除“' + item.name + '”及其下级配置吗？', okText: '删除', okButtonProps: { danger: true }, cancelText: '取消', onOk: () => { const parent = findNodeById(catalog, item.id)?.ancestors.at(-2)?.id; saveCatalogChange(removeNode(catalog, item.id)); setSelectedId(parent || ''); } });
    }}>
      {item.kind !== 'form' && <Menu.Item key="add-folder">添加文件夹</Menu.Item>}
      {item.kind !== 'form' && <Menu.Item key="add-form">{item.family === 'REIMBURSEMENT' || item.id === 'REIMBURSEMENT' ? '添加费用类型' : '添加单据'}</Menu.Item>}
      <Menu.Item key="rename">重命名</Menu.Item>
      <Menu.Divider /><Menu.Item key="delete" danger disabled={(findNodeById(catalog, item.id)?.ancestors || []).length === 1}>删除</Menu.Item>
    </Menu>}>
      <Button type="text" size="small" className="config-tree-menu" onClick={(event) => event.stopPropagation()}>···</Button>
    </Dropdown>
  </div>, children: treeData(item.children) }));
  const ledgerSubjectByCode = new Map(ledgerSubjects.map((subject) => [subject.code, subject]));
  const accountMappingRows = (node?.accountMappings || []).map((item, index) => ({
    ...item,
    id: item.id || item.mappingId || item.subjectCode + '-' + index,
    sourceIndex: index,
    subjectName: ledgerSubjectName(ledgerSubjectByCode.get(item.subjectCode)) || item.subjectName || '',
    departmentFeeCategory: item.departmentFeeCategory || item.departmentCategory || '',
    auxiliaryAccounting: item.auxiliaryAccounting || item.auxiliary || [],
  }));
  const normalizedMappingQuery = mappingListQuery.trim().toLowerCase();
  const filteredAccountMappingRows = accountMappingRows.filter((mapping) => !normalizedMappingQuery || [
    mapping.subjectCode, mapping.subjectName, mapping.departmentFeeCategory,
  ].some((value) => String(value || '').toLowerCase().includes(normalizedMappingQuery)));
  const subjectSearch = subjectQuery.trim().toLowerCase();
  const subjectOptions = subjectSearch ? ledgerSubjects.filter((subject) => (
    subject.code.toLowerCase().startsWith(subjectSearch) || ledgerSubjectName(subject).toLowerCase().includes(subjectSearch)
  )).slice(0, 40).map((subject) => ({ value: subject.code, label: subject.code + ' · ' + ledgerSubjectName(subject) })) : [];
  const canInherit = (selectedRef?.ancestors?.length || 0) > 1;
  const otherOptions = [
    ['needDetail', '关联付款'],
    ['needApplicationContent', '申请内容'],
    ['needInvoice', '发票校验'],
    ...(configFamily === 'LOAN' ? [] : [['requirePreapproval', '关联事前审批']]),
    ['projectBudgetControl', '启用立项预算控制'],
  ];
  const bankAccountAuxiliaryAllowed = node?.other?.needDetail === true;
  /** 转换或呈现数据；无输入参数。 */
  const renderDesignerCards = () => {
    const ownerName = node?.kind === 'form' ? '此表单' : '此目录';
    /** 实现此模块的界面或数据处理逻辑；关键参数：kind。 */
    const isInheritanceEnabled = (kind) => {
      const value = node?.[kind === 'form' ? 'ownForm' : 'ownFlow'];
      return value === false;
    };
    /** 实现此模块的界面或数据处理逻辑；关键参数：kind。 */
    const ownershipText = (kind) => {
      const owns = node?.[kind === 'form' ? 'ownForm' : 'ownFlow'];
      if (owns) return kind === 'form' ? '使用' + ownerName + '的独立配置' : '使用' + ownerName + '的独立审批流';
      if (canInherit && isInheritanceEnabled(kind)) return '继承上级配置';
      if (node?.kind === 'form') return kind === 'form' ? '使用此表单默认配置' : '使用此表单默认流程';
      return kind === 'form' ? '使用所属单据类型默认配置' : '使用所属单据类型默认流程';
    };
    return <div className="config-design-stack">
      <div className={'config-design-row' + (canInherit ? '' : ' no-inheritance')}><div className="config-design-leading"><span className="config-design-icon"><ProfileOutlined /></span><div className="config-design-copy"><b>表单及业务数据</b><span>{ownershipText('form')}</span></div></div>
        {canInherit && <><span>继承</span><Switch checked={isInheritanceEnabled('form')} disabled={savingConfig} onChange={(checked) => handleInheritance('form', checked)} /></>}
        <Button icon={<SettingOutlined />} onClick={openFormDesigner}>表单设计器</Button></div>
      <div className={'config-design-row' + (canInherit ? '' : ' no-inheritance')}><div className="config-design-leading"><span className="config-design-icon"><BranchesOutlined /></span><div className="config-design-copy"><b>审批流程</b><span>{ownershipText('flow')}</span></div></div>
        {canInherit && <><span>继承</span><Switch checked={isInheritanceEnabled('flow')} disabled={savingConfig} onChange={(checked) => handleInheritance('flow', checked)} /></>}
        <Button icon={<SettingOutlined />} onClick={openFlowDesigner}>流程设计器</Button></div>
    </div>;
  };

  return <>
    <div className="page-heading config-page-heading"><Typography.Title level={3}>业务管理</Typography.Title></div>
    <div className="config-center-layout">
      <Card className="config-tree-card" title={<span className="config-tree-card-title"><FileTextOutlined /> 菜单与表单</span>} loading={loading}>
        <Input.Search className="config-tree-search" placeholder="搜索菜单或表单" allowClear value={search} onChange={(event) => setSearch(event.target.value)} />
        <Tree blockNode selectedKeys={selectedId ? [selectedId] : []} treeData={treeData(visibleTree)} onSelect={(keys) => keys[0] && setSelectedId(keys[0])}
          defaultExpandAll />
      </Card>
      <Card className="config-detail-card" bodyStyle={{ padding: 0 }}>
        {node ? <>
          <div className="config-detail-head">
            <div><div className="config-detail-title">{node.name} <Tag color={node.kind === 'form' ? 'blue' : 'default'}>{node.kind === 'form' ? '单据表单' : '文件夹'}</Tag>
              </div>
              <div className="config-detail-path">{path}</div></div>
            <Space><span>启用</span><Switch checked={node.enabled !== false} disabled={savingConfig} onChange={(checked) => setField('enabled', checked)} /></Space>
          </div>
          {node.kind === 'folder' ? <Tabs activeKey="basic" className="config-tabs">
            <Tabs.TabPane tab="基本信息" key="basic"><div className="config-section">
              {renderDesignerCards()}
              <div className="config-note">配置保存后立即用于后续新建单据。已提交单据保留原版本。</div>
            </div></Tabs.TabPane>
          </Tabs> : <Tabs activeKey={configFamily === 'PREAPPROVAL' ? 'basic' : tab} onChange={setTab} className="config-tabs">
            <Tabs.TabPane tab="基本信息" key="basic"><div className="config-section">
              {renderDesignerCards()}
              <div className="config-note">配置保存后立即用于后续新建单据。已提交单据保留原版本。</div>
            </div></Tabs.TabPane>
            {configFamily !== 'PREAPPROVAL' && <>
            <Tabs.TabPane tab="科目映射" key="accounts"><div className="config-section">
              <div className="account-mapping-panel">
                <div className="account-mapping-heading">
                  <Typography.Title level={5}>科目映射</Typography.Title>
                  <Space>
                    <Input.Search allowClear value={mappingListQuery} onChange={(event) => setMappingListQuery(event.target.value)}
                      placeholder="按科目代码、名称或部门分类查询" style={{ width: 300 }} />
                    <Button type="link" className="account-mapping-add" icon={<PlusOutlined />} onClick={() => openMappingDialog()}>添加</Button>
                  </Space>
                </div>
                <Table className="account-mapping-table" size="small" rowKey="id" pagination={false} dataSource={filteredAccountMappingRows} scroll={{ x: 570 }} columns={[
                { title: '部门费用分类', dataIndex: 'departmentFeeCategory', width: 122, render: (value) => <MappingCell value={value} /> },
                { title: '科目代码', dataIndex: 'subjectCode', width: 81, render: (value) => <MappingCell value={value} /> },
                { title: '科目名称', dataIndex: 'subjectName', width: 162, render: (value) => <MappingCell value={value} /> },
                { title: '辅助核算', dataIndex: 'auxiliaryAccounting', width: 108, render: (value) => {
                  const selected = Array.isArray(value) ? value : [];
                  return <MappingCell value={selected.join('、')} className="account-mapping-aux-value" />;
                } },
                { title: '操作', key: 'action', width: 81, render: (_, row) => <Space size={8} className="account-mapping-actions">
                  <Button type="link" className="project-ledger-view-action" onClick={() => openMappingDialog(row.sourceIndex)}>编辑</Button>
                  <Button type="link" danger className="project-ledger-view-action" onClick={() => removeMapping(row.sourceIndex)}>删除</Button>
                </Space> },
                ]} locale={{ emptyText: accountMappingRows.length && normalizedMappingQuery ? '没有找到匹配的科目映射' : '暂无科目映射，请点击“添加”配置' }} />
              </div>
            </div></Tabs.TabPane>
            <Tabs.TabPane tab="其他配置" key="other"><div className="config-section">
              <div className="config-other-list">{otherOptions.map(([key, label]) => <div className="config-other-row" key={key}>
                <div><b>{label}</b><span>{key === 'needDetail' ? '开启后显示付款明细，并允许报销单关联启用付款明细的事前审批单' : key === 'needApplicationContent' ? '关闭后不显示自定义申请内容表单；费用明细仍可按发票校验和科目映射填写' : key === 'needInvoice' ? '控制单据中的发票校验、OCR识读及发票验真' : key === 'requirePreapproval' ? '必须关联已生效的事前审批单，可进一步限定可关联的审批类型' : node.other?.requirePreapproval ? '超出关联立项额度时拦截提交，并要求先完成补充审批' : '请先开启“关联事前审批”'}</span></div>
                <Switch checked={key === 'projectBudgetControl'
                  ? !!node.other?.requirePreapproval && !!node.other?.[key]
                  : key === 'needApplicationContent' ? node.other?.[key] !== false : !!node.other?.[key]}
                  disabled={key === 'projectBudgetControl' && !node.other?.requirePreapproval}
                  onChange={(checked) => changeOtherOption(key, checked)} />
                {key === 'requirePreapproval' && node.other?.requirePreapproval && <div className="config-other-followup">
                  <label>允许关联的事前审批类型</label>
                  <Select mode="multiple" value={selectedPreapprovalFormIds} options={preapprovalFormOptions}
                    placeholder="请选择可关联的事前审批类型" disabled={savingConfig}
                    onChange={changePreapprovalFormIds} />
                  <span>默认不选择任何类型；至少选择一种后，报销创建时才会显示对应的有效事前审批单。</span>
                </div>}
              </div>)}</div>
            </div></Tabs.TabPane>
            </>}
          </Tabs>}
        </> : <Empty description="选择左侧目录或单据" />}
      </Card>
    </div>

    <Modal width={480} title={dialog?.mode === 'add-folder' ? '新增文件夹' : dialog?.mode === 'add-form' ? '新增单据表单' : '重命名'}
      visible={!!dialog} onCancel={() => setDialog(null)} onOk={submitNodeDialog} okText="确定" cancelText="取消">
      {['add-folder', 'add-form', 'rename'].includes(dialog?.mode) && <Form form={nameForm} layout="vertical">
        <Form.Item name="name" label={dialog?.mode === 'add-folder' ? '文件夹名称' : dialog?.mode === 'add-form' ? '表单名称' : '新名称'} rules={[{ required: true, message: '请输入名称' }]}><Input maxLength={80} /></Form.Item>
      </Form>}
    </Modal>
    <Modal visible={mappingModalVisible} title={editingMappingIndex === null ? '新增科目映射' : '编辑科目映射'} width={620} onCancel={closeMappingDialog} onOk={saveMapping} confirmLoading={savingConfig} okText="保存" cancelText="取消">
      <Form form={mappingForm} layout="horizontal" labelCol={{ span: 7 }} wrapperCol={{ span: 17 }} onValuesChange={(changedValues) => {
        if (!Array.isArray(changedValues.auxiliaryAccounting)) return;
        const values = changedValues.auxiliaryAccounting;
        const isNewBankAccountSelection = values.includes('银行账号') && !mappingAuxiliaryRef.current.includes('银行账号');
        if (!bankAccountAuxiliaryAllowed && isNewBankAccountSelection) {
          const nextValues = values.filter((value) => value !== '银行账号');
          mappingAuxiliaryRef.current = nextValues;
          mappingForm.setFieldsValue({ auxiliaryAccounting: nextValues });
          message.warning('请先在“单据其他配置”中开启“关联付款”，再勾选银行账号');
          return;
        }
        mappingAuxiliaryRef.current = values;
      }}>
        <Form.Item name="departmentFeeCategory" label="部门费用分类" rules={[{ required: true, message: '请选择部门费用分类' }]}>
          <Select options={['管理部门', '销售部门', '制造部门'].map((value) => ({ value, label: value }))} placeholder="请选择部门费用分类" />
        </Form.Item>
        <Form.Item name="subjectCode" label="科目代码" rules={[{ required: true, message: '请选择科目代码' }]}>
          <Select showSearch filterOption={false} options={subjectOptions} placeholder="输入编码或名称搜索，如 660106"
            notFoundContent={subjectSearch ? '未匹配到科目，请检查编码或名称' : '输入编码或科目名称开始搜索'}
            onSearch={setSubjectQuery} onChange={onMappingSubjectChange} />
        </Form.Item>
        <Form.Item name="subjectName" label="科目名称"><Input readOnly placeholder="选择科目代码后自动带出" /></Form.Item>
        <Form.Item name="auxiliaryAccounting" label="辅助核算" extra={!bankAccountAuxiliaryAllowed ? '开启“关联付款”后才能勾选银行账号。' : null}>
          <Checkbox.Group options={['客户', '供应商', '部门', '员工', '项目', '银行账号', '业务员']} />
        </Form.Item>
      </Form>
    </Modal>
    {designer?.type === 'form' && <FormDesigner key={designer.nodeId} visible value={designerData} family={designer.family} isFolder={designer.isFolder} formId={designer.nodeId} templates={templates} saving={savingConfig}
      onSave={saveDesigner} onCancel={() => setDesigner(null)} onSaveTemplate={(group, formId) => { setTemplateName(''); setDialog({ mode: 'save-template', group, formId }); }} onDeleteTemplate={deleteTemplate} />}
    {designer?.type === 'flow' && <FlowDesigner key={designer.nodeId} visible value={designerData} documentName={findNodeById(catalog, designer.nodeId)?.node?.name} roles={roles} saving={savingConfig} onSave={saveDesigner} onCancel={() => setDesigner(null)} />}
    <Modal width={480} visible={dialog?.mode === 'save-template'} title="分组另存为模板" onCancel={() => setDialog(null)} onOk={() => saveAsTemplate(dialog.group, dialog.formId)} confirmLoading={savingTemplate} cancelText="取消">
      <Input value={templateName} placeholder="请输入模板名称" maxLength={40} onChange={(event) => setTemplateName(event.target.value)} />
    </Modal>
  </>;

  /** 实现此模块的界面或数据处理逻辑；关键参数：index。 */
  async function openMappingDialog(index = null) {
    let subjects;
    try {
      subjects = await ensureLedgerSubjects();
    } catch (failure) {
      reportRequestError(failure, '账簿科目加载失败');
      return;
    }
    const subjectByCode = new Map(subjects.map((subject) => [subject.code, subject]));
    const mappings = node?.accountMappings || [];
    const mapping = index === null ? {} : mappings[index] || {};
    mappingForm.resetFields();
    const auxiliaryValue = mapping.auxiliaryAccounting || mapping.auxiliary || [];
    const auxiliaryAccounting = Array.isArray(auxiliaryValue) ? auxiliaryValue : [];
    mappingAuxiliaryRef.current = auxiliaryAccounting;
    mappingForm.setFieldsValue({
      feeType: node?.name || mapping.feeType || undefined,
      departmentFeeCategory: mapping.departmentFeeCategory || mapping.departmentCategory || (index === null ? '管理部门' : ''),
      subjectCode: mapping.subjectCode || '',
      subjectName: ledgerSubjectName(subjectByCode.get(mapping.subjectCode)) || mapping.subjectName || '',
      auxiliaryAccounting,
    });
    setEditingMappingIndex(index);
    setSubjectQuery(mapping.subjectCode || '');
    setMappingModalVisible(true);
  }

  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  function closeMappingDialog() {
    setMappingModalVisible(false);
    setEditingMappingIndex(null);
  }

  /** 实现此模块的界面或数据处理逻辑；关键参数：index。 */
  function removeMapping(index) {
    const mapping = node.accountMappings?.[index];
    Modal.confirm({
      title: '删除科目映射',
      content: '确认删除“' + (mapping?.feeType || node.name) + '”的科目映射吗？',
      okText: '删除',
      okButtonProps: { danger: true },
      cancelText: '取消',
      onOk: async () => {
        const nextMappings = (node.accountMappings || []).filter((_, itemIndex) => itemIndex !== index);
        const nextCatalog = updateNode(catalog, node.id, (current) => ({ ...current, accountMappings: nextMappings }));
        clearTimeout(saveTimer.current);
        catalogRevision.current += 1;
        setSavingConfig(true);
        try {
          if (dirty) { await saveCatalogImmediately(catalog); setDirty(false); }
          await api.deleteAccountMapping(node.id, mapping.id || mapping.mappingId || mapping.subjectCode);
          setCatalog(nextCatalog);
          setDirty(false);
          message.success('科目映射已删除');
        } catch (failure) {
          reportRequestError(failure, '科目映射删除失败');
          throw failure;
        } finally {
          setSavingConfig(false);
        }
      },
    });
  }

  /** 处理用户操作；关键参数：code。 */
  function onMappingSubjectChange(code) {
    const subject = ledgerSubjectByCode.get(code);
    const sourceAuxiliary = subject?.availableAuxiliaryAccounting;
    const auxiliaryLabels = Array.isArray(sourceAuxiliary)
      ? sourceAuxiliary
      : String(sourceAuxiliary || '').split('|');
    const supportedAuxiliary = new Set(['客户', '供应商', '部门', '员工', '项目', '银行账号', '业务员']);
    const auxiliaryAccounting = [...new Set(auxiliaryLabels
      .map((value) => String(value || '').trim())
      .filter(Boolean)
      .map((value) => value === '个人' ? '员工' : value === '银行卡' ? '银行账号' : value)
      .filter((value) => supportedAuxiliary.has(value))
      .filter((value) => value !== '银行账号' || bankAccountAuxiliaryAllowed))];
    mappingAuxiliaryRef.current = auxiliaryAccounting;
    if (!bankAccountAuxiliaryAllowed && auxiliaryLabels.some((value) => String(value).trim() === '银行账号' || String(value).trim() === '银行卡')) {
      message.warning('请先在“单据其他配置”中开启“关联付款”，再配置银行账号辅助核算');
    }
    mappingForm.setFieldsValue({ subjectName: ledgerSubjectName(subject), auxiliaryAccounting });
    setSubjectQuery(code || '');
  }

  /** 提交或保存数据；无输入参数。 */
  async function saveMapping() {
    let values;
    try { values = await mappingForm.validateFields(); } catch { return; }
    if (!bankAccountAuxiliaryAllowed && (values.auxiliaryAccounting || []).includes('银行账号')) {
      message.warning('请先在“单据其他配置”中开启“关联付款”，再配置银行账号辅助核算');
      return;
    }
    const mappings = node.accountMappings || [];
    const existing = editingMappingIndex === null ? null : mappings[editingMappingIndex];
    const subject = ledgerSubjectByCode.get(values.subjectCode);
    if (!subject && (!existing || existing.subjectCode !== values.subjectCode)) { message.error('请选择账簿科目表中的科目'); return; }
    const duplicate = mappings.some((item, index) => index !== editingMappingIndex &&
      (item.departmentFeeCategory || item.departmentCategory || '') === (values.departmentFeeCategory || '') &&
      item.subjectCode === values.subjectCode);
    if (duplicate) { message.error('此部门费用分类下已存在该科目映射'); return; }
    const nextMapping = {
      ...(existing || {}),
      ...values,
      feeType: node.name,
      id: existing?.id || [node.id, values.departmentFeeCategory, values.subjectCode].join('-'),
      sortOrder: existing?.sortOrder ?? mappings.length,
      subjectName: ledgerSubjectName(subject) || values.subjectName || existing?.subjectName || '',
      auxiliaryAccounting: values.auxiliaryAccounting || [],
    };
    const nextMappings = editingMappingIndex === null
      ? [...mappings, nextMapping]
      : mappings.map((item, index) => index === editingMappingIndex ? nextMapping : item);
    const nextCatalog = updateNode(catalog, node.id, (current) => ({ ...current, accountMappings: nextMappings }));
    const wasEditing = editingMappingIndex !== null;
    setSavingConfig(true);
    try {
      if (dirty) { await saveCatalogImmediately(catalog); setDirty(false); }
      if (wasEditing) await api.updateAccountMapping(node.id, nextMapping.id, nextMapping);
      else await api.createAccountMapping(node.id, nextMapping);
      setCatalog(nextCatalog);
      closeMappingDialog();
      message.success(wasEditing ? '科目映射已更新' : '科目映射已添加');
    } catch (failure) {
      reportRequestError(failure, '科目映射保存失败');
    } finally {
      setSavingConfig(false);
    }
  }
}

/** 实现此模块的界面或数据处理逻辑；关键参数：{ visible、value、family、isFolder、formId、templates、saving、onSave、onCancel、onSaveTemplate、onDeleteTemplate }。 */
function FormDesigner({ visible, value, family, isFolder = false, formId, templates, saving, onSave, onCancel, onSaveTemplate, onDeleteTemplate }) {
  const preapproval = family === 'PREAPPROVAL' && !isFolder;
  const designerIdSequence = useRef(0);
  const createDesignerId = () => 'designer-field-' + (++designerIdSequence.current);
  const [groups, setGroups] = useState(() => normalizeGroups(value, preapproval).map((group) => ({
    ...group, fields: group.fields.map((item) => ({ ...item, __designerId: createDesignerId() })),
  })));
  const [selectedGroup, setSelectedGroup] = useState(0);
  const [selectedField, setSelectedField] = useState(() => groups[0]?.fields?.[0]?.__designerId || null);
  const [addGroupName, setAddGroupName] = useState('');
  const [groupDialog, setGroupDialog] = useState(false);
  const [previewVisible, setPreviewVisible] = useState(false);
  const [previewValues, setPreviewValues] = useState({});
  const [businessFields, setBusinessFields] = useState([]);
  const designerLabel = isFolder ? '文件夹' : familyLabel(family);
  useEffect(() => {
    if (!visible) return undefined;
    let active = true;
    api.getBusinessFields()
      .then((rows) => { if (active) setBusinessFields(rows || []); })
      .catch(() => { if (active) setBusinessFields([]); });
    return () => { active = false; };
  }, [visible]);
  const engineeringTemplateIds = ['tpl-renovation', 'tpl-aircon', 'tpl-soft-decoration', 'tpl-water-electric'];
  const availableTemplates = templates.filter((template) => {
    const templateFormId = template.formId || (engineeringTemplateIds.includes(template.id) ? 'engineering-preapproval' : '');
    return !templateFormId || templateFormId === formId;
  });
  const activeGroup = groups[selectedGroup];
  const field = activeGroup?.fields.find((item) => item.__designerId === selectedField);
  const selectedFieldIndex = activeGroup?.fields.findIndex((item) => item.__designerId === selectedField) ?? -1;
  const selectedFieldWidth = Math.max(1, Math.min(24, Math.round(Number(field?.width) || 12)));
  const usedBusinessFields = new Set(groups.flatMap((group) => group.fields)
    .filter((item) => item.__designerId !== selectedField)
    .map((item) => item.businessField)
    .filter(Boolean));
  const businessFieldOptions = businessFields
    .filter((item) => !usedBusinessFields.has(item.businessFieldKey))
    .map((item) => ({ value: item.businessFieldKey, label: item.fieldLabel + '（' + item.targetColumn + '）' }));
  /** 实现此模块的界面或数据处理逻辑；关键参数：key、nextValue。 */
  const updateField = (key, nextValue) => setGroups((current) => current.map((group, index) => index !== selectedGroup ? group : ({
    ...group, fields: group.fields.map((item) => item.__designerId === selectedField ? { ...item, [key]: nextValue } : item),
  })));
  /** 实现此模块的界面或数据处理逻辑；关键参数：type。 */
  const appendField = (type) => {
    if (!activeGroup) return;
    const next = { __designerId: createDesignerId(), key: 'field_' + Date.now().toString(36), label: componentTypes.find((item) => item[0] === type)?.[1] || '新字段', type, required: false, width: 12, placeholder: '', options: [], dataSource: 'static', dictionary: '费用类型' };
    setGroups((current) => current.map((group, index) => index === selectedGroup ? { ...group, fields: [...group.fields, next] } : group)); setSelectedField(next.__designerId);
  };
  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const addGroup = () => { const name = addGroupName.trim(); if (!name) return; setGroups((current) => [...current, { id: idFor(name), name, fields: [] }]); setSelectedGroup(groups.length); setSelectedField(null); setGroupDialog(false); setAddGroupName(''); };
  /** 实现此模块的界面或数据处理逻辑；关键参数：index、name。 */
  const renameGroup = (index, name) => setGroups((current) => current.map((group, i) => i === index ? { ...group, name } : group));
  /** 实现此模块的界面或数据处理逻辑；关键参数：index、delta。 */
  const moveGroup = (index, delta) => {
    const target = index + delta;
    if (target < 0 || target >= groups.length) return;
    setGroups((current) => { const next = [...current]; [next[index], next[target]] = [next[target], next[index]]; return next; });
    setSelectedGroup(target);
  };
  /** 在当前分组内调整组件顺序；关键参数：groupIndex、fieldIndex、delta。 */
  const moveField = (groupIndex, fieldIndex, delta) => {
    const group = groups[groupIndex];
    const target = fieldIndex + delta;
    if (!group || target < 0 || target >= group.fields.length) return;
    const fieldId = group.fields[fieldIndex].__designerId;
    setGroups((current) => current.map((item, index) => {
      if (index !== groupIndex) return item;
      const fields = [...item.fields];
      [fields[fieldIndex], fields[target]] = [fields[target], fields[fieldIndex]];
      return { ...item, fields };
    }));
    setSelectedGroup(groupIndex);
    setSelectedField(fieldId);
  };
  /** 实现此模块的界面或数据处理逻辑；关键参数：index。 */
  const removeGroup = (index) => { if (groups.length === 1) { message.warning('至少保留一个分组'); return; } setGroups((current) => current.filter((_, i) => i !== index)); setSelectedGroup(Math.max(0, index - 1)); setSelectedField(null); };
  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const removeField = () => { setGroups((current) => current.map((group, index) => index === selectedGroup ? { ...group, fields: group.fields.filter((item) => item.__designerId !== selectedField) } : group)); setSelectedField(null); };
  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const commit = () => {
    const persistedGroups = groups.map((group) => ({
      ...group, fields: group.fields.map(({ __designerId, ...item }) => item),
    }));
    const fields = persistedGroups.flatMap((group) => group.fields);
    const keys = fields.map((item) => item.key);
    if (fields.some((item) => !String(item.key || '').trim() || !String(item.label || '').trim())) { message.error('请填写字段名称和绑定字段'); return; }
    if (new Set(keys).size !== keys.length) { message.error('绑定字段不能重复'); return; }
    const mergedFields = new Map([...(value.schema?.fields || []), ...fields].map((item) => [item.key, item]));
    onSave(normalizeForm({ ...value, groups: persistedGroups, schema: { ...(value.schema || {}), fields: [...mergedFields.values()] } }, family));
  };
  /** 实现此模块的界面或数据处理逻辑；关键参数：key、value。 */
  const setPreviewValue = (key, value) => setPreviewValues((current) => ({ ...current, [key]: value }));
  /** 实现此模块的界面或数据处理逻辑；关键参数：item、interactive。 */
  const previewControl = (item, interactive) => {
    if (!interactive) {
      if (item.type === 'number' || item.type === 'amount') return <InputNumber disabled size="small" placeholder={item.placeholder || '请输入'} style={{ width: '100%' }} />;
      if (item.type === 'textarea') return <Input.TextArea disabled size="small" rows={2} placeholder={item.placeholder || '请输入'} />;
      if (item.type === 'select') return <Select disabled size="small" placeholder={item.placeholder || '请选择'} options={(item.options || []).map((option) => ({ value: option.value ?? option, label: option.label || option }))} />;
      if (item.type === 'date') return <DateField disabled size="small" style={{ width: '100%' }} />;
      if (item.type === 'file') return <Button size="small" disabled icon={<PaperClipOutlined />}>上传附件</Button>;
      if (item.type === 'table') return <div className="designer-table-placeholder"><span>{(item.columns || ['明细名称', '数量', '金额']).join('　│　')}</span><small>＋ 添加一行</small></div>;
      return <Input disabled size="small" placeholder={item.placeholder || '请输入'} />;
    }
    const value = previewValues[item.key];
    const placeholder = item.placeholder || '请输入';
    if (item.type === 'number' || item.type === 'amount') return <InputNumber size="small" value={value ?? null} onChange={(next) => setPreviewValue(item.key, next)} placeholder={placeholder} style={{ width: '100%' }} />;
    if (item.type === 'textarea') return <Input.TextArea size="small" rows={2} value={value ?? ''} onChange={(event) => setPreviewValue(item.key, event.target.value)} placeholder={placeholder} />;
    if (item.type === 'select') return <Select size="small" allowClear value={value} onChange={(next) => setPreviewValue(item.key, next)} placeholder={item.placeholder || '请选择'} options={(item.options || []).map((option) => ({ value: option.value ?? option, label: option.label || option }))} />;
    if (item.type === 'date') {
      const date = value ? (moment.isMoment(value) ? value : moment(value)) : null;
      return <DateField size="small" value={date?.isValid() ? date : null} onChange={(next) => setPreviewValue(item.key, next?.format('YYYY-MM-DD') || '')} style={{ width: '100%' }} />;
    }
    if (item.type === 'file') return <Input size="small" type="file" onChange={(event) => setPreviewValue(item.key, event.target.files?.[0]?.name || '')} />;
    if (item.type === 'table') {
      const columns = item.columns?.length ? item.columns : ['明细名称', '数量', '金额'];
      const rows = Array.isArray(value) ? value : [Object.fromEntries(columns.map((column) => [column, '']))];
      /** 实现此模块的界面或数据处理逻辑；关键参数：rowIndex、column、nextValue。 */
      const updateCell = (rowIndex, column, nextValue) => setPreviewValue(item.key, rows.map((row, index) => index === rowIndex ? { ...row, [column]: nextValue } : row));
      return <div className="designer-preview-table-wrap"><table className="designer-preview-table"><thead><tr>{columns.map((column) => <th key={column}>{column}</th>)}<th>操作</th></tr></thead>
        <tbody>{rows.map((row, rowIndex) => <tr key={row.id || rowIndex}>{columns.map((column) => <td key={column}><Input size="small" value={row[column] ?? ''} onChange={(event) => updateCell(rowIndex, column, event.target.value)} /></td>)}
          <td><Button type="link" danger size="small" disabled={rows.length === 1} onClick={() => setPreviewValue(item.key, rows.filter((_, index) => index !== rowIndex))}>删除</Button></td></tr>)}</tbody></table>
        <Button type="link" size="small" onClick={() => setPreviewValue(item.key, [...rows, Object.fromEntries(columns.map((column) => [column, '']))])}>＋ 添加一行</Button></div>;
    }
    return <Input size="small" value={value ?? ''} onChange={(event) => setPreviewValue(item.key, event.target.value)} placeholder={placeholder} />;
  };
  /** 实现此模块的界面或数据处理逻辑；关键参数：template。 */
  const addTemplate = (template) => {
    const stamp = Date.now().toString(36);
    const group = { id: idFor(template.name), name: template.name, fields: template.fields.map((item, index) => ({ ...item, __designerId: createDesignerId(), key: (item.key || 'field_' + index) + '_' + stamp })) };
    setGroups((current) => [...current, group]); setSelectedGroup(groups.length); setSelectedField(null);
  };
  /** 转换或呈现数据；关键参数：group、index、preview。 */
  const renderGroupCard = (group, index, preview = false) => <div key={group.id} className={'form-group-card' + (!preview && selectedGroup === index ? ' active' : '')} onClick={preview ? undefined : () => { setSelectedGroup(index); setSelectedField(null); }}>
    <div className="form-group-heading"><Input value={group.name} disabled={preview} onClick={(event) => event.stopPropagation()} onChange={(event) => renameGroup(index, event.target.value)} />
      {!preview && <Space size={0} className="form-group-toolbar">
          {preapproval && <Button type="link" size="small" disabled={!group.fields.length} onClick={(event) => { event.stopPropagation(); onSaveTemplate({ ...group, fields: group.fields.map(({ __designerId, ...item }) => item) }, formId); }}>另存为模板</Button>}
        <Button type="link" size="small" disabled={index === 0} icon={<ArrowUpOutlined />} onClick={(event) => { event.stopPropagation(); moveGroup(index, -1); }}>上移</Button>
        <Button type="link" size="small" disabled={index === groups.length - 1} icon={<ArrowDownOutlined />} onClick={(event) => { event.stopPropagation(); moveGroup(index, 1); }}>下移</Button>
        <Button type="link" size="small" danger icon={<DeleteOutlined />} onClick={(event) => { event.stopPropagation(); removeGroup(index); }}>删除</Button>
      </Space>}
    </div>
    {group.fields.length ? <div className="form-group-fields-grid">{group.fields.map((item) => <div key={item.__designerId}
      className={'form-field-preview' + (!preview && selectedField === item.__designerId && selectedGroup === index ? ' selected' : '')}
      style={{ gridColumn: 'span ' + (item.type === 'table' ? 24 : Math.max(1, Math.min(24, Math.round(Number(item.width) || 12)))) }}
      onClick={preview ? (event) => event.stopPropagation() : (event) => { event.stopPropagation(); setSelectedGroup(index); setSelectedField(item.__designerId); }} role={preview ? undefined : 'button'} tabIndex={preview ? undefined : 0}
      onKeyDown={preview ? undefined : (event) => { if (event.key === 'Enter' || event.key === ' ') { event.preventDefault(); setSelectedGroup(index); setSelectedField(item.__designerId); } }}>
      <label>{item.label}{item.required && <em>*</em>}</label>{previewControl(item, preview)}
    </div>)}</div> : <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="当前分组还没有组件" />}
    {!preview && <div className="form-group-actions"><Dropdown trigger={['click']} overlay={<Menu onClick={({ key }) => { setSelectedGroup(index); appendField(key); }}>
      {componentTypes.map(([type, name]) => <Menu.Item key={type}>{name}</Menu.Item>)}
    </Menu>}><Button size="small" type="dashed" block onClick={(event) => { event.stopPropagation(); setSelectedGroup(index); }}>＋ 添加组件 <DownOutlined /></Button></Dropdown></div>}
  </div>;
  const title = <div className="designer-modal-heading"><span>表单设计器 <Tag color="blue">{designerLabel}</Tag></span>
    <Space><Button onClick={() => setPreviewVisible(true)}>预览</Button><Button type="primary" loading={saving} onClick={commit}>保存并生效</Button></Space></div>;
  return <>
    <Modal className="config-designer-modal" width="min(1080px, 94vw)" visible={visible} title={title}
      onCancel={onCancel} footer={null}>
    <div className="form-designer-layout">
      <aside className="form-designer-groups">
        <div className="designer-panel-title">表单分组 <span>共 {groups.length} 个分组 · {groups.reduce((sum, group) => sum + group.fields.length, 0)} 个字段</span></div>
        {groups.map((group, index) => renderGroupCard(group, index))}
        <Button className="form-add-group" type="dashed" block icon={<PlusOutlined />} onClick={() => setGroupDialog(true)}>添加分组</Button>
      </aside>
      <aside className="form-designer-properties">
        {field ? <>
          <div className="designer-panel-title">组件属性 · {field.label}</div>
          <label className="designer-label">字段名称</label><Input value={field.label} onChange={(event) => updateField('label', event.target.value)} />
          <label className="designer-label">绑定字段</label><Input value={field.key} disabled={['summary', 'amount', 'totalAmount', 'sourcePreapprovalId'].includes(field.key)} onChange={(event) => updateField('key', event.target.value.replace(/\s/g, ''))} />
          <label className="designer-label">业务字段</label>
          <Select allowClear showSearch optionFilterProp="label" value={field.businessField || undefined}
            placeholder={['table', 'file'].includes(field.type) ? '表格/附件字段不支持映射' : '未映射（存字段级扩展表）'}
            disabled={['table', 'file'].includes(field.type)}
            options={businessFieldOptions}
            onChange={(value) => updateField('businessField', value || undefined)} />
          <div className="designer-hint">映射后单据直接写入对应 typed 业务列；留空则走字段级扩展表。</div>
          <label className="designer-label">控件类型</label><Select value={field.type} onChange={(value) => { updateField('type', value); if (['table', 'file'].includes(value)) updateField('businessField', undefined); }} options={componentTypes.map(([value, label]) => ({ value, label }))} />
          <label className="designer-label">字段类型</label><Select value={['amount', 'number'].includes(field.type) ? 'Number' : field.type === 'date' ? 'Date' : 'String'} options={['String', 'Number', 'Date', 'Boolean'].map((value) => ({ value }))} onChange={(value) => updateField('valueType', value)} />
          <label className="designer-label">组件宽度（24 栅格）</label>
          <div className="designer-width-control"><Slider min={1} max={24} step={1} value={selectedFieldWidth} onChange={(value) => updateField('width', value)} /><span>{selectedFieldWidth}/24</span></div>
          <label className="designer-label">占位提示</label><Input value={field.placeholder || ''} onChange={(event) => updateField('placeholder', event.target.value)} />
          <Checkbox checked={!!field.required} onChange={(event) => updateField('required', event.target.checked)}>是否必填</Checkbox>
          {preapproval && <Checkbox checked={!!field.showWhenLinked} onChange={(event) => updateField('showWhenLinked', event.target.checked)}>关联立项时展示</Checkbox>}
          {field.type === 'select' && <>
            <label className="designer-label">下拉类型</label><Select value={field.dataSource || 'static'} onChange={(value) => updateField('dataSource', value)} options={[{ value: 'static', label: '静态选项' }, { value: 'dictionary', label: '数据字典' }]} />
            {field.dataSource === 'dictionary' ? <><label className="designer-label">数据字典</label><Select value={field.dictionary || dictionaries[0]} onChange={(value) => updateField('dictionary', value)} options={dictionaries.map((value) => ({ value }))} /></>
              : <><label className="designer-label">选项（用 / 分隔）</label><Input value={(field.options || []).join('/')} onChange={(event) => updateField('options', event.target.value.split('/').map((item) => item.trim()).filter(Boolean))} /></>}
          </>}
          {field.type === 'table' && <><label className="designer-label">表格列（用 / 分隔）</label><Input value={(field.columns || []).join('/')} onChange={(event) => updateField('columns', event.target.value.split('/').map((item) => item.trim()).filter(Boolean))} /></>}
          <div className="designer-field-position-actions">
            <label className="designer-label">位置调节</label>
            <div className="designer-field-position-row">
              <Button disabled={selectedFieldIndex <= 0} onClick={() => moveField(selectedGroup, selectedFieldIndex, -1)}>上移</Button>
              <Button disabled={selectedFieldIndex < 0 || selectedFieldIndex >= (activeGroup?.fields.length || 0) - 1} onClick={() => moveField(selectedGroup, selectedFieldIndex, 1)}>下移</Button>
            </div>
            <Button danger onClick={removeField}>删除</Button>
          </div>
        </> : <><div className="designer-panel-title">组件属性</div><div className="designer-hint">选择表单中的组件以编辑属性</div></>}
        {preapproval && <div className="template-library"><div className="designer-panel-title">分组模板库</div><div className="designer-hint">选择模板，添加到表单分组的最后</div>
          {availableTemplates.map((template) => <div key={template.id} className="template-library-item">
            <button type="button" className="template-library-add" onClick={() => addTemplate(template)}><b>{template.name}</b><span>{template.fields.length} 个字段</span></button>
            <Button type="text" danger size="small" icon={<DeleteOutlined />} aria-label={'删除模板' + template.name} onClick={() => onDeleteTemplate(template)} />
          </div>)}
          {!availableTemplates.length && <div className="designer-hint">当前单据暂无分组模板，可先添加分组后另存为模板。</div>}
        </div>}
      </aside>
    </div>
    <Modal width={460} visible={groupDialog} title="新增分组" onCancel={() => setGroupDialog(false)} onOk={addGroup} cancelText="取消"><Input value={addGroupName} placeholder="分组名称" onChange={(event) => setAddGroupName(event.target.value)} onPressEnter={addGroup} /></Modal>
    </Modal>
    <Modal className="config-preview-modal" width="min(840px, 92vw)" visible={previewVisible} title={'表单预览 · ' + designerLabel}
      onCancel={() => setPreviewVisible(false)} footer={<Button type="primary" onClick={() => setPreviewVisible(false)}>关闭预览</Button>}>
      {groups.map((group, index) => renderGroupCard(group, index, true))}
    </Modal>
  </>;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：{ visible、value、documentName、roles、saving、onSave、onCancel }。 */
function FlowDesigner({ visible, value, documentName, roles, saving, onSave, onCancel }) {
  const initialFlow = normalizeFlow(value);
  const [flow, setFlow] = useState(initialFlow);
  const [selectedId, setSelectedId] = useState(initialFlow.nodes.find((item) => item.type === 'approver')?.id || initialFlow.nodes[0]?.id);
  const [conditionDialog, setConditionDialog] = useState(null);
  const [conditionDraft, setConditionDraft] = useState([]);
  const [conditionLogic, setConditionLogic] = useState('AND');
  const [signDialog, setSignDialog] = useState(null);
  const [signDraft, setSignDraft] = useState([]);
  const [signRule, setSignRule] = useState('all');
  const nodes = flow.nodes || [];
  const selectedIndex = nodes.findIndex((item) => item.id === selectedId);
  const selectedNode = nodes[selectedIndex];
  const roleOptions = (roles || []).filter((role) => role.enabled !== false).map((role) => ({ value: role.name, label: role.name + ' · ' + (role.memberCount ?? role.members?.length ?? 0) + ' 人' }));
  const typeNames = { approver: '审批人节点', sign: '会签节点', condition: '条件节点' };
  /** 实现此模块的界面或数据处理逻辑；关键参数：id、patch。 */
  const update = (id, patch) => setFlow((current) => ({ ...current, nodes: current.nodes.map((node) => node.id === id ? { ...node, ...patch } : node) }));
  /** 实现此模块的界面或数据处理逻辑；关键参数：type、insertAt。 */
  const addNode = (type, insertAt) => {
    const names = { approver: '审批人', sign: '会签', condition: '条件' };
    const node = { id: idFor(type), name: names[type], type,
      ...(type === 'approver' ? { role: roles[0]?.name || '' } : {}),
      ...(type === 'sign' ? { roles: [roles[0]?.name, roles[1]?.name].filter(Boolean), rule: 'all' } : {}),
      ...(type === 'condition' ? { logic: 'AND', conditions: [{ field: '金额', operator: '大于', value: '50000' }], yesRoute: '是', noRoute: '否', yesRole: roles[2]?.name || roles[0]?.name || '', noRole: roles[3]?.name || roles[1]?.name || '' } : {}),
    };
    setFlow((current) => ({ ...current, nodes: [...current.nodes.slice(0, insertAt), node, ...current.nodes.slice(insertAt)] }));
    setSelectedId(node.id);
  };
  /** 实现此模块的界面或数据处理逻辑；关键参数：node、type。 */
  const changeType = (node, type) => {
    const patch = { type, name: { approver: '审批人', sign: '会签', condition: '条件' }[type] };
    if (type === 'approver') patch.role = node.role || roles[0]?.name || '';
    if (type === 'sign') { patch.roles = node.roles?.length ? node.roles : [roles[0]?.name, roles[1]?.name].filter(Boolean); patch.rule = node.rule || 'all'; }
    if (type === 'condition') {
      patch.conditions = node.conditions?.length ? node.conditions : [{ field: '金额', operator: '大于', value: '' }];
      patch.logic = node.logic || 'AND'; patch.yesRoute = node.yesRoute || '是'; patch.noRoute = node.noRoute || '否';
      patch.yesRole = node.yesRole || ''; patch.noRole = node.noRole || '';
    }
    update(node.id, patch);
  };
  /** 实现此模块的界面或数据处理逻辑；关键参数：index、delta。 */
  const moveNode = (index, delta) => setFlow((current) => {
    const result = [...current.nodes]; const target = index + delta;
    if (target <= 0 || target >= result.length - 1) return current;
    [result[index], result[target]] = [result[target], result[index]];
    return { ...current, nodes: result };
  });
  /** 实现此模块的界面或数据处理逻辑；关键参数：id。 */
  const removeNode = (id) => {
    const next = nodes.filter((item) => item.id !== id);
    setFlow((current) => ({ ...current, nodes: current.nodes.filter((item) => item.id !== id) }));
    setSelectedId(next[Math.max(1, selectedIndex - 1)]?.id || next[0]?.id);
  };
  /** 实现此模块的界面或数据处理逻辑；关键参数：node。 */
  const openConditions = (node) => {
    setConditionDraft((node.conditions || []).map((item) => ({ ...item })));
    setConditionLogic(node.logic || 'AND');
    setConditionDialog(node.id);
  };
  /** 提交或保存数据；无输入参数。 */
  const saveConditions = () => {
    if (!conditionDraft.length || conditionDraft.some((item) => item.value === '' || item.value === undefined)) {
      message.warning('请完善至少一条条件及其条件值'); return;
    }
    update(conditionDialog, { conditions: conditionDraft, logic: conditionLogic });
    setConditionDialog(null);
  };
  /** 实现此模块的界面或数据处理逻辑；关键参数：node。 */
  const openSign = (node) => { setSignDraft([...(node.roles || [])]); setSignRule(node.rule || 'all'); setSignDialog(node.id); };
  /** 提交或保存数据；无输入参数。 */
  const saveSign = () => {
    const distinctRoles = [...new Set(signDraft.filter(Boolean))];
    if (distinctRoles.length < 2) { message.warning('会签至少需要选择两个不同的角色'); return; }
    update(signDialog, { roles: distinctRoles, rule: signRule });
    setSignDialog(null);
  };
  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const commit = () => {
    const invalidSign = nodes.find((item) => item.type === 'sign' && new Set(item.roles || []).size < 2);
    if (invalidSign) { message.error('会签“' + invalidSign.name + '”至少需要设置两个不同角色'); return; }
    if (nodes.filter((item) => item.type === 'approver').some((item) => !item.role)) { message.error('请为审批节点设置审批角色'); return; }
    const invalidCondition = nodes.find((item) => item.type === 'condition' && (!item.conditions?.length || !item.yesRole || !item.noRole || item.conditions.some((condition) => condition.value === '' || condition.value === undefined)));
    if (invalidCondition) { message.error('请完善条件分支的判断条件和满足/不满足时的审批角色'); return; }
    onSave(flow);
  };
  /** 实现此模块的界面或数据处理逻辑；关键参数：node。 */
  const nodeIcon = (node) => node.type === 'start' ? <PlayCircleFilled /> : node.type === 'end' ? <span className="flow-end-mark">■</span>
    : node.type === 'sign' ? <TeamOutlined /> : node.type === 'condition' ? <BranchesOutlined /> : <UserOutlined />;
  /** 实现此模块的界面或数据处理逻辑；关键参数：node。 */
  const nodeCaption = (node) => node.type === 'start' ? '开始' : node.type === 'end' ? '结束' : node.name;
  /** 实现此模块的界面或数据处理逻辑；关键参数：node。 */
  const conditionSummary = (node) => (node.conditions || []).map((item) => [item.field, item.operator, item.value].filter(Boolean).join(' ')).join(node.logic === 'OR' ? ' 或 ' : ' 且 ') || '未设置条件';
  const nodeTypeOptions = ['approver', 'sign', 'condition'].map((type) => ({ value: type, label: typeNames[type] }));
  const modalTitle = <div className="designer-modal-heading flow-modal-heading">
    <span><Button type="text" className="flow-modal-back" onClick={onCancel}>←</Button><b>流程设计</b><i />{documentName || '单据流程'} · 流程设计 <small>版本 v1.0 · 新单据起草时版本执行</small></span>
    <Button type="primary" loading={saving} onClick={commit}>保存并生效</Button>
  </div>;

  return <>
    <Modal className="config-designer-modal flow-designer-modal" width="min(1120px, 94vw)" visible={visible} title={modalTitle} onCancel={onCancel} footer={null}>
      <div className="flow-designer-layout">
        <div className="flow-canvas">
          <div className="flow-sequence">
            {nodes.map((node, index) => <React.Fragment key={node.id}>
              <div className={'flow-graph-node ' + node.type + (node.id === selectedId ? ' selected' : '')} onClick={() => setSelectedId(node.id)} role="button" tabIndex={0}
                onKeyDown={(event) => { if (event.key === 'Enter' || event.key === ' ') { event.preventDefault(); setSelectedId(node.id); } }}>
                <div className="flow-graph-icon">{nodeIcon(node)}</div>
                <strong>{nodeCaption(node)}</strong>
                {node.type === 'approver' && <span className="flow-role-chip">{node.role || '选择审批角色'}</span>}
                {node.type === 'sign' && <span className="flow-role-chip">{(node.roles || []).join('、') || '设置会签角色'}</span>}
                {node.type === 'condition' && <span className="flow-condition-chip">{conditionSummary(node)}</span>}
              </div>
              {node.type === 'condition' && <div className="flow-branch-preview">
                <div className="flow-branch-card"><span>是</span><b>{node.yesRole || '未设置角色'}</b></div>
                <div className="flow-branch-card"><span>否</span><b>{node.noRole || '未设置角色'}</b></div>
              </div>}
              {index < nodes.length - 1 && <div className="flow-insert-point">
                <div className="flow-vertical-line" />
                <Dropdown trigger={['click']} overlay={<Menu onClick={({ key }) => addNode(key, index + 1)}>
                  <Menu.Item key="approver"><UserOutlined /> 审批人</Menu.Item>
                  <Menu.Item key="sign"><TeamOutlined /> 会签</Menu.Item>
                  <Menu.Item key="condition"><BranchesOutlined /> 条件</Menu.Item>
                </Menu>}><Button shape="circle" size="small" icon={<PlusOutlined />} aria-label="添加流程节点" /></Dropdown>
                <div className="flow-vertical-line" />
              </div>}
            </React.Fragment>)}
          </div>
        </div>
        <aside className="flow-node-properties">
          {selectedNode ? <>
            <div className="designer-panel-title">节点属性 <span>－ N{String(selectedIndex + 1).padStart(2, '0')}</span></div>
            <label className="designer-label">节点名称</label>
            <Input value={selectedNode.name} disabled={['start', 'end'].includes(selectedNode.type)} onChange={(event) => update(selectedNode.id, { name: event.target.value })} />
            <label className="designer-label">节点类型</label>
            <Select value={selectedNode.type} disabled={['start', 'end'].includes(selectedNode.type)} options={nodeTypeOptions} onChange={(type) => changeType(selectedNode, type)} />
            {selectedNode.type === 'approver' && <>
              <label className="designer-label">审批人设置（角色）</label>
              <Select value={selectedNode.role || undefined} options={roleOptions} placeholder="选择审批角色" onChange={(role) => update(selectedNode.id, { role })} />
              <div className="designer-hint">{selectedNode.role || '该角色'}：{roles.find((role) => role.name === selectedNode.role)?.memberCount ?? roles.find((role) => role.name === selectedNode.role)?.members?.length ?? 0} 名成员（按角色管理中的成员执行）</div>
            </>}
            {selectedNode.type === 'sign' && <>
              <label className="designer-label">会签人（角色）</label>
              <div className="flow-role-list">{(selectedNode.roles || []).map((role) => <Tag key={role}>{role}</Tag>)}</div>
              <Button block onClick={() => openSign(selectedNode)}>会签人设置</Button>
              <Radio.Group value={selectedNode.rule || 'all'} onChange={(event) => update(selectedNode.id, { rule: event.target.value })}>
                <Radio value="all">全部通过</Radio><Radio value="any">任一通过</Radio>
              </Radio.Group>
            </>}
            {selectedNode.type === 'condition' && <>
              <label className="designer-label">条件设置</label>
              <div className="flow-condition-summary">{conditionSummary(selectedNode)}</div>
              <div className="designer-hint">多条件关系：{selectedNode.logic === 'OR' ? '或' : '并'}；满足一条条件后进入“是”分支。</div>
              <Button block onClick={() => openConditions(selectedNode)}><BranchesOutlined /> 编辑条件</Button>
              <label className="designer-label">满足条件的分支</label>
              <Input addonBefore="是" value={selectedNode.yesRoute || ''} onChange={(event) => update(selectedNode.id, { yesRoute: event.target.value })} />
              <Select value={selectedNode.yesRole || undefined} options={roleOptions} placeholder="选择审批角色" onChange={(value) => update(selectedNode.id, { yesRole: value })} />
              <label className="designer-label">不满足条件的分支</label>
              <Input addonBefore="否" value={selectedNode.noRoute || ''} onChange={(event) => update(selectedNode.id, { noRoute: event.target.value })} />
              <Select value={selectedNode.noRole || undefined} options={roleOptions} placeholder="选择审批角色" onChange={(value) => update(selectedNode.id, { noRole: value })} />
            </>}
            {!['start', 'end'].includes(selectedNode.type) && <>
              <label className="designer-label flow-position-label">位置调节</label>
              <Space><Button icon={<ArrowUpOutlined />} disabled={selectedIndex <= 1} onClick={() => moveNode(selectedIndex, -1)}>上移</Button>
                <Button icon={<ArrowDownOutlined />} disabled={selectedIndex >= nodes.length - 2} onClick={() => moveNode(selectedIndex, 1)}>下移</Button>
                <Button danger icon={<DeleteOutlined />} onClick={() => removeNode(selectedNode.id)}>删除节点</Button></Space>
            </>}
          </> : <Empty description="选择一个流程节点" />}
        </aside>
      </div>
      <div className="flow-designer-footer"><Button onClick={onCancel} disabled={saving}>取消</Button><Button type="primary" loading={saving} onClick={commit}>保存并生效</Button></div>
    </Modal>

    <Modal className="flow-condition-modal" width="min(880px, 92vw)" visible={!!conditionDialog} title="条件设置" onCancel={() => setConditionDialog(null)} onOk={saveConditions} okText="确定" cancelText="取消">
      <div className="flow-condition-editor-head"><b>＊ 条件</b><Button type="link" icon={<PlusOutlined />} onClick={() => setConditionDraft((current) => [...current, { field: '金额', operator: '大于', value: '' }])}>添加条件</Button></div>
      <Table size="small" pagination={false} rowKey={(_, index) => index} dataSource={conditionDraft} columns={[
        { title: '序号', width: 64, render: (_, __, index) => index + 1 },
        { title: '名称', width: 162, render: (_, condition, index) => <Select value={condition.field} options={conditionFields.map((item) => ({ value: item }))} onChange={(field) => setConditionDraft((current) => current.map((row, i) => i === index ? { ...row, field } : row))} /> },
        { title: '关系', width: 117, render: (_, condition, index) => <Select value={condition.operator} options={operators.map((item) => ({ value: item }))} onChange={(operator) => setConditionDraft((current) => current.map((row, i) => i === index ? { ...row, operator } : row))} /> },
        { title: '值', render: (_, condition, index) => <Input value={condition.value} placeholder="请输入值" onChange={(event) => setConditionDraft((current) => current.map((row, i) => i === index ? { ...row, value: event.target.value } : row))} /> },
        { title: '操作', width: 81, render: (_, __, index) => <Button type="link" danger onClick={() => setConditionDraft((current) => current.filter((_, i) => i !== index))}>删除</Button> },
      ]} />
      <div className="flow-condition-logic">多条件关系 <Switch checked={conditionLogic === 'OR'} onChange={(checked) => setConditionLogic(checked ? 'OR' : 'AND')} /> <b>{conditionLogic === 'OR' ? '或' : '并'}</b></div>
    </Modal>

    <Modal className="flow-sign-modal" width={540} visible={!!signDialog} title="会签人设置" onCancel={() => setSignDialog(null)} onOk={saveSign} okText="确定" cancelText="取消">
      <Typography.Paragraph type="secondary">至少设置 2 位会签角色，全部通过后流程继续。</Typography.Paragraph>
      <Table size="small" pagination={false} rowKey="key" dataSource={signDraft.map((role, index) => ({ key: index, role }))} columns={[
        { title: '序号', width: 64, render: (_, __, index) => index + 1 },
        { title: '会签角色', render: (_, row, index) => <Select value={row.role || undefined} options={roleOptions} placeholder="选择角色" onChange={(role) => setSignDraft((current) => current.map((item, i) => i === index ? role : item))} /> },
        { title: '角色成员', width: 99, render: (_, row) => (roles.find((item) => item.name === row.role)?.memberCount ?? roles.find((item) => item.name === row.role)?.members?.length ?? 0) + ' 人' },
        { title: '操作', width: 72, render: (_, __, index) => <Button type="link" danger onClick={() => setSignDraft((current) => current.filter((_, i) => i !== index))}>删除</Button> },
      ]} />
      <Button type="link" icon={<PlusOutlined />} onClick={() => setSignDraft((current) => [...current, ''])}>添加会签人</Button>
      <div className="flow-sign-rule"><span>通过规则</span><Radio.Group value={signRule} onChange={(event) => setSignRule(event.target.value)}><Radio value="all">全部通过</Radio><Radio value="any">任一通过</Radio></Radio.Group></div>
    </Modal>
  </>;
}
