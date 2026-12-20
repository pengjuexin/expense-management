import React from 'react';
import CatalogManagement from '../components/CatalogManagement';
import { api } from '../services/api';

const fields = [
  { key: 'code', label: '供应商编码', columnWidth: 130, filterWidth: 150, maxLength: 40, placeholder: '如 GYS006', aliases: ['供应商编码', '编码', 'code'] },
  { key: 'name', label: '名称', columnWidth: 250, filterWidth: 180, maxLength: 100, aliases: ['名称', '供应商名称', 'name'] },
  { key: 'shortName', label: '简称', columnWidth: 120, filterWidth: 130, maxLength: 60, aliases: ['简称', 'shortname', 'short_name'] },
  { key: 'category', label: '分类', columnWidth: 110, filterWidth: 120, maxLength: 40, aliases: ['分类', 'category'] },
  { key: 'region', label: '地区', columnWidth: 110, filterWidth: 120, maxLength: 40, aliases: ['地区', 'region'] },
  { key: 'industry', label: '行业', columnWidth: 110, filterWidth: 120, maxLength: 40, aliases: ['行业', 'industry'] },
  { key: 'address', label: '办公地址', columnWidth: 240, filterWidth: 200, maxLength: 120, aliases: ['办公地址', '地址', 'address'] },
  { key: 'language', label: '语言', columnWidth: 90, filterWidth: 100, maxLength: 40, aliases: ['语言', 'language'] },
];

const actions = { list: api.listSuppliers, save: api.saveSupplier, remove: api.deleteSupplier, importRows: api.importSuppliers };

export default function Suppliers() {
  return <CatalogManagement itemName="供应商" fields={fields} actions={actions} fileInputId="supplier-import-file" scrollWidth={1314} />;
}
