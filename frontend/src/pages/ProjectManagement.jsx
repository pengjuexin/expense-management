import React from 'react';
import CatalogManagement from '../components/CatalogManagement';
import { api } from '../services/api';

const fields = [
  { key: 'code', label: '项目编码', columnWidth: 150, filterWidth: 150, maxLength: 40, placeholder: '如 XM006', aliases: ['项目编码', '编码', 'code'] },
  { key: 'name', label: '项目名称', columnWidth: 280, filterWidth: 220, maxLength: 100, aliases: ['项目名称', '名称', 'name'] },
  { key: 'organization', label: '组织', columnWidth: 200, filterWidth: 200, maxLength: 100, aliases: ['组织', 'organization', 'org'] },
  { key: 'manager', label: '项目经理姓名', columnWidth: 150, filterWidth: 150, maxLength: 50, aliases: ['项目经理姓名', '项目经理', 'manager'] },
];

const actions = { list: api.listManagedProjects, save: api.saveManagedProject, remove: api.deleteManagedProject, importRows: api.importManagedProjects };

export default function ProjectManagement() {
  return <CatalogManagement itemName="项目" fields={fields} actions={actions} fileInputId="project-import-file" scrollWidth={934} />;
}
