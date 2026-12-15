-- 全量初始化数据：标准配置、账簿科目、基础资料及本地演示数据。
USE my_app;
SET NAMES utf8mb4;

-- ===== 标准目录、表单、审批流、模板和原型组织架构 =====
-- 标准表单、审批流和分组模板的关系化默认值


START TRANSACTION;

-- 移除已废弃的通用报销单目录节点；保留已生成单据引用的历史表单/流程版本。
DELETE FROM feikong_config_catalog_node WHERE node_id='generic-reimbursement';

-- ===== 业务字段字典：表单字段 business_field_key 指向 feikong_document_business 的 typed 列 =====
INSERT IGNORE INTO feikong_business_field(
  business_field_key,field_label,target_table,target_column,value_type,collection_scope,sort_order,enabled,description
) VALUES
('sourcePreapprovalNo','关联事前审批单号','feikong_document_business','source_preapproval_no','TEXT','HEADER',1,1,NULL),
('sourceAdvanceNo','关联预付款单号','feikong_document_business','source_advance_no','TEXT','HEADER',2,1,NULL),
('offsetAmount','冲销/抵扣金额','feikong_document_business','offset_amount','NUMBER','HEADER',3,1,NULL),
('expectedReturnDate','预计核销/还款/完成日期','feikong_document_business','expected_return_date','DATE','HEADER',4,1,NULL),
('description','报销说明/备注','feikong_document_business','description','TEXT','HEADER',5,1,NULL),
('reason','申请/立项/借支说明','feikong_document_business','reason','TEXT','HEADER',6,1,NULL),
('projectCode','项目编码','feikong_document_business','project_code','TEXT','HEADER',7,1,NULL),
('projectName','项目名称','feikong_document_business','project_name','TEXT','HEADER',8,1,NULL),
('projectType','项目类型','feikong_document_business','project_type','TEXT','HEADER',9,1,NULL),
('businessObject','业务对象','feikong_document_business','business_object','TEXT','HEADER',10,1,'广告项目/服务事项/维修对象/软件名称/培训主题等'),
('businessContent','业务内容','feikong_document_business','business_content','TEXT','HEADER',11,1,'业务内容/施工范围/用工内容'),
('counterpartyName','相对方名称','feikong_document_business','counterparty_name','TEXT','HEADER',12,1,'合作方/服务机构/维修单位/供应商/出租方等'),
('contractNo','合同编号','feikong_document_business','contract_no','TEXT','HEADER',13,1,NULL),
('feeType','费用类型','feikong_document_business','fee_type','TEXT','HEADER',14,1,NULL),
('expenseStartDate','费用开始日期','feikong_document_business','expense_start_date','DATE','HEADER',15,1,NULL),
('expenseEndDate','费用结束日期','feikong_document_business','expense_end_date','DATE','HEADER',16,1,NULL),
('businessStartDate','业务/期间开始日期','feikong_document_business','business_start_date','PERIOD','HEADER',17,1,'期间字段会同时写入 period_text 和起止日期'),
('businessEndDate','业务/期间结束日期','feikong_document_business','business_end_date','DATE','HEADER',18,1,NULL),
('periodText','期间原文','feikong_document_business','period_text','TEXT','HEADER',19,1,NULL),
('address','地址','feikong_document_business','address','TEXT','HEADER',20,1,NULL),
('channel','渠道/方式','feikong_document_business','channel','TEXT','HEADER',21,1,'投放渠道/招聘渠道/运输方式/出行方式/用工形式等'),
('quantity','数量','feikong_document_business','quantity','NUMBER','HEADER',22,1,'数量/人数/套数/用量'),
('unit','单位','feikong_document_business','unit','TEXT','HEADER',23,1,NULL),
('unitPrice','单价','feikong_document_business','unit_price','NUMBER','HEADER',24,1,NULL),
('areaSqm','面积（平方米）','feikong_document_business','area_sqm','NUMBER','HEADER',25,1,NULL),
('headcount','人数','feikong_document_business','headcount','NUMBER','HEADER',26,1,NULL),
('estimatedTaxInclusiveAmount','预估含税金额','feikong_document_business','estimated_tax_inclusive_amount','NUMBER','HEADER',27,1,NULL),
('taxRate','税率','feikong_document_business','tax_rate','NUMBER','HEADER',28,1,'同时保留 tax_rate_text 原文'),
('invoiceType','发票类型','feikong_document_business','invoice_type','TEXT','HEADER',29,1,NULL),
('invoiceRequired','是否需要发票','feikong_document_business','invoice_required','BOOLEAN','HEADER',30,1,NULL),
('invoiceCount','发票数量','feikong_document_business','invoice_count','NUMBER','HEADER',31,1,NULL),
('origin','出发地','feikong_document_business','origin','TEXT','HEADER',32,1,NULL),
('destination','目的地','feikong_document_business','destination','TEXT','HEADER',33,1,NULL),
('transportMode','交通方式','feikong_document_business','transport_mode','TEXT','HEADER',34,1,NULL),
('travelReason','出差事由','feikong_document_business','travel_reason','TEXT','HEADER',35,1,NULL),
('vehiclePlate','车牌号','feikong_document_business','vehicle_plate','TEXT','HEADER',36,1,NULL),
('fuelCardNo','油卡号','feikong_document_business','fuel_card_no','TEXT','HEADER',37,1,NULL),
('relatedPersonName','相关人员','feikong_document_business','related_person_name','TEXT','HEADER',38,1,'报销人/员工/借款人/奖励对象/收款人'),
('relatedPersonPosition','相关人员职务','feikong_document_business','related_person_position','TEXT','HEADER',39,1,NULL),
('expectedPaymentDate','预计付款日期','feikong_document_business','expected_payment_date','DATE','HEADER',40,1,NULL),
('receiptDate','收款日期','feikong_document_business','receipt_date','DATE','HEADER',41,1,NULL),
('rechargeAmount','充值金额','feikong_document_business','recharge_amount','NUMBER','HEADER',42,1,NULL),
('retentionAmount','质保金/留存金额','feikong_document_business','retention_amount','NUMBER','HEADER',43,1,NULL),
('invoicePeriod','发票期间','feikong_document_business','invoice_period','TEXT','HEADER',44,1,NULL),
('prepaymentAmount','预付款金额','feikong_document_business','prepayment_amount','NUMBER','HEADER',45,1,NULL),
('invoiceDifferenceReason','发票差异原因','feikong_document_business','invoice_difference_reason','TEXT','HEADER',46,1,NULL),
('monthlyRent','月租金','feikong_document_business','monthly_rent','NUMBER','HEADER',47,1,NULL),
('monthlyPropertyFee','月物业费','feikong_document_business','monthly_property_fee','NUMBER','HEADER',48,1,NULL),
('depositAmount','押金','feikong_document_business','deposit_amount','NUMBER','HEADER',49,1,NULL),
('rentIncrease','租金递增','feikong_document_business','rent_increase','TEXT','HEADER',50,1,NULL),
('paymentMethod','付款方式','feikong_document_business','payment_method','TEXT','HEADER',51,1,NULL),
('meterPower','电表/水电','feikong_document_business','meter_power','TEXT','HEADER',52,1,NULL),
('rentNature','租赁性质','feikong_document_business','rent_nature','TEXT','HEADER',53,1,NULL),
('rentInvoice','租金发票','feikong_document_business','rent_invoice','TEXT','HEADER',54,1,NULL),
('contractYears','合同年限','feikong_document_business','contract_years','TEXT','HEADER',55,1,NULL),
('negotiator','谈判人','feikong_document_business','negotiator','TEXT','HEADER',56,1,NULL),
('departmentManager','部门负责人','feikong_document_business','department_manager','TEXT','HEADER',57,1,NULL);

-- flow / advertising / version_id=91
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(91,'flow','advertising',1,'PUBLISHED',1,'2026-12-08 19:01:42.246','system','system','2026-12-08 19:01:42.250');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(211,91,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(212,91,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(213,91,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(214,91,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(215,91,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(127,212,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(128,213,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(129,214,'APPROVER','role-cashier','出纳',0);

-- flow / advertising-preapproval / version_id=92
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(92,'flow','advertising-preapproval',1,'PUBLISHED',1,'2026-12-08 19:01:42.268','system','system','2026-12-08 19:01:42.269');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(216,92,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(217,92,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(218,92,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(219,92,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(220,92,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(130,217,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(131,218,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(132,219,'APPROVER','role-cashier','出纳',0);

-- flow / audit / version_id=93
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(93,'flow','audit',1,'PUBLISHED',1,'2026-12-08 19:01:42.281','system','system','2026-12-08 19:01:42.282');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(221,93,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(222,93,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(223,93,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(224,93,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(225,93,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(133,222,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(134,223,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(135,224,'APPROVER','role-cashier','出纳',0);

-- flow / audit-preapproval / version_id=94
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(94,'flow','audit-preapproval',1,'PUBLISHED',1,'2026-12-08 19:01:42.295','system','system','2026-12-08 19:01:42.296');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(226,94,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(227,94,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(228,94,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(229,94,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(230,94,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(136,227,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(137,228,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(138,229,'APPROVER','role-cashier','出纳',0);

-- flow / dorm-preapproval / version_id=95
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(95,'flow','dorm-preapproval',1,'PUBLISHED',1,'2026-12-08 19:01:42.308','system','system','2026-12-08 19:01:42.308');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(231,95,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(232,95,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(233,95,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(234,95,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(235,95,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(139,232,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(140,233,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(141,234,'APPROVER','role-cashier','出纳',0);

-- flow / engineering-advance / version_id=96
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(96,'flow','engineering-advance',1,'PUBLISHED',1,'2026-12-08 19:01:42.318','system','system','2026-12-08 19:01:42.319');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(236,96,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(237,96,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(238,96,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(239,96,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(240,96,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(142,237,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(143,238,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(144,239,'APPROVER','role-cashier','出纳',0);

-- flow / engineering-deposit-return / version_id=97
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(97,'flow','engineering-deposit-return',1,'PUBLISHED',1,'2026-12-08 19:01:42.328','system','system','2026-12-08 19:01:42.328');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(241,97,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(242,97,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(243,97,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(244,97,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(245,97,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(145,242,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(146,243,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(147,244,'APPROVER','role-cashier','出纳',0);

-- flow / engineering-preapproval / version_id=98
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(98,'flow','engineering-preapproval',1,'PUBLISHED',1,'2026-12-08 19:01:42.339','system','system','2026-12-08 19:01:42.340');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(246,98,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(247,98,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(248,98,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(249,98,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(250,98,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(148,247,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(149,248,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(150,249,'APPROVER','role-cashier','出纳',0);

-- flow / engineering-settlement / version_id=99
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(99,'flow','engineering-settlement',1,'PUBLISHED',1,'2026-12-08 19:01:42.347','system','system','2026-12-08 19:01:42.348');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(251,99,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(252,99,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(253,99,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(254,99,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(255,99,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(151,252,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(152,253,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(153,254,'APPROVER','role-cashier','出纳',0);

-- flow / environment / version_id=100
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(100,'flow','environment',1,'PUBLISHED',1,'2026-12-08 19:01:42.356','system','system','2026-12-08 19:01:42.357');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(256,100,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(257,100,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(258,100,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(259,100,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(260,100,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(154,257,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(155,258,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(156,259,'APPROVER','role-cashier','出纳',0);

-- flow / factory-renovation / version_id=101
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(101,'flow','factory-renovation',1,'PUBLISHED',1,'2026-12-08 19:01:42.365','system','system','2026-12-08 19:01:42.366');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(261,101,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(262,101,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(263,101,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(264,101,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(265,101,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(157,262,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(158,263,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(159,264,'APPROVER','role-cashier','出纳',0);

-- flow / freight / version_id=102
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(102,'flow','freight',1,'PUBLISHED',1,'2026-12-08 19:01:42.373','system','system','2026-12-08 19:01:42.374');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(266,102,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(267,102,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(268,102,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(269,102,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(270,102,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(160,267,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(161,268,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(162,269,'APPROVER','role-cashier','出纳',0);

-- flow / fuel / version_id=103
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(103,'flow','fuel',1,'PUBLISHED',1,'2026-12-08 19:01:42.382','system','system','2026-12-08 19:01:42.382');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(271,103,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(272,103,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(273,103,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(274,103,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(275,103,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(163,272,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(164,273,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(165,274,'APPROVER','role-cashier','出纳',0);

-- flow / generic-reimbursement / version_id=104
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(104,'flow','generic-reimbursement',1,'PUBLISHED',1,'2026-12-08 19:01:42.391','system','system','2026-12-08 19:01:42.391');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(276,104,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(277,104,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(278,104,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(279,104,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(280,104,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(166,277,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(167,278,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(168,279,'APPROVER','role-cashier','出纳',0);

-- flow / injury-compensation / version_id=105
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(105,'flow','injury-compensation',1,'PUBLISHED',1,'2026-12-08 19:01:42.400','system','system','2026-12-08 19:01:42.401');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(281,105,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(282,105,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(283,105,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(284,105,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(285,105,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(169,282,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(170,283,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(171,284,'APPROVER','role-cashier','出纳',0);

-- flow / insurance / version_id=106
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(106,'flow','insurance',1,'PUBLISHED',1,'2026-12-08 19:01:42.409','system','system','2026-12-08 19:01:42.409');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(286,106,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(287,106,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(288,106,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(289,106,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(290,106,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(172,287,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(173,288,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(174,289,'APPROVER','role-cashier','出纳',0);

-- flow / insurance-preapproval / version_id=107
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(107,'flow','insurance-preapproval',1,'PUBLISHED',1,'2026-12-08 19:01:42.414','system','system','2026-12-08 19:01:42.414');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(291,107,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(292,107,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(293,107,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(294,107,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(295,107,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(175,292,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(176,293,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(177,294,'APPROVER','role-cashier','出纳',0);

-- flow / labour / version_id=108
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(108,'flow','labour',1,'PUBLISHED',1,'2026-12-08 19:01:42.422','system','system','2026-12-08 19:01:42.422');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(296,108,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(297,108,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(298,108,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(299,108,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(300,108,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(178,297,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(179,298,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(180,299,'APPROVER','role-cashier','出纳',0);

-- flow / labour-preapproval / version_id=109
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(109,'flow','labour-preapproval',1,'PUBLISHED',1,'2026-12-08 19:01:42.429','system','system','2026-12-08 19:01:42.429');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(301,109,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(302,109,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(303,109,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(304,109,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(305,109,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(181,302,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(182,303,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(183,304,'APPROVER','role-cashier','出纳',0);

-- flow / other / version_id=110
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(110,'flow','other',1,'PUBLISHED',1,'2026-12-08 19:01:42.437','system','system','2026-12-08 19:01:42.438');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(306,110,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(307,110,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(308,110,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(309,110,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(310,110,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(184,307,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(185,308,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(186,309,'APPROVER','role-cashier','出纳',0);

-- flow / personal-loan / version_id=111
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(111,'flow','personal-loan',1,'PUBLISHED',1,'2026-12-08 19:01:42.445','system','system','2026-12-08 19:01:42.445');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(311,111,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(312,111,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(313,111,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(314,111,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(315,111,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(187,312,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(188,313,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(189,314,'APPROVER','role-cashier','出纳',0);

-- flow / recruitment / version_id=112
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(112,'flow','recruitment',1,'PUBLISHED',1,'2026-12-08 19:01:42.453','system','system','2026-12-08 19:01:42.454');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(316,112,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(317,112,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(318,112,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(319,112,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(320,112,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(190,317,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(191,318,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(192,319,'APPROVER','role-cashier','出纳',0);

-- flow / rent-advance / version_id=113
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(113,'flow','rent-advance',1,'PUBLISHED',1,'2026-12-08 19:01:42.460','system','system','2026-12-08 19:01:42.461');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(321,113,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(322,113,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(323,113,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(324,113,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(325,113,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(193,322,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(194,323,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(195,324,'APPROVER','role-cashier','出纳',0);

-- flow / rent-invoice / version_id=114
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(114,'flow','rent-invoice',1,'PUBLISHED',1,'2026-12-08 19:01:42.467','system','system','2026-12-08 19:01:42.468');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(326,114,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(327,114,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(328,114,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(329,114,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(330,114,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(196,327,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(197,328,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(198,329,'APPROVER','role-cashier','出纳',0);

-- flow / rent-preapproval / version_id=115
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(115,'flow','rent-preapproval',1,'PUBLISHED',1,'2026-12-08 19:01:42.474','system','system','2026-12-08 19:01:42.474');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(331,115,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(332,115,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(333,115,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(334,115,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(335,115,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(199,332,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(200,333,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(201,334,'APPROVER','role-cashier','出纳',0);

-- flow / repair / version_id=116
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(116,'flow','repair',1,'PUBLISHED',1,'2026-12-08 19:01:42.480','system','system','2026-12-08 19:01:42.480');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(336,116,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(337,116,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(338,116,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(339,116,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(340,116,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(202,337,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(203,338,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(204,339,'APPROVER','role-cashier','出纳',0);

-- flow / reward / version_id=117
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(117,'flow','reward',1,'PUBLISHED',1,'2026-12-08 19:01:42.488','system','system','2026-12-08 19:01:42.489');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(341,117,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(342,117,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(343,117,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(344,117,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(345,117,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(205,342,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(206,343,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(207,344,'APPROVER','role-cashier','出纳',0);

-- flow / social-refund / version_id=118
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(118,'flow','social-refund',1,'PUBLISHED',1,'2026-12-08 19:01:42.499','system','system','2026-12-08 19:01:42.500');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(346,118,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(347,118,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(348,118,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(349,118,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(350,118,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(208,347,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(209,348,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(210,349,'APPROVER','role-cashier','出纳',0);

-- flow / software / version_id=119
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(119,'flow','software',1,'PUBLISHED',1,'2026-12-08 19:01:42.508','system','system','2026-12-08 19:01:42.508');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(351,119,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(352,119,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(353,119,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(354,119,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(355,119,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(211,352,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(212,353,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(213,354,'APPROVER','role-cashier','出纳',0);

-- flow / software-preapproval / version_id=120
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(120,'flow','software-preapproval',1,'PUBLISHED',1,'2026-12-08 19:01:42.514','system','system','2026-12-08 19:01:42.515');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(356,120,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(357,120,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(358,120,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(359,120,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(360,120,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(214,357,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(215,358,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(216,359,'APPROVER','role-cashier','出纳',0);

-- flow / supplies / version_id=121
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(121,'flow','supplies',1,'PUBLISHED',1,'2026-12-08 19:01:42.521','system','system','2026-12-08 19:01:42.522');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(361,121,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(362,121,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(363,121,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(364,121,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(365,121,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(217,362,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(218,363,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(219,364,'APPROVER','role-cashier','出纳',0);

-- flow / traffic / version_id=122
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(122,'flow','traffic',1,'PUBLISHED',1,'2026-12-08 19:01:42.528','system','system','2026-12-08 19:01:42.528');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(366,122,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(367,122,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(368,122,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(369,122,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(370,122,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(220,367,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(221,368,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(222,369,'APPROVER','role-cashier','出纳',0);

-- flow / training / version_id=123
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(123,'flow','training',1,'PUBLISHED',1,'2026-12-08 19:01:42.540','system','system','2026-12-08 19:01:42.540');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(371,123,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(372,123,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(373,123,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(374,123,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(375,123,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(223,372,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(224,373,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(225,374,'APPROVER','role-cashier','出纳',0);

-- flow / training-preapproval / version_id=124
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(124,'flow','training-preapproval',1,'PUBLISHED',1,'2026-12-08 19:01:42.547','system','system','2026-12-08 19:01:42.548');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(376,124,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(377,124,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(378,124,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(379,124,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(380,124,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(226,377,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(227,378,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(228,379,'APPROVER','role-cashier','出纳',0);

-- flow / travel / version_id=125
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(125,'flow','travel',1,'PUBLISHED',1,'2026-12-08 19:01:42.554','system','system','2026-12-08 19:01:42.555');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(381,125,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(382,125,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(383,125,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(384,125,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(385,125,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(229,382,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(230,383,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(231,384,'APPROVER','role-cashier','出纳',0);

-- flow / travel-preapproval / version_id=126
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(126,'flow','travel-preapproval',1,'PUBLISHED',1,'2026-12-08 19:01:42.559','system','system','2026-12-08 19:01:42.560');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(386,126,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(387,126,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(388,126,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(389,126,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(390,126,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(232,387,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(233,388,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(234,389,'APPROVER','role-cashier','出纳',0);

-- flow / water / version_id=127
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(127,'flow','water',1,'PUBLISHED',1,'2026-12-08 19:01:42.567','system','system','2026-12-08 19:01:42.568');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(391,127,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(392,127,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(393,127,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(394,127,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(395,127,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(235,392,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(236,393,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(237,394,'APPROVER','role-cashier','出纳',0);

-- flow / welfare / version_id=128
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(128,'flow','welfare',1,'PUBLISHED',1,'2026-12-08 19:01:42.573','system','system','2026-12-08 19:01:42.574');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(396,128,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(397,128,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(398,128,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(399,128,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(400,128,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(238,397,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(239,398,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(240,399,'APPROVER','role-cashier','出纳',0);

-- flow / PREAPPROVAL / version_id=129
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(129,'flow','PREAPPROVAL',1,'PUBLISHED',1,'2026-12-08 19:01:42.579','system','system','2026-12-08 19:01:42.579');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(401,129,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(402,129,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(403,129,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(404,129,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(405,129,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(241,402,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(242,403,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(243,404,'APPROVER','role-cashier','出纳',0);

-- flow / ADVANCE / version_id=130
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(130,'flow','ADVANCE',1,'PUBLISHED',1,'2026-12-08 19:01:42.586','system','system','2026-12-08 19:01:42.586');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(406,130,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(407,130,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(408,130,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(409,130,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(410,130,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(244,407,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(245,408,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(246,409,'APPROVER','role-cashier','出纳',0);

-- flow / REIMBURSEMENT / version_id=131
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(131,'flow','REIMBURSEMENT',1,'PUBLISHED',1,'2026-12-08 19:01:42.591','system','system','2026-12-08 19:01:42.592');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(411,131,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(412,131,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(413,131,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(414,131,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(415,131,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(247,412,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(248,413,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(249,414,'APPROVER','role-cashier','出纳',0);

-- flow / LOAN / version_id=132
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(132,'flow','LOAN',1,'PUBLISHED',1,'2026-12-08 19:01:42.600','system','system','2026-12-08 19:01:42.600');
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(416,132,'submitter','提单人','START',0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(417,132,'store-manager','店长审批','APPROVER',1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(418,132,'finance-review','财务复核','APPROVER',2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(419,132,'cashier','出纳付款','APPROVER',3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node(flow_node_id,flow_version_id,node_key,node_name,node_type,sort_order,sign_rule,condition_logic,yes_route_label,no_route_label) VALUES(420,132,'finish','完成','END',4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(250,417,'APPROVER','role-store-manager','店长',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(251,418,'APPROVER','role-finance-reviewer','财务复核',0);
INSERT IGNORE INTO feikong_flow_node_role(flow_node_role_id,flow_node_id,assignment_type,role_key,role_name_snapshot,sort_order) VALUES(252,419,'APPROVER','role-cashier','出纳',0);

-- folder-form / REIMBURSEMENT / version_id=133
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(133,'folder-form','REIMBURSEMENT',1,'PUBLISHED',1,'2026-12-08 19:01:42.606','system','system','2026-12-08 19:01:42.606');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(48,133,'folder-reimbursement-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(373,133,48,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(133,NULL,NULL,0);

-- folder-form / ADVANCE / version_id=134
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(134,'folder-form','ADVANCE',1,'PUBLISHED',1,'2026-12-08 19:01:42.611','system','system','2026-12-08 19:01:42.613');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(49,134,'folder-advance-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(374,134,49,'expectedReturnDate','预计核销日期','date',NULL,0,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(375,134,49,'reason','申请说明','textarea',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(134,NULL,NULL,0);

-- folder-form / LOAN / version_id=135
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(135,'folder-form','LOAN',1,'PUBLISHED',1,'2026-12-08 19:01:42.618','system','system','2026-12-08 19:01:42.618');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(50,135,'folder-loan-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(376,135,50,'expectedReturnDate','预计还款日期','date',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(377,135,50,'reason','借支说明','textarea',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(135,NULL,NULL,0);

-- folder-form / PREAPPROVAL / version_id=136
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(136,'folder-form','PREAPPROVAL',1,'PUBLISHED',1,'2026-12-08 19:01:42.621','system','system','2026-12-08 19:01:42.622');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(51,136,'folder-preapproval-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(378,136,51,'reason','立项说明','textarea',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(136,NULL,NULL,0);

-- folder-form / default / version_id=137
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(137,'folder-form','default',1,'PUBLISHED',1,'2026-12-08 19:01:42.625','system','system','2026-12-08 19:01:42.626');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(52,137,'folder-default-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(379,137,52,'applicationDescription','申请说明','textarea',NULL,0,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(137,NULL,NULL,0);

-- form / advertising / version_id=138
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(138,'form','advertising',1,'PUBLISHED',1,'2026-12-08 19:01:42.628','system','system','2026-12-08 19:01:42.629');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(53,138,'advertising-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(380,138,53,'advertisingProject','广告项目','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(384,138,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(381,138,53,'advertisingChannel','投放渠道','select',NULL,0,12,NULL,'static',NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(385,138,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(382,138,53,'partner','合作方','text',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(386,138,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(383,138,53,'contractApproval','合同 / 审批流程','file',NULL,0,24,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(387,138,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(70,381,'门店物料','门店物料',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(71,381,'线上投放','线上投放',1);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(72,381,'车身广告','车身广告',2);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(73,381,'其他','其他',3);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(138,0.00,NULL,0);

-- form / advertising-preapproval / version_id=139
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(139,'form','advertising-preapproval',1,'PUBLISHED',1,'2026-12-08 19:01:42.639','system','system','2026-12-08 19:01:42.639');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(54,139,'advertising-special','广告推广专项',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(388,139,54,'advertisingPartner','合作方名称','text',NULL,0,8,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(395,139,NULL,'summary','立项名称','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(389,139,54,'advertisingContractNo','合同编号','text',NULL,0,8,NULL,NULL,NULL,1,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(396,139,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(390,139,54,'advertisingContent','投放内容/媒体','text',NULL,0,8,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(391,139,54,'advertisingDates','投放起止','text',NULL,0,8,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(392,139,54,'advertisingEstimate','预估含税金额','amount',NULL,0,8,NULL,NULL,NULL,1,4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(393,139,54,'advertisingTaxRate','约定税率','text',NULL,0,8,NULL,NULL,NULL,1,5,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(394,139,54,'advertisingInvoiceType','约定发票类型','text',NULL,0,8,NULL,NULL,NULL,1,6,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(139,0.00,NULL,0);

-- form / audit / version_id=140
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(140,'form','audit',1,'PUBLISHED',1,'2026-12-08 19:01:42.645','system','system','2026-12-08 19:01:42.646');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(55,140,'audit-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(397,140,55,'serviceItem','服务事项','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(401,140,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(398,140,55,'serviceProvider','服务机构','text',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(402,140,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(399,140,55,'servicePeriod','服务期间','text',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(403,140,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(400,140,55,'applicationAttachment','申请单','file',NULL,0,24,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(404,140,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(140,0.00,NULL,0);

-- form / audit-preapproval / version_id=141
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(141,'form','audit-preapproval',1,'PUBLISHED',1,'2026-12-08 19:01:42.652','system','system','2026-12-08 19:01:42.653');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(56,141,'audit-special','咨询服务专项',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(405,141,56,'serviceItem','服务事项','text',NULL,0,8,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(411,141,NULL,'summary','立项名称','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(406,141,56,'serviceProvider','服务机构','text',NULL,0,8,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(412,141,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(407,141,56,'servicePeriod','服务期间','text',NULL,0,8,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(408,141,56,'auditEstimate','预估含税金额','amount',NULL,0,8,NULL,NULL,NULL,1,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(409,141,56,'auditTaxRate','约定税率','text',NULL,0,8,NULL,NULL,NULL,1,4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(410,141,56,'auditInvoiceType','约定发票类型','text',NULL,0,8,NULL,NULL,NULL,1,5,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(141,0.00,NULL,0);

-- form / dorm-preapproval / version_id=142
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(142,'form','dorm-preapproval',1,'PUBLISHED',1,'2026-12-08 19:01:42.658','system','system','2026-12-08 19:01:42.659');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(57,142,'dorm-special','宿舍租赁专项',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(413,142,57,'dormLessor','出租方名称','text',NULL,0,8,NULL,NULL,NULL,1,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(422,142,NULL,'summary','立项名称','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(414,142,57,'dormContractNo','合同编号','text',NULL,0,8,NULL,NULL,NULL,1,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(423,142,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(415,142,57,'dormAddress','租赁地址','text',NULL,0,8,NULL,NULL,NULL,1,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(416,142,57,'dormCount','宿舍套数','number',NULL,0,8,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(417,142,57,'dormMonthlyRent','月租金（元）','amount',NULL,0,8,NULL,NULL,NULL,1,4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(418,142,57,'dormDates','租赁起止','text',NULL,0,8,NULL,NULL,NULL,0,5,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(419,142,57,'dormEstimate','预估含税金额','amount',NULL,0,8,NULL,NULL,NULL,1,6,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(420,142,57,'dormTaxRate','约定税率','text',NULL,0,8,NULL,NULL,NULL,1,7,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(421,142,57,'dormInvoiceType','约定发票类型','text',NULL,0,8,NULL,NULL,NULL,1,8,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(142,0.00,NULL,0);

-- form / engineering-advance / version_id=143
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(143,'form','engineering-advance',1,'PUBLISHED',1,'2026-12-08 19:01:42.666','system','system','2026-12-08 19:01:42.667');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(58,143,'engineering-advance-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(424,143,58,'expectedPaymentDate','预计付款日期','date',NULL,0,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(425,143,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(426,143,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,1,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(427,143,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(143,0.00,NULL,0);

-- form / engineering-deposit-return / version_id=144
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(144,'form','engineering-deposit-return',1,'PUBLISHED',1,'2026-12-08 19:01:42.671','system','system','2026-12-08 19:01:42.672');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(59,144,'engineering-deposit-return-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(428,144,59,'applicationType','申请类型','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(432,144,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(429,144,59,'projectName','工程项目','text',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(433,144,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(430,144,59,'contractNo','合同编号','text',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(434,144,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(431,144,59,'advanceApplication','工程预付款申请单','file',NULL,0,24,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(435,144,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(144,0.00,NULL,0);

-- form / engineering-preapproval / version_id=145
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(145,'form','engineering-preapproval',1,'PUBLISHED',1,'2026-12-08 19:01:42.678','system','system','2026-12-08 19:01:42.678');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(60,145,'renovation-project','装修专项',0);
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(61,145,'air-conditioning-project','空调安装专项',1);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(436,145,60,'projectCode','项目名称','text',NULL,1,8,NULL,NULL,NULL,1,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(446,145,61,'airconModel','设备型号','text',NULL,0,8,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(452,145,NULL,'summary','立项名称','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(437,145,60,'projectType','项目类型','select',NULL,1,8,NULL,NULL,NULL,1,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(447,145,61,'airconQuantity','数量','number',NULL,0,8,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(453,145,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(438,145,60,'projectArea','项目面积（m²）','number',NULL,0,8,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(448,145,61,'airconInstallationUnit','安装单位','text',NULL,0,8,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(439,145,60,'engineeringUnitPrice','工程单价（元/平方米）','amount',NULL,0,8,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(449,145,61,'airconEstimatedAmount','预计含税金额','amount',NULL,0,8,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(440,145,60,'renovationEstimate','预计含税金额','amount',NULL,1,8,NULL,NULL,NULL,1,4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(450,145,61,'airconTaxRate','约定税率','select',NULL,0,8,NULL,NULL,NULL,0,4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(441,145,60,'renovationTaxRate','约定税率','select',NULL,0,8,NULL,NULL,NULL,1,5,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(451,145,61,'airconInvoiceType','约定发票类型','select',NULL,0,8,NULL,NULL,NULL,0,5,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(442,145,60,'renovationInvoiceType','约定发票类型','select',NULL,0,8,NULL,NULL,NULL,1,6,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(443,145,60,'renovationStartDate','计划开工日期','date',NULL,0,8,NULL,NULL,NULL,0,7,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(444,145,60,'expectedReturnDate','计划竣工日期','date',NULL,0,8,NULL,NULL,NULL,0,8,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(445,145,60,'reason','施工范围','textarea',NULL,0,24,NULL,NULL,NULL,0,9,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(74,437,'整体翻新','整体翻新',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(75,437,'局部改造','局部改造',1);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(76,441,'9%','9%',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(77,441,'13%','13%',1);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(78,442,'增值税专用发票','增值税专用发票',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(79,442,'增值税普通发票','增值税普通发票',1);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(80,450,'9%','9%',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(81,450,'13%','13%',1);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(82,451,'增值税专用发票','增值税专用发票',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(83,451,'增值税普通发票','增值税普通发票',1);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(145,0.00,NULL,0);

-- form / engineering-settlement / version_id=146
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(146,'form','engineering-settlement',1,'PUBLISHED',1,'2026-12-08 19:01:42.694','system','system','2026-12-08 19:01:42.695');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(62,146,'engineering-settlement-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(454,146,62,'siteStartDate','进场日期','date',NULL,0,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(457,146,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(455,146,62,'completionDate','完工日期','date',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(458,146,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(456,146,62,'retentionAmount','质保金','amount',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(459,146,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(460,146,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(146,0.00,NULL,0);

-- form / environment / version_id=147
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(147,'form','environment',1,'PUBLISHED',1,'2026-12-08 19:01:42.700','system','system','2026-12-08 19:01:42.701');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(63,147,'environment-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(461,147,63,'serviceStore','服务门店','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(464,147,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(462,147,63,'serviceItem','服务项目','select',NULL,0,12,NULL,'static',NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(465,147,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(463,147,63,'feeList','费用清单','file',NULL,0,24,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(466,147,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(467,147,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(84,462,'消杀','消杀',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(85,462,'清洁','清洁',1);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(86,462,'垃圾清运','垃圾清运',2);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(87,462,'其他','其他',3);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(147,0.00,NULL,0);

-- form / factory-renovation / version_id=148
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(148,'form','factory-renovation',1,'PUBLISHED',1,'2026-12-08 19:01:42.709','system','system','2026-12-08 19:01:42.710');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(64,148,'factory-renovation-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(468,148,64,'renovationProject','改造项目','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(472,148,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(469,148,64,'constructionProvider','施工单位','text',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(473,148,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(470,148,64,'constructionPeriod','施工期间','text',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(474,148,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(471,148,64,'renovationDetails','改造明细清单','file',NULL,0,24,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(475,148,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(148,0.00,NULL,0);

-- form / freight / version_id=149
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(149,'form','freight',1,'PUBLISHED',1,'2026-12-08 19:01:42.715','system','system','2026-12-08 19:01:42.716');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(65,149,'freight-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(476,149,65,'transportMode','运输方式','select',NULL,1,12,NULL,'static',NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(480,149,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(477,149,65,'origin','起运地','text',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(481,149,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(478,149,65,'destination','目的地','text',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(482,149,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(479,149,65,'deliveryList','送货清单 / 入库明细','file',NULL,0,24,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(483,149,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(88,476,'快递','快递',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(89,476,'物流','物流',1);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(90,476,'自运','自运',2);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(149,0.00,NULL,0);

-- form / fuel / version_id=150
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(150,'form','fuel',1,'PUBLISHED',1,'2026-12-08 19:01:42.724','system','system','2026-12-08 19:01:42.724');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(66,150,'fuel-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(484,150,66,'vehiclePlate','车牌号','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(488,150,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(485,150,66,'fuelCard','加油卡号','text',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(489,150,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(486,150,66,'rechargeAmount','充值金额','amount',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(490,150,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(487,150,66,'fuelDocuments','发票及相关单据','file',NULL,0,24,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(491,150,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(150,0.00,NULL,0);

-- form / generic-reimbursement / version_id=151
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(151,'form','generic-reimbursement',1,'PUBLISHED',1,'2026-12-08 19:01:42.733','system','system','2026-12-08 19:01:42.733');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(67,151,'generic-reimbursement-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(492,151,67,'reimburser','报销人','text',NULL,0,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(497,151,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(493,151,67,'feeType','费用类型','select',NULL,1,12,NULL,'static',NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(498,151,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(494,151,67,'expenseStartDate','费用开始时间','date',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(499,151,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(495,151,67,'expenseEndDate','费用结束时间','date',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(496,151,67,'description','备注说明','textarea',NULL,0,24,NULL,NULL,NULL,0,4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(91,493,'办公费','办公费',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(92,493,'差旅费','差旅费',1);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(151,0.00,NULL,0);

-- form / injury-compensation / version_id=152
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(152,'form','injury-compensation',1,'PUBLISHED',1,'2026-12-08 19:01:42.738','system','system','2026-12-08 19:01:42.739');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(68,152,'injury-compensation-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(500,152,68,'paymentType','款项类型','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(504,152,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(501,152,68,'employeeName','员工姓名','text',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(505,152,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(502,152,68,'receiptDate','到账日期','date',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(506,152,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(503,152,68,'reviewDocuments','申报审核表','file',NULL,0,24,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(507,152,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(152,0.00,NULL,0);

-- form / insurance / version_id=153
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(153,'form','insurance',1,'PUBLISHED',1,'2026-12-08 19:01:42.744','system','system','2026-12-08 19:01:42.744');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(69,153,'insurance-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(508,153,69,'insuredItem','保险标的','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(512,153,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(509,153,69,'insurancePeriod','保险期间','text',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(513,153,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(510,153,69,'insuranceCompany','保险公司','text',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(514,153,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(511,153,69,'insuranceContract','保险合同','file',NULL,0,24,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(515,153,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(153,0.00,NULL,0);

-- form / insurance-preapproval / version_id=154
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(154,'form','insurance-preapproval',1,'PUBLISHED',1,'2026-12-08 19:01:42.751','system','system','2026-12-08 19:01:42.752');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(70,154,'insurance-special','商业险专项',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(516,154,70,'insuranceItem','投保事项','text',NULL,0,8,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(523,154,NULL,'summary','立项名称','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(517,154,70,'insuranceProvider','承保单位','text',NULL,0,8,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(524,154,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(518,154,70,'policyNo','保单号','text',NULL,0,8,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(519,154,70,'insurancePeriod','保险期间','text',NULL,0,8,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(520,154,70,'insuranceEstimate','预估含税金额','amount',NULL,0,8,NULL,NULL,NULL,1,4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(521,154,70,'insuranceTaxRate','约定税率','text',NULL,0,8,NULL,NULL,NULL,1,5,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(522,154,70,'insuranceInvoiceType','约定发票类型','text',NULL,0,8,NULL,NULL,NULL,1,6,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(154,0.00,NULL,0);

-- form / labour / version_id=155
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(155,'form','labour',1,'PUBLISHED',1,'2026-12-08 19:01:42.757','system','system','2026-12-08 19:01:42.757');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(71,155,'labour-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(525,155,71,'employmentType','用工形式','select',NULL,1,12,NULL,'static',NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(529,155,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(526,155,71,'staffCount','用工人数','number',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(530,155,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(527,155,71,'settlementPeriod','结算周期','text',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(531,155,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(528,155,71,'attendanceList','结算单及考勤表','file',NULL,0,24,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(532,155,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(93,525,'临时用工','临时用工',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(94,525,'灵活用工','灵活用工',1);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(95,525,'外包','外包',2);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(155,0.00,NULL,0);

-- form / labour-preapproval / version_id=156
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(156,'form','labour-preapproval',1,'PUBLISHED',1,'2026-12-08 19:01:42.762','system','system','2026-12-08 19:01:42.763');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(72,156,'labour-special','劳务用工专项',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(533,156,72,'labourProvider','劳务提供方','text',NULL,0,8,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(541,156,NULL,'summary','立项名称','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(534,156,72,'labourContractNo','合同编号','text',NULL,0,8,NULL,NULL,NULL,1,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(542,156,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(535,156,72,'labourContent','用工内容/岗位','text',NULL,0,8,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(536,156,72,'labourCount','用工人数','number',NULL,0,8,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(537,156,72,'labourDates','服务起止','text',NULL,0,8,NULL,NULL,NULL,0,4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(538,156,72,'labourEstimate','预估含税金额','amount',NULL,0,8,NULL,NULL,NULL,1,5,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(539,156,72,'labourTaxRate','约定税率','text',NULL,0,8,NULL,NULL,NULL,1,6,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(540,156,72,'labourInvoiceType','约定发票类型','text',NULL,0,8,NULL,NULL,NULL,1,7,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(156,0.00,NULL,0);

-- form / other / version_id=157
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(157,'form','other',1,'PUBLISHED',1,'2026-12-08 19:01:42.770','system','system','2026-12-08 19:01:42.771');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(73,157,'other-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(543,157,73,'expenseItem','费用事项','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(546,157,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(544,157,73,'expenseDescription','事项说明','textarea',NULL,0,24,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(547,157,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(545,157,73,'supportingDocuments','清单 / 审批单','file',NULL,0,24,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(548,157,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(549,157,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(157,0.00,NULL,0);

-- form / personal-loan / version_id=158
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(158,'form','personal-loan',1,'PUBLISHED',1,'2026-12-08 19:01:42.774','system','system','2026-12-08 19:01:42.775');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(74,158,'personal-loan-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(550,158,74,'borrowerDepartment','借款人部门','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(554,158,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(551,158,74,'position','职务','text',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(555,158,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(552,158,74,'borrowerName','借款人姓名','text',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(553,158,74,'reason','借支事由','textarea',NULL,1,24,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(158,0.00,NULL,0);

-- form / recruitment / version_id=159
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(159,'form','recruitment',1,'PUBLISHED',1,'2026-12-08 19:01:42.780','system','system','2026-12-08 19:01:42.780');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(75,159,'recruitment-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(556,159,75,'recruitmentPosition','招聘岗位','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(560,159,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(557,159,75,'recruitmentChannel','招聘渠道','select',NULL,0,12,NULL,'static',NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(561,159,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(558,159,75,'onboardCount','到岗人数','number',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(562,159,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(559,159,75,'recruitmentFeeList','费用清单','file',NULL,0,24,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(563,159,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(96,557,'猎头','猎头',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(97,557,'招聘网站','招聘网站',1);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(98,557,'校园招聘','校园招聘',2);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(99,557,'其他','其他',3);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(159,0.00,NULL,0);

-- form / rent-advance / version_id=160
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(160,'form','rent-advance',1,'PUBLISHED',1,'2026-12-08 19:01:42.785','system','system','2026-12-08 19:01:42.786');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(76,160,'rent-advance-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(564,160,76,'expenseItem','费用事项','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(568,160,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(565,160,76,'expectedPaymentDate','预计付款日期','date',NULL,1,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(569,160,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,1,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(566,160,76,'invoiceType','约定发票类型','select',NULL,0,12,NULL,'static',NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(570,160,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(567,160,76,'taxRate','约定税率','select',NULL,0,12,NULL,'static',NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(100,566,'增值税专用发票','增值税专用发票',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(101,566,'增值税普通发票','增值税普通发票',1);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(102,566,'税务代开（我方承担税费）','税务代开（我方承担税费）',2);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(103,567,'3%','3%',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(104,567,'6%','6%',1);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(105,567,'9%','9%',2);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(106,567,'13%','13%',3);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(160,0.00,NULL,0);

-- form / rent-invoice / version_id=161
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(161,'form','rent-invoice',1,'PUBLISHED',1,'2026-12-08 19:01:42.791','system','system','2026-12-08 19:01:42.792');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(77,161,'rent-invoice-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(571,161,77,'feeType','费用类型','select',NULL,1,12,NULL,'static',NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(575,161,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(572,161,77,'expenseStartDate','费用开始时间','date',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(576,161,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(573,161,77,'expenseEndDate','费用结束时间','date',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(577,161,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(574,161,77,'description','备注说明','textarea',NULL,0,24,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(107,571,'房租','房租',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(108,571,'物业管理费','物业管理费',1);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(161,0.00,NULL,0);

-- form / rent-preapproval / version_id=162
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(162,'form','rent-preapproval',1,'PUBLISHED',1,'2026-12-08 19:01:42.799','system','system','2026-12-08 19:01:42.800');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(78,162,'rent-house','房租专项',0);
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(79,162,'rent-payee-1','房东收款信息',1);
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(80,162,'rent-payee-2','房东收款信息（房东2）',2);
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(81,162,'rent-property','物业费专项',3);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(578,162,78,'lessor','出租方名称','text',NULL,0,8,NULL,NULL,NULL,1,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(601,162,79,'payeeName1','房东 · 单位/姓名','text',NULL,0,8,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(605,162,80,'payeeName2','房东 · 单位/姓名','text',NULL,0,8,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(609,162,81,'propertyLessor','出租方名称','text',NULL,0,8,NULL,NULL,NULL,1,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(616,162,NULL,'summary','立项名称','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(579,162,78,'landlordBankAccount','房东 · 银行卡号','text',NULL,0,8,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(602,162,79,'payeeBank1','房东 · 银行卡号','text',NULL,0,8,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(606,162,80,'payeeBank2','房东 · 银行卡号','text',NULL,0,8,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(610,162,81,'propertyAddress','租赁地址','text',NULL,0,8,NULL,NULL,NULL,1,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(617,162,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(580,162,78,'contractNo','合同编号','text',NULL,0,8,NULL,NULL,NULL,1,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(603,162,79,'invoiceReturn1','是否回票','select',NULL,0,8,NULL,'static',NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(607,162,80,'invoiceReturn2','是否回票','select',NULL,0,8,NULL,'static',NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(611,162,81,'propertyItem','费用项目','text',NULL,0,8,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(581,162,78,'rentAddress','地址','text',NULL,0,8,NULL,NULL,NULL,1,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(604,162,79,'invoiceCount1','需回票张数','number',NULL,0,8,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(608,162,80,'invoiceCount2','需回票张数','number',NULL,0,8,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(612,162,81,'propertyMonthlyFee','物业费（元/月）','amount',NULL,0,8,NULL,NULL,NULL,1,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(582,162,78,'rentArea','面积（m²）','number',NULL,0,8,NULL,NULL,NULL,0,4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(613,162,81,'propertyEstimate','预估含税金额','amount',NULL,0,8,NULL,NULL,NULL,1,4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(583,162,78,'contractYears','合同年限','select',NULL,0,8,NULL,'static',NULL,1,5,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(614,162,81,'propertyTaxRate','约定税率','text',NULL,0,8,NULL,NULL,NULL,1,5,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(584,162,78,'monthlyRent','月租金（元）','amount',NULL,0,8,NULL,NULL,NULL,1,6,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(615,162,81,'propertyInvoiceType','约定发票类型','text',NULL,0,8,NULL,NULL,NULL,1,6,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(585,162,78,'deposit','押金（元）','amount',NULL,0,8,NULL,NULL,NULL,1,7,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(586,162,78,'unitRent','每平方价格（元/平方）','amount',NULL,0,8,NULL,NULL,NULL,0,8,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(587,162,78,'rentIncrease','租金增长率','text',NULL,0,8,NULL,NULL,NULL,0,9,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(588,162,78,'monthlyPropertyFee','物业费（元/月）','amount',NULL,0,8,NULL,NULL,NULL,1,10,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(589,162,78,'rentStartDate','交接及租金起计日','date',NULL,0,8,NULL,NULL,NULL,0,11,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(590,162,78,'contractSignDate','合同签定时间','date',NULL,0,8,NULL,NULL,NULL,0,12,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(591,162,78,'paymentMethod','租金支付方式','select',NULL,0,8,NULL,'static',NULL,0,13,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(592,162,78,'meterPower','电表功率','text',NULL,0,8,NULL,NULL,NULL,0,14,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(593,162,78,'rentNature','租赁性质','select',NULL,0,8,NULL,'static',NULL,0,15,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(594,162,78,'rentInvoice','租金有无发票','select',NULL,0,8,NULL,'static',NULL,0,16,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(595,162,78,'rentInvoiceType','约定发票类型','text',NULL,0,8,NULL,NULL,NULL,1,17,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(596,162,78,'rentTaxRate','约定税率','text',NULL,0,8,NULL,NULL,NULL,1,18,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(597,162,78,'rentDepartment','部门','text',NULL,0,8,NULL,NULL,NULL,0,19,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(598,162,78,'negotiator','谈判人','text',NULL,0,8,NULL,NULL,NULL,0,20,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(599,162,78,'departmentManager','部门经理','text',NULL,0,8,NULL,NULL,NULL,0,21,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(600,162,78,'rentRemark','备注','textarea',NULL,0,24,NULL,NULL,NULL,0,22,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(109,583,'一年','一年',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(110,583,'半年','半年',1);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(111,583,'两年','两年',2);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(112,583,'三年','三年',3);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(113,591,'年付','年付',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(114,591,'半年付','半年付',1);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(115,591,'季付','季付',2);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(116,591,'月付','月付',3);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(117,593,'房东直租','房东直租',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(118,593,'转租','转租',1);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(119,593,'中介直租','中介直租',2);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(120,594,'有','有',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(121,594,'无','无',1);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(122,594,'我方税务代开','我方税务代开',2);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(123,603,'是','是',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(124,603,'否','否',1);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(125,603,'部分回票','部分回票',2);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(126,607,'是','是',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(127,607,'否','否',1);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(128,607,'部分回票','部分回票',2);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(162,0.00,NULL,0);

-- form / repair / version_id=163
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(163,'form','repair',1,'PUBLISHED',1,'2026-12-08 19:01:42.842','system','system','2026-12-08 19:01:42.842');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(82,163,'repair-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(618,163,82,'repairObject','维修对象','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(622,163,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(619,163,82,'repairDescription','维修内容','textarea',NULL,0,24,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(623,163,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(620,163,82,'repairProvider','维修单位','text',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(624,163,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(621,163,82,'repairList','修理清单','file',NULL,0,24,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(625,163,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(163,0.00,NULL,0);

-- form / reward / version_id=164
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(164,'form','reward',1,'PUBLISHED',1,'2026-12-08 19:01:42.851','system','system','2026-12-08 19:01:42.851');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(83,164,'reward-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(626,164,83,'rewardProject','奖励项目','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(630,164,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(627,164,83,'rewardRecipients','奖励对象','text',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(631,164,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(628,164,83,'rewardCount','奖励人数','number',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(632,164,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(629,164,83,'rewardList','奖励清单','file',NULL,0,24,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(633,164,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(164,0.00,NULL,0);

-- form / social-refund / version_id=165
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(165,'form','social-refund',1,'PUBLISHED',1,'2026-12-08 19:01:42.861','system','system','2026-12-08 19:01:42.861');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(84,165,'social-refund-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(634,165,84,'employeeName','员工姓名','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(638,165,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(635,165,84,'socialPeriod','社保所属期','text',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(639,165,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(636,165,84,'refundReason','退款原因','text',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(640,165,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(637,165,84,'socialReceipt','社保缴款收据','file',NULL,0,24,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(641,165,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(165,0.00,NULL,0);

-- form / software / version_id=166
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(166,'form','software',1,'PUBLISHED',1,'2026-12-08 19:01:42.868','system','system','2026-12-08 19:01:42.869');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(85,166,'software-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(642,166,85,'softwareName','软件名称','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(646,166,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(643,166,85,'licensePeriod','授权期限','text',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(647,166,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(644,166,85,'supplier','供应商','text',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(648,166,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(645,166,85,'serviceDescription','服务费说明','textarea',NULL,0,24,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(649,166,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(166,0.00,NULL,0);

-- form / software-preapproval / version_id=167
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(167,'form','software-preapproval',1,'PUBLISHED',1,'2026-12-08 19:01:42.878','system','system','2026-12-08 19:01:42.878');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(86,167,'software-special','软件服务专项',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(650,167,86,'softwareName','软件名称','text',NULL,0,8,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(657,167,NULL,'summary','立项名称','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(651,167,86,'softwareProvider','服务商','text',NULL,0,8,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(658,167,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(652,167,86,'softwarePeriod','授权/服务期间','text',NULL,0,8,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(653,167,86,'softwareAccountCount','账号数量','number',NULL,0,8,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(654,167,86,'softwareEstimate','预估含税金额','amount',NULL,0,8,NULL,NULL,NULL,1,4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(655,167,86,'softwareTaxRate','约定税率','text',NULL,0,8,NULL,NULL,NULL,1,5,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(656,167,86,'softwareInvoiceType','约定发票类型','text',NULL,0,8,NULL,NULL,NULL,1,6,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(167,0.00,NULL,0);

-- form / supplies / version_id=168
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(168,'form','supplies',1,'PUBLISHED',1,'2026-12-08 19:01:42.886','system','system','2026-12-08 19:01:42.887');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(87,168,'supplies-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(659,168,87,'purchaseItems','采购物品','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(663,168,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(660,168,87,'supplier','供应商','text',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(664,168,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(661,168,87,'receiver','验收人','text',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(665,168,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(662,168,87,'itemList','明细清单','file',NULL,0,24,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(666,168,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(168,0.00,NULL,0);

-- form / traffic / version_id=169
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(169,'form','traffic',1,'PUBLISHED',1,'2026-12-08 19:01:42.896','system','system','2026-12-08 19:01:42.897');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(88,169,'traffic-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(667,169,88,'travelReason','出行事由','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(672,169,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(668,169,88,'departure','出发地','text',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(673,169,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(669,169,88,'destination','目的地','text',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(674,169,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(670,169,88,'travelMode','出行方式','select',NULL,0,12,NULL,'static',NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(675,169,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(671,169,88,'odometerPhoto','私车码表照片（起止码）','file',NULL,0,24,NULL,NULL,NULL,0,4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(129,670,'自驾','自驾',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(130,670,'打车','打车',1);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(131,670,'公共交通','公共交通',2);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(132,670,'其他','其他',3);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(169,0.00,NULL,0);

-- form / training / version_id=170
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(170,'form','training',1,'PUBLISHED',1,'2026-12-08 19:01:42.907','system','system','2026-12-08 19:01:42.907');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(89,170,'training-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(676,170,89,'trainingTopic','培训主题','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(680,170,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(677,170,89,'trainingAudience','培训对象','text',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(681,170,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(678,170,89,'attendeeCount','参训人数','number',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(682,170,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(679,170,89,'trainingList','培训清单','file',NULL,0,24,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(683,170,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(170,0.00,NULL,0);

-- form / training-preapproval / version_id=171
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(171,'form','training-preapproval',1,'PUBLISHED',1,'2026-12-08 19:01:42.915','system','system','2026-12-08 19:01:42.915');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(90,171,'training-special','培训专项',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(684,171,90,'trainingProject','培训项目','text',NULL,0,8,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(691,171,NULL,'summary','立项名称','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(685,171,90,'trainingProvider','培训机构','text',NULL,0,8,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(692,171,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(686,171,90,'trainingCount','培训人数','number',NULL,0,8,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(687,171,90,'trainingDates','培训起止','text',NULL,0,8,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(688,171,90,'trainingEstimate','预估含税金额','amount',NULL,0,8,NULL,NULL,NULL,1,4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(689,171,90,'trainingTaxRate','约定税率','text',NULL,0,8,NULL,NULL,NULL,1,5,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(690,171,90,'trainingInvoiceType','约定发票类型','text',NULL,0,8,NULL,NULL,NULL,1,6,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(171,0.00,NULL,0);

-- form / travel / version_id=172
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(172,'form','travel',1,'PUBLISHED',1,'2026-12-08 19:01:42.923','system','system','2026-12-08 19:01:42.924');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(91,172,'travel-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(693,172,91,'travelReason','出差事由','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(698,172,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(694,172,91,'departure','出发地','text',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(699,172,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(695,172,91,'destination','目的地','text',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(700,172,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(696,172,91,'travelDates','出差起止','text',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(701,172,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(697,172,91,'transport','交通工具','select',NULL,0,12,NULL,'static',NULL,0,4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(133,697,'飞机','飞机',0);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(134,697,'火车','火车',1);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(135,697,'汽车','汽车',2);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(136,697,'自驾','自驾',3);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(137,697,'其他','其他',4);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(172,0.00,NULL,0);

-- form / travel-preapproval / version_id=173
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(173,'form','travel-preapproval',1,'PUBLISHED',1,'2026-12-08 19:01:42.940','system','system','2026-12-08 19:01:42.941');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(92,173,'travel-special','差旅专项',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(702,173,92,'travelReason','出差事由','text',NULL,0,8,NULL,NULL,NULL,1,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(708,173,NULL,'summary','立项名称','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(703,173,92,'departure','出发地','text',NULL,0,8,NULL,NULL,NULL,1,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(709,173,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(704,173,92,'destination','目的地','text',NULL,0,8,NULL,NULL,NULL,1,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(705,173,92,'travelDates','出差起止','text',NULL,0,8,NULL,NULL,NULL,1,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(706,173,92,'transport','交通工具','text',NULL,0,8,NULL,NULL,NULL,1,4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(707,173,92,'travelEstimate','预估含税金额','amount',NULL,0,8,NULL,NULL,NULL,1,5,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(173,0.00,NULL,0);

-- form / water / version_id=174
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(174,'form','water',1,'PUBLISHED',1,'2026-12-08 19:01:42.949','system','system','2026-12-08 19:01:42.949');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(93,174,'water-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(710,174,93,'feeType','费用类型','select',NULL,1,12,NULL,'static',NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(715,174,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(711,174,93,'actualUsage','实际使用量(度&吨)','number',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(716,174,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(712,174,93,'unitPrice','单价(元)','number',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(717,174,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(713,174,93,'expenseStartDate','费用开始时间','date',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(718,174,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(714,174,93,'expenseEndDate','费用结束时间','date',NULL,0,12,NULL,NULL,NULL,0,4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field_option(form_field_option_id,form_field_id,option_value,option_label,sort_order) VALUES(138,710,'水电费','水电费',0);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(174,0.00,NULL,0);

-- form / welfare / version_id=175
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(175,'form','welfare',1,'PUBLISHED',1,'2026-12-08 19:01:42.959','system','system','2026-12-08 19:01:42.960');
INSERT IGNORE INTO feikong_form_group(form_group_id,form_version_id,group_key,group_name,sort_order) VALUES(94,175,'welfare-application','申请内容',0);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(719,175,94,'expensePeriod','费用归属期间','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(723,175,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(720,175,94,'cafeteriaName','食堂名称','text',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(724,175,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(721,175,94,'mealCount','用餐人数','number',NULL,0,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(725,175,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(722,175,94,'deliveryList','送货清单','file',NULL,0,24,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(726,175,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(175,0.00,NULL,0);

-- form / PREAPPROVAL / version_id=176
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(176,'form','PREAPPROVAL',1,'PUBLISHED',1,'2026-12-08 19:01:42.967','system','system','2026-12-08 19:01:42.967');
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(727,176,NULL,'summary','立项名称','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(728,176,NULL,'projectCode','项目编号','text',NULL,1,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(729,176,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(730,176,NULL,'expectedReturnDate','预计完成日期','date',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(731,176,NULL,'reason','立项说明','textarea',NULL,1,12,NULL,NULL,NULL,0,4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(176,0.00,NULL,0);

-- form / ADVANCE / version_id=177
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(177,'form','ADVANCE',1,'PUBLISHED',1,'2026-12-08 19:01:42.972','system','system','2026-12-08 19:01:42.973');
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(732,177,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(733,177,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,1,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(734,177,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(735,177,NULL,'expectedReturnDate','预计核销日期','date',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(736,177,NULL,'reason','申请说明','textarea',NULL,0,12,NULL,NULL,NULL,0,4,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(177,0.00,NULL,0);

-- form / REIMBURSEMENT / version_id=178
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(178,'form','REIMBURSEMENT',1,'PUBLISHED',1,'2026-12-08 19:01:42.979','system','system','2026-12-08 19:01:42.979');
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(737,178,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(738,178,NULL,'sourcePreapprovalId','关联事前审批单','select',NULL,0,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(739,178,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(740,178,NULL,'description','报销说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(178,0.00,NULL,0);

-- form / LOAN / version_id=179
INSERT IGNORE INTO feikong_config_version(version_id,config_kind,config_key,version_no,version_status,is_system,published_at,published_by,created_by,created_at) VALUES(179,'form','LOAN',1,'PUBLISHED',1,'2026-12-08 19:01:42.986','system','system','2026-12-08 19:01:42.987');
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(741,179,NULL,'summary','摘要','text',NULL,1,12,NULL,NULL,NULL,0,0,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(742,179,NULL,'amount','申请金额','amount',NULL,1,12,NULL,NULL,NULL,0,1,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(743,179,NULL,'expectedReturnDate','预计还款日期','date',NULL,1,12,NULL,NULL,NULL,0,2,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_field(form_field_id,form_version_id,form_group_id,field_key,field_label,component_type,value_type,is_required,grid_width,placeholder,data_source,dictionary_key,show_when_linked,sort_order,max_length,min_value,max_value,default_value) VALUES(744,179,NULL,'reason','借支说明','textarea',NULL,0,12,NULL,NULL,NULL,0,3,NULL,NULL,NULL,NULL);
INSERT IGNORE INTO feikong_form_version_setting(form_version_id,amount_min,amount_max,amount_allow_negative) VALUES(179,0.00,NULL,0);

-- 鍒嗙粍妯℃澘
INSERT IGNORE INTO feikong_form_template(template_id,template_name,form_key,sort_order,updated_by,updated_at) VALUES('tpl-advertising','广告制作专项','advertising-preapproval',0,'demo.applicant','2026-12-09 11:04:44.317');
INSERT IGNORE INTO feikong_form_template(template_id,template_name,form_key,sort_order,updated_by,updated_at) VALUES('tpl-aircon','空调安装专项','engineering-preapproval',0,'demo.applicant','2026-12-09 11:04:44.321');
INSERT IGNORE INTO feikong_form_template(template_id,template_name,form_key,sort_order,updated_by,updated_at) VALUES('tpl-audit','咨询服务专项','audit-preapproval',0,'demo.applicant','2026-12-09 11:04:44.325');
INSERT IGNORE INTO feikong_form_template(template_id,template_name,form_key,sort_order,updated_by,updated_at) VALUES('tpl-dormitory','宿舍租赁专项','dorm-preapproval',0,'demo.applicant','2026-12-09 11:04:44.329');
INSERT IGNORE INTO feikong_form_template(template_id,template_name,form_key,sort_order,updated_by,updated_at) VALUES('tpl-insurance','商业险专项','insurance-preapproval',0,'demo.applicant','2026-12-09 11:04:44.335');
INSERT IGNORE INTO feikong_form_template(template_id,template_name,form_key,sort_order,updated_by,updated_at) VALUES('tpl-labour','劳务用工专项','labour-preapproval',0,'demo.applicant','2026-12-09 11:04:44.338');
INSERT IGNORE INTO feikong_form_template(template_id,template_name,form_key,sort_order,updated_by,updated_at) VALUES('tpl-renovation','装修专项','engineering-preapproval',0,'demo.applicant','2026-12-09 11:04:44.342');
INSERT IGNORE INTO feikong_form_template(template_id,template_name,form_key,sort_order,updated_by,updated_at) VALUES('tpl-rent-house','房租专项','rent-preapproval',0,'demo.applicant','2026-12-09 11:04:44.346');
INSERT IGNORE INTO feikong_form_template(template_id,template_name,form_key,sort_order,updated_by,updated_at) VALUES('tpl-rent-landlord','房东收款信息','rent-preapproval',0,'demo.applicant','2026-12-09 11:04:44.349');
INSERT IGNORE INTO feikong_form_template(template_id,template_name,form_key,sort_order,updated_by,updated_at) VALUES('tpl-rent-property','物业费专项','rent-preapproval',0,'demo.applicant','2026-12-09 11:04:44.350');
INSERT IGNORE INTO feikong_form_template(template_id,template_name,form_key,sort_order,updated_by,updated_at) VALUES('tpl-soft-decoration','软装专项','engineering-preapproval',0,'demo.applicant','2026-12-09 11:04:44.352');
INSERT IGNORE INTO feikong_form_template(template_id,template_name,form_key,sort_order,updated_by,updated_at) VALUES('tpl-software','软件服务专项','software-preapproval',0,'demo.applicant','2026-12-09 11:04:44.354');
INSERT IGNORE INTO feikong_form_template(template_id,template_name,form_key,sort_order,updated_by,updated_at) VALUES('tpl-training','培训专项','training-preapproval',0,'demo.applicant','2026-12-09 11:04:44.357');
INSERT IGNORE INTO feikong_form_template(template_id,template_name,form_key,sort_order,updated_by,updated_at) VALUES('tpl-travel','差旅专项','travel-preapproval',0,'demo.applicant','2026-12-09 11:04:44.361');
INSERT IGNORE INTO feikong_form_template(template_id,template_name,form_key,sort_order,updated_by,updated_at) VALUES('tpl-water-electric','水电专项','engineering-preapproval',0,'demo.applicant','2026-12-09 11:04:44.364');
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(256,'tpl-advertising','projectName','项目名称','text',0,8,1,0);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(257,'tpl-advertising','estimate','预估含税金额','amount',0,8,1,1);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(258,'tpl-advertising','taxRate','约定税率','text',0,8,1,2);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(259,'tpl-advertising','invoiceType','约定发票类型','text',0,8,1,3);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(260,'tpl-aircon','storeName','门店名称','text',1,12,0,0);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(261,'tpl-aircon','airconModel','空调型号','text',0,12,0,1);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(262,'tpl-aircon','installationPlan','安装方案','textarea',0,12,0,2);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(263,'tpl-aircon','amount','预算金额','amount',1,12,0,3);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(264,'tpl-audit','service','服务事项','text',0,8,0,0);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(265,'tpl-audit','provider','服务机构','text',0,8,0,1);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(266,'tpl-audit','period','服务期间','text',0,8,0,2);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(267,'tpl-audit','estimate','预估含税金额','amount',0,8,1,3);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(268,'tpl-audit','taxRate','约定税率','text',0,8,1,4);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(269,'tpl-audit','invoiceType','约定发票类型','text',0,8,1,5);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(270,'tpl-dormitory','lessor','出租方名称','text',0,8,1,0);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(271,'tpl-dormitory','contractNo','合同编号','text',0,8,1,1);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(272,'tpl-dormitory','address','租赁地址','text',0,8,1,2);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(273,'tpl-dormitory','roomCount','宿舍套数','number',0,8,0,3);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(274,'tpl-dormitory','monthlyRent','月租金（元）','amount',0,8,1,4);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(275,'tpl-dormitory','term','租赁起止','text',0,8,0,5);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(276,'tpl-dormitory','estimate','预估含税金额','amount',0,8,1,6);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(277,'tpl-dormitory','taxRate','约定税率','text',0,8,1,7);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(278,'tpl-dormitory','invoiceType','约定发票类型','text',0,8,1,8);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(279,'tpl-insurance','insuredItem','投保事项','text',0,8,0,0);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(280,'tpl-insurance','provider','承保单位','text',0,8,0,1);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(281,'tpl-insurance','policyNo','保单号','text',0,8,0,2);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(282,'tpl-insurance','period','保险期间','text',0,8,0,3);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(283,'tpl-insurance','estimate','预估含税金额','amount',0,8,1,4);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(284,'tpl-insurance','taxRate','约定税率','text',0,8,1,5);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(285,'tpl-insurance','invoiceType','约定发票类型','text',0,8,1,6);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(286,'tpl-labour','provider','劳务提供方','text',0,8,0,0);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(287,'tpl-labour','contractNo','合同编号','text',0,8,1,1);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(288,'tpl-labour','content','用工内容/岗位','text',0,8,0,2);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(289,'tpl-labour','staffCount','用工人数','number',0,8,0,3);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(290,'tpl-labour','dates','服务起止','text',0,8,0,4);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(291,'tpl-labour','estimate','预估含税金额','amount',0,8,1,5);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(292,'tpl-labour','taxRate','约定税率','text',0,8,1,6);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(293,'tpl-labour','invoiceType','约定发票类型','text',0,8,1,7);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(294,'tpl-renovation','projectCode','项目编号','text',1,12,0,0);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(295,'tpl-renovation','projectAddress','项目地址','text',1,12,0,1);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(296,'tpl-renovation','constructionScope','施工范围','textarea',0,12,0,2);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(297,'tpl-renovation','contractAmount','合同金额','amount',1,12,0,3);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(298,'tpl-rent-house','lessor','出租方名称','text',0,8,1,0);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(299,'tpl-rent-house','bankAccount','房东 · 银行卡号','text',0,8,0,1);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(300,'tpl-rent-house','address','租赁地址','text',0,8,1,2);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(301,'tpl-rent-house','contractNo','合同编号','text',0,8,1,3);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(302,'tpl-rent-house','estimate','预估含税金额','amount',0,8,1,4);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(303,'tpl-rent-house','invoiceType','约定发票类型','text',0,8,1,5);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(304,'tpl-rent-house','taxRate','约定税率','text',0,8,1,6);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(305,'tpl-rent-landlord','payee','房东 · 单位/姓名','text',0,8,0,0);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(306,'tpl-rent-landlord','payeeBank','房东 · 银行卡号','text',0,8,0,1);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(307,'tpl-rent-landlord','invoiceReturn','是否回票','select',0,8,0,2);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(308,'tpl-rent-landlord','invoiceCount','需回票张数','number',0,8,0,3);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(309,'tpl-rent-property','feeItem','费用项目','text',0,8,0,0);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(310,'tpl-rent-property','estimate','预估含税金额','amount',0,8,1,1);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(311,'tpl-rent-property','taxRate','约定税率','text',0,8,1,2);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(312,'tpl-rent-property','invoiceType','约定发票类型','text',0,8,1,3);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(313,'tpl-soft-decoration','projectAddress','项目地址','text',0,12,0,0);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(314,'tpl-soft-decoration','furnishingPlan','软装方案','textarea',1,12,0,1);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(315,'tpl-soft-decoration','supplier','供应商','text',0,12,0,2);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(316,'tpl-soft-decoration','amount','预算金额','amount',1,12,0,3);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(317,'tpl-software','software','软件名称','text',0,8,0,0);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(318,'tpl-software','provider','服务商','text',0,8,0,1);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(319,'tpl-software','period','授权/服务期间','text',0,8,0,2);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(320,'tpl-software','accountCount','账号数量','number',0,8,0,3);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(321,'tpl-software','estimate','预估含税金额','amount',0,8,1,4);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(322,'tpl-software','taxRate','约定税率','text',0,8,1,5);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(323,'tpl-software','invoiceType','约定发票类型','text',0,8,1,6);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(324,'tpl-training','project','培训项目','text',0,8,0,0);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(325,'tpl-training','provider','培训机构','text',0,8,0,1);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(326,'tpl-training','peopleCount','培训人数','number',0,8,0,2);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(327,'tpl-training','dates','培训起止','text',0,8,0,3);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(328,'tpl-training','estimate','预估含税金额','amount',0,8,1,4);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(329,'tpl-training','taxRate','约定税率','text',0,8,1,5);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(330,'tpl-training','invoiceType','约定发票类型','text',0,8,1,6);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(331,'tpl-travel','reason','出差事由','text',0,8,1,0);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(332,'tpl-travel','departure','出发地','text',0,8,1,1);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(333,'tpl-travel','destination','目的地','text',0,8,1,2);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(334,'tpl-travel','dates','出差起止','text',0,8,1,3);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(335,'tpl-travel','transport','交通工具','text',0,8,1,4);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(336,'tpl-travel','estimate','预估含税金额','amount',0,8,1,5);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(337,'tpl-water-electric','projectAddress','项目地址','text',1,12,0,0);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(338,'tpl-water-electric','workScope','水电施工范围','textarea',0,12,0,1);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(339,'tpl-water-electric','estimatedDays','预计工期（天）','number',0,12,0,2);
INSERT IGNORE INTO feikong_form_template_field(template_field_id,template_id,field_key,field_label,component_type,is_required,grid_width,show_when_linked,sort_order) VALUES(340,'tpl-water-electric','amount','预算金额','amount',1,12,0,3);



COMMIT;

  -- ===== 账簿科目 Excel 全字段数据 =====
  -- 从《U9会计科目及辅助核算.xlsx》的“账簿科目”工作表导入全部13列；科目全称直接取M列并将分隔符统一为“┆”，账套辅助核算中的“/”按既有规则统一为“|”。
  START TRANSACTION;

  INSERT INTO feikong_ledger_subject(subject_code,subject_name,subject_level,parent_subject_code,parent_subject_name,level1_subject_name,level2_subject_name,level3_subject_name,balance_direction,subject_attribute_name,available_auxiliary_accounting,remark,subject_full_name) VALUES
  ('1001','库存现金','一级科目','','','库存现金','','','借方余额','速动资产','','','库存现金'),
  ('100101','零用金','二级科目','1001','库存现金','库存现金','零用金','','借方余额','速动资产','','','库存现金┆零用金'),
  ('100102','备用金','二级科目','1001','库存现金','库存现金','备用金','','借方余额','速动资产','','','库存现金┆备用金'),
  ('100103','现金收款','二级科目','1001','库存现金','库存现金','现金收款','','借方余额','速动资产','','','库存现金┆现金收款'),
  ('1002','银行存款','一级科目','','','银行存款','','','借方余额','速动资产','银行账号','','银行存款'),
  ('100201','基本帐户','二级科目','1002','银行存款','银行存款','基本帐户','','借方余额','速动资产','银行账号','','银行存款┆基本帐户'),
  ('100202','一般帐户','二级科目','1002','银行存款','银行存款','一般帐户','','借方余额','速动资产','银行账号','','银行存款┆一般帐户'),
  ('100203','其他帐户','二级科目','1002','银行存款','银行存款','其他帐户','','借方余额','速动资产','银行账号','','银行存款┆其他帐户'),
  ('100204','建设银行','二级科目','1002','银行存款','银行存款','建设银行','','借方余额','速动资产','','','银行存款┆建设银行'),
  ('100205','中国银行','二级科目','1002','银行存款','银行存款','中国银行','','借方余额','速动资产','','','银行存款┆中国银行'),
  ('100206','交通银行','二级科目','1002','银行存款','银行存款','交通银行','','借方余额','速动资产','','','银行存款┆交通银行'),
  ('1012','其他货币资金','一级科目','','','其他货币资金','','','借方余额','速动资产','','','其他货币资金'),
  ('101201','微信','二级科目','1012','其他货币资金','其他货币资金','微信','','借方余额','速动资产','','','其他货币资金┆微信'),
  ('10120101','其他货币资金_微信_尾号1055','三级科目','101201','微信','其他货币资金','微信','其他货币资金_微信_尾号1055','借方余额','速动资产','','','其他货币资金┆微信┆其他货币资金_微信_尾号1055'),
  ('10120102','其他货币资金_微信_尾号4662','三级科目','101201','微信','其他货币资金','微信','其他货币资金_微信_尾号4662','借方余额','速动资产','','','其他货币资金┆微信┆其他货币资金_微信_尾号4662'),
  ('10120103','其他货币资金_微信_尾号2069','三级科目','101201','微信','其他货币资金','微信','其他货币资金_微信_尾号2069','借方余额','速动资产','','新加的','其他货币资金┆微信┆其他货币资金_微信_尾号2069'),
  ('10120104','其他货币资金_微信_尾号3866','三级科目','101201','微信','其他货币资金','微信','其他货币资金_微信_尾号3866','借方余额','速动资产','','新加的','其他货币资金┆微信┆其他货币资金_微信_尾号3866'),
  ('10120105','其他货币资金_微信_尾号1713','三级科目','101201','微信','其他货币资金','微信','其他货币资金_微信_尾号1713','借方余额','速动资产','','','其他货币资金┆微信┆其他货币资金_微信_尾号1713'),
  ('10120106','其他货币资金_微信_尾号0106','三级科目','101201','微信','其他货币资金','微信','其他货币资金_微信_尾号0106','借方余额','速动资产','','新加的','其他货币资金┆微信┆其他货币资金_微信_尾号0106'),
  ('101202','支付宝','二级科目','1012','其他货币资金','其他货币资金','支付宝','','借方余额','速动资产','','','其他货币资金┆支付宝'),
  ('10120201','食品公司支付宝','三级科目','101202','支付宝','其他货币资金','支付宝','食品公司支付宝','借方余额','速动资产','','','其他货币资金┆支付宝┆食品公司支付宝'),
  ('10120202','幸福里食品天猫','三级科目','101202','支付宝','其他货币资金','支付宝','幸福里食品天猫','借方余额','速动资产','','','其他货币资金┆支付宝┆幸福里食品天猫'),
  ('10120203','6112@163.com','三级科目','101202','支付宝','其他货币资金','支付宝','6112@163.com','借方余额','速动资产','','新加的','其他货币资金┆支付宝┆6112@163.com'),
  ('10120204','yuhongzhifubao@126.com(支付宝)','三级科目','101202','支付宝','其他货币资金','支付宝','yuhongzhifubao@126.com(支付宝)','借方余额','速动资产','','','其他货币资金┆支付宝┆yuhongzhifubao@126.com(支付宝)'),
  ('101203','云闪付','二级科目','1012','其他货币资金','其他货币资金','云闪付','','借方余额','速动资产','','','其他货币资金┆云闪付'),
  ('1101','交易性金融资产','一级科目','','','交易性金融资产','','','借方余额','应收账款','','','交易性金融资产'),
  ('1121','应收票据','一级科目','','','应收票据','','','借方余额','流动资产','','','应收票据'),
  ('1122','应收帐款','一级科目','','','应收帐款','','','借方余额','应收账款','','','应收帐款'),
  ('112201','应收门店帐款','二级科目','1122','应收帐款','应收帐款','应收门店帐款','','借方余额','应收账款','客户','','应收帐款┆应收门店帐款'),
  ('112202','应收幸福里门店帐款','二级科目','1122','应收帐款','应收帐款','应收幸福里门店帐款','','借方余额','应收账款','客户','','应收帐款┆应收幸福里门店帐款'),
  ('112203','应收加盟门店帐款','二级科目','1122','应收帐款','应收帐款','应收加盟门店帐款','','借方余额','应收账款','客户','','应收帐款┆应收加盟门店帐款'),
  ('112204','应收大客户团购帐款','二级科目','1122','应收帐款','应收帐款','应收大客户团购帐款','','借方余额','应收账款','客户|业务员','','应收帐款┆应收大客户团购帐款'),
  ('112205','应收皇冠严选帐款','二级科目','1122','应收帐款','应收帐款','应收皇冠严选帐款','','借方余额','应收账款','客户','','应收帐款┆应收皇冠严选帐款'),
  ('112206','应收其他团购帐款','二级科目','1122','应收帐款','应收帐款','应收其他团购帐款','','借方余额','应收账款','客户','','应收帐款┆应收其他团购帐款'),
  ('112207','应收电商平台帐款','二级科目','1122','应收帐款','应收帐款','应收电商平台帐款','','借方余额','应收账款','客户','','应收帐款┆应收电商平台帐款'),
  ('112208','应收其他帐款','二级科目','1122','应收帐款','应收帐款','应收其他帐款','','借方余额','应收账款','客户','','应收帐款┆应收其他帐款'),
  ('112209','应收门店团购账款','二级科目','1122','应收帐款','应收帐款','应收门店团购账款','','借方余额','应收账款','客户|业务员','','应收帐款┆应收门店团购账款'),
  ('112210','应收行政团购账款','二级科目','1122','应收帐款','应收帐款','应收行政团购账款','','借方余额','应收账款','客户|业务员','','应收帐款┆应收行政团购账款'),
  ('112211','赊销','二级科目','1122','应收帐款','应收帐款','赊销','','借方余额','应收账款','客户','','应收帐款┆赊销'),
  ('11221101','门店','三级科目','112211','赊销','应收帐款','赊销','门店','借方余额','应收账款','客户','','应收帐款┆赊销┆门店'),
  ('11221102','大客户','三级科目','112211','赊销','应收帐款','赊销','大客户','借方余额','应收账款','客户','','应收帐款┆赊销┆大客户'),
  ('112212','卡券消费','二级科目','1122','应收帐款','应收帐款','卡券消费','','借方余额','应收账款','','','应收帐款┆卡券消费'),
  ('11221201','会员卡消费实收','三级科目','112212','卡券消费','应收帐款','卡券消费','会员卡消费实收','借方余额','应收账款','','','应收帐款┆卡券消费┆会员卡消费实收'),
  ('11221202','面值卡消费实收','三级科目','112212','卡券消费','应收帐款','卡券消费','面值卡消费实收','借方余额','应收账款','','','应收帐款┆卡券消费┆面值卡消费实收'),
  ('11221203','招行卡消费实收','三级科目','112212','卡券消费','应收帐款','卡券消费','招行卡消费实收','借方余额','应收账款','','','应收帐款┆卡券消费┆招行卡消费实收'),
  ('11221204','券消费实收','三级科目','112212','卡券消费','应收帐款','卡券消费','券消费实收','借方余额','应收账款','','','应收帐款┆卡券消费┆券消费实收'),
  ('112213','平台','二级科目','1122','应收帐款','应收帐款','平台','','借方余额','应收账款','','','应收帐款┆平台'),
  ('11221301','淘宝','三级科目','112213','平台','应收帐款','平台','淘宝','借方余额','应收账款','','','应收帐款┆平台┆淘宝'),
  ('11221302','掌上生活','三级科目','112213','平台','应收帐款','平台','掌上生活','借方余额','应收账款','','','应收帐款┆平台┆掌上生活'),
  ('11221303','美团团购','三级科目','112213','平台','应收帐款','平台','美团团购','借方余额','应收账款','','','应收帐款┆平台┆美团团购'),
  ('11221304','抖音团购','三级科目','112213','平台','应收帐款','平台','抖音团购','借方余额','应收账款','','','应收帐款┆平台┆抖音团购'),
  ('11221305','快手团购','三级科目','112213','平台','应收帐款','平台','快手团购','借方余额','应收账款','','','应收帐款┆平台┆快手团购'),
  ('11221306','本地生活','三级科目','112213','平台','应收帐款','平台','本地生活','借方余额','应收账款','','','应收帐款┆平台┆本地生活'),
  ('11221307','惜时魔法','三级科目','112213','平台','应收帐款','平台','惜时魔法','借方余额','应收账款','','','应收帐款┆平台┆惜时魔法'),
  ('11221308','口碑','三级科目','112213','平台','应收帐款','平台','口碑','借方余额','应收账款','','','应收帐款┆平台┆口碑'),
  ('11221309','口碑外部券','三级科目','112213','平台','应收帐款','平台','口碑外部券','借方余额','应收账款','','','应收帐款┆平台┆口碑外部券'),
  ('11221310','品诺','三级科目','112213','平台','应收帐款','平台','品诺','借方余额','应收账款','','26.8.26加，外网，ADMIN','应收帐款┆平台┆品诺'),
  ('11221399','其他','三级科目','112213','平台','应收帐款','平台','其他','借方余额','应收账款','','','应收帐款┆平台┆其他'),
  ('112214','第三方','二级科目','1122','应收帐款','应收帐款','第三方','','借方余额','应收账款','','','应收帐款┆第三方'),
  ('112215','外卖','二级科目','1122','应收帐款','应收帐款','外卖','','借方余额','应收账款','','','应收帐款┆外卖'),
  ('11221501','美团外卖','三级科目','112215','外卖','应收帐款','外卖','美团外卖','借方余额','应收账款','','','应收帐款┆外卖┆美团外卖'),
  ('11221502','京东外卖','三级科目','112215','外卖','应收帐款','外卖','京东外卖','借方余额','应收账款','','','应收帐款┆外卖┆京东外卖'),
  ('11221503','饿了么外卖','三级科目','112215','外卖','应收帐款','外卖','饿了么外卖','借方余额','应收账款','','','应收帐款┆外卖┆饿了么外卖'),
  ('11221504','抖音外卖','三级科目','112215','外卖','应收帐款','外卖','抖音外卖','借方余额','应收账款','','','应收帐款┆外卖┆抖音外卖'),
  ('11221599','其他','三级科目','112215','外卖','应收帐款','外卖','其他','借方余额','应收账款','','','应收帐款┆外卖┆其他'),
  ('112216','应收配送站账款','二级科目','1122','应收帐款','应收帐款','应收配送站账款','','借方余额','应收账款','客户','','应收帐款┆应收配送站账款'),
  ('112298','综合服务费','二级科目','1122','应收帐款','应收帐款','综合服务费','','借方余额','应收账款','部门','','应收帐款┆综合服务费'),
  ('112299','其他','二级科目','1122','应收帐款','应收帐款','其他','','借方余额','应收账款','部门','','应收帐款┆其他'),
  ('1123','预付账款','一级科目','','','预付账款','','','借方余额','应收账款','供应商','','预付账款'),
  ('112301','房租','二级科目','1123','预付账款','预付账款','房租','','借方余额','应收账款','供应商','','预付账款┆房租'),
  ('112302','宿舍房租','二级科目','1123','预付账款','预付账款','宿舍房租','','借方余额','应收账款','供应商','','预付账款┆宿舍房租'),
  ('112303','物业费','二级科目','1123','预付账款','预付账款','物业费','','借方余额','应收账款','供应商','','预付账款┆物业费'),
  ('112304','软件费','二级科目','1123','预付账款','预付账款','软件费','','借方余额','应收账款','供应商','','预付账款┆软件费'),
  ('112305','配送费','二级科目','1123','预付账款','预付账款','配送费','','借方余额','应收账款','供应商','','预付账款┆配送费'),
  ('112306','工程款','二级科目','1123','预付账款','预付账款','工程款','','借方余额','应收账款','供应商','','预付账款┆工程款'),
  ('112399','其他','二级科目','1123','预付账款','预付账款','其他','','借方余额','应收账款','供应商','','预付账款┆其他'),
  ('1131','应收股利','一级科目','','','应收股利','','','借方余额','应收账款','','','应收股利'),
  ('1132','应收利息','一级科目','','','应收利息','','','借方余额','应收账款','','','应收利息'),
  ('1221','其他应收款','一级科目','','','其他应收款','','','借方余额','应收账款','客户','','其他应收款'),
  ('122101','应收门店备用金','二级科目','1221','其他应收款','其他应收款','应收门店备用金','','借方余额','应收账款','客户','','其他应收款┆应收门店备用金'),
  ('122102','应收店铺押金','二级科目','1221','其他应收款','其他应收款','应收店铺押金','','借方余额','应收账款','客户','','其他应收款┆应收店铺押金'),
  ('122103','应收店铺宿舍押金','二级科目','1221','其他应收款','其他应收款','应收店铺宿舍押金','','借方余额','应收账款','客户','','其他应收款┆应收店铺宿舍押金'),
  ('122104','应收单位款','二级科目','1221','其他应收款','其他应收款','应收单位款','','借方余额','应收账款','客户|部门','','其他应收款┆应收单位款'),
  ('122105','应收个人款','二级科目','1221','其他应收款','其他应收款','应收个人款','','借方余额','应收账款','','','其他应收款┆应收个人款'),
  ('122106','应收装修押金','二级科目','1221','其他应收款','其他应收款','应收装修押金','','借方余额','应收账款','客户','','其他应收款┆应收装修押金'),
  ('122107','应收水电押金','二级科目','1221','其他应收款','其他应收款','应收水电押金','','借方余额','应收账款','客户','','其他应收款┆应收水电押金'),
  ('122108','代垫社保、公积金','二级科目','1221','其他应收款','其他应收款','代垫社保、公积金','','借方余额','应收账款','','','其他应收款┆代垫社保、公积金'),
  ('122109','员工借支','二级科目','1221','其他应收款','其他应收款','员工借支','','借方余额','应收账款','员工','','其他应收款┆员工借支'),
  ('122110','存出保证金','二级科目','1221','其他应收款','其他应收款','存出保证金','','借方余额','应收账款','客户','','其他应收款┆存出保证金'),
  ('12211001','房租押金','三级科目','122110','存出保证金','其他应收款','存出保证金','房租押金','借方余额','应收账款','客户','','其他应收款┆存出保证金┆房租押金'),
  ('12211002','装修押金','三级科目','122110','存出保证金','其他应收款','存出保证金','装修押金','借方余额','应收账款','客户','','其他应收款┆存出保证金┆装修押金'),
  ('12211003','宿舍押金','三级科目','122110','存出保证金','其他应收款','存出保证金','宿舍押金','借方余额','应收账款','客户','','其他应收款┆存出保证金┆宿舍押金'),
  ('12211004','水电物业押金','三级科目','122110','存出保证金','其他应收款','存出保证金','水电物业押金','借方余额','应收账款','客户','','其他应收款┆存出保证金┆水电物业押金'),
  ('12211099','其他保证金','三级科目','122110','存出保证金','其他应收款','存出保证金','其他保证金','借方余额','应收账款','客户','','其他应收款┆存出保证金┆其他保证金'),
  ('122111','往来','二级科目','1221','其他应收款','其他应收款','往来','','借方余额','应收账款','','','其他应收款┆往来'),
  ('122112','供应商返利','二级科目','1221','其他应收款','其他应收款','供应商返利','','借方余额','应收账款','','','其他应收款┆供应商返利'),
  ('122113','代/垫付款','二级科目','1221','其他应收款','其他应收款','代/垫付款','','借方余额','应收账款','','','其他应收款┆代/垫付款'),
  ('122199','其他','二级科目','1221','其他应收款','其他应收款','其他','','借方余额','应收账款','','','其他应收款┆其他'),
  ('1231','坏账准备','一级科目','','','坏账准备','','','贷方余额','应收账款','','','坏账准备'),
  ('123101','应收坏帐','二级科目','1231','坏账准备','坏账准备','应收坏帐','','贷方余额','应收账款','','','坏账准备┆应收坏帐'),
  ('123102','其他应收坏帐','二级科目','1231','坏账准备','坏账准备','其他应收坏帐','','贷方余额','应收账款','','','坏账准备┆其他应收坏帐'),
  ('1301','待摊费用','一级科目','','','待摊费用','','','借方余额','应收账款','部门','','待摊费用'),
  ('130101','待摊房租租金','二级科目','1301','待摊费用','待摊费用','待摊房租租金','','借方余额','应收账款','部门','','待摊费用┆待摊房租租金'),
  ('130102','待摊燃油费','二级科目','1301','待摊费用','待摊费用','待摊燃油费','','借方余额','应收账款','','','待摊费用┆待摊燃油费'),
  ('130103','待摊宿舍租金','二级科目','1301','待摊费用','待摊费用','待摊宿舍租金','','借方余额','应收账款','部门','','待摊费用┆待摊宿舍租金'),
  ('130104','待摊车辆维修费','二级科目','1301','待摊费用','待摊费用','待摊车辆维修费','','借方余额','应收账款','','','待摊费用┆待摊车辆维修费'),
  ('130106','待摊易耗品','二级科目','1301','待摊费用','待摊费用','待摊易耗品','','借方余额','应收账款','','','待摊费用┆待摊易耗品'),
  ('130199','待摊费用—其他','二级科目','1301','待摊费用','待摊费用','待摊费用—其他','','借方余额','应收账款','部门','','待摊费用┆待摊费用—其他'),
  ('1401','材料采购','一级科目','','','材料采购','','','借方余额','存货','','','材料采购'),
  ('1402','在途物资','一级科目','','','在途物资','','','借方余额','存货','','','在途物资'),
  ('1403','原材料','一级科目','','','原材料','','','借方余额','流动资产','','','原材料'),
  ('1405','库存商品','一级科目','','','库存商品','','','借方余额','流动资产','','','库存商品'),
  ('1406','门店存货','一级科目','','','门店存货','','','借方余额','流动资产','部门','','门店存货'),
  ('1407','门店库存商品','一级科目','','','门店库存商品','','','借方余额','流动资产','部门','','门店库存商品'),
  ('1408','委托加工物资','一级科目','','','委托加工物资','','','借方余额','流动资产','','','委托加工物资'),
  ('1409','低值易耗品','一级科目','','','低值易耗品','','','借方余额','流动资产','','','低值易耗品'),
  ('140901','耗材','二级科目','1409','低值易耗品','低值易耗品','耗材','','借方余额','流动资产','','','低值易耗品┆耗材'),
  ('140902','待使用固定资产','二级科目','1409','低值易耗品','低值易耗品','待使用固定资产','','借方余额','流动资产','','','低值易耗品┆待使用固定资产'),
  ('1503','可供出售金融资产','一级科目','','','可供出售金融资产','','','借方余额','流动资产','','','可供出售金融资产'),
  ('1511','长期股权投资','一级科目','','','长期股权投资','','','借方余额','应收账款','','','长期股权投资'),
  ('1512','长期股权投资减值准备','一级科目','','','长期股权投资减值准备','','','借方余额','应收账款','','','长期股权投资减值准备'),
  ('1531','长期应收款','一级科目','','','长期应收款','','','借方余额','非流动资产','客户','','长期应收款'),
  ('1601','固定资产','一级科目','','','固定资产','','','借方余额','设备（固定资产）','','','固定资产'),
  ('160101','在用固定资产','二级科目','1601','固定资产','固定资产','在用固定资产','','借方余额','设备（固定资产）','','','固定资产┆在用固定资产'),
  ('160102','闲置固定资产','二级科目','1601','固定资产','固定资产','闲置固定资产','','借方余额','设备（固定资产）','','','固定资产┆闲置固定资产'),
  ('160103','房屋、建筑物','二级科目','1601','固定资产','固定资产','房屋、建筑物','','借方余额','设备（固定资产）','','','固定资产┆房屋、建筑物'),
  ('160104','机器设备','二级科目','1601','固定资产','固定资产','机器设备','','借方余额','设备（固定资产）','','','固定资产┆机器设备'),
  ('160105','生产经营性工器具','二级科目','1601','固定资产','固定资产','生产经营性工器具','','借方余额','设备（固定资产）','','','固定资产┆生产经营性工器具'),
  ('160106','运输工具','二级科目','1601','固定资产','固定资产','运输工具','','借方余额','设备（固定资产）','','','固定资产┆运输工具'),
  ('160107','电子设备','二级科目','1601','固定资产','固定资产','电子设备','','借方余额','设备（固定资产）','','','固定资产┆电子设备'),
  ('160108','5000元以下资产','二级科目','1601','固定资产','固定资产','5000元以下资产','','借方余额','设备（固定资产）','','','固定资产┆5000元以下资产'),
  ('16010801','生产经营性工器具','三级科目','160108','5000元以下资产','固定资产','5000元以下资产','生产经营性工器具','借方余额','设备（固定资产）','','','固定资产┆5000元以下资产┆生产经营性工器具'),
  ('16010802','电子设备','三级科目','160108','5000元以下资产','固定资产','5000元以下资产','电子设备','借方余额','设备（固定资产）','','','固定资产┆5000元以下资产┆电子设备'),
  ('1602','累计折旧','一级科目','','','累计折旧','','','贷方余额','设备（固定资产）','','','累计折旧'),
  ('1603','固定资产减值准备','一级科目','','','固定资产减值准备','','','贷方余额','设备（固定资产）','','','固定资产减值准备'),
  ('1604','在建工程','一级科目','','','在建工程','','','借方余额','设备（固定资产）','','','在建工程'),
  ('1605','工程物资','一级科目','','','工程物资','','','借方余额','设备（固定资产）','','','工程物资'),
  ('1606','固定资产清理','一级科目','','','固定资产清理','','','借方余额','设备（固定资产）','','','固定资产清理'),
  ('1701','无形资产','一级科目','','','无形资产','','','借方余额','无形资产','','','无形资产'),
  ('170101','土地','二级科目','1701','无形资产','无形资产','土地','','借方余额','无形资产','','','无形资产┆土地'),
  ('170102','用友软件','二级科目','1701','无形资产','无形资产','用友软件','','借方余额','无形资产','','','无形资产┆用友软件'),
  ('170103','杀毒软件','二级科目','1701','无形资产','无形资产','杀毒软件','','借方余额','无形资产','','','无形资产┆杀毒软件'),
  ('170104','数企通','二级科目','1701','无形资产','无形资产','数企通','','借方余额','无形资产','','','无形资产┆数企通'),
  ('170199','其他','二级科目','1701','无形资产','无形资产','其他','','借方余额','无形资产','','','无形资产┆其他'),
  ('1702','累计摊销','一级科目','','','累计摊销','','','贷方余额','无形资产','','','累计摊销'),
  ('1703','无形资产减值准备','一级科目','','','无形资产减值准备','','','贷方余额','无形资产','','','无形资产减值准备'),
  ('1801','长期待摊费用','一级科目','','','长期待摊费用','','','借方余额','非流动资产','部门','','长期待摊费用'),
  ('180101','装修费用','二级科目','1801','长期待摊费用','长期待摊费用','装修费用','','借方余额','非流动资产','部门','','长期待摊费用┆装修费用'),
  ('180102','开办费','二级科目','1801','长期待摊费用','长期待摊费用','开办费','','借方余额','非流动资产','部门','','长期待摊费用┆开办费'),
  ('180103','软件服务费','二级科目','1801','长期待摊费用','长期待摊费用','软件服务费','','借方余额','非流动资产','部门','','长期待摊费用┆软件服务费'),
  ('180104','培训费','二级科目','1801','长期待摊费用','长期待摊费用','培训费','','借方余额','非流动资产','部门','','长期待摊费用┆培训费'),
  ('180199','其他','二级科目','1801','长期待摊费用','长期待摊费用','其他','','借方余额','非流动资产','部门','','长期待摊费用┆其他'),
  ('1811','递延所得税资产','一级科目','','','递延所得税资产','','','借方余额','非流动资产','','','递延所得税资产'),
  ('1901','待处理财产损溢','一级科目','','','待处理财产损溢','','','借方余额','非流动资产','','','待处理财产损溢'),
  ('2001','短期借款','一级科目','','','短期借款','','','贷方余额','流动负债','','','短期借款'),
  ('200101','中信银行','二级科目','2001','短期借款','短期借款','中信银行','','贷方余额','流动负债','','','短期借款┆中信银行'),
  ('200102','交通银行','二级科目','2001','短期借款','短期借款','交通银行','','贷方余额','流动负债','','','短期借款┆交通银行'),
  ('200103','兴业银行','二级科目','2001','短期借款','短期借款','兴业银行','','贷方余额','流动负债','','','短期借款┆兴业银行'),
  ('200104','工商银行','二级科目','2001','短期借款','短期借款','工商银行','','贷方余额','流动负债','','','短期借款┆工商银行'),
  ('200105','招商银行','二级科目','2001','短期借款','短期借款','招商银行','','贷方余额','流动负债','','','短期借款┆招商银行'),
  ('2101','交易性金融负债','一级科目','','','交易性金融负债','','','贷方余额','流动负债','','','交易性金融负债'),
  ('2201','应付票据','一级科目','','','应付票据','','','贷方余额','流动负债','','','应付票据'),
  ('2202','应付账款','一级科目','','','应付账款','','','贷方余额','流动负债','供应商','','应付账款'),
  ('220201','应付货帐款(有发票)','二级科目','2202','应付账款','应付账款','应付货帐款(有发票)','','贷方余额','流动负债','供应商','','应付账款┆应付货帐款(有发票)'),
  ('220202','应付暂估款(发票未回)','二级科目','2202','应付账款','应付账款','应付暂估款(发票未回)','','贷方余额','流动负债','供应商','','应付账款┆应付暂估款(发票未回)'),
  ('220203','其他','二级科目','2202','应付账款','应付账款','其他','','贷方余额','流动负债','供应商','','应付账款┆其他'),
  ('220204','门店货款','二级科目','2202','应付账款','应付账款','门店货款','','贷方余额','流动负债','供应商','','应付账款┆门店货款'),
  ('220205','工厂货款','二级科目','2202','应付账款','应付账款','工厂货款','','贷方余额','流动负债','供应商','','应付账款┆工厂货款'),
  ('220206','物流费','二级科目','2202','应付账款','应付账款','物流费','','贷方余额','流动负债','供应商','','应付账款┆物流费'),
  ('220207','自采','二级科目','2202','应付账款','应付账款','自采','','贷方余额','流动负债','','','应付账款┆自采'),
  ('220208','在建工程款','二级科目','2202','应付账款','应付账款','在建工程款','','贷方余额','流动负债','','','应付账款┆在建工程款'),
  ('220209','会员卡消费实收','二级科目','2202','应付账款','应付账款','会员卡消费实收','','贷方余额','流动负债','','','应付账款┆会员卡消费实收'),
  ('220210','面值卡消费实收','二级科目','2202','应付账款','应付账款','面值卡消费实收','','贷方余额','流动负债','','','应付账款┆面值卡消费实收'),
  ('220211','招行卡消费实收','二级科目','2202','应付账款','应付账款','招行卡消费实收','','贷方余额','流动负债','','','应付账款┆招行卡消费实收'),
  ('220212','券消费实收','二级科目','2202','应付账款','应付账款','券消费实收','','贷方余额','流动负债','','','应付账款┆券消费实收'),
  ('2203','预收帐款','一级科目','','','预收帐款','','','贷方余额','流动负债','','','预收帐款'),
  ('220301','预收帐款—预收IC卡款','二级科目','2203','预收帐款','预收帐款','预收帐款—预收IC卡款','','贷方余额','流动负债','','','预收帐款┆预收帐款—预收IC卡款'),
  ('220302','预收帐款—预收招行卡款','二级科目','2203','预收帐款','预收帐款','预收帐款—预收招行卡款','','贷方余额','流动负债','','','预收帐款┆预收帐款—预收招行卡款'),
  ('220303','预收帐款—预收券款','二级科目','2203','预收帐款','预收帐款','预收帐款—预收券款','','贷方余额','流动负债','','','预收帐款┆预收帐款—预收券款'),
  ('220304','预收帐款—预收回收抵价券','二级科目','2203','预收帐款','预收帐款','预收帐款—预收回收抵价券','','贷方余额','流动负债','','','预收帐款┆预收帐款—预收回收抵价券'),
  ('220305','预收帐款—门店订单','二级科目','2203','预收帐款','预收帐款','预收帐款—门店订单','','贷方余额','流动负债','客户','','预收帐款┆预收帐款—门店订单'),
  ('220306','预收帐款—预收IC面值卡款','二级科目','2203','预收帐款','预收帐款','预收帐款—预收IC面值卡款','','贷方余额','流动负债','','','预收帐款┆预收帐款—预收IC面值卡款'),
  ('220307','预收帐款—预收项目券','二级科目','2203','预收帐款','预收帐款','预收帐款—预收项目券','','贷方余额','流动负债','','','预收帐款┆预收帐款—预收项目券'),
  ('2204','合同负债','一级科目','','','合同负债','','','贷方余额','流动负债','','','合同负债'),
  ('220401','会员储值卡实收','二级科目','2204','合同负债','合同负债','会员储值卡实收','','贷方余额','流动负债','','','合同负债┆会员储值卡实收'),
  ('220402','面值卡实收','二级科目','2204','合同负债','合同负债','面值卡实收','','贷方余额','流动负债','','','合同负债┆面值卡实收'),
  ('220403','招行面值卡实收','二级科目','2204','合同负债','合同负债','招行面值卡实收','','贷方余额','流动负债','','','合同负债┆招行面值卡实收'),
  ('220404','税差折扣','二级科目','2204','合同负债','合同负债','税差折扣','','贷方余额','流动负债','','','合同负债┆税差折扣'),
  ('220405','购物券实收','二级科目','2204','合同负债','合同负债','购物券实收','','贷方余额','流动负债','','','合同负债┆购物券实收'),
  ('220406','预订单','二级科目','2204','合同负债','合同负债','预订单','','贷方余额','流动负债','','','合同负债┆预订单'),
  ('2211','应付职工薪酬','一级科目','','','应付职工薪酬','','','贷方余额','流动负债','','','应付职工薪酬'),
  ('221101','应付职工薪酬--工资','二级科目','2211','应付职工薪酬','应付职工薪酬','应付职工薪酬--工资','','贷方余额','流动负债','部门|项目','','应付职工薪酬┆应付职工薪酬--工资'),
  ('221102','社保（公司部分）','二级科目','2211','应付职工薪酬','应付职工薪酬','社保（公司部分）','','贷方余额','流动负债','部门','','应付职工薪酬┆社保（公司部分）'),
  ('221103','公积金（公司部分）','二级科目','2211','应付职工薪酬','应付职工薪酬','公积金（公司部分）','','贷方余额','流动负债','部门','','应付职工薪酬┆公积金（公司部分）'),
  ('221104','职工福利费','二级科目','2211','应付职工薪酬','应付职工薪酬','职工福利费','','贷方余额','流动负债','部门|项目','','应付职工薪酬┆职工福利费'),
  ('2221','应交税费','一级科目','','','应交税费','','','贷方余额','流动负债','','','应交税费'),
  ('222101','应交增值税','二级科目','2221','应交税费','应交税费','应交增值税','','贷方余额','流动负债','','','应交税费┆应交增值税'),
  ('22210101','进项税额','三级科目','222101','应交增值税','应交税费','应交增值税','进项税额','借方余额','流动负债','','','应交税费┆应交增值税┆进项税额'),
  ('22210102','已交税金','三级科目','222101','应交增值税','应交税费','应交增值税','已交税金','借方余额','流动负债','','','应交税费┆应交增值税┆已交税金'),
  ('22210103','销项税额','三级科目','222101','应交增值税','应交税费','应交增值税','销项税额','贷方余额','流动负债','','','应交税费┆应交增值税┆销项税额'),
  ('22210104','进项税额转出','三级科目','222101','应交增值税','应交税费','应交增值税','进项税额转出','贷方余额','流动负债','','','应交税费┆应交增值税┆进项税额转出'),
  ('22210105','未交税金','三级科目','222101','应交增值税','应交税费','应交增值税','未交税金','贷方余额','流动负债','','','应交税费┆应交增值税┆未交税金'),
  ('222102','应交所得税','二级科目','2221','应交税费','应交税费','应交所得税','','贷方余额','流动负债','','','应交税费┆应交所得税'),
  ('222103','营业税','二级科目','2221','应交税费','应交税费','营业税','','贷方余额','流动负债','','','应交税费┆营业税'),
  ('222104','应交城市维护建设税','二级科目','2221','应交税费','应交税费','应交城市维护建设税','','贷方余额','流动负债','','','应交税费┆应交城市维护建设税'),
  ('222105','应交教育费附加','二级科目','2221','应交税费','应交税费','应交教育费附加','','贷方余额','流动负债','','','应交税费┆应交教育费附加'),
  ('222106','应交堤坊费','二级科目','2221','应交税费','应交税费','应交堤坊费','','贷方余额','流动负债','','','应交税费┆应交堤坊费'),
  ('222107','应交地方发展教育','二级科目','2221','应交税费','应交税费','应交地方发展教育','','贷方余额','流动负债','','','应交税费┆应交地方发展教育'),
  ('222108','应交房产税','二级科目','2221','应交税费','应交税费','应交房产税','','贷方余额','流动负债','','','应交税费┆应交房产税'),
  ('222109','应交土地使用税','二级科目','2221','应交税费','应交税费','应交土地使用税','','贷方余额','流动负债','','','应交税费┆应交土地使用税'),
  ('222110','应交个人所得税','二级科目','2221','应交税费','应交税费','应交个人所得税','','贷方余额','流动负债','','','应交税费┆应交个人所得税'),
  ('222111','应抵扣固定资产增值税','二级科目','2221','应交税费','应交税费','应抵扣固定资产增值税','','借方余额','流动负债','','','应交税费┆应抵扣固定资产增值税'),
  ('22211101','固定资产进项税额','三级科目','222111','应抵扣固定资产增值税','应交税费','应抵扣固定资产增值税','固定资产进项税额','借方余额','流动负债','','','应交税费┆应抵扣固定资产增值税┆固定资产进项税额'),
  ('22211102','已抵固定资产进项税额','三级科目','222111','应抵扣固定资产增值税','应交税费','应抵扣固定资产增值税','已抵固定资产进项税额','贷方余额','流动负债','','','应交税费┆应抵扣固定资产增值税┆已抵固定资产进项税额'),
  ('222112','印花税','二级科目','2221','应交税费','应交税费','印花税','','贷方余额','流动负债','','','应交税费┆印花税'),
  ('222113','契税','二级科目','2221','应交税费','应交税费','契税','','贷方余额','流动负债','','','应交税费┆契税'),
  ('222114','车船税','二级科目','2221','应交税费','应交税费','车船税','','贷方余额','流动负债','','','应交税费┆车船税'),
  ('222115','应交税费_进项税额（待收票）','二级科目','2221','应交税费','应交税费','应交税费_进项税额（待收票）','','贷方余额','流动负债','','','应交税费┆应交税费_进项税额（待收票）'),
  ('22211501','原材料','三级科目','222115','应交税费_进项税额（待收票）','应交税费','应交税费_进项税额（待收票）','原材料','贷方余额','流动负债','','','应交税费┆应交税费_进项税额（待收票）┆原材料'),
  ('22211502','房租','三级科目','222115','应交税费_进项税额（待收票）','应交税费','应交税费_进项税额（待收票）','房租','贷方余额','流动负债','','','应交税费┆应交税费_进项税额（待收票）┆房租'),
  ('22211503','水电','三级科目','222115','应交税费_进项税额（待收票）','应交税费','应交税费_进项税额（待收票）','水电','贷方余额','流动负债','','','应交税费┆应交税费_进项税额（待收票）┆水电'),
  ('22211599','其他','三级科目','222115','应交税费_进项税额（待收票）','应交税费','应交税费_进项税额（待收票）','其他','贷方余额','流动负债','','','应交税费┆应交税费_进项税额（待收票）┆其他'),
  ('2231','应付利息','一级科目','','','应付利息','','','贷方余额','流动负债','','','应付利息'),
  ('2232','应付股利','一级科目','','','应付股利','','','贷方余额','流动负债','','','应付股利'),
  ('2241','其他应付款','一级科目','','','其他应付款','','','贷方余额','流动负债','','','其他应付款'),
  ('224101','应付供应商保证金、押金','二级科目','2241','其他应付款','其他应付款','应付供应商保证金、押金','','贷方余额','流动负债','供应商','','其他应付款┆应付供应商保证金、押金'),
  ('224102','应付单位款','二级科目','2241','其他应付款','其他应付款','应付单位款','','贷方余额','流动负债','供应商','','其他应付款┆应付单位款'),
  ('224103','应付个人款','二级科目','2241','其他应付款','其他应付款','应付个人款','','贷方余额','流动负债','员工','','其他应付款┆应付个人款'),
  ('224104','应付教育基金','二级科目','2241','其他应付款','其他应付款','应付教育基金','','贷方余额','流动负债','','','其他应付款┆应付教育基金'),
  ('224105','暂收款','二级科目','2241','其他应付款','其他应付款','暂收款','','贷方余额','流动负债','','','其他应付款┆暂收款'),
  ('224106','存入保证金','二级科目','2241','其他应付款','其他应付款','存入保证金','','贷方余额','流动负债','供应商','','其他应付款┆存入保证金'),
  ('22410601','装修质量保证金','三级科目','224106','存入保证金','其他应付款','存入保证金','装修质量保证金','贷方余额','流动负债','供应商','','其他应付款┆存入保证金┆装修质量保证金'),
  ('22410602','工装押金','三级科目','224106','存入保证金','其他应付款','存入保证金','工装押金','贷方余额','流动负债','','','其他应付款┆存入保证金┆工装押金'),
  ('22410603','合作意向金','三级科目','224106','存入保证金','其他应付款','存入保证金','合作意向金','贷方余额','流动负债','','','其他应付款┆存入保证金┆合作意向金'),
  ('22410604','合作保证金','三级科目','224106','存入保证金','其他应付款','存入保证金','合作保证金','贷方余额','流动负债','','','其他应付款┆存入保证金┆合作保证金'),
  ('22410699','其他','三级科目','224106','存入保证金','其他应付款','存入保证金','其他','贷方余额','流动负债','','','其他应付款┆存入保证金┆其他'),
  ('224107','预提费用','二级科目','2241','其他应付款','其他应付款','预提费用','','贷方余额','流动负债','部门','','其他应付款┆预提费用'),
  ('22410701','水电气费','三级科目','224107','预提费用','其他应付款','预提费用','水电气费','贷方余额','流动负债','部门','','其他应付款┆预提费用┆水电气费'),
  ('22410799','预提费用','三级科目','224107','预提费用','其他应付款','预提费用','预提费用','贷方余额','流动负债','部门','','其他应付款┆预提费用┆预提费用'),
  ('224108','社保（个人部分）','二级科目','2241','其他应付款','其他应付款','社保（个人部分）','','贷方余额','流动负债','部门','','其他应付款┆社保（个人部分）'),
  ('224109','公积金（个人部分）','二级科目','2241','其他应付款','其他应付款','公积金（个人部分）','','贷方余额','流动负债','部门','','其他应付款┆公积金（个人部分）'),
  ('224110','综合服务费','二级科目','2241','其他应付款','其他应付款','综合服务费','','贷方余额','流动负债','部门','','其他应付款┆综合服务费'),
  ('224111','不明款项','二级科目','2241','其他应付款','其他应付款','不明款项','','贷方余额','流动负债','','','其他应付款┆不明款项'),
  ('224199','其他','二级科目','2241','其他应付款','其他应付款','其他','','贷方余额','流动负债','供应商','','其他应付款┆其他'),
  ('2401','递延收益','一级科目','','','递延收益','','','贷方余额','流动负债','','','递延收益'),
  ('2501','长期借款','一级科目','','','长期借款','','','贷方余额','长期负债','','','长期借款'),
  ('2701','长期应付款','一级科目','','','长期应付款','','','贷方余额','非流动负债','','','长期应付款'),
  ('2801','预计负债','一级科目','','','预计负债','','','贷方余额','非流动负债','','','预计负债'),
  ('2901','递延所得税负债','一级科目','','','递延所得税负债','','','贷方余额','非流动负债','','','递延所得税负债'),
  ('2902','其他非流动负债','一级科目','','','其他非流动负债','','','贷方余额','非流动负债','','','其他非流动负债'),
  ('290201','基础设施补偿费','二级科目','2902','其他非流动负债','其他非流动负债','基础设施补偿费','','贷方余额','非流动负债','','','其他非流动负债┆基础设施补偿费'),
  ('4001','实收资本','一级科目','','','实收资本','','','贷方余额','股本','','','实收资本'),
  ('4002','资本公积','一级科目','','','资本公积','','','贷方余额','权益','','','资本公积'),
  ('4003','股本金','一级科目','','','股本金','','','贷方余额','股本','部门','个体加','股本金'),
  ('4101','盈余公积','一级科目','','','盈余公积','','','贷方余额','权益','','','盈余公积'),
  ('410101','法定盈余公积','二级科目','4101','盈余公积','盈余公积','法定盈余公积','','贷方余额','权益','','','盈余公积┆法定盈余公积'),
  ('4103','本年利润','一级科目','','','本年利润','','','贷方余额','未分配利润','','','本年利润'),
  ('4104','利润分配','一级科目','','','利润分配','','','贷方余额','未分配利润','','','利润分配'),
  ('410401','提取法定盈余公积','二级科目','4104','利润分配','利润分配','提取法定盈余公积','','贷方余额','未分配利润','','','利润分配┆提取法定盈余公积'),
  ('410402','未分配利润','二级科目','4104','利润分配','利润分配','未分配利润','','贷方余额','未分配利润','','','利润分配┆未分配利润'),
  ('410403','应付股利','二级科目','4104','利润分配','利润分配','应付股利','','贷方余额','未分配利润','','','利润分配┆应付股利'),
  ('5001','生产成本','一级科目','','','生产成本','','','借方余额','成本','部门','','生产成本'),
  ('500101','基本生产成本','二级科目','5001','生产成本','生产成本','基本生产成本','','借方余额','成本','部门|项目','','生产成本┆基本生产成本'),
  ('50010101','直接材料','三级科目','500101','基本生产成本','生产成本','基本生产成本','直接材料','借方余额','成本','部门|项目','','生产成本┆基本生产成本┆直接材料'),
  ('50010102','直接工资','三级科目','500101','基本生产成本','生产成本','基本生产成本','直接工资','借方余额','成本','部门|项目','','生产成本┆基本生产成本┆直接工资'),
  ('50010103','直接社保','三级科目','500101','基本生产成本','生产成本','基本生产成本','直接社保','借方余额','成本','部门','','生产成本┆基本生产成本┆直接社保'),
  ('50010104','直接公积金','三级科目','500101','基本生产成本','生产成本','基本生产成本','直接公积金','借方余额','成本','部门','','生产成本┆基本生产成本┆直接公积金'),
  ('50010105','直接福利费','三级科目','500101','基本生产成本','生产成本','基本生产成本','直接福利费','借方余额','成本','部门|项目','','生产成本┆基本生产成本┆直接福利费'),
  ('50010106','劳务费','三级科目','500101','基本生产成本','生产成本','基本生产成本','劳务费','借方余额','成本','部门|项目','','生产成本┆基本生产成本┆劳务费'),
  ('500105','辅助生产成本','二级科目','5001','生产成本','生产成本','辅助生产成本','','借方余额','成本','部门|项目','','生产成本┆辅助生产成本'),
  ('5002','在产品','一级科目','','','在产品','','','借方余额','成本','','','在产品'),
  ('5101','制造费用','一级科目','','','制造费用','','','借方余额','成本','部门','','制造费用'),
  ('510101','生产管理人员工资','二级科目','5101','制造费用','制造费用','生产管理人员工资','','借方余额','成本','部门|项目','','制造费用┆生产管理人员工资'),
  ('510102','社保保险费（生产管理人员）','二级科目','5101','制造费用','制造费用','社保保险费（生产管理人员）','','借方余额','成本','部门','','制造费用┆社保保险费（生产管理人员）'),
  ('510103','住房公积金（生产管理人员）','二级科目','5101','制造费用','制造费用','住房公积金（生产管理人员）','','借方余额','成本','部门','','制造费用┆住房公积金（生产管理人员）'),
  ('510104','福利费','二级科目','5101','制造费用','制造费用','福利费','','借方余额','成本','部门|项目','','制造费用┆福利费'),
  ('510105','水电费','二级科目','5101','制造费用','制造费用','水电费','','借方余额','成本','部门','','制造费用┆水电费'),
  ('510106','物流费','二级科目','5101','制造费用','制造费用','物流费','','借方余额','成本','部门|项目','','制造费用┆物流费'),
  ('510107','物料易耗品','二级科目','5101','制造费用','制造费用','物料易耗品','','借方余额','成本','部门|项目','','制造费用┆物料易耗品'),
  ('510108','折旧费','二级科目','5101','制造费用','制造费用','折旧费','','借方余额','成本','部门|项目','','制造费用┆折旧费'),
  ('510109','修理费','二级科目','5101','制造费用','制造费用','修理费','','借方余额','成本','部门|项目','','制造费用┆修理费'),
  ('510110','装修改造费','二级科目','5101','制造费用','制造费用','装修改造费','','借方余额','成本','部门','','制造费用┆装修改造费'),
  ('510111','天然气','二级科目','5101','制造费用','制造费用','天然气','','借方余额','成本','部门','','制造费用┆天然气'),
  ('510112','车辆使用费','二级科目','5101','制造费用','制造费用','车辆使用费','','借方余额','成本','部门|项目','','制造费用┆车辆使用费'),
  ('510113','差旅费','二级科目','5101','制造费用','制造费用','差旅费','','借方余额','成本','部门','','制造费用┆差旅费'),
  ('510199','其他费用','二级科目','5101','制造费用','制造费用','其他费用','','借方余额','成本','部门|项目','','制造费用┆其他费用'),
  ('5301','研发支出','一级科目','','','研发支出','','','借方余额','成本','部门','','研发支出'),
  ('6000','以前年度损益调整','一级科目','','','以前年度损益调整','','','借方余额','支出','','','以前年度损益调整'),
  ('6001','主营业务收入','一级科目','','','主营业务收入','','','贷方余额','主营业务收入','','','主营业务收入'),
  ('600101','门店收入','二级科目','6001','主营业务收入','主营业务收入','门店收入','','贷方余额','主营业务收入','客户|部门','','主营业务收入┆门店收入'),
  ('60010101','工厂产品收入','三级科目','600101','门店收入','主营业务收入','门店收入','工厂产品收入','贷方余额','主营业务收入','客户|部门|项目','','主营业务收入┆门店收入┆工厂产品收入'),
  ('60010102','中心店产品收入','三级科目','600101','门店收入','主营业务收入','门店收入','中心店产品收入','贷方余额','主营业务收入','客户|部门','','主营业务收入┆门店收入┆中心店产品收入'),
  ('60010103','门店自制收入','三级科目','600101','门店收入','主营业务收入','门店收入','门店自制收入','贷方余额','主营业务收入','客户|部门|项目','','主营业务收入┆门店收入┆门店自制收入'),
  ('60010104','外购商品收入','三级科目','600101','门店收入','主营业务收入','门店收入','外购商品收入','贷方余额','主营业务收入','客户|部门|项目','','主营业务收入┆门店收入┆外购商品收入'),
  ('600102','商品调拨收入','二级科目','6001','主营业务收入','主营业务收入','商品调拨收入','','贷方余额','主营业务收入','客户|部门|项目','','主营业务收入┆商品调拨收入'),
  ('600103','线下收入','二级科目','6001','主营业务收入','主营业务收入','线下收入','','贷方余额','主营业务收入','客户|部门|项目','','主营业务收入┆线下收入'),
  ('60010301','DIY收入','三级科目','600103','线下收入','主营业务收入','线下收入','DIY收入','贷方余额','主营业务收入','客户|部门|项目','','主营业务收入┆线下收入┆DIY收入'),
  ('60010302','团购收入','三级科目','600103','线下收入','主营业务收入','线下收入','团购收入','贷方余额','主营业务收入','客户|部门|项目','','主营业务收入┆线下收入┆团购收入'),
  ('600104','线上收入','二级科目','6001','主营业务收入','主营业务收入','线上收入','','贷方余额','主营业务收入','客户','','主营业务收入┆线上收入'),
  ('60010401','天猫','三级科目','600104','线上收入','主营业务收入','线上收入','天猫','贷方余额','主营业务收入','项目','','主营业务收入┆线上收入┆天猫'),
  ('60010402','抖音','三级科目','600104','线上收入','主营业务收入','线上收入','抖音','贷方余额','主营业务收入','项目','','主营业务收入┆线上收入┆抖音'),
  ('60010403','全国送','三级科目','600104','线上收入','主营业务收入','线上收入','全国送','贷方余额','主营业务收入','项目','','主营业务收入┆线上收入┆全国送'),
  ('600105','培训收入','二级科目','6001','主营业务收入','主营业务收入','培训收入','','贷方余额','主营业务收入','','','主营业务收入┆培训收入'),
  ('60010501','线下','三级科目','600105','培训收入','主营业务收入','培训收入','线下','贷方余额','主营业务收入','','','主营业务收入┆培训收入┆线下'),
  ('600106','原价收入','二级科目','6001','主营业务收入','主营业务收入','原价收入','','贷方余额','主营业务收入','部门|项目','','主营业务收入┆原价收入'),
  ('60010601','现烤类','三级科目','600106','原价收入','主营业务收入','原价收入','现烤类','贷方余额','主营业务收入','部门|项目','','主营业务收入┆原价收入┆现烤类'),
  ('60010602','包装类','三级科目','600106','原价收入','主营业务收入','原价收入','包装类','贷方余额','主营业务收入','部门|项目','','主营业务收入┆原价收入┆包装类'),
  ('60010603','冷链类','三级科目','600106','原价收入','主营业务收入','原价收入','冷链类','贷方余额','主营业务收入','部门|项目','','主营业务收入┆原价收入┆冷链类'),
  ('60010604','西点类','三级科目','600106','原价收入','主营业务收入','原价收入','西点类','贷方余额','主营业务收入','部门|项目','','主营业务收入┆原价收入┆西点类'),
  ('60010605','干点类','三级科目','600106','原价收入','主营业务收入','原价收入','干点类','贷方余额','主营业务收入','部门|项目','','主营业务收入┆原价收入┆干点类'),
  ('60010606','生日蛋糕类','三级科目','600106','原价收入','主营业务收入','原价收入','生日蛋糕类','贷方余额','主营业务收入','部门|项目','','主营业务收入┆原价收入┆生日蛋糕类'),
  ('60010607','分享蛋糕类','三级科目','600106','原价收入','主营业务收入','原价收入','分享蛋糕类','贷方余额','主营业务收入','部门|项目','','主营业务收入┆原价收入┆分享蛋糕类'),
  ('60010608','饮品类','三级科目','600106','原价收入','主营业务收入','原价收入','饮品类','贷方余额','主营业务收入','部门|项目','','主营业务收入┆原价收入┆饮品类'),
  ('60010609','节令类','三级科目','600106','原价收入','主营业务收入','原价收入','节令类','贷方余额','主营业务收入','部门|项目','','主营业务收入┆原价收入┆节令类'),
  ('60010610','其他类','三级科目','600106','原价收入','主营业务收入','原价收入','其他类','贷方余额','主营业务收入','部门|项目','','主营业务收入┆原价收入┆其他类'),
  ('60010611','成品类','三级科目','600106','原价收入','主营业务收入','原价收入','成品类','贷方余额','主营业务收入','部门|项目','','主营业务收入┆原价收入┆成品类'),
  ('60010612','半成品类','三级科目','600106','原价收入','主营业务收入','原价收入','半成品类','贷方余额','主营业务收入','部门|项目','','主营业务收入┆原价收入┆半成品类'),
  ('60010613','收银差额补交','三级科目','600106','原价收入','主营业务收入','原价收入','收银差额补交','贷方余额','主营业务收入','部门|项目','','主营业务收入┆原价收入┆收银差额补交'),
  ('60010614','管理费收入','三级科目','600106','原价收入','主营业务收入','原价收入','管理费收入','贷方余额','主营业务收入','','','主营业务收入┆原价收入┆管理费收入'),
  ('60010699','其他','三级科目','600106','原价收入','主营业务收入','原价收入','其他','贷方余额','主营业务收入','','','主营业务收入┆原价收入┆其他'),
  ('600107','折扣','二级科目','6001','主营业务收入','主营业务收入','折扣','','贷方余额','主营业务收入','部门','','主营业务收入┆折扣'),
  ('60010701','卡折扣','三级科目','600107','折扣','主营业务收入','折扣','卡折扣','贷方余额','主营业务收入','部门','','主营业务收入┆折扣┆卡折扣'),
  ('6001070101','会员卡折扣','四级科目','60010701','卡折扣','主营业务收入','折扣','卡折扣','贷方余额','主营业务收入','部门','','主营业务收入┆折扣┆卡折扣┆会员卡折扣'),
  ('6001070102','面值卡折扣','四级科目','60010701','卡折扣','主营业务收入','折扣','卡折扣','贷方余额','主营业务收入','部门','','主营业务收入┆折扣┆卡折扣┆面值卡折扣'),
  ('6001070103','招行卡折扣','四级科目','60010701','卡折扣','主营业务收入','折扣','卡折扣','贷方余额','主营业务收入','部门','','主营业务收入┆折扣┆卡折扣┆招行卡折扣'),
  ('60010702','券折扣','三级科目','600107','折扣','主营业务收入','折扣','券折扣','贷方余额','主营业务收入','部门','','主营业务收入┆折扣┆券折扣'),
  ('60010703','商品折扣','三级科目','600107','折扣','主营业务收入','折扣','商品折扣','贷方余额','主营业务收入','部门','','主营业务收入┆折扣┆商品折扣'),
  ('60010704','线上及第三方折扣','三级科目','600107','折扣','主营业务收入','折扣','线上及第三方折扣','贷方余额','主营业务收入','部门','','主营业务收入┆折扣┆线上及第三方折扣'),
  ('6001070401','抖音团购折扣','四级科目','60010704','线上及第三方折扣','主营业务收入','折扣','线上及第三方折扣','贷方余额','主营业务收入','部门','','主营业务收入┆折扣┆线上及第三方折扣┆抖音团购折扣'),
  ('6001070402','美团团购折扣','四级科目','60010704','线上及第三方折扣','主营业务收入','折扣','线上及第三方折扣','贷方余额','主营业务收入','部门','','主营业务收入┆折扣┆线上及第三方折扣┆美团团购折扣'),
  ('6001070403','美团外卖折扣','四级科目','60010704','线上及第三方折扣','主营业务收入','折扣','线上及第三方折扣','贷方余额','主营业务收入','部门','','主营业务收入┆折扣┆线上及第三方折扣┆美团外卖折扣'),
  ('6001070404','饿了么外卖折扣','四级科目','60010704','线上及第三方折扣','主营业务收入','折扣','线上及第三方折扣','贷方余额','主营业务收入','部门','','主营业务收入┆折扣┆线上及第三方折扣┆饿了么外卖折扣'),
  ('6001070405','京东外卖折扣','四级科目','60010704','线上及第三方折扣','主营业务收入','折扣','线上及第三方折扣','贷方余额','主营业务收入','部门','','主营业务收入┆折扣┆线上及第三方折扣┆京东外卖折扣'),
  ('6001070406','品诺折扣','四级科目','60010704','线上及第三方折扣','主营业务收入','折扣','线上及第三方折扣','贷方余额','主营业务收入','部门','','主营业务收入┆折扣┆线上及第三方折扣┆品诺折扣'),
  ('6001070407','可伴折扣','四级科目','60010704','线上及第三方折扣','主营业务收入','折扣','线上及第三方折扣','贷方余额','主营业务收入','部门','','主营业务收入┆折扣┆线上及第三方折扣┆可伴折扣'),
  ('6001070499','其他三方折扣','四级科目','60010704','线上及第三方折扣','主营业务收入','折扣','线上及第三方折扣','贷方余额','主营业务收入','部门','','主营业务收入┆折扣┆线上及第三方折扣┆其他三方折扣'),
  ('6051','其他业务收入','一级科目','','','其他业务收入','','','贷方余额','其他业务收入','','','其他业务收入'),
  ('605101','材料收入','二级科目','6051','其他业务收入','其他业务收入','材料收入','','贷方余额','其他业务收入','客户|部门','','其他业务收入┆材料收入'),
  ('605102','培训费','二级科目','6051','其他业务收入','其他业务收入','培训费','','贷方余额','其他业务收入','部门','','其他业务收入┆培训费'),
  ('605199','其他','二级科目','6051','其他业务收入','其他业务收入','其他','','贷方余额','其他业务收入','客户|部门','','其他业务收入┆其他'),
  ('6052','内部调拨收入','一级科目','','','内部调拨收入','','','贷方余额','其他业务收入','','','内部调拨收入'),
  ('6101','公允价值变动损益','一级科目','','','公允价值变动损益','','','贷方余额','公允价值变动净收益','','','公允价值变动损益'),
  ('6111','投资收益','一级科目','','','投资收益','','','贷方余额','投资净收益','','','投资收益'),
  ('6112','资产处置收益','一级科目','','','资产处置收益','','','贷方余额','利得损失','','','资产处置收益'),
  ('6113','其他收入','一级科目','','','其他收入','','','贷方余额','利得损失','','','其他收入'),
  ('6301','营业外收入','一级科目','','','营业外收入','','','贷方余额','利得损失','','','营业外收入'),
  ('630101','过期产品收入','二级科目','6301','营业外收入','营业外收入','过期产品收入','','贷方余额','利得损失','','','营业外收入┆过期产品收入'),
  ('630102','处置低耗品收入','二级科目','6301','营业外收入','营业外收入','处置低耗品收入','','贷方余额','利得损失','','','营业外收入┆处置低耗品收入'),
  ('630103','其他','二级科目','6301','营业外收入','营业外收入','其他','','贷方余额','利得损失','','','营业外收入┆其他'),
  ('6401','主营业务成本','一级科目','','','主营业务成本','','','借方余额','主营业务成本','部门','','主营业务成本'),
  ('640101','直营门店成本','二级科目','6401','主营业务成本','主营业务成本','直营门店成本','','借方余额','主营业务成本','部门|项目','','主营业务成本┆直营门店成本'),
  ('64010101','工厂产品成本','三级科目','640101','直营门店成本','主营业务成本','直营门店成本','工厂产品成本','借方余额','主营业务成本','部门|项目','','主营业务成本┆直营门店成本┆工厂产品成本'),
  ('64010102','中心店产品成本','三级科目','640101','直营门店成本','主营业务成本','直营门店成本','中心店产品成本','借方余额','主营业务成本','部门','','主营业务成本┆直营门店成本┆中心店产品成本'),
  ('64010103','门店自制成本','三级科目','640101','直营门店成本','主营业务成本','直营门店成本','门店自制成本','借方余额','主营业务成本','部门|项目','','主营业务成本┆直营门店成本┆门店自制成本'),
  ('6401010301','门店直接材料','四级科目','64010103','门店自制成本','主营业务成本','直营门店成本','门店自制成本','借方余额','主营业务成本','部门|项目','','主营业务成本┆直营门店成本┆门店自制成本┆门店直接材料'),
  ('6401010302','门店其他原辅料','四级科目','64010103','门店自制成本','主营业务成本','直营门店成本','门店自制成本','借方余额','主营业务成本','部门|项目','','主营业务成本┆直营门店成本┆门店自制成本┆门店其他原辅料'),
  ('64010104','外购商品成本','三级科目','640101','直营门店成本','主营业务成本','直营门店成本','外购商品成本','借方余额','主营业务成本','部门|项目','','主营业务成本┆直营门店成本┆外购商品成本'),
  ('640102','商品调拨成本','二级科目','6401','主营业务成本','主营业务成本','商品调拨成本','','借方余额','主营业务成本','部门|项目','','主营业务成本┆商品调拨成本'),
  ('640103','团购业务成本','二级科目','6401','主营业务成本','主营业务成本','团购业务成本','','借方余额','主营业务成本','部门|项目','','主营业务成本┆团购业务成本'),
  ('64010301','工厂产品成本','三级科目','640103','团购业务成本','主营业务成本','团购业务成本','工厂产品成本','借方余额','主营业务成本','部门|项目','','主营业务成本┆团购业务成本┆工厂产品成本'),
  ('64010302','外购商品成本','三级科目','640103','团购业务成本','主营业务成本','团购业务成本','外购商品成本','借方余额','主营业务成本','部门|项目','','主营业务成本┆团购业务成本┆外购商品成本'),
  ('64010303','自制成本','三级科目','640103','团购业务成本','主营业务成本','团购业务成本','自制成本','借方余额','主营业务成本','部门|项目','','主营业务成本┆团购业务成本┆自制成本'),
  ('640104','培训成本','二级科目','6401','主营业务成本','主营业务成本','培训成本','','借方余额','主营业务成本','部门|项目','','主营业务成本┆培训成本'),
  ('64010401','材料成本','三级科目','640104','培训成本','主营业务成本','培训成本','材料成本','借方余额','主营业务成本','','','主营业务成本┆培训成本┆材料成本'),
  ('64010402','人工成本','三级科目','640104','培训成本','主营业务成本','培训成本','人工成本','借方余额','主营业务成本','','','主营业务成本┆培训成本┆人工成本'),
  ('640106','标准成本','二级科目','6401','主营业务成本','主营业务成本','标准成本','','借方余额','主营业务成本','部门|项目','','主营业务成本┆标准成本'),
  ('64010601','现烤类','三级科目','640106','标准成本','主营业务成本','标准成本','现烤类','借方余额','主营业务成本','部门|项目','','主营业务成本┆标准成本┆现烤类'),
  ('64010602','包装类','三级科目','640106','标准成本','主营业务成本','标准成本','包装类','借方余额','主营业务成本','部门|项目','','主营业务成本┆标准成本┆包装类'),
  ('64010603','冷链类','三级科目','640106','标准成本','主营业务成本','标准成本','冷链类','借方余额','主营业务成本','部门|项目','','主营业务成本┆标准成本┆冷链类'),
  ('64010604','西点类','三级科目','640106','标准成本','主营业务成本','标准成本','西点类','借方余额','主营业务成本','部门|项目','','主营业务成本┆标准成本┆西点类'),
  ('64010605','干点类','三级科目','640106','标准成本','主营业务成本','标准成本','干点类','借方余额','主营业务成本','部门|项目','','主营业务成本┆标准成本┆干点类'),
  ('64010606','生日蛋糕类','三级科目','640106','标准成本','主营业务成本','标准成本','生日蛋糕类','借方余额','主营业务成本','部门|项目','','主营业务成本┆标准成本┆生日蛋糕类'),
  ('64010607','分享蛋糕类','三级科目','640106','标准成本','主营业务成本','标准成本','分享蛋糕类','借方余额','主营业务成本','部门|项目','','主营业务成本┆标准成本┆分享蛋糕类'),
  ('64010608','饮品类','三级科目','640106','标准成本','主营业务成本','标准成本','饮品类','借方余额','主营业务成本','部门|项目','','主营业务成本┆标准成本┆饮品类'),
  ('64010609','节令类','三级科目','640106','标准成本','主营业务成本','标准成本','节令类','借方余额','主营业务成本','部门|项目','','主营业务成本┆标准成本┆节令类'),
  ('64010610','其他类','三级科目','640106','标准成本','主营业务成本','标准成本','其他类','借方余额','主营业务成本','部门|项目','','主营业务成本┆标准成本┆其他类'),
  ('64010611','成品类','三级科目','640106','标准成本','主营业务成本','标准成本','成品类','借方余额','主营业务成本','部门|项目','','主营业务成本┆标准成本┆成品类'),
  ('64010612','半成品类','三级科目','640106','标准成本','主营业务成本','标准成本','半成品类','借方余额','主营业务成本','部门|项目','','主营业务成本┆标准成本┆半成品类'),
  ('640107','库存差异','二级科目','6401','主营业务成本','主营业务成本','库存差异','','借方余额','主营业务成本','部门|项目','','主营业务成本┆库存差异'),
  ('640108','运杂费','二级科目','6401','主营业务成本','主营业务成本','运杂费','','借方余额','主营业务成本','部门|项目','','主营业务成本┆运杂费'),
  ('640199','其他','二级科目','6401','主营业务成本','主营业务成本','其他','','借方余额','主营业务成本','部门|项目','','主营业务成本┆其他'),
  ('6402','其他业务支出','一级科目','','','其他业务支出','','','借方余额','其他业务成本','','','其他业务支出'),
  ('640201','材料成本','二级科目','6402','其他业务支出','其他业务支出','材料成本','','借方余额','其他业务成本','','','其他业务支出┆材料成本'),
  ('640299','其他','二级科目','6402','其他业务支出','其他业务支出','其他','','借方余额','其他业务成本','','','其他业务支出┆其他'),
  ('6403','内部调拨成本','一级科目','','','内部调拨成本','','','借方余额','支出','部门|项目','','内部调拨成本'),
  ('6405','营业税金及附加','一级科目','','','营业税金及附加','','','借方余额','支出','部门','','营业税金及附加'),
  ('6601','销售费用','一级科目','','','销售费用','','','借方余额','销售费用','部门','','销售费用'),
  ('660101','工资','二级科目','6601','销售费用','销售费用','工资','','借方余额','销售费用','部门|项目','','销售费用┆工资'),
  ('660102','社保保险费','二级科目','6601','销售费用','销售费用','社保保险费','','借方余额','销售费用','部门','','销售费用┆社保保险费'),
  ('660103','住房公积金','二级科目','6601','销售费用','销售费用','住房公积金','','借方余额','销售费用','部门','','销售费用┆住房公积金'),
  ('660104','福利费','二级科目','6601','销售费用','销售费用','福利费','','借方余额','销售费用','部门|项目','','销售费用┆福利费'),
  ('660105','劳动保护费','二级科目','6601','销售费用','销售费用','劳动保护费','','借方余额','销售费用','部门|项目','','销售费用┆劳动保护费'),
  ('660106','办公费','二级科目','6601','销售费用','销售费用','办公费','','借方余额','销售费用','部门','','销售费用┆办公费'),
  ('660107','水电费','二级科目','6601','销售费用','销售费用','水电费','','借方余额','销售费用','部门','','销售费用┆水电费'),
  ('660108','差旅费','二级科目','6601','销售费用','销售费用','差旅费','','借方余额','销售费用','部门','','销售费用┆差旅费'),
  ('660109','车辆使用费','二级科目','6601','销售费用','销售费用','车辆使用费','','借方余额','销售费用','部门|项目','','销售费用┆车辆使用费'),
  ('660110','物流费','二级科目','6601','销售费用','销售费用','物流费','','借方余额','销售费用','部门|项目','','销售费用┆物流费'),
  ('660111','物料低易耗品费','二级科目','6601','销售费用','销售费用','物料低易耗品费','','借方余额','销售费用','部门|项目','','销售费用┆物料低易耗品费'),
  ('660112','公共关系费','二级科目','6601','销售费用','销售费用','公共关系费','','借方余额','销售费用','部门|项目','','销售费用┆公共关系费'),
  ('660113','折旧费','二级科目','6601','销售费用','销售费用','折旧费','','借方余额','销售费用','部门|项目','','销售费用┆折旧费'),
  ('660114','修理费','二级科目','6601','销售费用','销售费用','修理费','','借方余额','销售费用','部门','','销售费用┆修理费'),
  ('660115','租金','二级科目','6601','销售费用','销售费用','租金','','借方余额','销售费用','部门','','销售费用┆租金'),
  ('660116','物业管理费','二级科目','6601','销售费用','销售费用','物业管理费','','借方余额','销售费用','部门','','销售费用┆物业管理费'),
  ('660117','广告费','二级科目','6601','销售费用','销售费用','广告费','','借方余额','销售费用','部门|项目','','销售费用┆广告费'),
  ('660118','燃油费','二级科目','6601','销售费用','销售费用','燃油费','','借方余额','销售费用','部门','','销售费用┆燃油费'),
  ('660119','市场推广费','二级科目','6601','销售费用','销售费用','市场推广费','','借方余额','销售费用','部门|项目','','销售费用┆市场推广费'),
  ('660123','装修摊销费','二级科目','6601','销售费用','销售费用','装修摊销费','','借方余额','销售费用','部门','','销售费用┆装修摊销费'),
  ('660125','手续费','二级科目','6601','销售费用','销售费用','手续费','','借方余额','销售费用','部门|项目','','销售费用┆手续费'),
  ('660126','平台费（美团、饿了么）','二级科目','6601','销售费用','销售费用','平台费（美团、饿了么）','','借方余额','销售费用','部门','','销售费用┆平台费（美团、饿了么）'),
  ('660127','财产保险费','二级科目','6601','销售费用','销售费用','财产保险费','','借方余额','销售费用','部门','','销售费用┆财产保险费'),
  ('660128','劳务费','二级科目','6601','销售费用','销售费用','劳务费','','借方余额','销售费用','部门|项目','','销售费用┆劳务费'),
  ('660129','人事费用','二级科目','6601','销售费用','销售费用','人事费用','','借方余额','销售费用','部门项目','','销售费用┆人事费用'),
  ('66012901','薪资','三级科目','660129','人事费用','销售费用','人事费用','薪资','借方余额','销售费用','部门项目','','销售费用┆人事费用┆薪资'),
  ('66012902','社保','三级科目','660129','人事费用','销售费用','人事费用','社保','借方余额','销售费用','部门项目','','销售费用┆人事费用┆社保'),
  ('66012903','住房公积金','三级科目','660129','人事费用','销售费用','人事费用','住房公积金','借方余额','销售费用','部门项目','','销售费用┆人事费用┆住房公积金'),
  ('66012904','商业保险','三级科目','660129','人事费用','销售费用','人事费用','商业保险','借方余额','销售费用','部门项目','','销售费用┆人事费用┆商业保险'),
  ('66012905','劳动保护费','三级科目','660129','人事费用','销售费用','人事费用','劳动保护费','借方余额','销售费用','部门项目','','销售费用┆人事费用┆劳动保护费'),
  ('66012906','职工培训费','三级科目','660129','人事费用','销售费用','人事费用','职工培训费','借方余额','销售费用','部门项目','','销售费用┆人事费用┆职工培训费'),
  ('66012907','劳务费','三级科目','660129','人事费用','销售费用','人事费用','劳务费','借方余额','销售费用','部门项目','','销售费用┆人事费用┆劳务费'),
  ('66012908','招聘费','三级科目','660129','人事费用','销售费用','人事费用','招聘费','借方余额','销售费用','部门项目','','销售费用┆人事费用┆招聘费'),
  ('66012909','残保金','三级科目','660129','人事费用','销售费用','人事费用','残保金','借方余额','销售费用','','','销售费用┆人事费用┆残保金'),
  ('66012910','职工福利费','三级科目','660129','人事费用','销售费用','人事费用','职工福利费','借方余额','销售费用','部门项目','','销售费用┆人事费用┆职工福利费'),
  ('66012999','其他人事费用','三级科目','660129','人事费用','销售费用','人事费用','其他人事费用','借方余额','销售费用','部门项目','','销售费用┆人事费用┆其他人事费用'),
  ('660130','营运费用','二级科目','6601','销售费用','销售费用','营运费用','','借方余额','销售费用','','','销售费用┆营运费用'),
  ('66013001','水电费','三级科目','660130','营运费用','销售费用','营运费用','水电费','借方余额','销售费用','部门项目','','销售费用┆营运费用┆水电费'),
  ('66013002','修理费','三级科目','660130','营运费用','销售费用','营运费用','修理费','借方余额','销售费用','部门项目','','销售费用┆营运费用┆修理费'),
  ('66013003','低值易耗品','三级科目','660130','营运费用','销售费用','营运费用','低值易耗品','借方余额','销售费用','部门项目','','销售费用┆营运费用┆低值易耗品'),
  ('66013004','运杂费','三级科目','660130','营运费用','销售费用','营运费用','运杂费','借方余额','销售费用','部门项目','','销售费用┆营运费用┆运杂费'),
  ('66013005','保险费','三级科目','660130','营运费用','销售费用','营运费用','保险费','借方余额','销售费用','部门项目','','销售费用┆营运费用┆保险费'),
  ('66013006','租赁费','三级科目','660130','营运费用','销售费用','营运费用','租赁费','借方余额','销售费用','部门项目','','销售费用┆营运费用┆租赁费'),
  ('6601300601','房租','四级科目','66013006','租赁费','销售费用','营运费用','租赁费','借方余额','销售费用','部门项目','','销售费用┆营运费用┆租赁费┆房租'),
  ('6601300602','宿舍租金','四级科目','66013006','租赁费','销售费用','营运费用','租赁费','借方余额','销售费用','部门项目','','销售费用┆营运费用┆租赁费┆宿舍租金'),
  ('6601300603','物业管理费','四级科目','66013006','租赁费','销售费用','营运费用','租赁费','借方余额','销售费用','部门项目','','销售费用┆营运费用┆租赁费┆物业管理费'),
  ('6601300699','其他','四级科目','66013006','租赁费','销售费用','营运费用','租赁费','借方余额','销售费用','部门项目','','销售费用┆营运费用┆租赁费┆其他'),
  ('66013007','环保费','三级科目','660130','营运费用','销售费用','营运费用','环保费','借方余额','销售费用','部门项目','','销售费用┆营运费用┆环保费'),
  ('66013008','业务招待费','三级科目','660130','营运费用','销售费用','营运费用','业务招待费','借方余额','销售费用','部门项目','','销售费用┆营运费用┆业务招待费'),
  ('66013009','广告宣传费','三级科目','660130','营运费用','销售费用','营运费用','广告宣传费','借方余额','销售费用','部门项目','','销售费用┆营运费用┆广告宣传费'),
  ('66013010','综合服务费','三级科目','660130','营运费用','销售费用','营运费用','综合服务费','借方余额','销售费用','部门项目','','销售费用┆营运费用┆综合服务费'),
  ('66013011','盘盈亏','三级科目','660130','营运费用','销售费用','营运费用','盘盈亏','借方余额','销售费用','部门','','销售费用┆营运费用┆盘盈亏'),
  ('66013012','报损','三级科目','660130','营运费用','销售费用','营运费用','报损','借方余额','销售费用','部门项目','','销售费用┆营运费用┆报损'),
  ('66013013','累计折旧','三级科目','660130','营运费用','销售费用','营运费用','累计折旧','借方余额','销售费用','','','销售费用┆营运费用┆累计折旧'),
  ('66013014','累计摊销','三级科目','660130','营运费用','销售费用','营运费用','累计摊销','借方余额','销售费用','','','销售费用┆营运费用┆累计摊销'),
  ('66013015','第三方支付服务费','三级科目','660130','营运费用','销售费用','营运费用','第三方支付服务费','借方余额','销售费用','部门','','销售费用┆营运费用┆第三方支付服务费'),
  ('6601301501','微信服务费','四级科目','66013015','第三方支付服务费','销售费用','营运费用','第三方支付服务费','借方余额','销售费用','部门','','销售费用┆营运费用┆第三方支付服务费┆微信服务费'),
  ('6601301502','支付宝服务费','四级科目','66013015','第三方支付服务费','销售费用','营运费用','第三方支付服务费','借方余额','销售费用','部门','','销售费用┆营运费用┆第三方支付服务费┆支付宝服务费'),
  ('6601301503','美团服务费','四级科目','66013015','第三方支付服务费','销售费用','营运费用','第三方支付服务费','借方余额','销售费用','部门','','销售费用┆营运费用┆第三方支付服务费┆美团服务费'),
  ('6601301504','饿了么服务费','四级科目','66013015','第三方支付服务费','销售费用','营运费用','第三方支付服务费','借方余额','销售费用','部门','','销售费用┆营运费用┆第三方支付服务费┆饿了么服务费'),
  ('6601301505','抖音服务费','四级科目','66013015','第三方支付服务费','销售费用','营运费用','第三方支付服务费','借方余额','销售费用','部门','','销售费用┆营运费用┆第三方支付服务费┆抖音服务费'),
  ('6601301506','京东服务费','四级科目','66013015','第三方支付服务费','销售费用','营运费用','第三方支付服务费','借方余额','销售费用','部门','','销售费用┆营运费用┆第三方支付服务费┆京东服务费'),
  ('6601301599','其他服务费','四级科目','66013015','第三方支付服务费','销售费用','营运费用','第三方支付服务费','借方余额','销售费用','部门','','销售费用┆营运费用┆第三方支付服务费┆其他服务费'),
  ('66013016','客诉赔偿','三级科目','660130','营运费用','销售费用','营运费用','客诉赔偿','借方余额','销售费用','部门','','销售费用┆营运费用┆客诉赔偿'),
  ('66013017','装修费摊销','三级科目','660130','营运费用','销售费用','营运费用','装修费摊销','借方余额','销售费用','部门','','销售费用┆营运费用┆装修费摊销'),
  ('66013099','其他营运费用','三级科目','660130','营运费用','销售费用','营运费用','其他营运费用','借方余额','销售费用','部门','','销售费用┆营运费用┆其他营运费用'),
  ('660132','行政费用','二级科目','6601','销售费用','销售费用','行政费用','','借方余额','销售费用','','','销售费用┆行政费用'),
  ('66013201','差旅费','三级科目','660132','行政费用','销售费用','行政费用','差旅费','借方余额','销售费用','部门|项目','','销售费用┆行政费用┆差旅费'),
  ('66013202','交通费','三级科目','660132','行政费用','销售费用','行政费用','交通费','借方余额','销售费用','部门|项目','','销售费用┆行政费用┆交通费'),
  ('66013203','邮电费','三级科目','660132','行政费用','销售费用','行政费用','邮电费','借方余额','销售费用','部门|项目','','销售费用┆行政费用┆邮电费'),
  ('66013204','审计咨询服务费','三级科目','660132','行政费用','销售费用','行政费用','审计咨询服务费','借方余额','销售费用','部门|项目','','销售费用┆行政费用┆审计咨询服务费'),
  ('66013205','公务车辆费','三级科目','660132','行政费用','销售费用','行政费用','公务车辆费','借方余额','销售费用','部门|项目','','销售费用┆行政费用┆公务车辆费'),
  ('66013206','会务费','三级科目','660132','行政费用','销售费用','行政费用','会务费','借方余额','销售费用','部门|项目','','销售费用┆行政费用┆会务费'),
  ('66013299','其他行政费用','三级科目','660132','行政费用','销售费用','行政费用','其他行政费用','借方余额','销售费用','部门|项目','','销售费用┆行政费用┆其他行政费用'),
  ('660199','其他费用','二级科目','6601','销售费用','销售费用','其他费用','','借方余额','销售费用','部门|项目','','销售费用┆其他费用'),
  ('6602','管理费用','一级科目','','','管理费用','','','借方余额','管理费用','','','管理费用'),
  ('660201','工资','二级科目','6602','管理费用','管理费用','工资','','借方余额','管理费用','部门|项目','','管理费用┆工资'),
  ('660202','社保保险费','二级科目','6602','管理费用','管理费用','社保保险费','','借方余额','管理费用','部门','','管理费用┆社保保险费'),
  ('660203','住房公积金','二级科目','6602','管理费用','管理费用','住房公积金','','借方余额','管理费用','部门','','管理费用┆住房公积金'),
  ('660204','福利费','二级科目','6602','管理费用','管理费用','福利费','','借方余额','管理费用','部门|项目','','管理费用┆福利费'),
  ('660206','劳动保护费','二级科目','6602','管理费用','管理费用','劳动保护费','','借方余额','管理费用','部门|项目','','管理费用┆劳动保护费'),
  ('660207','办公费用','二级科目','6602','管理费用','管理费用','办公费用','','借方余额','管理费用','部门','','管理费用┆办公费用'),
  ('660208','水电费','二级科目','6602','管理费用','管理费用','水电费','','借方余额','管理费用','部门','','管理费用┆水电费'),
  ('660209','差旅费','二级科目','6602','管理费用','管理费用','差旅费','','借方余额','管理费用','部门','','管理费用┆差旅费'),
  ('660211','物料低耗品费','二级科目','6602','管理费用','管理费用','物料低耗品费','','借方余额','管理费用','部门|项目','','管理费用┆物料低耗品费'),
  ('660212','公共关系费','二级科目','6602','管理费用','管理费用','公共关系费','','借方余额','管理费用','部门|项目','','管理费用┆公共关系费'),
  ('660213','折旧费','二级科目','6602','管理费用','管理费用','折旧费','','借方余额','管理费用','部门','','管理费用┆折旧费'),
  ('660214','审计咨询费','二级科目','6602','管理费用','管理费用','审计咨询费','','借方余额','管理费用','部门','','管理费用┆审计咨询费'),
  ('660215','印花税','二级科目','6602','管理费用','管理费用','印花税','','借方余额','管理费用','部门','','管理费用┆印花税'),
  ('660217','文化建设费','二级科目','6602','管理费用','管理费用','文化建设费','','借方余额','管理费用','部门','','管理费用┆文化建设费'),
  ('660218','财产保险费','二级科目','6602','管理费用','管理费用','财产保险费','','借方余额','管理费用','部门','','管理费用┆财产保险费'),
  ('660219','环保费','二级科目','6602','管理费用','管理费用','环保费','','借方余额','管理费用','部门','','管理费用┆环保费'),
  ('660220','装修费','二级科目','6602','管理费用','管理费用','装修费','','借方余额','管理费用','部门','','管理费用┆装修费'),
  ('660221','车船使用税','二级科目','6602','管理费用','管理费用','车船使用税','','借方余额','管理费用','部门','','管理费用┆车船使用税'),
  ('660222','土地使用税','二级科目','6602','管理费用','管理费用','土地使用税','','借方余额','管理费用','','','管理费用┆土地使用税'),
  ('660223','土地摊销','二级科目','6602','管理费用','管理费用','土地摊销','','借方余额','管理费用','','','管理费用┆土地摊销'),
  ('660225','房产税','二级科目','6602','管理费用','管理费用','房产税','','借方余额','管理费用','部门','','管理费用┆房产税'),
  ('660226','车辆使用费','二级科目','6602','管理费用','管理费用','车辆使用费','','借方余额','管理费用','部门','','管理费用┆车辆使用费'),
  ('660227','技术服务费','二级科目','6602','管理费用','管理费用','技术服务费','','借方余额','管理费用','部门','','管理费用┆技术服务费'),
  ('660229','人事费用','二级科目','6602','管理费用','管理费用','人事费用','','借方余额','管理费用','','','管理费用┆人事费用'),
  ('66022901','薪资','三级科目','660229','人事费用','管理费用','人事费用','薪资','借方余额','管理费用','部门|项目','','管理费用┆人事费用┆薪资'),
  ('66022902','社保','三级科目','660229','人事费用','管理费用','人事费用','社保','借方余额','管理费用','部门|项目','','管理费用┆人事费用┆社保'),
  ('66022903','住房公积金','三级科目','660229','人事费用','管理费用','人事费用','住房公积金','借方余额','管理费用','部门|项目','','管理费用┆人事费用┆住房公积金'),
  ('66022904','商业保险','三级科目','660229','人事费用','管理费用','人事费用','商业保险','借方余额','管理费用','部门|项目','','管理费用┆人事费用┆商业保险'),
  ('66022905','劳动保护费','三级科目','660229','人事费用','管理费用','人事费用','劳动保护费','借方余额','管理费用','部门|项目','','管理费用┆人事费用┆劳动保护费'),
  ('66022906','职工培训费','三级科目','660229','人事费用','管理费用','人事费用','职工培训费','借方余额','管理费用','部门|项目','','管理费用┆人事费用┆职工培训费'),
  ('66022907','劳务费','三级科目','660229','人事费用','管理费用','人事费用','劳务费','借方余额','管理费用','部门|项目','','管理费用┆人事费用┆劳务费'),
  ('66022908','招聘费','三级科目','660229','人事费用','管理费用','人事费用','招聘费','借方余额','管理费用','部门|项目','','管理费用┆人事费用┆招聘费'),
  ('66022909','残保金','三级科目','660229','人事费用','管理费用','人事费用','残保金','借方余额','管理费用','','','管理费用┆人事费用┆残保金'),
  ('66022910','职工福利费','三级科目','660229','人事费用','管理费用','人事费用','职工福利费','借方余额','管理费用','','','管理费用┆人事费用┆职工福利费'),
  ('66022999','其他人事费用','三级科目','660229','人事费用','管理费用','人事费用','其他人事费用','借方余额','管理费用','部门|项目','','管理费用┆人事费用┆其他人事费用'),
  ('660230','营运费用','二级科目','6602','管理费用','管理费用','营运费用','','借方余额','管理费用','','','管理费用┆营运费用'),
  ('66023001','水电费','三级科目','660230','营运费用','管理费用','营运费用','水电费','借方余额','管理费用','部门|项目','','管理费用┆营运费用┆水电费'),
  ('66023002','修理费','三级科目','660230','营运费用','管理费用','营运费用','修理费','借方余额','管理费用','部门|项目','','管理费用┆营运费用┆修理费'),
  ('66023003','低值易耗品','三级科目','660230','营运费用','管理费用','营运费用','低值易耗品','借方余额','管理费用','部门|项目','','管理费用┆营运费用┆低值易耗品'),
  ('66023004','运杂费','三级科目','660230','营运费用','管理费用','营运费用','运杂费','借方余额','管理费用','部门|项目','','管理费用┆营运费用┆运杂费'),
  ('66023005','保险费','三级科目','660230','营运费用','管理费用','营运费用','保险费','借方余额','管理费用','部门|项目','','管理费用┆营运费用┆保险费'),
  ('66023006','租赁费','三级科目','660230','营运费用','管理费用','营运费用','租赁费','借方余额','管理费用','部门|项目','','管理费用┆营运费用┆租赁费'),
  ('6602300601','房租','四级科目','66023006','租赁费','管理费用','营运费用','租赁费','借方余额','管理费用','部门|项目','','管理费用┆营运费用┆租赁费┆房租'),
  ('6602300602','宿舍租金','四级科目','66023006','租赁费','管理费用','营运费用','租赁费','借方余额','管理费用','部门|项目','','管理费用┆营运费用┆租赁费┆宿舍租金'),
  ('6602300603','物业管理费','四级科目','66023006','租赁费','管理费用','营运费用','租赁费','借方余额','管理费用','部门|项目','','管理费用┆营运费用┆租赁费┆物业管理费'),
  ('6602300699','其他','四级科目','66023006','租赁费','管理费用','营运费用','租赁费','借方余额','管理费用','部门|项目','','管理费用┆营运费用┆租赁费┆其他'),
  ('66023007','环保费','三级科目','660230','营运费用','管理费用','营运费用','环保费','借方余额','管理费用','部门|项目','','管理费用┆营运费用┆环保费'),
  ('66023008','业务招待费','三级科目','660230','营运费用','管理费用','营运费用','业务招待费','借方余额','管理费用','部门|项目','','管理费用┆营运费用┆业务招待费'),
  ('66023009','广告宣传费','三级科目','660230','营运费用','管理费用','营运费用','广告宣传费','借方余额','管理费用','部门|项目','','管理费用┆营运费用┆广告宣传费'),
  ('66023010','综合服务费','三级科目','660230','营运费用','管理费用','营运费用','综合服务费','借方余额','管理费用','部门|项目','','管理费用┆营运费用┆综合服务费'),
  ('66023011','盘盈亏','三级科目','660230','营运费用','管理费用','营运费用','盘盈亏','借方余额','管理费用','部门|项目','','管理费用┆营运费用┆盘盈亏'),
  ('66023012','报损','三级科目','660230','营运费用','管理费用','营运费用','报损','借方余额','管理费用','部门|项目','','管理费用┆营运费用┆报损'),
  ('66023013','累计折旧','三级科目','660230','营运费用','管理费用','营运费用','累计折旧','借方余额','管理费用','','','管理费用┆营运费用┆累计折旧'),
  ('66023014','累计摊销','三级科目','660230','营运费用','管理费用','营运费用','累计摊销','借方余额','管理费用','','','管理费用┆营运费用┆累计摊销'),
  ('66023015','第三方支付服务费','三级科目','660230','营运费用','管理费用','营运费用','第三方支付服务费','借方余额','管理费用','部门','','管理费用┆营运费用┆第三方支付服务费'),
  ('6602301501','微信服务费','四级科目','66023015','第三方支付服务费','管理费用','营运费用','第三方支付服务费','借方余额','管理费用','部门','','管理费用┆营运费用┆第三方支付服务费┆微信服务费'),
  ('6602301502','支付宝服务费','四级科目','66023015','第三方支付服务费','管理费用','营运费用','第三方支付服务费','借方余额','管理费用','部门','','管理费用┆营运费用┆第三方支付服务费┆支付宝服务费'),
  ('6602301503','美团服务费','四级科目','66023015','第三方支付服务费','管理费用','营运费用','第三方支付服务费','借方余额','管理费用','部门','','管理费用┆营运费用┆第三方支付服务费┆美团服务费'),
  ('6602301504','饿了么服务费','四级科目','66023015','第三方支付服务费','管理费用','营运费用','第三方支付服务费','借方余额','管理费用','部门','','管理费用┆营运费用┆第三方支付服务费┆饿了么服务费'),
  ('6602301505','抖音服务费','四级科目','66023015','第三方支付服务费','管理费用','营运费用','第三方支付服务费','借方余额','管理费用','部门','','管理费用┆营运费用┆第三方支付服务费┆抖音服务费'),
  ('6602301506','京东服务费','四级科目','66023015','第三方支付服务费','管理费用','营运费用','第三方支付服务费','借方余额','管理费用','部门','','管理费用┆营运费用┆第三方支付服务费┆京东服务费'),
  ('6602301599','其他服务费','四级科目','66023015','第三方支付服务费','管理费用','营运费用','第三方支付服务费','借方余额','管理费用','部门','','管理费用┆营运费用┆第三方支付服务费┆其他服务费'),
  ('66023016','客诉赔偿','三级科目','660230','营运费用','管理费用','营运费用','客诉赔偿','借方余额','管理费用','部门','','管理费用┆营运费用┆客诉赔偿'),
  ('66023017','装修费摊销','三级科目','660230','营运费用','管理费用','营运费用','装修费摊销','借方余额','管理费用','部门','','管理费用┆营运费用┆装修费摊销'),
  ('66023099','其他营运费用','三级科目','660230','营运费用','管理费用','营运费用','其他营运费用','借方余额','管理费用','部门','','管理费用┆营运费用┆其他营运费用'),
  ('660231','研发费用','二级科目','6602','管理费用','管理费用','研发费用','','借方余额','管理费用','部门','','管理费用┆研发费用'),
  ('66023101','研发人员工资','三级科目','660231','研发费用','管理费用','研发费用','研发人员工资','借方余额','管理费用','部门','','管理费用┆研发费用┆研发人员工资'),
  ('66023102','研发人员社保','三级科目','660231','研发费用','管理费用','研发费用','研发人员社保','借方余额','管理费用','部门','','管理费用┆研发费用┆研发人员社保'),
  ('66023103','研发人员公积金','三级科目','660231','研发费用','管理费用','研发费用','研发人员公积金','借方余额','管理费用','部门','','管理费用┆研发费用┆研发人员公积金'),
  ('66023104','研发材料','三级科目','660231','研发费用','管理费用','研发费用','研发材料','借方余额','管理费用','部门','','管理费用┆研发费用┆研发材料'),
  ('66023105','研发水电费','三级科目','660231','研发费用','管理费用','研发费用','研发水电费','借方余额','管理费用','部门','','管理费用┆研发费用┆研发水电费'),
  ('66023106','产品检验费','三级科目','660231','研发费用','管理费用','研发费用','产品检验费','借方余额','管理费用','部门','','管理费用┆研发费用┆产品检验费'),
  ('66023107','设备调试检验维修费','三级科目','660231','研发费用','管理费用','研发费用','设备调试检验维修费','借方余额','管理费用','部门','','管理费用┆研发费用┆设备调试检验维修费'),
  ('66023108','研发仪器折旧费','三级科目','660231','研发费用','管理费用','研发费用','研发仪器折旧费','借方余额','管理费用','部门','','管理费用┆研发费用┆研发仪器折旧费'),
  ('66023109','研发设备折旧费','三级科目','660231','研发费用','管理费用','研发费用','研发设备折旧费','借方余额','管理费用','部门','','管理费用┆研发费用┆研发设备折旧费'),
  ('66023110','工艺规程制定费','三级科目','660231','研发费用','管理费用','研发费用','工艺规程制定费','借方余额','管理费用','部门','','管理费用┆研发费用┆工艺规程制定费'),
  ('66023111','新产品设计费','三级科目','660231','研发费用','管理费用','研发费用','新产品设计费','借方余额','管理费用','部门','','管理费用┆研发费用┆新产品设计费'),
  ('66023112','研开分析评审鉴定费','三级科目','660231','研发费用','管理费用','研发费用','研开分析评审鉴定费','借方余额','管理费用','部门','','管理费用┆研发费用┆研开分析评审鉴定费'),
  ('66023113','专利申请注册代理费','三级科目','660231','研发费用','管理费用','研发费用','专利申请注册代理费','借方余额','管理费用','部门','','管理费用┆研发费用┆专利申请注册代理费'),
  ('66023114','研发场地摊销','三级科目','660231','研发费用','管理费用','研发费用','研发场地摊销','借方余额','管理费用','部门','','管理费用┆研发费用┆研发场地摊销'),
  ('66023115','差旅、会议费','三级科目','660231','研发费用','管理费用','研发费用','差旅、会议费','借方余额','管理费用','部门','','管理费用┆研发费用┆差旅、会议费'),
  ('66023199','其他','三级科目','660231','研发费用','管理费用','研发费用','其他','借方余额','管理费用','部门','','管理费用┆研发费用┆其他'),
  ('660232','行政费用','二级科目','6602','管理费用','管理费用','行政费用','','借方余额','管理费用','','','管理费用┆行政费用'),
  ('66023201','差旅费','三级科目','660232','行政费用','管理费用','行政费用','差旅费','借方余额','管理费用','部门','','管理费用┆行政费用┆差旅费'),
  ('66023202','交通费','三级科目','660232','行政费用','管理费用','行政费用','交通费','借方余额','管理费用','部门','','管理费用┆行政费用┆交通费'),
  ('66023203','邮电费','三级科目','660232','行政费用','管理费用','行政费用','邮电费','借方余额','管理费用','部门','','管理费用┆行政费用┆邮电费'),
  ('66023204','审计咨询服务费','三级科目','660232','行政费用','管理费用','行政费用','审计咨询服务费','借方余额','管理费用','部门','','管理费用┆行政费用┆审计咨询服务费'),
  ('66023205','公务车辆费','三级科目','660232','行政费用','管理费用','行政费用','公务车辆费','借方余额','管理费用','部门','','管理费用┆行政费用┆公务车辆费'),
  ('66023206','会务费','三级科目','660232','行政费用','管理费用','行政费用','会务费','借方余额','管理费用','部门','','管理费用┆行政费用┆会务费'),
  ('66023299','其他行政费用','三级科目','660232','行政费用','管理费用','行政费用','其他行政费用','借方余额','管理费用','部门','','管理费用┆行政费用┆其他行政费用'),
  ('660288','其他费用','二级科目','6602','管理费用','管理费用','其他费用','','借方余额','管理费用','部门','','管理费用┆其他费用'),
  ('660299','研发支出','二级科目','6602','管理费用','管理费用','研发支出','','借方余额','管理费用','部门','','管理费用┆研发支出'),
  ('66029901','研发人员工资','三级科目','660299','研发支出','管理费用','研发支出','研发人员工资','借方余额','管理费用','部门','','管理费用┆研发支出┆研发人员工资'),
  ('66029902','研发人员社保','三级科目','660299','研发支出','管理费用','研发支出','研发人员社保','借方余额','管理费用','部门','','管理费用┆研发支出┆研发人员社保'),
  ('66029903','研发人员公积金','三级科目','660299','研发支出','管理费用','研发支出','研发人员公积金','借方余额','管理费用','部门','','管理费用┆研发支出┆研发人员公积金'),
  ('66029904','研发材料','三级科目','660299','研发支出','管理费用','研发支出','研发材料','借方余额','管理费用','部门','','管理费用┆研发支出┆研发材料'),
  ('66029905','研发水电费','三级科目','660299','研发支出','管理费用','研发支出','研发水电费','借方余额','管理费用','部门','','管理费用┆研发支出┆研发水电费'),
  ('66029906','研发耗材','三级科目','660299','研发支出','管理费用','研发支出','研发耗材','借方余额','管理费用','部门','','管理费用┆研发支出┆研发耗材'),
  ('66029907','产品检验费','三级科目','660299','研发支出','管理费用','研发支出','产品检验费','借方余额','管理费用','部门','','管理费用┆研发支出┆产品检验费'),
  ('66029908','设备调试检验维修费','三级科目','660299','研发支出','管理费用','研发支出','设备调试检验维修费','借方余额','管理费用','部门','','管理费用┆研发支出┆设备调试检验维修费'),
  ('66029909','研发仪器折旧费','三级科目','660299','研发支出','管理费用','研发支出','研发仪器折旧费','借方余额','管理费用','部门','','管理费用┆研发支出┆研发仪器折旧费'),
  ('66029910','研发设备折旧费','三级科目','660299','研发支出','管理费用','研发支出','研发设备折旧费','借方余额','管理费用','部门','','管理费用┆研发支出┆研发设备折旧费'),
  ('66029911','工艺规程制定费','三级科目','660299','研发支出','管理费用','研发支出','工艺规程制定费','借方余额','管理费用','部门','','管理费用┆研发支出┆工艺规程制定费'),
  ('66029912','新产品设计费','三级科目','660299','研发支出','管理费用','研发支出','新产品设计费','借方余额','管理费用','部门','','管理费用┆研发支出┆新产品设计费'),
  ('66029913','研发分析评审鉴定费','三级科目','660299','研发支出','管理费用','研发支出','研发分析评审鉴定费','借方余额','管理费用','部门','','管理费用┆研发支出┆研发分析评审鉴定费'),
  ('66029914','专利申请注册代理费','三级科目','660299','研发支出','管理费用','研发支出','专利申请注册代理费','借方余额','管理费用','部门','','管理费用┆研发支出┆专利申请注册代理费'),
  ('66029915','研发场地摊销','三级科目','660299','研发支出','管理费用','研发支出','研发场地摊销','借方余额','管理费用','部门','','管理费用┆研发支出┆研发场地摊销'),
  ('66029916','差旅、会议费','三级科目','660299','研发支出','管理费用','研发支出','差旅、会议费','借方余额','管理费用','部门','','管理费用┆研发支出┆差旅、会议费'),
  ('6603','财务费用','一级科目','','','财务费用','','','借方余额','财务费用','部门','','财务费用'),
  ('660301','利息收入','二级科目','6603','财务费用','财务费用','利息收入','','借方余额','财务费用','部门','','财务费用┆利息收入'),
  ('660302','利息支出','二级科目','6603','财务费用','财务费用','利息支出','','借方余额','财务费用','部门','','财务费用┆利息支出'),
  ('660303','金融机构手续费','二级科目','6603','财务费用','财务费用','金融机构手续费','','借方余额','财务费用','部门','','财务费用┆金融机构手续费'),
  ('660304','其他费用','二级科目','6603','财务费用','财务费用','其他费用','','借方余额','财务费用','部门','','财务费用┆其他费用'),
  ('6701','资产减值损失','一级科目','','','资产减值损失','','','借方余额','支出','','','资产减值损失'),
  ('6702','信用减值损失','一级科目','','','信用减值损失','','','借方余额','支出','','','信用减值损失'),
  ('6711','营业外支出','一级科目','','','营业外支出','','','借方余额','利得损失','','','营业外支出'),
  ('671101','罚没款项','二级科目','6711','营业外支出','营业外支出','罚没款项','','借方余额','利得损失','','','营业外支出┆罚没款项'),
  ('671102','材料非正常投失','二级科目','6711','营业外支出','营业外支出','材料非正常投失','','借方余额','利得损失','','','营业外支出┆材料非正常投失'),
  ('671199','其他','二级科目','6711','营业外支出','营业外支出','其他','','借方余额','利得损失','','','营业外支出┆其他'),
  ('6801','所得税','一级科目','','','所得税','','','借方余额','所得税','','','所得税'),
  ('680101','当期所得税费用','二级科目','6801','所得税','所得税','当期所得税费用','','借方余额','所得税','','','所得税┆当期所得税费用'),
  ('680102','递延所得税费用','二级科目','6801','所得税','所得税','递延所得税费用','','贷方余额','所得税','','','所得税┆递延所得税费用'),
  ('6901','以前年度损益调整','一级科目','','','以前年度损益调整','','','借方余额','支出','','','以前年度损益调整'),
  ('8000','中间科目','一级科目','','','中间科目','','','贷方余额','共同','','','中间科目'),
  ('800001','固定资产领用','二级科目','8000','中间科目','中间科目','固定资产领用','','贷方余额','共同','','','中间科目┆固定资产领用'),
  ('800002','未核销付款','二级科目','8000','中间科目','中间科目','未核销付款','','贷方余额','共同','','','中间科目┆未核销付款'),
  ('800003','未核销收款','二级科目','8000','中间科目','中间科目','未核销收款','','贷方余额','共同','','','中间科目┆未核销收款'),
  ('800004','待核销付票据','二级科目','8000','中间科目','中间科目','待核销付票据','','贷方余额','共同','','','中间科目┆待核销付票据'),
  ('800005','待核销收票据','二级科目','8000','中间科目','中间科目','待核销收票据','','贷方余额','共同','','','中间科目┆待核销收票据'),
  ('800006','待核销收票据背书','二级科目','8000','中间科目','中间科目','待核销收票据背书','','贷方余额','共同','','','中间科目┆待核销收票据背书'),
  ('800007','报销中间科目','二级科目','8000','中间科目','中间科目','报销中间科目','','贷方余额','共同','','','中间科目┆报销中间科目'),
  ('800008','变更价值中间科目','二级科目','8000','中间科目','中间科目','变更价值中间科目','','贷方余额','共同','','','中间科目┆变更价值中间科目'),
  ('800009','待核销收票据收款','二级科目','8000','中间科目','中间科目','待核销收票据收款','','贷方余额','共同','','','中间科目┆待核销收票据收款'),
  ('800010','待核销票据付款','二级科目','8000','中间科目','中间科目','待核销票据付款','','贷方余额','共同','','','中间科目┆待核销票据付款'),
  ('800011','形态转换中间科目','二级科目','8000','中间科目','中间科目','形态转换中间科目','','贷方余额','共同','','','中间科目┆形态转换中间科目'),
  ('800012','发出商品','二级科目','8000','中间科目','中间科目','发出商品','','借方余额','共同','','','中间科目┆发出商品'),
  ('800013','材料采购','二级科目','8000','中间科目','中间科目','材料采购','','借方余额','共同','','','中间科目┆材料采购'),
  ('800099','期初开账','二级科目','8000','中间科目','中间科目','期初开账','','贷方余额','共同','','','中间科目┆期初开账');

  COMMIT;

-- ===== 账套、部门、员工、角色、项目和供应商基础资料 =====
START TRANSACTION;
-- 基础资料初始化数据：账套与部门、员工、角色与角色成员、项目管理、供应商

-- 账套

-- 根节点（统一机构表，账套 parent 指向本节点）
INSERT INTO feikong_resource_department(org_id,organization_id,org_name,org_code,type_id,org_type_name,parent_id,status,remark,seq,remove_flag,created_by,updated_by) VALUES
('root','1','根节点','ROOT','ROOT','根节点',NULL,'S','',0,'N','seed-config-defaults','seed-config-defaults')
ON DUPLICATE KEY UPDATE org_name=VALUES(org_name),org_code=VALUES(org_code),type_id='ROOT',org_type_name='根节点',parent_id=VALUES(parent_id),status=VALUES(status),remove_flag='N',updated_by=VALUES(updated_by),updated_at=CURRENT_TIMESTAMP(3);

-- 账套（parent 指向根节点）
INSERT INTO feikong_resource_department(org_id,organization_id,org_name,org_code,type_id,org_type_name,parent_id,status,remark,seq,remove_flag,created_by,updated_by) VALUES
('account-001','1','食品主体账套','SET-01','ACCOUNT_SET','账套','root','S','',0,'N','seed-config-defaults','seed-config-defaults'),
('account-002','1','时尚幸福账套','SET-02','ACCOUNT_SET','账套','root','S','',0,'N','seed-config-defaults','seed-config-defaults'),
('account-003','1','玫隆主体账套','SET-03','ACCOUNT_SET','账套','root','S','',0,'N','seed-config-defaults','seed-config-defaults'),
('account-004','1','个体店账套','SET-04','ACCOUNT_SET','账套','root','S','',0,'N','seed-config-defaults','seed-config-defaults')
ON DUPLICATE KEY UPDATE org_name=VALUES(org_name),org_code=VALUES(org_code),type_id='ACCOUNT_SET',org_type_name='账套',parent_id=VALUES(parent_id),status=VALUES(status),remove_flag='N',updated_by=VALUES(updated_by),updated_at=CURRENT_TIMESTAMP(3);

-- 部门组织架构：先清空部门节点，再按统一机构表直接重建（一级部门 parent 缺省挂到所属账套）
INSERT INTO feikong_resource_department
  (org_id, organization_id, org_name, org_code, enterprise_id, type_id, org_type_name,
   parent_id, manager, manager_name, status, remark, seq, category, remove_flag, created_by, updated_by) VALUES
('dept-SET-01-01','1','行政管理部','01','','DEPARTMENT','部门','account-001','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-0103','1','财务部','0103','','DEPARTMENT','部门','dept-SET-01-01','','','S','',0,'管理部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-0104','1','行政部','0104','','DEPARTMENT','部门','dept-SET-01-01','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-010406','1','行政综合部','010406','','DEPARTMENT','部门','dept-SET-01-0104','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-03','1','营销中心','03','','DEPARTMENT','部门','account-001','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-0301','1','门店运营','0301','','DEPARTMENT','部门','dept-SET-01-03','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030101','1','门店运营本部','030101','','DEPARTMENT','部门','dept-SET-01-0301','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102','1','直营店','030102','','DEPARTMENT','部门','dept-SET-01-0301','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102001','1','生活馆店(001店)','030102001','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102002','1','匠心汇店(003店)','030102002','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102003','1','丹水池店(004店)','030102003','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102005','1','五环大道店(006店)','030102005','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102006','1','东西湖万达店(007店)','030102006','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102008','1','黄兴路店(009店)','030102008','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102009','1','锦绣龙城店(010店)','030102009','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102010','1','利济北路店(011店)','030102010','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102011','1','地铁岳家嘴站店(012店)','030102011','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102012','1','新荣店(013店)','030102012','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102013','1','钟家村店(015店)','030102013','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102014','1','建荣嘉园店(016店)','030102014','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102016','1','黄陂板桥大道店(018店)','030102016','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102017','1','后湖汉口花园店(019店)','030102017','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102020','1','吉庆街店(025店)','030102020','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102021','1','古田二路店(026店)','030102021','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102022','1','铁桥村店(027店)','030102022','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102023','1','古田三路店(029店)','030102023','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102024','1','万达店(031店)','030102024','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102025','1','唐家墩店(033店)','030102025','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102026','1','百步亭幸福店(034店)','030102026','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102027','1','首义路店(035店)','030102027','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102028','1','石桥店(037店)','030102028','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102030','1','天勤花园店(042店)','030102030','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102031','1','腰路堤店(044店)','030102031','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102032','1','北华街店(046店)','030102032','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102033','1','复兴村店(049店)','030102033','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102034','1','江汉四路店(050店)','030102034','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102035','1','地铁青鱼嘴店(051店)','030102035','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102036','1','体育馆店(052店)','030102036','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102037','1','郭茨口店(053店)','030102037','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102038','1','金色港湾店(055店)','030102038','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102040','1','玫瑰苑店(059店)','030102040','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102043','1','崇仁路店(067店)','030102043','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102044','1','前川欣城店(068店)','030102044','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102045','1','光谷青年汇(069店)','030102045','','DEPARTMENT','部门','dept-SET-01-030102','','','S','已闭店',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102046','1','东方雅园店(070店)','030102046','','DEPARTMENT','部门','dept-SET-01-030102','','','S','已闭店',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102047','1','融侨锦城店(073店)','030102047','','DEPARTMENT','部门','dept-SET-01-030102','','','S','已闭店',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102048','1','东部购物店(074店)','030102048','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102050','1','梨园广场店(077店)','030102050','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102051','1','学院路店(079店)','030102051','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102052','1','后湖五路店(082店)','030102052','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102053','1','阳逻万达店(086店)','030102053','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102054','1','沌口圣龙广场店(087店)','030102054','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102055','1','广埠屯地铁店(088店)','030102055','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102056','1','金融港店(089店)','030102056','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102058','1','烽火季佳荟店(095店)','030102058','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102059','1','中南路地铁站店(097店)','030102059','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102060','1','中北路店(098店)','030102060','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102061','1','南湖大华店(103店)','030102061','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102062','1','友谊路店(105店)','030102062','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102063','1','广八路店(108店)','030102063','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102064','1','静安上城店(112店)','030102064','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102065','1','常青中路店(114店)','030102065','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102066','1','蔡甸广场店(120店)','030102066','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102068','1','额头湾店(129店)','030102068','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102069','1','蔡甸文正街店(134店)','030102069','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102070','1','海达广场店(139店)','030102070','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102072','1','吴家山荷花苑店(143店)','030102072','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102073','1','蔡甸五小店(149店)','030102073','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102075','1','地铁长港路站店(158店)','030102075','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102076','1','大南街中百店(159店)','030102076','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102078','1','虎泉地铁店(167店)','030102078','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102079','1','华科二店(168店)','030102079','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102081','1','汉口北店(174店)','030102081','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102082','1','惠济路店(175店)','030102082','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102083','1','南湖广宏汇店(176店)','030102083','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102084','1','万基店(177店)','030102084','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102087','1','工业三路店(183店)','030102087','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102088','1','建新路店(185店)','030102088','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102089','1','青扬六合店(187店)','030102089','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102090','1','联投广场店(190店)','030102090','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102091','1','地铁宗关站店(191店)','030102091','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102092','1','地铁王家湾站店(192店)','030102092','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102093','1','中华路店(193店)','030102093','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102094','1','菱角湖地铁站店(194店)','030102094','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102096','1','盘龙城店(197店)','030102096','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102097','1','地铁龙阳村站店(199店)','030102097','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102098','1','中山公园地铁店（184店）','030102098','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102100','1','湖北中医药学院地铁站店（043店）','030102100','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102102','1','地铁长青城壹车站店（047店）','030102102','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102103','1','盘龙城天汇.集市店（057店）','030102103','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102104','1','庙山中商汗麦广场店（075店）','030102104','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102107','1','青山印象城店（102店）','030102107','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102108','1','武汉客厅（110店）','030102108','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102110','1','洪山万科广场店（130店）','030102110','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102111','1','花山郡中百仓储店（128店）','030102111','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102112','1','花山棠园中百店 （041店）','030102112','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102115','1','东西湖黄狮黄湾店（136店）','030102115','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102117','1','马池庭瑞店（151店）','030102117','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102118','1','幸福街金凰产业园店（162店）','030102118','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102120','1','中山大道二中店(144店)','030102120','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102121','1','红霞村地铁站店（179店）','030102121','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102122','1','吴家山店(020店)','030102122','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102123','1','杨园车站店(021店)','030102123','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102124','1','南湖店(022店)','030102124','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102125','1','珞狮南路店(030店)','030102125','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102126','1','沌口金凯店(036店)','030102126','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102127','1','马祖路店(039店)','030102127','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102128','1','常青花园店(045店)','030102128','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102129','1','北湖店(048店)','030102129','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102130','1','胭脂路店(058店)','030102130','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102131','1','宝丰路店(061店)','030102131','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102132','1','杨园店(062店)','030102132','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102133','1','左岭店(063店)','030102133','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102134','1','红钢三街店(064店)','030102134','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102135','1','都市兰亭A+店(065店)','030102135','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102136','1','利济南路店(071店)','030102136','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102137','1','宗关南国店(072店)','030102137','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102138','1','杨汊湖店(081店)','030102138','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102140','1','建港路店(092店)','030102140','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102141','1','鲁磨路店(096店)','030102141','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102142','1','徐东店(100店)','030102142','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102144','1','光谷步行街店(109店)','030102144','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102145','1','黄陂广场店(113店)','030102145','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102146','1','江夏大道店(115店)','030102146','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102147','1','建设三路店(116店)','030102147','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102148','1','光谷世纪中百店(153店)','030102148','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030102149','1','东吴大道四明路店(161店)','030102149','','DEPARTMENT','部门','dept-SET-01-030102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030104','1','中心店','030104','','DEPARTMENT','部门','dept-SET-01-0301','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030104002','1','鲁磨路中心2店','030104002','','DEPARTMENT','部门','dept-SET-01-030104','','','S','',0,'制造部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030104003','1','徐东中心3店','030104003','','DEPARTMENT','部门','dept-SET-01-030104','','','S','',0,'制造部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030104004','1','建港中心4店','030104004','','DEPARTMENT','部门','dept-SET-01-030104','','','S','',0,'制造部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030104005','1','丹水池中心10店','030104005','','DEPARTMENT','部门','dept-SET-01-030104','','','S','',0,'制造部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030104006','1','盘龙城中心5店(Z05)','030104006','','DEPARTMENT','部门','dept-SET-01-030104','','','S','',0,'制造部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030104007','1','广宏汇中心6店','030104007','','DEPARTMENT','部门','dept-SET-01-030104','','','S','',0,'制造部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030104008','1','额头额中心8店','030104008','','DEPARTMENT','部门','dept-SET-01-030104','','','S','',0,'制造部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030105','1','本地生活线上平台','030105','','DEPARTMENT','部门','dept-SET-01-0301','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030107','1','门店团购','030107','','DEPARTMENT','部门','dept-SET-01-0301','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030108','1','私域电商','030108','','DEPARTMENT','部门','dept-SET-01-0301','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-0302','1','大客户','0302','','DEPARTMENT','部门','dept-SET-01-03','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030201','1','团购部','030201','','DEPARTMENT','部门','dept-SET-01-0302','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-0304','1','Z时代服务部','0304','','DEPARTMENT','部门','dept-SET-01-03','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030401','1','品牌','030401','','DEPARTMENT','部门','dept-SET-01-0304','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030402','1','直播平台线上销售','030402','','DEPARTMENT','部门','dept-SET-01-0304','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030403','1','皇冠抖音店','030403','','DEPARTMENT','部门','dept-SET-01-0304','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-0305','1','营销服务部','0305','','DEPARTMENT','部门','dept-SET-01-03','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030501','1','产品管理部','030501','','DEPARTMENT','部门','dept-SET-01-0305','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030503','1','门店拓展部','030503','','DEPARTMENT','部门','dept-SET-01-0305','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030504','1','门店工程部','030504','','DEPARTMENT','部门','dept-SET-01-0305','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-030505','1','门店设计','030505','','DEPARTMENT','部门','dept-SET-01-0305','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-04','1','采购仓储（食品）','04','','DEPARTMENT','部门','account-001','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-0401','1','采购部（食品）','0401','','DEPARTMENT','部门','dept-SET-01-04','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-05','1','物流仓储部（食品）','05','','DEPARTMENT','部门','account-001','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-01-0501','1','物流部','0501','','DEPARTMENT','部门','dept-SET-01-05','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-02-01','1','行政管理部','01','','DEPARTMENT','部门','account-002','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-02-0101','1','总经办','0101','','DEPARTMENT','部门','dept-SET-02-01','','','S','',0,'管理费用','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-02-010104','1','培训部','010104','','DEPARTMENT','部门','dept-SET-02-0101','','','S','',0,'销售费用','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-02-0102','1','人力资源部','0102','','DEPARTMENT','部门','dept-SET-02-01','','','S','',0,'管理费用','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-02-0103','1','财务部','0103','','DEPARTMENT','部门','dept-SET-02-01','','','S','',0,'管理费用','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-01','1','行政管理部','01','','DEPARTMENT','部门','account-003','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-0101','1','总经办','0101','','DEPARTMENT','部门','dept-SET-03-01','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-010101','1','品控部','010101','','DEPARTMENT','部门','dept-SET-03-0101','','','S','',0,'管理部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-010102','1','生产安全小组','010102','','DEPARTMENT','部门','dept-SET-03-0101','','','S','',0,'管理部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-010103','1','综合办公室','010103','','DEPARTMENT','部门','dept-SET-03-0101','','','S','',0,'管理部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-0102','1','人力资源部','0102','','DEPARTMENT','部门','dept-SET-03-01','','','S','',0,'管理部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-0103','1','财务部','0103','','DEPARTMENT','部门','dept-SET-03-01','','','S','',0,'管理部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-0104','1','行政部','0104','','DEPARTMENT','部门','dept-SET-03-01','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-010401','1','环卫','010401','','DEPARTMENT','部门','dept-SET-03-0104','','','S','',0,'管理部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-010403','1','保安','010403','','DEPARTMENT','部门','dept-SET-03-0104','','','S','',0,'管理部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-010404','1','宿舍','010404','','DEPARTMENT','部门','dept-SET-03-0104','','','S','',0,'管理部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-010405','1','行政办公室','010405','','DEPARTMENT','部门','dept-SET-03-0104','','','S','',0,'管理部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-010406','1','行政综合部','010406','','DEPARTMENT','部门','dept-SET-03-0104','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-0105','1','信息部','0105','','DEPARTMENT','部门','dept-SET-03-01','','','S','',0,'管理部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-02','1','生产中心','02','','DEPARTMENT','部门','account-003','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-0201','1','生产管理部','0201','','DEPARTMENT','部门','dept-SET-03-02','','','S','',0,'制造部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-0202','1','生产线','0202','','DEPARTMENT','部门','dept-SET-03-02','','','S','',0,'制造部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-0203','1','工厂工程','0203','','DEPARTMENT','部门','dept-SET-03-02','','','S','',0,'制造部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-03','1','营销中心','03','','DEPARTMENT','部门','account-003','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-0302','1','大客户','0302','','DEPARTMENT','部门','dept-SET-03-03','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-030201','1','团购部','030201','','DEPARTMENT','部门','dept-SET-03-0302','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-030202','1','DIY','030202','','DEPARTMENT','部门','dept-SET-03-0302','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-0303','1','皇冠研选','0303','','DEPARTMENT','部门','dept-SET-03-03','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-030502','1','产品研发','030502','','DEPARTMENT','部门','dept-SET-03-03','','','S','',0,'管理部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-04','1','采购仓储','04','','DEPARTMENT','部门','account-003','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-0401','1','采购部','0401','','DEPARTMENT','部门','dept-SET-03-04','','','S','',0,'制造部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-0402','1','材料仓','0402','','DEPARTMENT','部门','dept-SET-03-04','','','S','',0,'制造部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-0403','1','五金、耗材仓','0403','','DEPARTMENT','部门','dept-SET-03-04','','','S','',0,'制造部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-05','1','物流仓储部','05','','DEPARTMENT','部门','account-003','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-0501','1','物流部','0501','','DEPARTMENT','部门','dept-SET-03-05','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-0502','1','成品仓','0502','','DEPARTMENT','部门','dept-SET-03-05','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-03-06','1','星野原麦事业部','06','','DEPARTMENT','部门','account-003','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-01','1','加盟门店','01','','DEPARTMENT','部门','account-004','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-0101','1','管理部门','0101','','DEPARTMENT','部门','dept-SET-04-01','','','S','',0,'管理部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010101','1','总经办','010101','','DEPARTMENT','部门','dept-SET-04-0101','','','S','',0,'管理部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010102','1','信息部','010102','','DEPARTMENT','部门','dept-SET-04-0101','','','S','',0,'管理部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010103','1','营运部','010103','','DEPARTMENT','部门','dept-SET-04-0101','','','S','',0,'管理部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010104','1','研选部','010104','','DEPARTMENT','部门','dept-SET-04-0101','','','S','',0,'管理部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010105','1','行政综合部','010105','','DEPARTMENT','部门','dept-SET-04-0101','','','S','',0,'管理部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010106','1','研发部','010106','','DEPARTMENT','部门','dept-SET-04-0101','','','S','',0,'管理部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-0102','1','硚口区门店','0102','','DEPARTMENT','部门','dept-SET-04-01','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010201','1','紫润明园店(118店)','010201','','DEPARTMENT','部门','dept-SET-04-0102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010202','1','香港映象店(123店)','010202','','DEPARTMENT','部门','dept-SET-04-0102','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-0103','1','江岸区门店','0103','','DEPARTMENT','部门','dept-SET-04-01','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010302','1','百步亭金桥汇店（126店）','010302','','DEPARTMENT','部门','dept-SET-04-0103','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-0104','1','江汉区门店','0104','','DEPARTMENT','部门','dept-SET-04-01','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010401','1','万松园路口店(002店)','010401','','DEPARTMENT','部门','dept-SET-04-0104','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010402','1','江汉北路店(111店)','010402','','DEPARTMENT','部门','dept-SET-04-0104','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-0105','1','汉阳区门店','0105','','DEPARTMENT','部门','dept-SET-04-01','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010501','1','汉阳三青路店（040店）','010501','','DEPARTMENT','部门','dept-SET-04-0105','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-0106','1','武昌区门店','0106','','DEPARTMENT','部门','dept-SET-04-01','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010601','1','华农店(078店)','010601','','DEPARTMENT','部门','dept-SET-04-0106','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010602','1','豹澥店(085店)','010602','','DEPARTMENT','部门','dept-SET-04-0106','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010603','1','武大工学部店(121店)','010603','','DEPARTMENT','部门','dept-SET-04-0106','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010604','1','光谷软件园店(157店)','010604','','DEPARTMENT','部门','dept-SET-04-0106','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010605','1','大东门金涛铭阁店（117店）','010605','','DEPARTMENT','部门','dept-SET-04-0106','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010606','1','豹澥海里店（163店）','010606','','DEPARTMENT','部门','dept-SET-04-0106','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010607','1','青山白玉山店（171店）','010607','','DEPARTMENT','部门','dept-SET-04-0106','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010609','1','欢乐大道东湖庭园店（214店）','010609','','DEPARTMENT','部门','dept-SET-04-0106','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-0107','1','武汉市远城区门店','0107','','DEPARTMENT','部门','dept-SET-04-01','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010701','1','奓山新城店(038店)','010701','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010702','1','汉南纱帽店(090店)','010702','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010703','1','奓山星光银河湾店(094店)','010703','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010704','1','F阳光城店(099店)','010704','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010705','1','复江道店(101店)','010705','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010706','1','阳逻新阳大道店(142店)','010706','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010707','1','齐安大道店(147店)','010707','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010708','1','新洲区新洲大道店(148店)','010708','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010709','1','阳逻长丰路店(164店)','010709','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010710','1','阳逻摩尔城店(165店)','010710','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010711','1','汉南大道店(170店)','010711','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010712','1','走马岭市场路店（80店）','010712','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010713','1','盘龙城日月山水店（106店）','010713','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010714','1','江夏新华联青年城（122店）','010714','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010715','1','江夏阳光100店（132店）','010715','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010716','1','蔡甸永安大街店（056店）','010716','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010717','1','江夏韵湖星光店（152店）','010717','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010718','1','新洲幸福时代店（138店）','010718','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010719','1','宋岗尚璟瑞府店（154店）','010719','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010720','1','将军路将军花苑店（127店）','010720','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010721','1','江夏大花岭店（186店）','010721','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010722','1','新洲邾城大街店（014店）','010722','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010723','1','武湖市场路店(091店)','010723','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010724','1','沌口小军山车都春台里店  （200店）','010724','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010725','1','横店街蓝色星城店（017店）','010725','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010726','1','汉南圆梦超市店（005店）','010726','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010727','1','侏儒蟹湖大街店（023店）','010727','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010728','1','新洲旧街店（024店）','010728','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010729','1','车友路尚城百货店（201店）','010729','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010730','1','新洲汪集店（202店）','010730','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010731','1','新洲仓埠店（204店）','010731','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010732','1','盘龙云海城店（203店）','010732','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010733','1','奓山常福新城店（206店）','010733','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010734','1','黄陂滠口店（207店）','010734','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010735','1','沌口幸福产业园薛峰社区店（208店）','010735','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010736','1','径河塔西店(209店)','010736','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010737','1','东西湖沿海赛洛城店(210店 )','010737','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010738','1','泾河金北一路店（211店）','010738','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010739','1','走马岭西城生活广场店（212店）','010739','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010740','1','汉南区纱帽街碧云轩店（216店）','010740','','DEPARTMENT','部门','dept-SET-04-0107','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-0108','1','武汉市外门店','0108','','DEPARTMENT','部门','dept-SET-04-01','','','S','',0,'','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010801','1','孝感学院店(137店)','010801','','DEPARTMENT','部门','dept-SET-04-0108','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010802','1','孝感交通路店(150店)','010802','','DEPARTMENT','部门','dept-SET-04-0108','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010803','1','葛店中百仓储店(160店)','010803','','DEPARTMENT','部门','dept-SET-04-0108','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010804','1','葛店葛洪店(182店)','010804','','DEPARTMENT','部门','dept-SET-04-0108','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010806','1','汉川刘家隔店（083店）','010806','','DEPARTMENT','部门','dept-SET-04-0108','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-010807','1','汉川马口镇店（028店）','010807','','DEPARTMENT','部门','dept-SET-04-0108','','','S','',0,'销售部门','N','seed-config-defaults','seed-config-defaults'),
('dept-SET-04-0110','1','财务部','0110','','DEPARTMENT','部门','dept-SET-04-01','','','S','',0,'管理部门','N','seed-config-defaults','seed-config-defaults')
ON DUPLICATE KEY UPDATE org_name=VALUES(org_name), org_code=VALUES(org_code),
  type_id='DEPARTMENT', org_type_name='部门', parent_id=VALUES(parent_id), status=VALUES(status),
  remark=VALUES(remark), category=VALUES(category), remove_flag='N', updated_by=VALUES(updated_by),
  updated_at=CURRENT_TIMESTAMP(3);


-- 员工基础资料（emp_sts 使用新状态：1放弃入职、2待入职、3试用、4正式、5已离职、6已删除）
INSERT INTO feikong_resource_staff(id,organization_id,comp_id,name,org_id,emp_no,emp_sts,created_by,updated_by) VALUES
('staff-001','1','account-001','赵望德','dept-SET-01-0103','staff-001','4','seed-local','seed-local'),
('staff-002','1','account-001','张燕','dept-SET-01-0103','staff-002','4','seed-local','seed-local'),
('staff-003','1','account-001','丰晓亮','dept-SET-01-0103','staff-003','4','seed-local','seed-local'),
('staff-004','1','account-001','陈婷','dept-SET-01-0103','staff-004','4','seed-local','seed-local'),
('staff-005','1','account-001','周文松','dept-SET-01-030504','staff-005','4','seed-local','seed-local'),
('staff-006','1','account-001','李丽霞','dept-SET-01-0103','staff-006','4','seed-local','seed-local'),
('staff-007','1','account-001','张兴木','dept-SET-01-030503','staff-007','4','seed-local','seed-local'),
('staff-008','1','account-001','陈小丽','dept-SET-01-030503','staff-008','4','seed-local','seed-local'),
('staff-009','1','account-001','倪兰芳','dept-SET-01-0103','staff-009','4','seed-local','seed-local'),
('staff-010','1','account-001','王静','dept-SET-01-0103','staff-010','4','seed-local','seed-local'),
('staff-011','1','account-001','陈琳','dept-SET-01-030503','staff-011','4','seed-local','seed-local'),
('staff-012','1','account-001','李明','dept-SET-01-030504','staff-012','4','seed-local','seed-local')
ON DUPLICATE KEY UPDATE comp_id=VALUES(comp_id),name=VALUES(name),org_id=VALUES(org_id),emp_no=VALUES(emp_no),emp_sts=VALUES(emp_sts),updated_by=VALUES(updated_by),updated_at=CURRENT_TIMESTAMP(3),sync_time=CURRENT_TIMESTAMP(3);

-- 角色与角色成员
INSERT INTO feikong_resource_role(role_id,organization_id,role_code,role_name,description,enabled,created_by,updated_by) VALUES
('role-super-admin','1','SUPER_ADMIN','超级管理员','系统全部权限，终审兜底',1,'seed-local','seed-local'),
('role-store-manager','1','STORE_MANAGER','店长','负责门店日常事项审批',1,'seed-local','seed-local'),
('role-area-manager','1','AREA_MANAGER','区域经理','负责区域门店费用审批',1,'seed-local','seed-local'),
('role-finance-reviewer','1','FINANCE_REVIEWER','财务复核','财务单据复核',1,'seed-local','seed-local'),
('role-cashier','1','CASHIER','出纳','负责付款和资金处理',1,'seed-local','seed-local'),
('role-operator','1','OPERATOR','经办','申请单据经办人员',1,'seed-local','seed-local'),
('role-renovation','1','RENOVATION','门店工程装修','门店装修工程审批',1,'seed-local','seed-local'),
('role-department-head','1','DEPARTMENT_HEAD','部门负责人','部门事项审批',1,'seed-local','seed-local'),
('role-finance-accountant','1','FINANCE_ACCOUNTANT','财务核算会计','财务核算与复核',1,'seed-local','seed-local'),
('role-finance-director','1','FINANCE_DIRECTOR','财务总监','财务终审',1,'seed-local','seed-local'),
('role-finance-manager-assistant','1','FINANCE_MANAGER_ASSISTANT','财务经理助理','财务付款与资金协助',1,'seed-local','seed-local')
ON DUPLICATE KEY UPDATE role_code=VALUES(role_code),role_name=VALUES(role_name),description=VALUES(description),enabled=VALUES(enabled),updated_by=VALUES(updated_by),updated_at=CURRENT_TIMESTAMP(3);
INSERT INTO feikong_resource_role_member(role_member_id,organization_id,role_id,member_id,user_id,staff_id,member_name,department,position,mobile,card_no,certificate_type,certificate_no,status,scope_type,scope_departments,created_by,updated_by) VALUES
('role-super-admin:member-001','1','role-super-admin','member-001','member-001','staff-001','赵望德','财务部','财务经理助理','18800000101','DEMO-10001','第二代居民身份证','420102**********01','1','organization','','seed-local','seed-local'),
('role-super-admin:member-002','1','role-super-admin','member-002','member-002','staff-002','张燕','财务部','财务经理','18800000102','DEMO-10002','第二代居民身份证','420102**********02','1','organization','','seed-local','seed-local'),
('role-store-manager:member-003','1','role-store-manager','member-003','member-003','staff-012','李明','门店工程部','工程经理','18800000112','DEMO-10012','第二代居民身份证','420102**********12','1','department','dept-SET-01-030102128','seed-local','seed-local'),
('role-area-manager:member-004','1','role-area-manager','member-004','member-004','staff-007','张兴木','门店拓展部','营运拓展部经理','18800000107','DEMO-10007','第二代居民身份证','420102**********07','1','children','','seed-local','seed-local'),
('role-finance-reviewer:member-005','1','role-finance-reviewer','member-005','member-005','staff-009','倪兰芳','财务部','财务总监','18800000109','DEMO-10009','第二代居民身份证','420102**********09','1','organization','','seed-local','seed-local'),
('role-finance-reviewer:member-006','1','role-finance-reviewer','member-006','member-006','staff-003','丰晓亮','财务部','财务核算会计','18800000103','DEMO-10003','第二代居民身份证','420102**********03','1','department','dept-SET-01-0103','seed-local','seed-local'),
('role-cashier:member-007','1','role-cashier','member-007','member-007','staff-006','李丽霞','财务部','财务经理助理','18800000106','DEMO-10006','第二代居民身份证','420102**********06','1','department','dept-SET-01-030101','seed-local','seed-local'),
('role-operator:member-008','1','role-operator','member-008','member-008','staff-010','王静','财务部','费用会计','18800000110','DEMO-10010','第二代居民身份证','420102**********10','1','department','','seed-local','seed-local'),
('role-operator:member-009','1','role-operator','member-009','member-009','staff-011','陈琳','门店拓展部','行政专员','18800000111','DEMO-10011','第二代居民身份证','420102**********11','1','children','','seed-local','seed-local'),
('role-renovation:member-003','1','role-renovation','member-003','member-003','staff-012','李明','门店工程部','工程经理','18800000112','DEMO-10012','第二代居民身份证','420102**********12','1','department','dept-SET-01-030102128','seed-local','seed-local'),
('role-department-head:member-004','1','role-department-head','member-004','member-004','staff-007','张兴木','门店拓展部','营运拓展部经理','18800000107','DEMO-10007','第二代居民身份证','420102**********07','1','children','','seed-local','seed-local'),
('role-finance-accountant:member-006','1','role-finance-accountant','member-006','member-006','staff-003','丰晓亮','财务部','财务核算会计','18800000103','DEMO-10003','第二代居民身份证','420102**********03','1','department','dept-SET-01-0103','seed-local','seed-local'),
('role-finance-director:member-005','1','role-finance-director','member-005','member-005','staff-009','倪兰芳','财务部','财务总监','18800000109','DEMO-10009','第二代居民身份证','420102**********09','1','organization','','seed-local','seed-local'),
('role-finance-manager-assistant:member-007','1','role-finance-manager-assistant','member-007','member-007','staff-006','李丽霞','财务部','财务经理助理','18800000106','DEMO-10006','第二代居民身份证','420102**********06','1','department','dept-SET-01-030101','seed-local','seed-local')
ON DUPLICATE KEY UPDATE role_id=VALUES(role_id),member_id=VALUES(member_id),user_id=VALUES(user_id),staff_id=VALUES(staff_id),member_name=VALUES(member_name),department=VALUES(department),position=VALUES(position),mobile=VALUES(mobile),card_no=VALUES(card_no),certificate_type=VALUES(certificate_type),certificate_no=VALUES(certificate_no),status=VALUES(status),scope_type=VALUES(scope_type),scope_departments=VALUES(scope_departments),updated_by=VALUES(updated_by),updated_at=CURRENT_TIMESTAMP(3);

-- 项目管理
INSERT IGNORE INTO my_app.feikong_resource_managed_project
(managed_project_id, organization_id, project_code, project_name, organization_name, manager_name, created_by, updated_by, created_at, updated_at)
VALUES('1b0e3633-b145-4d5d-adf4-0a2fb6b0ea71', '1', '0101', '项目', '武汉市皇冠幸福里食品有限公司', '', 'demo.approver', 'demo.approver', '2026-12-08 10:04:26.734', '2026-12-08 10:04:26.734');
INSERT IGNORE INTO my_app.feikong_resource_managed_project
(managed_project_id, organization_id, project_code, project_name, organization_name, manager_name, created_by, updated_by, created_at, updated_at)
VALUES('5e39b8ab-15bc-4852-9d11-079153b57434', '1', '0102', '中秋项目', '武汉市皇冠幸福里食品有限公司', '', 'demo.approver', 'demo.approver', '2026-12-08 10:04:26.754', '2026-12-08 10:04:26.754');
INSERT IGNORE INTO my_app.feikong_resource_managed_project
(managed_project_id, organization_id, project_code, project_name, organization_name, manager_name, created_by, updated_by, created_at, updated_at)
VALUES('5f46917b-e388-4383-ad73-534fef8a5578', '1', '0103', '甜戏项目', '武汉市皇冠幸福里食品有限公司', '', 'demo.approver', 'demo.approver', '2026-12-08 10:04:26.774', '2026-12-08 10:04:26.774');
-- 供应商管理
INSERT IGNORE INTO my_app.feikong_resource_supplier
(supplier_id, organization_id, supplier_code, supplier_name, short_name, category, region, industry, office_address, `language`, created_by, updated_by, created_at, updated_at)
VALUES('204babc1-ca4b-4103-89cb-1bd5534afc50', '1', '08005', '王海艳(现金自购)', '', '现金自购供应商', '', '工业', '', '', 'demo.approver', 'demo.approver', '2026-12-08 10:04:39.878', '2026-12-08 10:04:39.878');
INSERT IGNORE INTO my_app.feikong_resource_supplier
(supplier_id, organization_id, supplier_code, supplier_name, short_name, category, region, industry, office_address, `language`, created_by, updated_by, created_at, updated_at)
VALUES('2a49a91b-e9d3-4200-b356-fcfcf2bb96b5', '1', '08011', '个人购买', '个人购买', '', '', '工业', '', '', 'demo.approver', 'demo.approver', '2026-12-08 10:04:39.961', '2026-12-08 10:04:39.961');
INSERT IGNORE INTO my_app.feikong_resource_supplier
(supplier_id, organization_id, supplier_code, supplier_name, short_name, category, region, industry, office_address, `language`, created_by, updated_by, created_at, updated_at)
VALUES('30461373-b2e4-458a-8d33-436a9d93e555', '1', '08008', '刘珩(现金自购)', '刘珩(现', '现金自购供应商', '', '工业', '', '', 'demo.approver', 'demo.approver', '2026-12-08 10:04:39.944', '2026-12-08 10:04:39.944');
INSERT IGNORE INTO my_app.feikong_resource_supplier
(supplier_id, organization_id, supplier_code, supplier_name, short_name, category, region, industry, office_address, `language`, created_by, updated_by, created_at, updated_at)
VALUES('605a64c8-0525-4356-8c12-3c791e264221', '1', 'X10007', '科环建设工程有限公司', '', '幸福里', '', '工业', '', '', 'demo.approver', 'demo.approver', '2026-12-08 10:04:39.979', '2026-12-08 10:04:39.979');
INSERT IGNORE INTO my_app.feikong_resource_supplier
(supplier_id, organization_id, supplier_code, supplier_name, short_name, category, region, industry, office_address, `language`, created_by, updated_by, created_at, updated_at)
VALUES('686f3b31-9cea-4761-95b6-bfb1ec870eb6', '1', '08007', '陈双(现金自购)', '', '现金自购供应商', '', '工业', '', '', 'demo.approver', 'demo.approver', '2026-12-08 10:04:39.926', '2026-12-08 10:04:39.926');
INSERT IGNORE INTO my_app.feikong_resource_supplier
(supplier_id, organization_id, supplier_code, supplier_name, short_name, category, region, industry, office_address, `language`, created_by, updated_by, created_at, updated_at)
VALUES('df06edc2-80d7-4a86-ae30-672f3035cece', '1', 'X10013', '武汉市龙金装饰(刘少强', '', '幸福里', '', '工业', '', '', 'demo.approver', 'demo.approver', '2026-12-08 10:04:39.996', '2026-12-08 10:04:39.996');
INSERT IGNORE INTO my_app.feikong_resource_supplier
(supplier_id, organization_id, supplier_code, supplier_name, short_name, category, region, industry, office_address, `language`, created_by, updated_by, created_at, updated_at)
VALUES('f621f8e9-f70f-4867-ad47-84a5b3fa8f48', '1', '08006', '杨明艳(现金自购)', '', '现金自购供应商', '', '工业', '', '', 'demo.approver', 'demo.approver', '2026-12-08 10:04:39.908', '2026-12-08 10:04:39.908');
COMMIT;

-- ===== 本地演示单据、审批和凭证数据 =====
-- 本地开发演示租赁、单据、审批和凭证数据。
-- Optional local demo/test data: leases, documents, approvals and vouchers. Requires the default seed first.
START TRANSACTION;
-- 租赁基础资料
REPLACE INTO feikong_resource_lease(lease_id,organization_id,store_name,lessor,address,contract_no,start_date,end_date,monthly_rent,property_fee,area,deposit,unit_rent,rent_increase,payment_method,meter_power,rent_nature,rent_invoice,invoice_method,tax_rate,invoice_unit,expected_invoice_count,invoice_return_status,invoice_period,invoice_issuer,preapproval_no,registration_no,preapproval_summary,account_set_code,prepayment_document_no,paid_amount,contract_status,department,negotiator,department_manager,sign_date,remark,settlement_document_no,sort_order,created_by,updated_by) VALUES
('lease-001','1','洪山门店·旗舰店','武汉XX物业管理有限公司','武汉市洪山区XX路88号','HT-2026-018','2026-09-01','2027-08-31',7200,1200,88,21600,81.82,'每年递增5%','半年付','380V 40KW','房东直租','有','增值税专用发票','9%','武汉XX物业管理有限公司',1,'否','2026-09 ~ 2027-02','出租方（武汉XX物业）','SX-202611-000152','QSP-2026-0002','洪山门店·旗舰店房租审批','SET-01','YF-2026-0007',43200,'执行中','发展部','陈磊','王强','2026-08-20','房东提供普通发票；如需提前退租，需提前一个月通知。','',0,'seed-local','seed-local'),
('lease-002','1','武昌门店·中南路','XX商业地产','武汉市武昌区中南路XX号','HT-2025-011','2025-10-19','2026-10-18',2000,800,120,4000,16.67,'不递增','季付','220V 20KW','房东直租','有','增值税专用发票','6%','XX商业地产',1,'是','2025-10 ~ 2026-03','出租方（XX商业地产）','SX-202611-000153','QSP-2026-0003','武昌中南路门店房租审批','SET-01','YF-2026-0008',24000,'执行中','发展部','周敏','王强','2025-10-08','合同已到期，待决定是否续租。','',1,'seed-local','seed-local'),
('lease-003','1','光谷门店','光谷联合置业','武汉市东湖高新区XX路6号','HT-2025-077','2025-10-01','2026-09-30',5000,1000,260,10000,19.23,'每年递增3%','年付','380V 60KW','房东直租','有','增值税普通发票','5%','光谷联合置业',2,'部分回票','2025-10 ~ 2026-09','出租方（光谷联合置业）','SX-202611-000154','QSP-2026-0008','光谷门店房租审批','SET-01','YF-2026-0009',60000,'执行中','发展部','陈磊','刘芳','2025-09-18','年付一次结清。','',2,'seed-local','seed-local'),
('lease-004','1','江汉门店·武广','武汉中心百货','武汉市江汉区解放大道XX号','HT-2026-033','2026-03-01','2027-02-28',8000,1500,150,16000,53.33,'不递增','半年付','380V 40KW','房东直租','有','增值税专用发票','9%','武汉中心百货',1,'是','2026-03 ~ 2026-08','出租方（武汉中心百货）','SX-202611-000155','QSP-2026-0011','江汉门店·武广房租审批','SET-01','YF-2026-0012',88000,'执行中','营运部','李强','刘芳','2026-02-15','—','',3,'seed-local','seed-local'),
('lease-005','1','汉口门店·江汉路','江汉路置业','武汉市江汉区江汉路XX号','HT-2025-090','2025-10-05','2026-10-04',4000,900,200,8000,20,'不递增','半年付','380V 30KW','房东直租','我方税务代开','税务代开（我方承担税费）','9%','我方税务代开（江汉路置业）',1,'部分回票','2025-10 ~ 2026-03','我方税务代开（江汉路置业）','SX-202611-000156','QSP-2026-0013','汉口门店·江汉路房租审批','SET-01','YF-2026-0013',24000,'执行中','营运部','李强','王强','2025-09-25','出租方不开票，由我方税务代开并承担税费。','',4,'seed-local','seed-local'),
('lease-006','1','硚口门店','硚口商业运营','武汉市硚口区解放大道XX号','HT-2025-099','2025-10-15','2026-10-14',7600,0,190,15200,40,'每年递增3%','半年付','380V 40KW','房东直租','有','增值税普通发票','5%','硚口商业运营',1,'否','2025-10 ~ 2026-03','出租方（硚口商业运营）','SX-202611-000157','QSP-2026-0014','硚口门店房租审批','SET-01','YF-2026-0014',45600,'执行中','发展部','周敏','刘芳','2025-10-09','物业费由出租方承担。','',5,'seed-local','seed-local'),
('lease-007','1','汉阳门店','汉阳新城物业','武汉市汉阳区龙阳大道XX号','HT-2026-021','2026-02-10','2027-02-09',9000,1600,300,18000,30,'每年递增5%','年付','380V 80KW','房东直租','有','增值税专用发票','9%','汉阳新城物业',2,'是','2026-02 ~ 2027-01','出租方（汉阳新城物业）','SX-202611-000158','QSP-2026-0015','汉阳门店房租审批','SET-01','YF-2026-0015',108000,'执行中','发展部','陈磊','王强','2026-01-28','年付一次结清。','',6,'seed-local','seed-local'),
('lease-008','1','东西湖门店（仓储）','东西湖物流园','武汉市东西湖区吴家山XX号','HT-2026-007','2026-01-01','2026-12-31',6000,700,800,12000,7.5,'不递增','半年付','380V 100KW','房东直租','有','增值税专用发票','6%','东西湖物流园',1,'是','2026-01 ~ 2026-06','出租方（东西湖物流园）','SX-202611-000159','QSP-2026-0016','东西湖仓储房租审批','SET-01','YF-2026-0016',72000,'执行中','仓储部','张伟','刘芳','2025-12-20','仓储租赁首期合同。','',7,'seed-local','seed-local'),
('lease-009','1','青山门店','青山商场物业','武汉市青山区和平大道XX号','HT-2025-065','2025-09-25','2026-09-24',3000,0,180,6000,16.67,'不递增','半年付','380V 30KW','房东直租','有','增值税普通发票','5%','青山商场物业',1,'否','2025-09 ~ 2026-02','出租方（青山商场物业）','SX-202611-000160','QSP-2026-0017','青山门店房租审批','SET-01','YF-2026-0017',36000,'执行中','发展部','周敏','王强','2025-09-15','合同已到期，待决定是否续租。','',8,'seed-local','seed-local'),
('lease-010','1','南湖门店','武汉南湖商业运营有限公司','武汉市洪山区南湖大道XX号','HT-2025-122','2025-12-16','2026-12-15',5200,700,210,10400,24.76,'每年递增3%','半年付','380V 40KW','转租','有','增值税专用发票','9%','武汉南湖商业运营有限公司',2,'部分回票','2025-12 ~ 2026-10','出租方（武汉南湖商业运营）','SX-202611-000161','QSP-2026-0019','南湖门店房租审批','SET-01','YF-2026-0018',31200,'执行中','营运部','李强','刘芳','2025-12-05','预计续租前完成本期回票。','',9,'seed-local','seed-local'),
('lease-011','1','循礼门门店','武汉新世界物业有限公司','武汉市江岸区京汉大道XX号','HT-2025-129','2025-12-01','2026-11-30',4500,600,160,9000,28.13,'不递增','半年付','380V 40KW','房东直租','有','增值税普通发票','6%','武汉新世界物业有限公司',1,'否','2025-12 ~ 2026-05','出租方（武汉新世界物业）','SX-202611-000162','QSP-2026-0020','循礼门门店房租审批','SET-01','YF-2026-0019',27000,'执行中','营运部','周敏','王强','2025-11-20','合同即将到期，请及时确认续租计划。','',10,'seed-local','seed-local'),
('lease-012','1','洪山门店·街道口','街道口商业管理','武汉市洪山区珞喻路XX号','HT-2024-055','2024-10-01','2026-09-30',4000,1200,160,8000,25,'每年递增5%','半年付','380V 40KW','房东直租','有','增值税专用发票','9%','街道口商业管理',3,'是','2024-10 ~ 2026-09','出租方（街道口商业管理）','SX-202611-000163','QSP-2026-0018','洪山门店·街道口房租审批','SET-01','YF-2026-0020',96000,'已结清','发展部','陈磊','王强','2024-09-20','两年期合同，已结清退出。','',11,'seed-local','seed-local'),
('lease-013','1','硚口门店·宝丰路','武汉硚口商业管理有限公司','武汉市硚口区宝丰一路XX号','HT-2025-138','2025-12-12','2026-12-11',6800,900,210,13600,32.38,'不递增','半年付','380V 40KW','房东直租','有','增值税专用发票','9%','武汉硚口商业管理有限公司',1,'部分回票','2025-12 ~ 2026-10','出租方（武汉硚口商业管理）','SX-202611-000164','QSP-2026-0021','硚口门店·宝丰路租赁审批','SET-01','YF-2026-0021',40800,'执行中','营运部','陈磊','王强','2025-12-02','合同即将到期，需确认续租安排。','',12,'seed-local','seed-local'),
('lease-014','1','光谷门店·关山大道','光谷新城商业运营','武汉市东湖高新区关山大道XX号','HT-2025-141','2025-11-28','2026-11-27',5600,800,175,11200,32,'每年递增3%','半年付','380V 30KW','房东直租','有','增值税普通发票','5%','光谷新城商业运营',2,'否','2025-11 ~ 2026-05','出租方（光谷新城商业运营）','SX-202611-000165','QSP-2026-0022','光谷门店·关山大道租赁审批','SET-01','YF-2026-0022',33600,'执行中','发展部','周敏','刘芳','2025-11-18','临近合同期满，请及时确认续租安排。','',13,'seed-local','seed-local');

REPLACE INTO feikong_resource_lease_prepayment(prepayment_id,organization_id,lease_id,line_no,document_no,summary,amount,payment_date,invoice_method,tax_rate,payee_name,bank_account,status) VALUES
('lease-001:YF-2026-0007','1','lease-001',0,'YF-2026-0007','洪山门店·旗舰店房租预付（50%）',43200,'2026-10-08','增值税专用发票','9%','武汉XX物业管理有限公司','6225 8810 **** 3668','已付款'),
('lease-002:YF-2026-0008','1','lease-002',0,'YF-2026-0008','武昌中南路门店房租预付',12000,'2025-10-08','增值税专用发票','6%','XX商业地产','6225 8810 **** 1688','已核销'),
('lease-003:YF-2026-0009','1','lease-003',0,'YF-2026-0009','光谷门店房租预付',30000,'2025-10-01','增值税普通发票','5%','光谷联合置业','6225 8810 **** 6088','部分核销'),
('lease-004:YF-2026-0012','1','lease-004',0,'YF-2026-0012','江汉门店·武广房租预付（50%）',44000,'2026-08-25','增值税专用发票','9%','武汉中心百货','6225 8810 **** 2201','已付款'),
('lease-005:YF-2026-0013','1','lease-005',0,'YF-2026-0013','汉口门店·江汉路房租代开预付（100%）',24000,'2026-06-18','税务代开（我方承担税费）','9%','江汉路置业','6225 8810 **** 9090','已付款'),
('lease-006:YF-2026-0014','1','lease-006',0,'YF-2026-0014','硚口门店房租预付（50%）',22800,'2026-07-02','增值税普通发票','5%','硚口商业运营','6225 8810 **** 4411','已付款'),
('lease-007:YF-2026-0015','1','lease-007',0,'YF-2026-0015','汉阳门店房租预付（50%）',54000,'2026-08-12','增值税专用发票','9%','汉阳新城物业','6225 8810 **** 5533','已付款'),
('lease-008:YF-2026-0016','1','lease-008',0,'YF-2026-0016','东西湖仓储房租预付',36000,'2026-01-01','增值税专用发票','6%','东西湖物流园','6225 8810 **** 3310','已付款'),
('lease-009:YF-2026-0017','1','lease-009',0,'YF-2026-0017','青山门店房租预付',18000,'2025-09-25','增值税普通发票','5%','青山商场物业','6225 8810 **** 7510','已付款'),
('lease-010:YF-2026-0018','1','lease-010',0,'YF-2026-0018','南湖门店房租预付',31200,'2025-12-16','增值税专用发票','9%','武汉南湖商业运营有限公司','6225 8810 **** 6418','部分核销'),
('lease-011:YF-2026-0019','1','lease-011',0,'YF-2026-0019','循礼门门店房租预付',27000,'2025-12-01','增值税普通发票','6%','武汉新世界物业有限公司','6225 8810 **** 4622','已付款'),
('lease-012:YF-2026-0020','1','lease-012',0,'YF-2026-0020','洪山门店·街道口房租预付',48000,'2024-10-01','增值税专用发票','9%','街道口商业管理','6225 8810 **** 8200','已核销'),
('lease-013:YF-2026-0021','1','lease-013',0,'YF-2026-0021','硚口门店·宝丰路房租预付',40800,'2025-12-12','增值税专用发票','9%','武汉硚口商业管理有限公司','6225 8810 **** 6138','部分核销'),
('lease-014:YF-2026-0022','1','lease-014',0,'YF-2026-0022','光谷门店·关山大道房租预付',33600,'2025-11-28','增值税普通发票','5%','光谷新城商业运营','6225 8810 **** 7822','已付款');

REPLACE INTO feikong_resource_lease_history(history_id,organization_id,lease_id,line_no,contract_no,start_date,end_date,area,monthly_rent,deposit,unit_rent,property_fee,payment_method,status) VALUES
('lease-001:hist:0','1','lease-001',0,'HT-2025-006','2025-09-01','2026-08-31',88,6800,13600,77.27,1000,'半年付','已结清'),
('lease-002:hist:0','1','lease-002',0,'HT-2024-021','2024-10-19','2025-10-18',120,1800,3600,15,700,'季付','已结清'),
('lease-003:hist:0','1','lease-003',0,'HT-2024-068','2024-10-01','2025-09-30',260,4600,9200,17.69,900,'年付','已结清'),
('lease-004:hist:0','1','lease-004',0,'HT-2025-012','2025-03-01','2026-02-28',150,7200,14400,48,1300,'半年付','已结清'),
('lease-005:hist:0','1','lease-005',0,'HT-2024-079','2024-10-05','2025-10-04',200,3600,7200,18,800,'半年付','已结清'),
('lease-006:hist:0','1','lease-006',0,'HT-2024-088','2024-10-15','2025-10-14',190,6900,13800,36.32,0,'半年付','已结清'),
('lease-007:hist:0','1','lease-007',0,'HT-2025-030','2025-02-10','2026-02-09',300,8200,16400,27.33,1400,'年付','已结清'),
('lease-007:hist:1','1','lease-007',1,'HT-2024-014','2024-02-10','2025-02-09',300,7500,15000,25,1200,'年付','已结清'),
('lease-009:hist:0','1','lease-009',0,'HT-2024-052','2024-09-25','2025-09-24',180,2800,5600,15.56,0,'半年付','已结清'),
('lease-012:hist:0','1','lease-012',0,'HT-2023-041','2023-10-01','2024-09-30',160,3600,7200,22.5,1000,'半年付','已结清'),
('lease-012:hist:1','1','lease-012',1,'HT-2022-033','2022-10-01','2023-09-30',160,3200,6400,20,900,'半年付','已结清');

REPLACE INTO feikong_resource_lease_file(file_id,organization_id,lease_id,line_no,file_name) VALUES
('lease-001:file:0','1','lease-001',0,'租赁合同.pdf'),
('lease-002:file:0','1','lease-002',0,'租赁合同.pdf'),
('lease-002:file:1','1','lease-002',1,'增值税专用发票.pdf'),
('lease-003:file:0','1','lease-003',0,'租赁合同.pdf'),
('lease-004:file:0','1','lease-004',0,'租赁合同.pdf'),
('lease-004:file:1','1','lease-004',1,'增值税专用发票.pdf'),
('lease-005:file:0','1','lease-005',0,'租赁合同.pdf'),
('lease-005:file:1','1','lease-005',1,'完税证明.pdf'),
('lease-006:file:0','1','lease-006',0,'租赁合同.pdf'),
('lease-007:file:0','1','lease-007',0,'租赁合同.pdf'),
('lease-007:file:1','1','lease-007',1,'增值税专用发票.pdf'),
('lease-008:file:0','1','lease-008',0,'租赁合同.pdf'),
('lease-009:file:0','1','lease-009',0,'租赁合同.pdf'),
('lease-010:file:0','1','lease-010',0,'租赁合同.pdf'),
('lease-011:file:0','1','lease-011',0,'租赁合同.pdf'),
('lease-012:file:0','1','lease-012',0,'租赁合同.pdf'),
('lease-012:file:1','1','lease-012',1,'增值税专用发票.pdf'),
('lease-012:file:2','1','lease-012',2,'结算单.pdf'),
('lease-013:file:0','1','lease-013',0,'租赁合同.pdf'),
('lease-014:file:0','1','lease-014',0,'租赁合同.pdf');
INSERT INTO feikong_document(document_id,organization_id,document_type,document_no,form_id,business_type_id,form_version_id,document_type_name,summary,status,account_set_code,applicant_id,applicant_name,department,total_amount) VALUES
('seed-pre-SX-202611-000152','1','PREAPPROVAL','SX-202611-000152','rent-preapproval','rent-preapproval',1,'租房事项审批','洪山门店·旗舰店房租审批','EFFECTIVE','SET-01','demo.applicant','演示申请人','发展部',86400),
('seed-pre-SX-202611-000153','1','PREAPPROVAL','SX-202611-000153','rent-preapproval','rent-preapproval',1,'租房事项审批','武昌中南路门店房租审批','EFFECTIVE','SET-01','demo.applicant','演示申请人','发展部',24000),
('seed-pre-SX-202611-000154','1','PREAPPROVAL','SX-202611-000154','rent-preapproval','rent-preapproval',1,'租房事项审批','光谷门店房租审批','EFFECTIVE','SET-01','demo.applicant','演示申请人','发展部',60000),
('seed-pre-SX-202611-000155','1','PREAPPROVAL','SX-202611-000155','rent-preapproval','rent-preapproval',1,'租房事项审批','江汉门店·武广房租审批','EFFECTIVE','SET-01','demo.applicant','演示申请人','营运部',96000),
('seed-pre-SX-202611-000156','1','PREAPPROVAL','SX-202611-000156','rent-preapproval','rent-preapproval',1,'租房事项审批','汉口门店·江汉路房租审批','EFFECTIVE','SET-01','demo.applicant','演示申请人','营运部',48000),
('seed-pre-SX-202611-000157','1','PREAPPROVAL','SX-202611-000157','rent-preapproval','rent-preapproval',1,'租房事项审批','硚口门店房租审批','EFFECTIVE','SET-01','demo.applicant','演示申请人','发展部',91200),
('seed-pre-SX-202611-000158','1','PREAPPROVAL','SX-202611-000158','rent-preapproval','rent-preapproval',1,'租房事项审批','汉阳门店房租审批','EFFECTIVE','SET-01','demo.applicant','演示申请人','发展部',108000),
('seed-pre-SX-202611-000159','1','PREAPPROVAL','SX-202611-000159','rent-preapproval','rent-preapproval',1,'租房事项审批','东西湖仓储房租审批','EFFECTIVE','SET-01','demo.applicant','演示申请人','仓储部',72000),
('seed-pre-SX-202611-000160','1','PREAPPROVAL','SX-202611-000160','rent-preapproval','rent-preapproval',1,'租房事项审批','青山门店房租审批','EFFECTIVE','SET-01','demo.applicant','演示申请人','发展部',36000),
('seed-pre-SX-202611-000161','1','PREAPPROVAL','SX-202611-000161','rent-preapproval','rent-preapproval',1,'租房事项审批','南湖门店房租审批','EFFECTIVE','SET-01','demo.applicant','演示申请人','营运部',62400),
('seed-pre-SX-202611-000162','1','PREAPPROVAL','SX-202611-000162','rent-preapproval','rent-preapproval',1,'租房事项审批','循礼门门店房租审批','EFFECTIVE','SET-01','demo.applicant','演示申请人','营运部',54000),
('seed-pre-SX-202611-000163','1','PREAPPROVAL','SX-202611-000163','rent-preapproval','rent-preapproval',1,'租房事项审批','洪山门店·街道口房租审批','EFFECTIVE','SET-01','demo.applicant','演示申请人','发展部',48000),
('seed-pre-SX-202611-000164','1','PREAPPROVAL','SX-202611-000164','rent-preapproval','rent-preapproval',1,'租房事项审批','硚口门店·宝丰路租赁审批','EFFECTIVE','SET-01','demo.applicant','演示申请人','营运部',81600),
('seed-pre-SX-202611-000165','1','PREAPPROVAL','SX-202611-000165','rent-preapproval','rent-preapproval',1,'租房事项审批','光谷门店·关山大道租赁审批','EFFECTIVE','SET-01','demo.applicant','演示申请人','发展部',67200)
ON DUPLICATE KEY UPDATE form_id=VALUES(form_id),business_type_id=VALUES(business_type_id),form_version_id=VALUES(form_version_id),document_type_name=VALUES(document_type_name),summary=VALUES(summary),status=VALUES(status),account_set_code=VALUES(account_set_code),applicant_id=VALUES(applicant_id),applicant_name=VALUES(applicant_name),department=VALUES(department),total_amount=VALUES(total_amount),deleted=0,updated_at=CURRENT_TIMESTAMP(3);
INSERT INTO feikong_document(document_id,organization_id,document_type,document_no,form_id,business_type_id,form_version_id,document_type_name,summary,status,account_set_code,applicant_id,applicant_name,department,total_amount) VALUES
('seed-advance-YF-2026-0007','1','ADVANCE','YF-2026-0007','rent-advance','rent-advance',1,'租金预付款申请单','洪山门店·旗舰店房租预付（50%）','APPROVED','SET-01','demo.applicant','演示申请人','发展部',43200),
('seed-advance-YF-2026-0008','1','ADVANCE','YF-2026-0008','rent-advance','rent-advance',1,'租金预付款申请单','武昌中南路门店房租预付','APPROVED','SET-01','demo.applicant','演示申请人','发展部',12000),
('seed-advance-YF-2026-0009','1','ADVANCE','YF-2026-0009','rent-advance','rent-advance',1,'租金预付款申请单','光谷门店房租预付','APPROVED','SET-01','demo.applicant','演示申请人','发展部',30000),
('seed-advance-YF-2026-0012','1','ADVANCE','YF-2026-0012','rent-advance','rent-advance',1,'租金预付款申请单','江汉门店·武广房租预付（50%）','APPROVED','SET-01','demo.applicant','演示申请人','营运部',44000),
('seed-advance-YF-2026-0013','1','ADVANCE','YF-2026-0013','rent-advance','rent-advance',1,'租金预付款申请单','汉口门店·江汉路房租代开预付（100%）','APPROVED','SET-01','demo.applicant','演示申请人','营运部',24000),
('seed-advance-YF-2026-0014','1','ADVANCE','YF-2026-0014','rent-advance','rent-advance',1,'租金预付款申请单','硚口门店房租预付（50%）','APPROVED','SET-01','demo.applicant','演示申请人','发展部',22800),
('seed-advance-YF-2026-0015','1','ADVANCE','YF-2026-0015','rent-advance','rent-advance',1,'租金预付款申请单','汉阳门店房租预付（50%）','APPROVED','SET-01','demo.applicant','演示申请人','发展部',54000),
('seed-advance-YF-2026-0016','1','ADVANCE','YF-2026-0016','rent-advance','rent-advance',1,'租金预付款申请单','东西湖仓储房租预付','APPROVED','SET-01','demo.applicant','演示申请人','仓储部',36000),
('seed-advance-YF-2026-0017','1','ADVANCE','YF-2026-0017','rent-advance','rent-advance',1,'租金预付款申请单','青山门店房租预付','APPROVED','SET-01','demo.applicant','演示申请人','发展部',18000),
('seed-advance-YF-2026-0018','1','ADVANCE','YF-2026-0018','rent-advance','rent-advance',1,'租金预付款申请单','南湖门店房租预付','APPROVED','SET-01','demo.applicant','演示申请人','营运部',31200),
('seed-advance-YF-2026-0019','1','ADVANCE','YF-2026-0019','rent-advance','rent-advance',1,'租金预付款申请单','循礼门门店房租预付','APPROVED','SET-01','demo.applicant','演示申请人','营运部',27000),
('seed-advance-YF-2026-0020','1','ADVANCE','YF-2026-0020','rent-advance','rent-advance',1,'租金预付款申请单','洪山门店·街道口房租预付','APPROVED','SET-01','demo.applicant','演示申请人','发展部',48000),
('seed-advance-YF-2026-0021','1','ADVANCE','YF-2026-0021','rent-advance','rent-advance',1,'租金预付款申请单','硚口门店·宝丰路房租预付','APPROVED','SET-01','demo.applicant','演示申请人','营运部',40800),
('seed-advance-YF-2026-0022','1','ADVANCE','YF-2026-0022','rent-advance','rent-advance',1,'租金预付款申请单','光谷门店·关山大道房租预付','APPROVED','SET-01','demo.applicant','演示申请人','发展部',33600)
ON DUPLICATE KEY UPDATE form_id=VALUES(form_id),business_type_id=VALUES(business_type_id),form_version_id=VALUES(form_version_id),document_type_name=VALUES(document_type_name),summary=VALUES(summary),status=VALUES(status),account_set_code=VALUES(account_set_code),applicant_id=VALUES(applicant_id),applicant_name=VALUES(applicant_name),department=VALUES(department),total_amount=VALUES(total_amount),deleted=0,updated_at=CURRENT_TIMESTAMP(3);
-- 按前端现有演示单据、审批与凭证数据生成的本地数据库测试记录
-- 重新执行本段会重置这些 seed-* / demo-* 测试记录；不会改写配置中心默认配置
INSERT INTO feikong_document(document_id,organization_id,document_type,document_no,form_id,business_type_id,form_version_id,document_type_name,summary,status,account_set_code,applicant_id,applicant_name,department,total_amount,created_at,updated_at,submitted_at) VALUES
('demo-bx-126','1','REIMBURSEMENT','BX-202611-000126','repair','repair',1,'修理费','生活馆门店设备维修','DRAFT','SET-01','demo.applicant','王静','生活馆店(001店)',5680.00,'2026-11-22 16:18:00','2026-11-22 16:18:00',NULL),
('demo-bx-124','1','REIMBURSEMENT','BX-202611-000124','travel','travel',1,'差旅费','武汉至上海客户拜访差旅费','PENDING_APPROVAL','SET-01','demo.applicant','陈琳','行政综合部（食品）',3260.50,'2026-11-21 10:42:00','2026-11-21 10:42:00',NULL),
('demo-approval-128','1','REIMBURSEMENT','BX-202611-000128','water','water',1,'水电费','武昌店9月水电费','PENDING_APPROVAL','SET-01','demo.applicant','王静','营运部 · 门店运营',12800.00,'2026-11-16 09:14:00','2026-11-16 09:14:00','2026-11-16 09:14:00'),
('demo-approval-131','1','REIMBURSEMENT','BX-202611-000131','engineering-settlement','engineering-settlement',1,'工程结算','武昌店装修工程决算','PENDING_APPROVAL','SET-01','demo.applicant','周文松','门店工程部',226000.00,'2026-11-15 10:20:00','2026-11-15 10:20:00','2026-11-15 10:20:00'),
('demo-approval-112','1','REIMBURSEMENT','BX-202611-000112','generic-reimbursement','generic-reimbursement',1,'通用报销单','门店虫害消杀','APPROVED','SET-01','demo.applicant','王静','营运部 · 门店运营',800.00,'2026-11-13 11:20:00','2026-11-13 11:20:00','2026-11-13 09:00:00'),
('demo-approval-119','1','REIMBURSEMENT','BX-202611-000119','rent-invoice','rent-invoice',1,'租金回票','洪山门店9月房租回票','APPROVED','SET-01','demo.applicant','陈磊','发展部',43200.00,'2026-11-14 09:02:00','2026-11-14 09:02:00','2026-11-13 15:20:00'),
('seed-voucher-001','1','REIMBURSEMENT','BX-202611-000108','generic-reimbursement','generic-reimbursement',1,'通用报销单','办公用品报销','APPROVED','SET-01','demo.applicant','王静','门店拓展部',860.00,'2026-11-12 08:11:39','2026-11-12 08:11:39','2026-11-12 08:11:39')
ON DUPLICATE KEY UPDATE document_no=VALUES(document_no),form_id=VALUES(form_id),business_type_id=VALUES(business_type_id),form_version_id=VALUES(form_version_id),document_type_name=VALUES(document_type_name),summary=VALUES(summary),status=VALUES(status),account_set_code=VALUES(account_set_code),applicant_id=VALUES(applicant_id),applicant_name=VALUES(applicant_name),department=VALUES(department),total_amount=VALUES(total_amount),created_at=VALUES(created_at),updated_at=VALUES(updated_at),submitted_at=VALUES(submitted_at),deleted=0;
INSERT IGNORE INTO feikong_document(document_id,organization_id,document_type,document_no,form_id,business_type_id,form_version_id,document_type_name,summary,status,account_set_code,applicant_id,applicant_name,department,total_amount,created_at,updated_at,submitted_at) VALUES
('demo-pre-travel-001','1','PREAPPROVAL','SX-202611-000166','travel-preapproval','travel-preapproval',1,'出差申请','武汉至上海客户拜访','EFFECTIVE','SET-01','demo.applicant','陈琳','行政综合部（食品）',3260.50,'2026-11-18 09:00:00','2026-11-18 09:00:00',NULL);
INSERT INTO feikong_document(document_id,organization_id,document_type,document_no,form_id,business_type_id,form_version_id,document_type_name,summary,status,account_set_code,applicant_id,applicant_name,department,total_amount,created_at,updated_at,submitted_at) VALUES
('demo-pre-008','1','PREAPPROVAL','SX-202611-000008','engineering-preapproval','engineering-preapproval',1,'工程项目审批','生活馆门店装修改造立项','EFFECTIVE','SET-01','demo.applicant','王静',NULL,280000.00,'2026-11-18 09:26:00','2026-11-18 09:26:00',NULL)
ON DUPLICATE KEY UPDATE document_no=VALUES(document_no),form_id=VALUES(form_id),business_type_id=VALUES(business_type_id),form_version_id=VALUES(form_version_id),document_type_name=VALUES(document_type_name),summary=VALUES(summary),status=VALUES(status),account_set_code=VALUES(account_set_code),applicant_id=VALUES(applicant_id),applicant_name=VALUES(applicant_name),department=VALUES(department),total_amount=VALUES(total_amount),created_at=VALUES(created_at),updated_at=VALUES(updated_at),submitted_at=VALUES(submitted_at),deleted=0;
INSERT INTO feikong_document(document_id,organization_id,document_type,document_no,form_id,business_type_id,form_version_id,document_type_name,summary,status,account_set_code,applicant_id,applicant_name,department,total_amount,created_at,updated_at,submitted_at) VALUES
('demo-advance-021','1','ADVANCE','YF-202611-000021','engineering-advance','engineering-advance',1,'工程预付款申请单','GC-2026-018 装修工程首期款','PENDING_APPROVAL','SET-01','demo.applicant','李明',NULL,84000.00,'2026-11-20 14:07:00','2026-11-20 14:07:00',NULL),
('demo-approval-042','1','ADVANCE','YF-202611-000042','engineering-advance','engineering-advance',1,'工程预付款申请单','汉口店硬装第二笔预付（40%）','PENDING_APPROVAL','SET-01','demo.applicant','李强','门店工程部',80000.00,'2026-11-16 14:05:00','2026-11-16 14:05:00','2026-11-16 14:05:00'),
('seed-voucher-036','1','ADVANCE','YF-202611-000036','engineering-advance','engineering-advance',1,'工程预付款申请单','武昌店硬装首笔预付（30%）','APPROVED','SET-01','demo.applicant','武汉威信达装饰工程有限公司','门店工程部',120000.00,'2026-11-14 10:12:46','2026-11-14 10:12:46','2026-11-14 10:12:46')
ON DUPLICATE KEY UPDATE document_no=VALUES(document_no),form_id=VALUES(form_id),business_type_id=VALUES(business_type_id),form_version_id=VALUES(form_version_id),document_type_name=VALUES(document_type_name),summary=VALUES(summary),status=VALUES(status),account_set_code=VALUES(account_set_code),applicant_id=VALUES(applicant_id),applicant_name=VALUES(applicant_name),department=VALUES(department),total_amount=VALUES(total_amount),created_at=VALUES(created_at),updated_at=VALUES(updated_at),submitted_at=VALUES(submitted_at),deleted=0;
INSERT INTO feikong_document(document_id,organization_id,document_type,document_no,form_id,business_type_id,form_version_id,document_type_name,summary,status,account_set_code,applicant_id,applicant_name,department,total_amount,created_at,updated_at,submitted_at) VALUES
('demo-loan-013','1','LOAN','JK-202611-000013','personal-loan','personal-loan',1,'借支申请单（个人）','门店临时采购备用金','RETURNED','SET-01','demo.applicant','周敏',NULL,3000.00,'2026-11-19 11:30:00','2026-11-19 11:30:00',NULL)
ON DUPLICATE KEY UPDATE document_no=VALUES(document_no),form_id=VALUES(form_id),business_type_id=VALUES(business_type_id),form_version_id=VALUES(form_version_id),document_type_name=VALUES(document_type_name),summary=VALUES(summary),status=VALUES(status),account_set_code=VALUES(account_set_code),applicant_id=VALUES(applicant_id),applicant_name=VALUES(applicant_name),department=VALUES(department),total_amount=VALUES(total_amount),created_at=VALUES(created_at),updated_at=VALUES(updated_at),submitted_at=VALUES(submitted_at),deleted=0;
-- 演示单据 typed 侧表数据（由原动态表单拆分；重新导入时按主键覆盖）
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('ADVANCE','demo-advance-021','1','SX-202611-000008',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-20',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'paymentDetails','2026-12-09 14:11:52.710','2026-12-09 14:11:52.710');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('ADVANCE','demo-approval-042','1','SX-202611-000008',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-25',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'paymentDetails','2026-12-09 14:11:52.728','2026-12-09 14:11:52.728');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('ADVANCE','seed-advance-YF-2026-0007','1','SX-202611-000152',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'房租',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0900','9%','增值税专用发票',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2026-10-08',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'paymentDetails','2026-12-09 14:11:52.743','2026-12-09 14:11:52.743');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('ADVANCE','seed-advance-YF-2026-0008','1','SX-202611-000153',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'房租',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0600','6%','增值税专用发票',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2025-10-08',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'paymentDetails','2026-12-09 14:11:52.762','2026-12-09 14:11:52.762');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('ADVANCE','seed-advance-YF-2026-0009','1','SX-202611-000154',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'房租',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0500','5%','增值税普通发票',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2025-10-01',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'paymentDetails','2026-12-09 14:11:52.783','2026-12-09 14:11:52.783');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('ADVANCE','seed-advance-YF-2026-0012','1','SX-202611-000155',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'房租',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0900','9%','增值税专用发票',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2026-08-25',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'paymentDetails','2026-12-09 14:11:52.797','2026-12-09 14:11:52.797');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('ADVANCE','seed-advance-YF-2026-0013','1','SX-202611-000156',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'房租',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0900','9%','税务代开（我方承担税费）',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2026-06-18',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'paymentDetails','2026-12-09 14:11:52.813','2026-12-09 14:11:52.813');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('ADVANCE','seed-advance-YF-2026-0014','1','SX-202611-000157',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'房租',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0500','5%','增值税普通发票',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2026-07-02',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'paymentDetails','2026-12-09 14:11:52.827','2026-12-09 14:11:52.827');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('ADVANCE','seed-advance-YF-2026-0015','1','SX-202611-000158',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'房租',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0900','9%','增值税专用发票',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2026-08-12',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'paymentDetails','2026-12-09 14:11:52.841','2026-12-09 14:11:52.841');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('ADVANCE','seed-advance-YF-2026-0016','1','SX-202611-000159',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'房租',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0600','6%','增值税专用发票',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2026-01-01',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'paymentDetails','2026-12-09 14:11:52.852','2026-12-09 14:11:52.852');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('ADVANCE','seed-advance-YF-2026-0017','1','SX-202611-000160',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'房租',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0500','5%','增值税普通发票',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2025-09-25',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'paymentDetails','2026-12-09 14:11:52.863','2026-12-09 14:11:52.863');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('ADVANCE','seed-advance-YF-2026-0018','1','SX-202611-000161',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'房租',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0900','9%','增值税专用发票',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2025-12-16',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'paymentDetails','2026-12-09 14:11:52.875','2026-12-09 14:11:52.875');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('ADVANCE','seed-advance-YF-2026-0019','1','SX-202611-000162',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'房租',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0600','6%','增值税普通发票',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2025-12-01',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'paymentDetails','2026-12-09 14:11:52.888','2026-12-09 14:11:52.888');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('ADVANCE','seed-advance-YF-2026-0020','1','SX-202611-000163',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'房租',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0900','9%','增值税专用发票',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2024-10-01',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'paymentDetails','2026-12-09 14:11:52.902','2026-12-09 14:11:52.902');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('ADVANCE','seed-advance-YF-2026-0021','1','SX-202611-000164',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'房租',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0900','9%','增值税专用发票',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2025-12-12',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'paymentDetails','2026-12-09 14:11:52.922','2026-12-09 14:11:52.922');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('ADVANCE','seed-advance-YF-2026-0022','1','SX-202611-000165',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'房租',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0500','5%','增值税普通发票',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2025-11-28',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'paymentDetails','2026-12-09 14:11:52.936','2026-12-09 14:11:52.936');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('ADVANCE','seed-voucher-036','1','SX-202611-000008',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2026-11-14',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-09 14:11:52.948','2026-12-09 14:11:52.948');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('LOAN','demo-loan-013','1',NULL,NULL,NULL,NULL,NULL,'请补充采购计划',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'周敏','门店员工',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'paymentDetails','2026-12-09 14:11:52.960','2026-12-09 14:11:52.960');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('PREAPPROVAL','demo-pre-008','1',NULL,NULL,NULL,NULL,NULL,'门店局部改造及设备更新','生活馆门店装修改造项目',NULL,'整体翻新',NULL,'门店局部改造及设备更新',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'280000.00','0.0900','9%','增值税专用发票',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-09 14:11:52.335','2026-12-09 14:11:52.335');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('PREAPPROVAL','seed-pre-SX-202611-000152','1',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'武汉XX物业管理有限公司','HT-2026-018',NULL,NULL,NULL,NULL,NULL,NULL,'武汉市洪山区XX路88号',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0900','9%',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'7200.00',NULL,NULL,NULL,NULL,NULL,NULL,'有',NULL,NULL,NULL,NULL,NULL,'2026-12-09 14:11:52.357','2026-12-09 14:11:52.357');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('PREAPPROVAL','seed-pre-SX-202611-000153','1',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'XX商业地产','HT-2025-011',NULL,NULL,NULL,NULL,NULL,NULL,'武汉市武昌区中南路XX号',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0600','6%',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2000.00',NULL,NULL,NULL,NULL,NULL,NULL,'有',NULL,NULL,NULL,NULL,NULL,'2026-12-09 14:11:52.394','2026-12-09 14:11:52.394');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('PREAPPROVAL','seed-pre-SX-202611-000154','1',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'光谷联合置业','HT-2025-077',NULL,NULL,NULL,NULL,NULL,NULL,'武汉市东湖高新区XX路6号',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0500','5%',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'5000.00',NULL,NULL,NULL,NULL,NULL,NULL,'有',NULL,NULL,NULL,NULL,NULL,'2026-12-09 14:11:52.428','2026-12-09 14:11:52.428');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('PREAPPROVAL','seed-pre-SX-202611-000155','1',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'武汉中心百货','HT-2026-033',NULL,NULL,NULL,NULL,NULL,NULL,'武汉市江汉区解放大道XX号',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0900','9%',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'8000.00',NULL,NULL,NULL,NULL,NULL,NULL,'有',NULL,NULL,NULL,NULL,NULL,'2026-12-09 14:11:52.460','2026-12-09 14:11:52.460');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('PREAPPROVAL','seed-pre-SX-202611-000156','1',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'江汉路置业','HT-2025-090',NULL,NULL,NULL,NULL,NULL,NULL,'武汉市江汉区江汉路XX号',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0900','9%',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'4000.00',NULL,NULL,NULL,NULL,NULL,NULL,'我方税务代开',NULL,NULL,NULL,NULL,NULL,'2026-12-09 14:11:52.488','2026-12-09 14:11:52.488');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('PREAPPROVAL','seed-pre-SX-202611-000157','1',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'硚口商业运营','HT-2025-099',NULL,NULL,NULL,NULL,NULL,NULL,'武汉市硚口区解放大道XX号',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0500','5%',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'7600.00',NULL,NULL,NULL,NULL,NULL,NULL,'有',NULL,NULL,NULL,NULL,NULL,'2026-12-09 14:11:52.518','2026-12-09 14:11:52.518');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('PREAPPROVAL','seed-pre-SX-202611-000158','1',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'汉阳新城物业','HT-2026-021',NULL,NULL,NULL,NULL,NULL,NULL,'武汉市汉阳区龙阳大道XX号',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0900','9%',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'9000.00',NULL,NULL,NULL,NULL,NULL,NULL,'有',NULL,NULL,NULL,NULL,NULL,'2026-12-09 14:11:52.540','2026-12-09 14:11:52.540');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('PREAPPROVAL','seed-pre-SX-202611-000159','1',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'东西湖物流园','HT-2026-007',NULL,NULL,NULL,NULL,NULL,NULL,'武汉市东西湖区吴家山XX号',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0600','6%',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'6000.00',NULL,NULL,NULL,NULL,NULL,NULL,'有',NULL,NULL,NULL,NULL,NULL,'2026-12-09 14:11:52.559','2026-12-09 14:11:52.559');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('PREAPPROVAL','seed-pre-SX-202611-000160','1',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'青山商场物业','HT-2025-065',NULL,NULL,NULL,NULL,NULL,NULL,'武汉市青山区和平大道XX号',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0500','5%',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'3000.00',NULL,NULL,NULL,NULL,NULL,NULL,'有',NULL,NULL,NULL,NULL,NULL,'2026-12-09 14:11:52.582','2026-12-09 14:11:52.582');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('PREAPPROVAL','seed-pre-SX-202611-000161','1',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'武汉南湖商业运营有限公司','HT-2025-122',NULL,NULL,NULL,NULL,NULL,NULL,'武汉市洪山区南湖大道XX号',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0900','9%',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'5200.00',NULL,NULL,NULL,NULL,NULL,NULL,'有',NULL,NULL,NULL,NULL,NULL,'2026-12-09 14:11:52.599','2026-12-09 14:11:52.599');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('PREAPPROVAL','seed-pre-SX-202611-000162','1',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'武汉新世界物业有限公司','HT-2025-129',NULL,NULL,NULL,NULL,NULL,NULL,'武汉市江岸区京汉大道XX号',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0600','6%',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'4500.00',NULL,NULL,NULL,NULL,NULL,NULL,'有',NULL,NULL,NULL,NULL,NULL,'2026-12-09 14:11:52.620','2026-12-09 14:11:52.620');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('PREAPPROVAL','seed-pre-SX-202611-000163','1',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'街道口商业管理','HT-2024-055',NULL,NULL,NULL,NULL,NULL,NULL,'武汉市洪山区珞喻路XX号',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0900','9%',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'4000.00',NULL,NULL,NULL,NULL,NULL,NULL,'有',NULL,NULL,NULL,NULL,NULL,'2026-12-09 14:11:52.639','2026-12-09 14:11:52.639');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('PREAPPROVAL','seed-pre-SX-202611-000164','1',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'武汉硚口商业管理有限公司','HT-2025-138',NULL,NULL,NULL,NULL,NULL,NULL,'武汉市硚口区宝丰一路XX号',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0900','9%',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'6800.00',NULL,NULL,NULL,NULL,NULL,NULL,'有',NULL,NULL,NULL,NULL,NULL,'2026-12-09 14:11:52.663','2026-12-09 14:11:52.663');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('PREAPPROVAL','seed-pre-SX-202611-000165','1',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'光谷新城商业运营','HT-2025-141',NULL,NULL,NULL,NULL,NULL,NULL,'武汉市东湖高新区关山大道XX号',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'0.0500','5%',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'5600.00',NULL,NULL,NULL,NULL,NULL,NULL,'有',NULL,NULL,NULL,NULL,NULL,'2026-12-09 14:11:52.688','2026-12-09 14:11:52.688');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('REIMBURSEMENT','demo-approval-112','1',NULL,NULL,NULL,NULL,'门店虫害消杀',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'卫生费','2026-11-01','2026-11-10',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'王静',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'expenseItems',NULL,'2026-12-09 14:11:52.117','2026-12-09 14:11:52.117');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('REIMBURSEMENT','demo-approval-119','1','SX-202611-000152',NULL,NULL,NULL,'洪山门店9月房租回票',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'房租','2026-09-01','2026-09-30',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'expenseItems',NULL,'2026-12-09 14:11:52.176','2026-12-09 14:11:52.176');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('REIMBURSEMENT','demo-approval-128','1',NULL,NULL,NULL,NULL,'2026年9月门店水电费',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'水电费','2026-09-01','2026-09-30',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'expenseItems',NULL,'2026-12-09 14:11:52.213','2026-12-09 14:11:52.213');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('REIMBURSEMENT','demo-approval-131','1','SX-202611-000008',NULL,NULL,NULL,'装修工程决算及验收',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2026-05-01','2026-08-30',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'expenseItems',NULL,'2026-12-09 14:11:52.249','2026-12-09 14:11:52.249');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('REIMBURSEMENT','demo-bx-124','1','SX-202611-000166',NULL,NULL,NULL,'武汉至上海客户拜访差旅费',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2026-11-19',NULL,'2026-11-19',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'武汉','上海','高铁','武汉至上海客户拜访',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'expenseItems','paymentDetails','2026-12-09 14:11:52.273','2026-12-09 14:11:52.273');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('REIMBURSEMENT','demo-bx-126','1',NULL,NULL,NULL,NULL,'冷柜维修及配件更换',NULL,NULL,NULL,NULL,'生活馆门店冷柜','冷柜维修及配件更换','武汉设备维修有限公司',NULL,'维修费',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'expenseItems','paymentDetails','2026-12-09 14:11:52.296','2026-12-09 14:11:52.296');
REPLACE INTO `feikong_document_business` (`document_type`, `document_id`, `organization_id`, `source_preapproval_no`, `source_advance_no`, `offset_amount`, `expected_return_date`, `description`, `reason`, `project_code`, `project_name`, `project_type`, `business_object`, `business_content`, `counterparty_name`, `contract_no`, `fee_type`, `expense_start_date`, `expense_end_date`, `business_start_date`, `business_end_date`, `period_text`, `address`, `channel`, `quantity`, `unit`, `unit_price`, `area_sqm`, `headcount`, `estimated_tax_inclusive_amount`, `tax_rate`, `tax_rate_text`, `invoice_type`, `invoice_required`, `invoice_count`, `origin`, `destination`, `transport_mode`, `travel_reason`, `vehicle_plate`, `fuel_card_no`, `related_person_name`, `related_person_position`, `expected_payment_date`, `receipt_date`, `recharge_amount`, `retention_amount`, `invoice_period`, `prepayment_amount`, `invoice_difference_reason`, `monthly_rent`, `monthly_property_fee`, `deposit_amount`, `rent_increase`, `payment_method`, `meter_power`, `rent_nature`, `rent_invoice`, `contract_years`, `negotiator`, `department_manager`, `item_collection_key`, `payment_collection_key`, `created_at`, `updated_at`) VALUES ('REIMBURSEMENT','seed-voucher-001','1',NULL,NULL,NULL,NULL,'办公用品报销',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'办公费','2026-11-12','2026-11-12',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'王静',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-09 14:11:52.317','2026-12-09 14:11:52.317');
REPLACE INTO `feikong_document_item` (`item_id`, `organization_id`, `document_type`, `document_id`, `item_kind`, `line_no`, `fee_type`, `item_name`, `occurred_start_date`, `occurred_end_date`, `occurred_period_text`, `invoice_no`, `invoice_code`, `invoice_type`, `invoice_date`, `check_code`, `tax_rate`, `tax_rate_text`, `amount`, `tax_amount`, `net_amount`, `quantity`, `unit`, `unit_price`, `project_name`, `supplier_name`, `memo`, `ocr_status`, `invoice_file_name`, `attachment_id`, `verify_status`, `verify_message`, `sort_order`) VALUES ('2213c6b4-1ed2-4861-936b-4dc18e2def86','1','REIMBURSEMENT','demo-bx-124','EXPENSE',0,'差旅费',NULL,NULL,NULL,'2026-11-19','INV-2026-6076',NULL,NULL,NULL,NULL,0.0600,'6%',3260.50,184.56,3075.94,1.0000,NULL,NULL,NULL,NULL,'交通及住宿',NULL,NULL,NULL,NULL,NULL,0);
REPLACE INTO `feikong_document_item` (`item_id`, `organization_id`, `document_type`, `document_id`, `item_kind`, `line_no`, `fee_type`, `item_name`, `occurred_start_date`, `occurred_end_date`, `occurred_period_text`, `invoice_no`, `invoice_code`, `invoice_type`, `invoice_date`, `check_code`, `tax_rate`, `tax_rate_text`, `amount`, `tax_amount`, `net_amount`, `quantity`, `unit`, `unit_price`, `project_name`, `supplier_name`, `memo`, `ocr_status`, `invoice_file_name`, `attachment_id`, `verify_status`, `verify_message`, `sort_order`) VALUES ('837fb488-43e6-4e43-bb71-bd0eb6b7311f','1','REIMBURSEMENT','demo-approval-112','EXPENSE',0,'卫生费',NULL,'2026-11-01','2026-11-10','2026-11-01 ~ 2026-11-10','0091',NULL,NULL,NULL,NULL,0.0000,'0%',800.00,0.00,800.00,1.0000,NULL,NULL,NULL,NULL,'门店虫害消杀',NULL,NULL,NULL,NULL,NULL,0);
REPLACE INTO `feikong_document_item` (`item_id`, `organization_id`, `document_type`, `document_id`, `item_kind`, `line_no`, `fee_type`, `item_name`, `occurred_start_date`, `occurred_end_date`, `occurred_period_text`, `invoice_no`, `invoice_code`, `invoice_type`, `invoice_date`, `check_code`, `tax_rate`, `tax_rate_text`, `amount`, `tax_amount`, `net_amount`, `quantity`, `unit`, `unit_price`, `project_name`, `supplier_name`, `memo`, `ocr_status`, `invoice_file_name`, `attachment_id`, `verify_status`, `verify_message`, `sort_order`) VALUES ('910076f9-d1f6-4fe4-a8aa-132baca63727','1','REIMBURSEMENT','demo-approval-119','EXPENSE',0,'房租',NULL,'2026-09-01','2026-09-30','2026-09-01 ~ 2026-09-30','0188',NULL,NULL,NULL,NULL,0.0900,'9%',43200.00,3566.97,39633.03,1.0000,NULL,NULL,NULL,NULL,'洪山门店9月房租回票',NULL,NULL,NULL,NULL,NULL,0);
REPLACE INTO `feikong_document_item` (`item_id`, `organization_id`, `document_type`, `document_id`, `item_kind`, `line_no`, `fee_type`, `item_name`, `occurred_start_date`, `occurred_end_date`, `occurred_period_text`, `invoice_no`, `invoice_code`, `invoice_type`, `invoice_date`, `check_code`, `tax_rate`, `tax_rate_text`, `amount`, `tax_amount`, `net_amount`, `quantity`, `unit`, `unit_price`, `project_name`, `supplier_name`, `memo`, `ocr_status`, `invoice_file_name`, `attachment_id`, `verify_status`, `verify_message`, `sort_order`) VALUES ('9cb0c108-69c0-4ac2-a9ac-300b69928f46','1','REIMBURSEMENT','demo-approval-128','EXPENSE',0,'水电费',NULL,'2026-09-01','2026-09-30','2026-09-01 ~ 2026-09-30','0266',NULL,NULL,NULL,NULL,0.0900,'9%',12800.00,1056.88,11743.12,1.0000,NULL,NULL,NULL,NULL,'2026年9月门店水电费',NULL,NULL,NULL,NULL,NULL,0);
REPLACE INTO `feikong_document_item` (`item_id`, `organization_id`, `document_type`, `document_id`, `item_kind`, `line_no`, `fee_type`, `item_name`, `occurred_start_date`, `occurred_end_date`, `occurred_period_text`, `invoice_no`, `invoice_code`, `invoice_type`, `invoice_date`, `check_code`, `tax_rate`, `tax_rate_text`, `amount`, `tax_amount`, `net_amount`, `quantity`, `unit`, `unit_price`, `project_name`, `supplier_name`, `memo`, `ocr_status`, `invoice_file_name`, `attachment_id`, `verify_status`, `verify_message`, `sort_order`) VALUES ('a90090dd-d5ef-42b8-85e6-8716a1ea3257','1','REIMBURSEMENT','demo-bx-126','EXPENSE',0,'维修费',NULL,NULL,NULL,'2026-11-20','INV-2026-6128',NULL,NULL,NULL,NULL,0.0600,'6%',5680.00,321.51,5358.49,1.0000,NULL,NULL,NULL,NULL,'冷柜维修',NULL,NULL,NULL,NULL,NULL,0);
REPLACE INTO `feikong_document_item` (`item_id`, `organization_id`, `document_type`, `document_id`, `item_kind`, `line_no`, `fee_type`, `item_name`, `occurred_start_date`, `occurred_end_date`, `occurred_period_text`, `invoice_no`, `invoice_code`, `invoice_type`, `invoice_date`, `check_code`, `tax_rate`, `tax_rate_text`, `amount`, `tax_amount`, `net_amount`, `quantity`, `unit`, `unit_price`, `project_name`, `supplier_name`, `memo`, `ocr_status`, `invoice_file_name`, `attachment_id`, `verify_status`, `verify_message`, `sort_order`) VALUES ('e2339a25-6ddb-49c7-995f-fed216ca7973','1','REIMBURSEMENT','demo-approval-131','EXPENSE',0,'工程决算',NULL,'2026-05-01','2026-08-30','2026-05-01 ~ 2026-08-30','0312',NULL,NULL,NULL,NULL,0.0900,'9%',226000.00,18660.55,207339.45,1.0000,NULL,NULL,NULL,NULL,'装修工程决算',NULL,NULL,NULL,NULL,NULL,0);
REPLACE INTO `feikong_payment_detail` (`payment_id`, `organization_id`, `document_type`, `document_id`, `line_no`, `payee_name`, `bank_name`, `bank_account`, `amount`, `invoice_required`, `invoice_count`, `memo`) VALUES ('1df595a4-b41d-452d-8dd4-76d26d13955f','1','ADVANCE','seed-advance-YF-2026-0015',0,'汉阳新城物业',NULL,'6225 8810 **** 5533',54000.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`, `organization_id`, `document_type`, `document_id`, `line_no`, `payee_name`, `bank_name`, `bank_account`, `amount`, `invoice_required`, `invoice_count`, `memo`) VALUES ('225ce246-34d3-440d-890b-1456c0c824b2','1','ADVANCE','demo-advance-021',0,'武汉装修工程有限公司',NULL,'622202******3101',84000.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`, `organization_id`, `document_type`, `document_id`, `line_no`, `payee_name`, `bank_name`, `bank_account`, `amount`, `invoice_required`, `invoice_count`, `memo`) VALUES ('30afc11c-791f-4a9d-9918-27b652796a47','1','ADVANCE','seed-advance-YF-2026-0016',0,'东西湖物流园',NULL,'6225 8810 **** 3310',36000.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`, `organization_id`, `document_type`, `document_id`, `line_no`, `payee_name`, `bank_name`, `bank_account`, `amount`, `invoice_required`, `invoice_count`, `memo`) VALUES ('324c0a08-de4c-452a-868e-ef70a209f43d','1','ADVANCE','seed-advance-YF-2026-0012',0,'武汉中心百货',NULL,'6225 8810 **** 2201',44000.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`, `organization_id`, `document_type`, `document_id`, `line_no`, `payee_name`, `bank_name`, `bank_account`, `amount`, `invoice_required`, `invoice_count`, `memo`) VALUES ('3cb1f11a-812c-42bd-a5eb-70edca9df1cb','1','ADVANCE','seed-advance-YF-2026-0008',0,'XX商业地产',NULL,'6225 8810 **** 1688',12000.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`, `organization_id`, `document_type`, `document_id`, `line_no`, `payee_name`, `bank_name`, `bank_account`, `amount`, `invoice_required`, `invoice_count`, `memo`) VALUES ('4012e9f6-6686-4666-9e58-12c1703bea5b','1','REIMBURSEMENT','demo-bx-124',0,'上海交通服务有限公司',NULL,'622202******8061',3260.50,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`, `organization_id`, `document_type`, `document_id`, `line_no`, `payee_name`, `bank_name`, `bank_account`, `amount`, `invoice_required`, `invoice_count`, `memo`) VALUES ('5a3c400f-a9c9-43fb-9b54-b54adaa793f4','1','ADVANCE','seed-advance-YF-2026-0022',0,'光谷新城商业运营',NULL,'6225 8810 **** 7822',33600.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`, `organization_id`, `document_type`, `document_id`, `line_no`, `payee_name`, `bank_name`, `bank_account`, `amount`, `invoice_required`, `invoice_count`, `memo`) VALUES ('604ea58c-6a52-4436-81c6-899bb4f2005c','1','LOAN','demo-loan-013',0,'周敏（个人）',NULL,'622202******8013',3000.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`, `organization_id`, `document_type`, `document_id`, `line_no`, `payee_name`, `bank_name`, `bank_account`, `amount`, `invoice_required`, `invoice_count`, `memo`) VALUES ('9923f4ae-a76f-435f-9f46-37fe9bc5233a','1','ADVANCE','seed-advance-YF-2026-0019',0,'武汉新世界物业有限公司',NULL,'6225 8810 **** 4622',27000.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`, `organization_id`, `document_type`, `document_id`, `line_no`, `payee_name`, `bank_name`, `bank_account`, `amount`, `invoice_required`, `invoice_count`, `memo`) VALUES ('a33d2646-28ae-421e-80f5-735c41368fec','1','ADVANCE','seed-advance-YF-2026-0018',0,'武汉南湖商业运营有限公司',NULL,'6225 8810 **** 6418',31200.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`, `organization_id`, `document_type`, `document_id`, `line_no`, `payee_name`, `bank_name`, `bank_account`, `amount`, `invoice_required`, `invoice_count`, `memo`) VALUES ('aa93af93-174b-4925-97ae-ecf6ba0b5a0c','1','ADVANCE','seed-advance-YF-2026-0007',0,'武汉XX物业管理有限公司',NULL,'6225 8810 **** 3668',43200.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`, `organization_id`, `document_type`, `document_id`, `line_no`, `payee_name`, `bank_name`, `bank_account`, `amount`, `invoice_required`, `invoice_count`, `memo`) VALUES ('ab8ae656-d2db-4cb2-953f-2085c78e9938','1','ADVANCE','seed-advance-YF-2026-0021',0,'武汉硚口商业管理有限公司',NULL,'6225 8810 **** 6138',40800.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`, `organization_id`, `document_type`, `document_id`, `line_no`, `payee_name`, `bank_name`, `bank_account`, `amount`, `invoice_required`, `invoice_count`, `memo`) VALUES ('b98f56bf-1845-44c8-ab7e-cb275e3f0c76','1','ADVANCE','seed-advance-YF-2026-0020',0,'街道口商业管理',NULL,'6225 8810 **** 8200',48000.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`, `organization_id`, `document_type`, `document_id`, `line_no`, `payee_name`, `bank_name`, `bank_account`, `amount`, `invoice_required`, `invoice_count`, `memo`) VALUES ('bd4a34b0-6ce4-4a18-9586-116b21922cf4','1','ADVANCE','seed-advance-YF-2026-0017',0,'青山商场物业',NULL,'6225 8810 **** 7510',18000.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`, `organization_id`, `document_type`, `document_id`, `line_no`, `payee_name`, `bank_name`, `bank_account`, `amount`, `invoice_required`, `invoice_count`, `memo`) VALUES ('cbb22c4a-3a13-4522-a9cb-82da3e6a4afe','1','ADVANCE','seed-advance-YF-2026-0014',0,'硚口商业运营',NULL,'6225 8810 **** 4411',22800.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`, `organization_id`, `document_type`, `document_id`, `line_no`, `payee_name`, `bank_name`, `bank_account`, `amount`, `invoice_required`, `invoice_count`, `memo`) VALUES ('cd5f2a7c-5d8d-4b03-8eec-1deccea89855','1','ADVANCE','seed-advance-YF-2026-0009',0,'光谷联合置业',NULL,'6225 8810 **** 6088',30000.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`, `organization_id`, `document_type`, `document_id`, `line_no`, `payee_name`, `bank_name`, `bank_account`, `amount`, `invoice_required`, `invoice_count`, `memo`) VALUES ('d182eb63-02e9-4a59-9e7f-dc8a1005b8b1','1','REIMBURSEMENT','demo-bx-126',0,'武汉设备维修有限公司',NULL,'62258810****3668',5680.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`, `organization_id`, `document_type`, `document_id`, `line_no`, `payee_name`, `bank_name`, `bank_account`, `amount`, `invoice_required`, `invoice_count`, `memo`) VALUES ('d889c6a4-fd10-4b9b-82b6-9fde3c076206','1','ADVANCE','demo-approval-042',0,'武汉威信达装饰工程有限公司',NULL,'6225 **** 1200',80000.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`, `organization_id`, `document_type`, `document_id`, `line_no`, `payee_name`, `bank_name`, `bank_account`, `amount`, `invoice_required`, `invoice_count`, `memo`) VALUES ('ef651ffa-b3f4-4298-afc2-f98dc2167c46','1','ADVANCE','seed-advance-YF-2026-0013',0,'江汉路置业',NULL,'6225 8810 **** 9090',24000.00,0,NULL,NULL);




REPLACE INTO `feikong_document_business` (`document_type`,`document_id`,`organization_id`,`travel_reason`,`origin`,`destination`,`transport_mode`,`period_text`,`business_start_date`,`estimated_tax_inclusive_amount`) VALUES ('PREAPPROVAL','demo-pre-travel-001','1','客户拜访','武汉','上海','高铁','2026-11-19','2026-11-19',3260.50);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','demo-pre-008','renovationEstimate','NUMBER','280000',1);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','demo-pre-008','renovationInvoiceType','TEXT','增值税专用发票',2);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','demo-pre-008','renovationTaxRate','TEXT','9%',0);






































































































-- 删除旧测试表单字段，避免旧 key 在重新装载后残留并混入详情数据。
DELETE FROM feikong_document_attribute WHERE
  (document_type='PREAPPROVAL' AND document_id IN ('seed-pre-SX-202611-000152','seed-pre-SX-202611-000153','seed-pre-SX-202611-000154','seed-pre-SX-202611-000155','seed-pre-SX-202611-000156','seed-pre-SX-202611-000157','seed-pre-SX-202611-000158','seed-pre-SX-202611-000159','seed-pre-SX-202611-000160','seed-pre-SX-202611-000161','seed-pre-SX-202611-000162','seed-pre-SX-202611-000163','seed-pre-SX-202611-000164','seed-pre-SX-202611-000165'))
  OR (document_type='ADVANCE' AND document_id='demo-advance-021' AND field_key IN ('expectedReturnDate','reason'))
  OR (document_type='ADVANCE' AND document_id='demo-approval-042' AND field_key='reason')
  OR (document_type='LOAN' AND document_id='demo-loan-013' AND field_key='expectedReturnDate')
  OR (document_type='REIMBURSEMENT' AND document_id='demo-approval-119' AND field_key='sourceAdvanceDocumentNo')
  OR (document_type='REIMBURSEMENT' AND document_id='demo-approval-128' AND field_key='projectCode')
  OR (document_type='REIMBURSEMENT' AND document_id='demo-approval-131' AND field_key IN ('offsetAmount','sourceAdvanceDocumentNo'));
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000152','lessor','TEXT','武汉XX物业管理有限公司',0);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000152','payeeName1','TEXT','武汉XX物业管理有限公司',1);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000152','landlordBankAccount','TEXT','6225 8810 **** 3668',2);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000152','payeeBank1','TEXT','6225 8810 **** 3668',3);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000152','propertyAddress','TEXT','武汉市洪山区XX路88号',4);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000152','rentAddress','TEXT','武汉市洪山区XX路88号',5);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000152','invoiceReturn1','TEXT','是',6);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000152','invoiceCount1','NUMBER','1',7);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000152','rentInvoiceType','TEXT','增值税专用发票',8);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000152','rentTaxRate','TEXT','9%',9);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000152','rentDepartment','TEXT','发展部',10);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000153','lessor','TEXT','XX商业地产',0);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000153','payeeName1','TEXT','XX商业地产',1);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000153','landlordBankAccount','TEXT','6225 8810 **** 1688',2);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000153','payeeBank1','TEXT','6225 8810 **** 1688',3);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000153','propertyAddress','TEXT','武汉市武昌区中南路XX号',4);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000153','rentAddress','TEXT','武汉市武昌区中南路XX号',5);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000153','invoiceReturn1','TEXT','是',6);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000153','invoiceCount1','NUMBER','1',7);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000153','rentInvoiceType','TEXT','增值税专用发票',8);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000153','rentTaxRate','TEXT','6%',9);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000153','rentDepartment','TEXT','发展部',10);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000154','lessor','TEXT','光谷联合置业',0);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000154','payeeName1','TEXT','光谷联合置业',1);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000154','landlordBankAccount','TEXT','6225 8810 **** 6088',2);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000154','payeeBank1','TEXT','6225 8810 **** 6088',3);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000154','propertyAddress','TEXT','武汉市东湖高新区XX路6号',4);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000154','rentAddress','TEXT','武汉市东湖高新区XX路6号',5);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000154','invoiceReturn1','TEXT','是',6);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000154','invoiceCount1','NUMBER','1',7);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000154','rentInvoiceType','TEXT','增值税普通发票',8);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000154','rentTaxRate','TEXT','5%',9);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000154','rentDepartment','TEXT','发展部',10);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000155','lessor','TEXT','武汉中心百货',0);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000155','payeeName1','TEXT','武汉中心百货',1);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000155','landlordBankAccount','TEXT','6225 8810 **** 2201',2);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000155','payeeBank1','TEXT','6225 8810 **** 2201',3);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000155','propertyAddress','TEXT','武汉市江汉区解放大道XX号',4);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000155','rentAddress','TEXT','武汉市江汉区解放大道XX号',5);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000155','invoiceReturn1','TEXT','是',6);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000155','invoiceCount1','NUMBER','1',7);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000155','rentInvoiceType','TEXT','增值税专用发票',8);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000155','rentTaxRate','TEXT','9%',9);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000155','rentDepartment','TEXT','营运部',10);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000156','lessor','TEXT','江汉路置业',0);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000156','payeeName1','TEXT','江汉路置业',1);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000156','landlordBankAccount','TEXT','6225 8810 **** 9090',2);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000156','payeeBank1','TEXT','6225 8810 **** 9090',3);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000156','propertyAddress','TEXT','武汉市江汉区江汉路XX号',4);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000156','rentAddress','TEXT','武汉市江汉区江汉路XX号',5);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000156','invoiceReturn1','TEXT','是',6);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000156','invoiceCount1','NUMBER','1',7);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000156','rentInvoiceType','TEXT','税务代开（我方承担税费）',8);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000156','rentTaxRate','TEXT','9%',9);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000156','rentDepartment','TEXT','营运部',10);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000157','lessor','TEXT','硚口商业运营',0);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000157','payeeName1','TEXT','硚口商业运营',1);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000157','landlordBankAccount','TEXT','6225 8810 **** 4411',2);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000157','payeeBank1','TEXT','6225 8810 **** 4411',3);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000157','propertyAddress','TEXT','武汉市硚口区解放大道XX号',4);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000157','rentAddress','TEXT','武汉市硚口区解放大道XX号',5);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000157','invoiceReturn1','TEXT','是',6);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000157','invoiceCount1','NUMBER','1',7);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000157','rentInvoiceType','TEXT','增值税普通发票',8);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000157','rentTaxRate','TEXT','5%',9);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000157','rentDepartment','TEXT','发展部',10);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000158','lessor','TEXT','汉阳新城物业',0);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000158','payeeName1','TEXT','汉阳新城物业',1);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000158','landlordBankAccount','TEXT','6225 8810 **** 5533',2);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000158','payeeBank1','TEXT','6225 8810 **** 5533',3);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000158','propertyAddress','TEXT','武汉市汉阳区龙阳大道XX号',4);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000158','rentAddress','TEXT','武汉市汉阳区龙阳大道XX号',5);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000158','invoiceReturn1','TEXT','是',6);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000158','invoiceCount1','NUMBER','1',7);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000158','rentInvoiceType','TEXT','增值税专用发票',8);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000158','rentTaxRate','TEXT','9%',9);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000158','rentDepartment','TEXT','发展部',10);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000159','lessor','TEXT','东西湖物流园',0);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000159','payeeName1','TEXT','东西湖物流园',1);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000159','landlordBankAccount','TEXT','6225 8810 **** 3310',2);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000159','payeeBank1','TEXT','6225 8810 **** 3310',3);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000159','propertyAddress','TEXT','武汉市东西湖区吴家山XX号',4);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000159','rentAddress','TEXT','武汉市东西湖区吴家山XX号',5);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000159','invoiceReturn1','TEXT','是',6);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000159','invoiceCount1','NUMBER','1',7);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000159','rentInvoiceType','TEXT','增值税专用发票',8);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000159','rentTaxRate','TEXT','6%',9);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000159','rentDepartment','TEXT','仓储部',10);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000160','lessor','TEXT','青山商场物业',0);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000160','payeeName1','TEXT','青山商场物业',1);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000160','landlordBankAccount','TEXT','6225 8810 **** 7510',2);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000160','payeeBank1','TEXT','6225 8810 **** 7510',3);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000160','propertyAddress','TEXT','武汉市青山区和平大道XX号',4);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000160','rentAddress','TEXT','武汉市青山区和平大道XX号',5);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000160','invoiceReturn1','TEXT','是',6);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000160','invoiceCount1','NUMBER','1',7);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000160','rentInvoiceType','TEXT','增值税普通发票',8);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000160','rentTaxRate','TEXT','5%',9);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000160','rentDepartment','TEXT','发展部',10);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000161','lessor','TEXT','武汉南湖商业运营有限公司',0);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000161','payeeName1','TEXT','武汉南湖商业运营有限公司',1);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000161','landlordBankAccount','TEXT','6225 8810 **** 6418',2);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000161','payeeBank1','TEXT','6225 8810 **** 6418',3);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000161','propertyAddress','TEXT','武汉市洪山区南湖大道XX号',4);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000161','rentAddress','TEXT','武汉市洪山区南湖大道XX号',5);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000161','invoiceReturn1','TEXT','是',6);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000161','invoiceCount1','NUMBER','1',7);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000161','rentInvoiceType','TEXT','增值税专用发票',8);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000161','rentTaxRate','TEXT','9%',9);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000161','rentDepartment','TEXT','营运部',10);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000162','lessor','TEXT','武汉新世界物业有限公司',0);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000162','payeeName1','TEXT','武汉新世界物业有限公司',1);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000162','landlordBankAccount','TEXT','6225 8810 **** 4622',2);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000162','payeeBank1','TEXT','6225 8810 **** 4622',3);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000162','propertyAddress','TEXT','武汉市江岸区京汉大道XX号',4);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000162','rentAddress','TEXT','武汉市江岸区京汉大道XX号',5);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000162','invoiceReturn1','TEXT','是',6);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000162','invoiceCount1','NUMBER','1',7);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000162','rentInvoiceType','TEXT','增值税普通发票',8);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000162','rentTaxRate','TEXT','6%',9);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000162','rentDepartment','TEXT','营运部',10);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000163','lessor','TEXT','街道口商业管理',0);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000163','payeeName1','TEXT','街道口商业管理',1);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000163','landlordBankAccount','TEXT','6225 8810 **** 8200',2);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000163','payeeBank1','TEXT','6225 8810 **** 8200',3);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000163','propertyAddress','TEXT','武汉市洪山区珞喻路XX号',4);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000163','rentAddress','TEXT','武汉市洪山区珞喻路XX号',5);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000163','invoiceReturn1','TEXT','是',6);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000163','invoiceCount1','NUMBER','1',7);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000163','rentInvoiceType','TEXT','增值税专用发票',8);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000163','rentTaxRate','TEXT','9%',9);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000163','rentDepartment','TEXT','发展部',10);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000164','lessor','TEXT','武汉硚口商业管理有限公司',0);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000164','payeeName1','TEXT','武汉硚口商业管理有限公司',1);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000164','landlordBankAccount','TEXT','6225 8810 **** 6138',2);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000164','payeeBank1','TEXT','6225 8810 **** 6138',3);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000164','propertyAddress','TEXT','武汉市硚口区宝丰一路XX号',4);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000164','rentAddress','TEXT','武汉市硚口区宝丰一路XX号',5);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000164','invoiceReturn1','TEXT','是',6);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000164','invoiceCount1','NUMBER','1',7);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000164','rentInvoiceType','TEXT','增值税专用发票',8);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000164','rentTaxRate','TEXT','9%',9);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000164','rentDepartment','TEXT','营运部',10);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000165','lessor','TEXT','光谷新城商业运营',0);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000165','payeeName1','TEXT','光谷新城商业运营',1);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000165','landlordBankAccount','TEXT','6225 8810 **** 7822',2);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000165','payeeBank1','TEXT','6225 8810 **** 7822',3);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000165','propertyAddress','TEXT','武汉市东湖高新区关山大道XX号',4);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000165','rentAddress','TEXT','武汉市东湖高新区关山大道XX号',5);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000165','invoiceReturn1','TEXT','是',6);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000165','invoiceCount1','NUMBER','1',7);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000165','rentInvoiceType','TEXT','增值税普通发票',8);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000165','rentTaxRate','TEXT','5%',9);
REPLACE INTO `feikong_document_attribute` (`organization_id`, `document_type`, `document_id`, `field_key`, `value_type`, `value_text`, `sort_order`) VALUES ('1','PREAPPROVAL','seed-pre-SX-202611-000165','rentDepartment','TEXT','发展部',10);
REPLACE INTO `feikong_document_attribute` (`organization_id`,`document_type`,`document_id`,`field_key`,`value_type`,`value_text`,`sort_order`) VALUES ('1','LOAN','demo-loan-013','borrowerDepartment','TEXT','门店拓展部',0);

-- 当前单据配置要求付款明细的演示记录。
REPLACE INTO `feikong_payment_detail` (`payment_id`,`organization_id`,`document_type`,`document_id`,`line_no`,`payee_name`,`bank_name`,`bank_account`,`amount`,`invoice_required`,`invoice_count`,`memo`) VALUES ('pay-demo-approval-112','1','REIMBURSEMENT','demo-approval-112',0,'王静',NULL,'6222 **** 0021',800.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`,`organization_id`,`document_type`,`document_id`,`line_no`,`payee_name`,`bank_name`,`bank_account`,`amount`,`invoice_required`,`invoice_count`,`memo`) VALUES ('pay-demo-approval-128','1','REIMBURSEMENT','demo-approval-128',0,'武汉市电力公司',NULL,'6222 **** 0021',12800.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`,`organization_id`,`document_type`,`document_id`,`line_no`,`payee_name`,`bank_name`,`bank_account`,`amount`,`invoice_required`,`invoice_count`,`memo`) VALUES ('pay-demo-approval-131','1','REIMBURSEMENT','demo-approval-131',0,'武汉威信达装饰工程有限公司',NULL,'6225 **** 1200',226000.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`,`organization_id`,`document_type`,`document_id`,`line_no`,`payee_name`,`bank_name`,`bank_account`,`amount`,`invoice_required`,`invoice_count`,`memo`) VALUES ('pay-seed-voucher-001','1','REIMBURSEMENT','seed-voucher-001',0,'王静',NULL,'6222 **** 0021',860.00,0,NULL,NULL);
REPLACE INTO `feikong_payment_detail` (`payment_id`,`organization_id`,`document_type`,`document_id`,`line_no`,`payee_name`,`bank_name`,`bank_account`,`amount`,`invoice_required`,`invoice_count`,`memo`) VALUES ('pay-seed-voucher-036','1','ADVANCE','seed-voucher-036',0,'武汉威信达装饰工程有限公司',NULL,'6225 **** 1200',120000.00,0,NULL,NULL);
INSERT INTO feikong_approval_instance(instance_id,organization_id,document_type,document_id,flow_key,flow_version_id,current_step,status,created_at,completed_at) VALUES
('seed-instance-demo-pre-008','1','PREAPPROVAL','demo-pre-008','engineering-preapproval',1,2,'COMPLETED','2026-11-01 09:00:00','2026-11-26 10:00:00'),
('seed-instance-demo-bx-126','1','REIMBURSEMENT','demo-bx-126','repair',1,0,'CANCELLED','2026-11-01 09:00:00','2026-11-26 10:00:00'),
('seed-instance-demo-bx-124','1','REIMBURSEMENT','demo-bx-124','travel',1,0,'ACTIVE','2026-11-01 09:00:00',NULL),
('seed-instance-demo-advance-021','1','ADVANCE','demo-advance-021','engineering-advance',1,1,'ACTIVE','2026-11-01 09:00:00',NULL),
('seed-instance-demo-loan-013','1','LOAN','demo-loan-013','personal-loan',1,0,'RETURNED','2026-11-01 09:00:00','2026-11-26 10:00:00'),
('seed-instance-demo-approval-128','1','REIMBURSEMENT','demo-approval-128','water',1,0,'ACTIVE','2026-11-01 09:00:00',NULL),
('seed-instance-demo-approval-131','1','REIMBURSEMENT','demo-approval-131','engineering-settlement',1,2,'ACTIVE','2026-11-01 09:00:00',NULL),
('seed-instance-demo-approval-042','1','ADVANCE','demo-approval-042','engineering-advance',1,0,'ACTIVE','2026-11-01 09:00:00',NULL),
('seed-instance-demo-approval-112','1','REIMBURSEMENT','demo-approval-112','generic-reimbursement',1,2,'COMPLETED','2026-11-01 09:00:00','2026-11-26 10:00:00'),
('seed-instance-demo-approval-119','1','REIMBURSEMENT','demo-approval-119','rent-invoice',1,2,'COMPLETED','2026-11-01 09:00:00','2026-11-26 10:00:00'),
('seed-instance-seed-voucher-001','1','REIMBURSEMENT','seed-voucher-001','generic-reimbursement',1,2,'COMPLETED','2026-11-01 09:00:00','2026-11-26 10:00:00'),
('seed-instance-seed-voucher-036','1','ADVANCE','seed-voucher-036','engineering-advance',1,2,'COMPLETED','2026-11-01 09:00:00','2026-11-26 10:00:00')
ON DUPLICATE KEY UPDATE flow_key=VALUES(flow_key),flow_version_id=VALUES(flow_version_id),current_step=VALUES(current_step),status=VALUES(status),created_at=VALUES(created_at),completed_at=VALUES(completed_at);
-- 审批实例步骤快照（重新导入演示数据时先清理）

INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('0831f8ad-2808-4a4f-8f5a-fa2416f3b489','seed-instance-demo-approval-131',2,'seed-node-3','财务核算会计','APPROVER',NULL,NULL,NULL,'role-finance-accountant','财务核算会计');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('145c1fc5-fbe0-4f26-a03c-6507dbe8d6a1','seed-instance-demo-advance-021',0,'seed-node-1','店长审批','APPROVER',NULL,NULL,NULL,'role-store-manager','店长');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('1de94f86-a7cf-41eb-a295-ae47aeb48083','seed-instance-demo-approval-131',1,'seed-node-2','部门负责人','APPROVER',NULL,NULL,NULL,'role-department-head','部门负责人');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('1e3e6394-f954-4ff7-89de-cf7e7b94f48b','seed-instance-demo-approval-128',2,'seed-node-3','财务经理助理','APPROVER',NULL,NULL,NULL,'role-finance-manager-assistant','财务经理助理');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('1f15903d-8834-45f5-9c61-7a752dc66b10','seed-instance-demo-approval-119',2,'seed-node-3','出纳付款','APPROVER',NULL,NULL,NULL,'role-cashier','出纳付款');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('22214b9e-c886-4f96-85ee-4360df3d5094','seed-instance-demo-approval-128',0,'seed-node-1','区域经理','APPROVER',NULL,NULL,NULL,'role-area-manager','区域经理');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('28bce8fc-cf62-4bf7-a038-7251ddfb87cc','seed-instance-demo-approval-131',0,'seed-node-1','门店工程装修','APPROVER',NULL,NULL,NULL,'role-renovation','门店工程装修');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('2f8d7b64-76ef-4cfe-8a5d-09e8214ebb4f','seed-instance-seed-voucher-001',0,'seed-node-1','店长审批','APPROVER',NULL,NULL,NULL,'role-store-manager','店长');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('35d329c1-da40-4462-956d-59856eacb86d','seed-instance-seed-voucher-036',0,'seed-node-1','店长审批','APPROVER',NULL,NULL,NULL,'role-store-manager','店长');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('3a2359c7-20b6-4868-ac34-cb6bafc060e3','seed-instance-demo-approval-128',1,'seed-node-2','财务核算会计','APPROVER',NULL,NULL,NULL,'role-finance-accountant','财务核算会计');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('3ce12b05-fa3d-4330-af5f-b36a649a6a5f','seed-instance-demo-advance-021',1,'seed-node-2','财务复核','APPROVER',NULL,NULL,NULL,'role-finance-reviewer','财务复核');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('3fd6a4f6-aca9-48a9-a09a-3653c0733dda','seed-instance-demo-approval-119',1,'seed-node-2','财务复核','APPROVER',NULL,NULL,NULL,'role-finance-reviewer','财务复核');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('40bd263c-df3b-4788-b4f6-37b6d9ee0494','seed-instance-seed-voucher-001',1,'seed-node-2','财务复核','APPROVER',NULL,NULL,NULL,'role-finance-reviewer','财务复核');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('4f8a0bb4-8652-4f2c-bc3a-e72407966a57','seed-instance-demo-pre-008',1,'seed-node-2','财务复核','APPROVER',NULL,NULL,NULL,'role-finance-reviewer','财务复核');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('52ec292c-3ba1-40ca-838c-7726ee964570','seed-instance-demo-approval-119',0,'seed-node-1','店长审批','APPROVER',NULL,NULL,NULL,'role-store-manager','店长');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('5a9fbebe-f759-4405-8d91-e0b5d491d363','seed-instance-seed-voucher-036',2,'seed-node-3','出纳付款','APPROVER',NULL,NULL,NULL,'role-cashier','出纳付款');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('690cbcc4-8013-48fd-8114-eff7735c7a02','seed-instance-demo-bx-126',1,'seed-node-2','财务复核','APPROVER',NULL,NULL,NULL,'role-finance-reviewer','财务复核');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('6ac3d4ab-0ea2-484b-b4b3-9a300ee8a28e','seed-instance-demo-approval-131',3,'seed-node-4','财务总监','APPROVER',NULL,NULL,NULL,'role-finance-director','财务总监');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('6b22d690-7863-47a2-9f60-7417e80a9ebf','seed-instance-demo-bx-126',2,'seed-node-3','出纳付款','APPROVER',NULL,NULL,NULL,'role-cashier','出纳付款');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('6f949370-5f75-4e4a-99c7-3b946ebb0fac','seed-instance-demo-approval-112',1,'seed-node-2','财务复核','APPROVER',NULL,NULL,NULL,'role-finance-reviewer','财务复核');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('7f85895d-187d-4bde-b5fa-8c3f72e47d12','seed-instance-demo-bx-124',1,'seed-node-2','财务复核','APPROVER',NULL,NULL,NULL,'role-finance-reviewer','财务复核');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('8463e8f6-9459-494a-86c7-4769f8b79f98','seed-instance-demo-approval-042',0,'seed-node-1','门店工程装修','APPROVER',NULL,NULL,NULL,'role-renovation','门店工程装修');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('8beb3ed7-7f73-4192-a5ac-9c1c9105455c','seed-instance-demo-approval-042',3,'seed-node-4','财务总监','APPROVER',NULL,NULL,NULL,'role-finance-director','财务总监');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('92bc4105-41a0-4187-a8d0-df2c9862ce04','seed-instance-demo-bx-124',0,'seed-node-1','店长审批','APPROVER',NULL,NULL,NULL,'role-store-manager','店长');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('a8c3229b-a97d-4cda-9cc3-e75e854e0423','seed-instance-demo-bx-126',0,'seed-node-1','店长审批','APPROVER',NULL,NULL,NULL,'role-store-manager','店长');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('b471ecf6-e114-4f00-8d08-a161cd7e785e','seed-instance-demo-advance-021',2,'seed-node-3','出纳付款','APPROVER',NULL,NULL,NULL,'role-cashier','出纳付款');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('bc002a93-9426-4f7f-9807-1f1dd807beef','seed-instance-demo-loan-013',1,'seed-node-2','财务复核','APPROVER',NULL,NULL,NULL,'role-finance-reviewer','财务复核');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('be1b7021-7564-47f2-b441-c9ad1807dd5a','seed-instance-seed-voucher-036',1,'seed-node-2','财务复核','APPROVER',NULL,NULL,NULL,'role-finance-reviewer','财务复核');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('c20fb8dd-f054-40d6-b261-f1b157022001','seed-instance-demo-approval-042',2,'seed-node-3','财务核算会计','APPROVER',NULL,NULL,NULL,'role-finance-accountant','财务核算会计');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('d53e3ca5-aa1f-4106-a114-65afb95d2531','seed-instance-demo-approval-112',2,'seed-node-3','出纳付款','APPROVER',NULL,NULL,NULL,'role-cashier','出纳付款');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('da0accf5-8609-4972-9760-c41ccbaf946b','seed-instance-demo-approval-042',1,'seed-node-2','部门负责人','APPROVER',NULL,NULL,NULL,'role-department-head','部门负责人');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('e3f4c6ae-11bc-45bf-bb12-1351a53236f2','seed-instance-demo-bx-124',2,'seed-node-3','出纳付款','APPROVER',NULL,NULL,NULL,'role-cashier','出纳付款');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('e845b365-e45f-4895-b031-8549ae281a10','seed-instance-demo-loan-013',0,'seed-node-1','店长审批','APPROVER',NULL,NULL,NULL,'role-store-manager','店长');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('e9ef6a80-e0ac-48dc-9b1d-60d637cbc4bd','seed-instance-seed-voucher-001',2,'seed-node-3','出纳付款','APPROVER',NULL,NULL,NULL,'role-cashier','出纳付款');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('ea0184a5-807f-49e9-8502-7e52f2a5993f','seed-instance-demo-loan-013',2,'seed-node-3','出纳付款','APPROVER',NULL,NULL,NULL,'role-cashier','出纳付款');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('ebb5bbf8-59a6-4b6a-8e3d-528e263d3b41','seed-instance-demo-approval-112',0,'seed-node-1','店长审批','APPROVER',NULL,NULL,NULL,'role-store-manager','店长');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('eedf8148-d574-4867-93b2-d713fad39bc3','seed-instance-demo-pre-008',2,'seed-node-3','出纳付款','APPROVER',NULL,NULL,NULL,'role-cashier','出纳付款');
INSERT INTO `feikong_approval_instance_step` (`step_id`, `instance_id`, `step_index`, `node_key`, `node_name`, `node_type`, `sign_rule`, `condition_logic`, `condition_matched`, `selected_role_key`, `selected_role_name`) VALUES ('fb73747e-4c82-4cd5-a210-fd902a2e54c6','seed-instance-demo-pre-008',0,'seed-node-1','店长审批','APPROVER',NULL,NULL,NULL,'role-store-manager','店长');
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('145c1fc5-fbe0-4f26-a03c-6507dbe8d6a1','role-store-manager','店长','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('3ce12b05-fa3d-4330-af5f-b36a649a6a5f','role-finance-reviewer','财务复核','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('b471ecf6-e114-4f00-8d08-a161cd7e785e','role-cashier','出纳付款','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('8463e8f6-9459-494a-86c7-4769f8b79f98','role-renovation','门店工程装修','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('da0accf5-8609-4972-9760-c41ccbaf946b','role-department-head','部门负责人','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('c20fb8dd-f054-40d6-b261-f1b157022001','role-finance-accountant','财务核算会计','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('8beb3ed7-7f73-4192-a5ac-9c1c9105455c','role-finance-director','财务总监','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('ebb5bbf8-59a6-4b6a-8e3d-528e263d3b41','role-store-manager','店长','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('6f949370-5f75-4e4a-99c7-3b946ebb0fac','role-finance-reviewer','财务复核','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('d53e3ca5-aa1f-4106-a114-65afb95d2531','role-cashier','出纳付款','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('52ec292c-3ba1-40ca-838c-7726ee964570','role-store-manager','店长','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('3fd6a4f6-aca9-48a9-a09a-3653c0733dda','role-finance-reviewer','财务复核','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('1f15903d-8834-45f5-9c61-7a752dc66b10','role-cashier','出纳付款','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('22214b9e-c886-4f96-85ee-4360df3d5094','role-area-manager','区域经理','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('3a2359c7-20b6-4868-ac34-cb6bafc060e3','role-finance-accountant','财务核算会计','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('1e3e6394-f954-4ff7-89de-cf7e7b94f48b','role-finance-manager-assistant','财务经理助理','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('28bce8fc-cf62-4bf7-a038-7251ddfb87cc','role-renovation','门店工程装修','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('1de94f86-a7cf-41eb-a295-ae47aeb48083','role-department-head','部门负责人','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('0831f8ad-2808-4a4f-8f5a-fa2416f3b489','role-finance-accountant','财务核算会计','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('6ac3d4ab-0ea2-484b-b4b3-9a300ee8a28e','role-finance-director','财务总监','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('92bc4105-41a0-4187-a8d0-df2c9862ce04','role-store-manager','店长','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('7f85895d-187d-4bde-b5fa-8c3f72e47d12','role-finance-reviewer','财务复核','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('e3f4c6ae-11bc-45bf-bb12-1351a53236f2','role-cashier','出纳付款','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('a8c3229b-a97d-4cda-9cc3-e75e854e0423','role-store-manager','店长','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('690cbcc4-8013-48fd-8114-eff7735c7a02','role-finance-reviewer','财务复核','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('6b22d690-7863-47a2-9f60-7417e80a9ebf','role-cashier','出纳付款','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('e845b365-e45f-4895-b031-8549ae281a10','role-store-manager','店长','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('bc002a93-9426-4f7f-9807-1f1dd807beef','role-finance-reviewer','财务复核','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('ea0184a5-807f-49e9-8502-7e52f2a5993f','role-cashier','出纳付款','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('fb73747e-4c82-4cd5-a210-fd902a2e54c6','role-store-manager','店长','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('4f8a0bb4-8652-4f2c-bc3a-e72407966a57','role-finance-reviewer','财务复核','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('eedf8148-d574-4867-93b2-d713fad39bc3','role-cashier','出纳付款','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('2f8d7b64-76ef-4cfe-8a5d-09e8214ebb4f','role-store-manager','店长','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('40bd263c-df3b-4788-b4f6-37b6d9ee0494','role-finance-reviewer','财务复核','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('e9ef6a80-e0ac-48dc-9b1d-60d637cbc4bd','role-cashier','出纳付款','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('35d329c1-da40-4462-956d-59856eacb86d','role-store-manager','店长','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('be1b7021-7564-47f2-b441-c9ad1807dd5a','role-finance-reviewer','财务复核','APPROVER',0);
INSERT INTO `feikong_approval_instance_step_role` (`step_id`, `role_key`, `role_name_snapshot`, `role_kind`, `sort_order`) VALUES ('5a9fbebe-f759-4405-8d91-e0b5d491d363','role-cashier','出纳付款','APPROVER',0);
INSERT INTO feikong_approval_task(task_id,organization_id,instance_id,document_type,document_id,step_index,node_id,node_name,assigned_role,assigned_user_id,assigned_user_name,task_status,arrived_at,handled_at) VALUES
('task-demo-124','1','seed-instance-demo-bx-124','REIMBURSEMENT','demo-bx-124',0,'seed-node-1','店长审批','店长','demo.approver','开发审批人','PENDING','2026-11-21 10:42:00',NULL),
('task-demo-021','1','seed-instance-demo-advance-021','ADVANCE','demo-advance-021',1,'seed-node-2','财务复核','财务复核','demo.finance','开发财务','PENDING','2026-11-20 14:07:00',NULL),
('task-demo-128','1','seed-instance-demo-approval-128','REIMBURSEMENT','demo-approval-128',0,'seed-node-1','区域经理','区域经理','demo.approver','开发审批人','PENDING','2026-11-16 09:14:00',NULL),
('task-demo-131','1','seed-instance-demo-approval-131','REIMBURSEMENT','demo-approval-131',2,'seed-node-3','财务核算会计','财务核算会计','demo.finance','开发财务','PENDING','2026-11-16 09:10:00',NULL),
('seed-history-task-demo-approval-131-2','1','seed-instance-demo-approval-131','REIMBURSEMENT','demo-approval-131',1,'seed-history-node-2','部门负责人','部门负责人','demo.approver','李强','RETURNED','2026-11-15 09:10:00','2026-11-15 09:10:00'),
('task-demo-042','1','seed-instance-demo-approval-042','ADVANCE','demo-approval-042',0,'seed-node-1','门店工程装修','门店工程装修','demo.approver','开发审批人','PENDING','2026-11-16 14:05:00',NULL),
('seed-history-task-demo-approval-112-2','1','seed-instance-demo-approval-112','REIMBURSEMENT','demo-approval-112',0,'seed-history-node-1','店长审批','店长审批','demo.approver','区域经理','APPROVED','2026-11-13 10:30:00','2026-11-13 10:30:00'),
('seed-history-task-demo-approval-112-3','1','seed-instance-demo-approval-112','REIMBURSEMENT','demo-approval-112',1,'seed-history-node-2','财务复核','财务复核','demo.finance','财务核算会计','APPROVED','2026-11-13 11:20:00','2026-11-13 11:20:00'),
('seed-history-task-demo-approval-119-2','1','seed-instance-demo-approval-119','REIMBURSEMENT','demo-approval-119',0,'seed-history-node-1','店长审批','店长审批','demo.finance','财务总监','APPROVED','2026-11-14 09:02:00','2026-11-14 09:02:00')
ON DUPLICATE KEY UPDATE instance_id=VALUES(instance_id),step_index=VALUES(step_index),node_id=VALUES(node_id),node_name=VALUES(node_name),assigned_role=VALUES(assigned_role),assigned_user_id=VALUES(assigned_user_id),assigned_user_name=VALUES(assigned_user_name),task_status=VALUES(task_status),arrived_at=VALUES(arrived_at),handled_at=VALUES(handled_at);
-- 审批日志和抄送使用自增主键，重新导入演示数据前先清掉演示单据的旧记录，避免重复累积。
INSERT INTO feikong_approval_log(organization_id,instance_id,document_type,document_id,task_id,step_index,node_name,actor_id,actor_name,action_code,action_label,opinion,created_at) VALUES
('1','seed-instance-demo-pre-008','PREAPPROVAL','demo-pre-008',NULL,-1,'提单人','demo.applicant','王静','SUBMIT','提交申请','提交审批','2026-11-18 09:26:00'),
('1','seed-instance-demo-bx-124','REIMBURSEMENT','demo-bx-124',NULL,-1,'提单人','demo.applicant','陈琳','SUBMIT','提交申请','提交审批','2026-11-21 10:42:00'),
('1','seed-instance-demo-advance-021','ADVANCE','demo-advance-021',NULL,-1,'提单人','demo.applicant','李明','SUBMIT','提交申请','提交审批','2026-11-20 14:07:00'),
('1','seed-instance-demo-loan-013','LOAN','demo-loan-013',NULL,-1,'提单人','demo.applicant','周敏','SUBMIT','提交申请','提交审批','2026-11-19 11:30:00'),
('1','seed-instance-demo-approval-128','REIMBURSEMENT','demo-approval-128',NULL,-1,'提单人','demo.applicant','王静','SUBMIT','提交申请','提交审批，版本 V1','2026-11-16 09:14:00'),
('1','seed-instance-demo-approval-131','REIMBURSEMENT','demo-approval-131',NULL,-1,'提单人','demo.applicant','周文松','SUBMIT','提交申请','提交审批，版本 V1','2026-11-14 16:02:00'),
('1','seed-instance-demo-approval-131','REIMBURSEMENT','demo-approval-131','seed-history-task-demo-approval-131-2',1,'部门负责人','demo.approver','李强','RETURN','退回','决算金额与验收单不一致，请补充验收单','2026-11-15 09:10:00'),
('1','seed-instance-demo-approval-131','REIMBURSEMENT','demo-approval-131',NULL,-1,'提单人','demo.applicant','周文松','RESUBMIT','重新提交','补充验收合格单，版本 V2','2026-11-15 10:20:00'),
('1','seed-instance-demo-approval-042','ADVANCE','demo-approval-042',NULL,-1,'提单人','demo.applicant','李强','SUBMIT','提交申请','提交审批，版本 V1','2026-11-16 14:05:00'),
('1','seed-instance-demo-approval-112','REIMBURSEMENT','demo-approval-112',NULL,-1,'提单人','demo.applicant','王静','SUBMIT','提交申请','提交审批，版本 V1','2026-11-13 09:00:00'),
('1','seed-instance-demo-approval-112','REIMBURSEMENT','demo-approval-112','seed-history-task-demo-approval-112-2',0,'店长审批','demo.approver','区域经理','APPROVE','通过','同意','2026-11-13 10:30:00'),
('1','seed-instance-demo-approval-112','REIMBURSEMENT','demo-approval-112','seed-history-task-demo-approval-112-3',1,'财务复核','demo.finance','财务核算会计','APPROVE','通过','票据无误','2026-11-13 11:20:00'),
('1','seed-instance-demo-approval-119','REIMBURSEMENT','demo-approval-119',NULL,-1,'提单人','demo.applicant','陈磊','SUBMIT','提交申请','提交审批，版本 V1','2026-11-13 15:20:00'),
('1','seed-instance-demo-approval-119','REIMBURSEMENT','demo-approval-119','seed-history-task-demo-approval-119-2',0,'店长审批','demo.finance','财务总监','APPROVE','通过','同意，转财务复核','2026-11-14 09:02:00'),
('1','seed-instance-seed-voucher-001','REIMBURSEMENT','seed-voucher-001',NULL,-1,'提单人','demo.applicant','王静','SUBMIT','提交申请','提交审批','2026-11-12 08:11:39'),
('1','seed-instance-seed-voucher-036','ADVANCE','seed-voucher-036',NULL,-1,'提单人','demo.applicant','武汉威信达装饰工程有限公司','SUBMIT','提交申请','提交审批','2026-11-14 10:12:46')
;
INSERT INTO feikong_approval_cc(organization_id,instance_id,document_type,document_id,user_id,user_name,created_at) VALUES('1','seed-instance-demo-approval-131','REIMBURSEMENT','demo-approval-131','demo.approver','开发审批人','2026-11-16 09:10');
INSERT IGNORE INTO feikong_invoice_detail(invoice_detail_id,organization_id,document_type,document_id,invoice_no,tax_rate,amount,tax_amount,net_amount,verify_status,verify_message) VALUES
('seed-invoice-INV-2026-6076','1','REIMBURSEMENT','demo-bx-124','INV-2026-6076','6%',3260.50,184.56,3075.94,'PASSED','演示数据'),
('seed-invoice-0266','1','REIMBURSEMENT','demo-approval-128','0266','9%',12800.00,1056.88,11743.12,'PASSED','演示数据'),
('seed-invoice-0312','1','REIMBURSEMENT','demo-approval-131','0312','9%',226000.00,18660.55,207339.45,'PASSED','演示数据'),
('seed-invoice-0091','1','REIMBURSEMENT','demo-approval-112','0091','0%',800.00,0.00,800.00,'PASSED','演示数据'),
('seed-invoice-0188','1','REIMBURSEMENT','demo-approval-119','0188','9%',43200.00,3566.97,39633.03,'PASSED','演示数据');
INSERT IGNORE INTO feikong_invoice_claim(organization_id,invoice_no,document_type,document_id,invoice_detail_id,claim_status) VALUES
('1','INV-2026-6076','REIMBURSEMENT','demo-bx-124','seed-invoice-INV-2026-6076','CLAIMED'),
('1','0266','REIMBURSEMENT','demo-approval-128','seed-invoice-0266','CLAIMED'),
('1','0312','REIMBURSEMENT','demo-approval-131','seed-invoice-0312','CLAIMED'),
('1','0091','REIMBURSEMENT','demo-approval-112','seed-invoice-0091','CLAIMED'),
('1','0188','REIMBURSEMENT','demo-approval-119','seed-invoice-0188','CLAIMED');
INSERT INTO feikong_voucher(voucher_id,organization_id,document_type,document_id,document_no,document_type_name,summary,department,account_set_code,account_book_code,voucher_type_code,amount,debit_total,credit_total,payee_name,bank_account,ukey_reviewer,attachment_count,preparer,reviewer,wire_fee_confirmed,entries_json,push_status,payment_status,paid_at,pushed_at) VALUES
('voucher-001','1','REIMBURSEMENT','seed-voucher-001','BX-202611-000108','通用报销单','办公用品报销','门店拓展部','SET-01','001','01',860,860.00,860.00,'王静','6222 **** 0021','李丽霞',2,'财务核算','李丽霞',FALSE,'[{"summary":"办公用品报销","subject":"管理费用┆办公费用｜行政管理部┆总经办┆综合办公室","subjectCode":"660207|0|0|010103|0|0|0|0","auxiliaryAccounting":"部门 行政管理部┆总经办┆综合办公室","debitAmount":860,"creditAmount":0},{"summary":"办公用品报销","subject":"银行存款┆基本帐户｜兴业银行基本户8698","subjectCode":"100201|0|0|0|0|0|416220100100028698|0","auxiliaryAccounting":"银行账号 兴业银行基本户8698","cashFlowName":"支付其他与经营活动有关的现金","debitAmount":0,"creditAmount":860}]','GENERATED','PAID','2026-11-12 08:11:39',NULL),
('voucher-036','1','ADVANCE','seed-voucher-036','YF-202611-000036','工程预付款申请单','武昌店硬装首笔预付（30%）','门店工程部','SET-01','001','01',120000,120000.00,120000.00,'武汉威信达装饰工程有限公司','6225 **** 1200','张燕',1,'财务核算','张燕',FALSE,'[{"summary":"武昌店硬装首笔预付（30%）","subject":"预付账款┆工程款｜武汉威信达装饰工程有限公司","subjectCode":"112306|0|0901032|0|0|0|0|0","auxiliaryAccounting":"供应商 武汉威信达装饰工程有限公司","debitAmount":120000,"creditAmount":0},{"summary":"武昌店硬装首笔预付（30%）","subject":"银行存款┆基本帐户｜兴业银行基本户8698","subjectCode":"100201|0|0|0|0|0|416220100100028698|0","auxiliaryAccounting":"银行账号 兴业银行基本户8698","cashFlowName":"处置固定资产、无形资产和其他长期资产所收回的现金净额","debitAmount":0,"creditAmount":120000}]','PUSHED','PAID','2026-11-14 10:12:46','2026-11-14 10:15:02'),
('voucher-112','1','REIMBURSEMENT','demo-approval-112','BX-202611-000112','通用报销单','门店虫害消杀','门店拓展部','SET-01','001','01',800,800.00,800.00,'王静','6222 **** 0021','张燕',1,'财务核算','张燕',FALSE,'[{"summary":"门店虫害消杀","subject":"销售费用┆营运费用┆其他营运费用｜营销中心┆门店运营┆门店运营本部","subjectCode":"66013099|0|0|030101|0|0|0|0","auxiliaryAccounting":"部门 营销中心┆门店运营┆门店运营本部","debitAmount":800,"creditAmount":0},{"summary":"门店虫害消杀","subject":"银行存款┆基本帐户｜兴业银行基本户8698","subjectCode":"100201|0|0|0|0|0|416220100100028698|0","auxiliaryAccounting":"银行账号 兴业银行基本户8698","cashFlowName":"支付其他与经营活动有关的现金","debitAmount":0,"creditAmount":800}]','FAILED','PAID','2026-11-13 15:20:41','2026-11-13 15:22:18')
ON DUPLICATE KEY UPDATE document_type=VALUES(document_type),document_id=VALUES(document_id),document_no=VALUES(document_no),document_type_name=VALUES(document_type_name),summary=VALUES(summary),department=VALUES(department),account_set_code=VALUES(account_set_code),account_book_code=VALUES(account_book_code),voucher_type_code=VALUES(voucher_type_code),amount=VALUES(amount),debit_total=VALUES(debit_total),credit_total=VALUES(credit_total),payee_name=VALUES(payee_name),bank_account=VALUES(bank_account),ukey_reviewer=VALUES(ukey_reviewer),attachment_count=VALUES(attachment_count),preparer=VALUES(preparer),reviewer=VALUES(reviewer),wire_fee_confirmed=VALUES(wire_fee_confirmed),entries_json=VALUES(entries_json),push_status=VALUES(push_status),payment_status=VALUES(payment_status),paid_at=VALUES(paid_at),pushed_at=VALUES(pushed_at);

INSERT INTO feikong_config_catalog_node (node_id,parent_node_id,node_name,node_kind,document_family,form_config_id,flow_config_id,sort_order,enabled,publish_status,own_form,own_flow,need_invoice,need_payment_detail,need_application_content,require_preapproval,project_budget_control) VALUES
('ADVANCE',NULL,'预付款单','FOLDER',NULL,NULL,NULL,2,1,NULL,1,1,0,0,1,0,0),
('rent-advance','ADVANCE','租金预付款申请单','FORM','ADVANCE',NULL,NULL,0,1,'已发布',1,1,0,0,1,1,0),
('engineering-advance','ADVANCE','工程预付款申请单','FORM','ADVANCE',NULL,NULL,1,1,'已发布',1,1,0,0,1,1,0),
('LOAN',NULL,'借支单','FOLDER',NULL,NULL,NULL,3,1,NULL,1,1,0,0,1,0,0),
('personal-loan','LOAN','借支申请单（个人）','FORM','LOAN',NULL,NULL,0,1,'已发布',1,1,0,0,1,0,0),
('PREAPPROVAL',NULL,'事前审批单','FOLDER',NULL,NULL,NULL,1,1,NULL,1,1,0,0,1,0,0),
('engineering-preapproval','PREAPPROVAL','工程项目审批','FORM','PREAPPROVAL',NULL,NULL,0,1,'已发布',1,1,0,0,1,0,1),
('rent-preapproval','PREAPPROVAL','租房事项审批','FORM','PREAPPROVAL',NULL,NULL,1,1,'已发布',1,1,0,0,1,0,0),
('travel-preapproval','PREAPPROVAL','出差申请','FORM','PREAPPROVAL',NULL,NULL,2,1,'已发布',1,1,0,0,1,0,0),
('dorm-preapproval','PREAPPROVAL','宿舍租金','FORM','PREAPPROVAL',NULL,NULL,3,1,'已发布',1,1,0,0,1,0,0),
('advertising-preapproval','PREAPPROVAL','广告宣传费','FORM','PREAPPROVAL',NULL,NULL,4,1,'已发布',1,1,0,0,1,0,0),
('labour-preapproval','PREAPPROVAL','劳务费','FORM','PREAPPROVAL',NULL,NULL,5,1,'已发布',1,1,0,0,1,0,0),
('training-preapproval','PREAPPROVAL','培训费','FORM','PREAPPROVAL',NULL,NULL,6,1,'已发布',1,1,0,0,1,0,0),
('audit-preapproval','PREAPPROVAL','审计咨询服务费','FORM','PREAPPROVAL',NULL,NULL,7,1,'已发布',1,1,0,0,1,0,0),
('insurance-preapproval','PREAPPROVAL','财产及相关的商业险','FORM','PREAPPROVAL',NULL,NULL,8,1,'已发布',1,1,0,0,1,0,0),
('software-preapproval','PREAPPROVAL','软件使用权报销','FORM','PREAPPROVAL',NULL,NULL,9,1,'已发布',1,1,0,0,1,0,0),
('REIMBURSEMENT',NULL,'报销单','FOLDER',NULL,NULL,NULL,0,1,NULL,1,1,0,0,1,0,0),
('reimbursement-regular','REIMBURSEMENT','常规费用报销','FOLDER','REIMBURSEMENT',NULL,NULL,0,1,NULL,1,1,0,0,1,0,0),
('water','reimbursement-regular','水电费','FORM','REIMBURSEMENT',NULL,NULL,0,1,'已发布',1,1,1,1,1,0,0),
('traffic','reimbursement-regular','交通费','FORM','REIMBURSEMENT',NULL,NULL,1,1,'已发布',1,1,1,1,1,0,0),
('travel','reimbursement-regular','差旅费','FORM','REIMBURSEMENT',NULL,NULL,2,1,'已发布',1,1,1,1,1,1,0),
('welfare','reimbursement-regular','职工福利费（食堂菜款）','FORM','REIMBURSEMENT',NULL,NULL,3,1,'已发布',1,1,1,1,1,0,0),
('advertising','reimbursement-regular','广告宣传费','FORM','REIMBURSEMENT',NULL,NULL,4,1,'已发布',1,1,1,1,1,1,0),
('environment','reimbursement-regular','环保费（卫生费）','FORM','REIMBURSEMENT',NULL,NULL,5,1,'已发布',1,1,1,1,1,0,0),
('labour','reimbursement-regular','劳务费','FORM','REIMBURSEMENT',NULL,NULL,6,1,'已发布',1,1,1,1,1,1,0),
('training','reimbursement-regular','培训费','FORM','REIMBURSEMENT',NULL,NULL,7,1,'已发布',1,1,1,1,1,1,0),
('audit','reimbursement-regular','审计咨询服务费','FORM','REIMBURSEMENT',NULL,NULL,8,1,'已发布',1,1,1,1,1,1,0),
('freight','reimbursement-regular','运杂费','FORM','REIMBURSEMENT',NULL,NULL,9,1,'已发布',1,1,1,1,1,0,0),
('repair','reimbursement-regular','修理费','FORM','REIMBURSEMENT',NULL,NULL,10,1,'已发布',1,1,1,1,1,0,0),
('supplies','reimbursement-regular','易耗品','FORM','REIMBURSEMENT',NULL,NULL,11,1,'已发布',1,1,1,1,1,0,0),
('recruitment','reimbursement-regular','招聘费','FORM','REIMBURSEMENT',NULL,NULL,12,1,'已发布',1,1,1,1,1,0,0),
('other','reimbursement-regular','其他费用','FORM','REIMBURSEMENT',NULL,NULL,13,1,'已发布',1,1,1,1,1,0,0),
('insurance','reimbursement-regular','财产及相关的商业险','FORM','REIMBURSEMENT',NULL,NULL,14,1,'已发布',1,1,1,1,1,1,0),
('fuel','reimbursement-regular','预付车辆加油费','FORM','REIMBURSEMENT',NULL,NULL,15,1,'已发布',1,1,1,1,1,0,0),
('software','reimbursement-regular','软件使用权报销','FORM','REIMBURSEMENT',NULL,NULL,16,1,'已发布',1,1,1,1,1,1,0),
('reimbursement-engineering','REIMBURSEMENT','工程类费用报销','FOLDER','REIMBURSEMENT',NULL,NULL,1,1,NULL,1,1,0,0,1,0,0),
('reward','reimbursement-engineering','项目的部门奖励','FORM','REIMBURSEMENT',NULL,NULL,0,1,'已发布',1,1,1,1,1,0,0),
('engineering-deposit-return','reimbursement-engineering','工程进度款预付申请/质保金退还申请','FORM','REIMBURSEMENT',NULL,NULL,1,1,'已发布',1,1,1,1,1,0,0),
('factory-renovation','reimbursement-engineering','工厂 装修改造','FORM','REIMBURSEMENT',NULL,NULL,2,1,'已发布',1,1,1,1,1,1,0),
('engineering-settlement','reimbursement-engineering','工程结算','FORM','REIMBURSEMENT',NULL,NULL,3,1,'已发布',1,1,1,1,1,1,0),
('reimbursement-rent','REIMBURSEMENT','租房费用报销','FOLDER','REIMBURSEMENT',NULL,NULL,2,1,NULL,1,1,0,0,1,0,0),
('rent-invoice','reimbursement-rent','租金回票','FORM','REIMBURSEMENT',NULL,NULL,0,1,'已发布',1,1,1,0,1,1,0),
('reimbursement-other','REIMBURSEMENT','其他','FOLDER','REIMBURSEMENT',NULL,NULL,3,1,NULL,1,1,0,0,1,0,0),
('social-refund','reimbursement-other','退员工多缴社保费用','FORM','REIMBURSEMENT',NULL,NULL,0,1,'已发布',1,1,1,1,1,0,0),
('injury-compensation','reimbursement-other','收到工伤赔偿款，及生育津贴','FORM','REIMBURSEMENT',NULL,NULL,1,1,'已发布',1,1,1,1,1,0,0)
ON DUPLICATE KEY UPDATE parent_node_id=VALUES(parent_node_id),node_name=VALUES(node_name),node_kind=VALUES(node_kind),document_family=VALUES(document_family),form_config_id=VALUES(form_config_id),flow_config_id=VALUES(flow_config_id),sort_order=VALUES(sort_order),enabled=VALUES(enabled),publish_status=VALUES(publish_status),own_form=VALUES(own_form),own_flow=VALUES(own_flow),need_invoice=VALUES(need_invoice),need_payment_detail=VALUES(need_payment_detail),need_application_content=VALUES(need_application_content),require_preapproval=VALUES(require_preapproval),project_budget_control=VALUES(project_budget_control);
-- 当前测试单据使用的事前审批类型关联。
INSERT IGNORE INTO feikong_config_node_preapproval_form(node_id,preapproval_node_id,sort_order) VALUES
('rent-advance','rent-preapproval',0),
('engineering-advance','engineering-preapproval',0),
('engineering-settlement','engineering-preapproval',0),
('rent-invoice','rent-preapproval',0),
('travel','travel-preapproval',0);
-- 默认菜单指向本脚本写入的系统表单/流程版本；不依赖应用启动时的数据回填。


INSERT INTO feikong_config_account_mapping (mapping_id,form_node_id,account_set_code,department_fee_category,subject_code,subject_name,auxiliary_person,auxiliary_department,auxiliary_project,auxiliary_supplier,auxiliary_contract,auxiliary_bank_card,auxiliary_business_person,sort_order) VALUES
('预付房租-SET-04-销售部门-112301','rent-advance','SET-04','销售部门','112301','房租',0,0,0,0,0,0,0,0),
('工程进度款-SET-02-销售部门-1604','engineering-advance','SET-02','销售部门','1604','在建工程',0,0,0,0,0,0,0,0),
('个人借支-SET-03-管理部门-1221','personal-loan','SET-03','管理部门','1221','其他应收款',0,0,0,0,0,0,0,0),
('水电费-SET-01-制造部门-510105','water','SET-01','制造部门','510105','制造费用-水电费',0,0,0,0,0,0,0,0),
('交通费-SET-01-制造部门-510112','traffic','SET-01','制造部门','510112','制造费用-车辆使用费',0,0,0,0,0,0,0,0),
('交通费-SET-01-销售部门-66013202','traffic','SET-01','销售部门','66013202','销售费用-行政费用-交通费',0,0,0,0,0,0,0,1),
('交通费-SET-01-管理部门-66023202','traffic','SET-01','管理部门','66023202','管理费用-行政费用-交通费',0,0,0,0,0,0,0,2),
('差旅费-SET-01-制造部门-510113','travel','SET-01','制造部门','510113','制造费用-差旅费',0,0,0,0,0,0,0,0),
('差旅费-SET-01-管理部门-66023201','travel','SET-01','管理部门','66023201','管理费用-行政费用-差旅费',0,0,0,0,0,0,0,1),
('差旅费-SET-01-销售部门-66013201','travel','SET-01','销售部门','66013201','销售费用-行政费用-差旅费',0,0,0,0,0,0,0,2),
('职工福利费（食堂菜款）-SET-01-管理部门-66022910','welfare','SET-01','管理部门','66022910','管理费用-人事费用-职工福利费',0,0,0,0,0,0,0,0),
('广告宣传费-SET-01-销售部门-66013009','advertising','SET-01','销售部门','66013009','销售费用-营运费用-广告宣传费',0,0,0,0,0,0,0,0),
('广告宣传费-SET-01-管理部门-66023009','advertising','SET-01','管理部门','66023009','管理费用-营运费用-广告宣传费',0,0,0,0,0,0,0,1),
('环保费（卫生费）-SET-01-销售部门-66013007','environment','SET-01','销售部门','66013007','销售费用-营运费用-环保费',0,0,0,0,0,0,0,0),
('环保费（卫生费）-SET-01-管理部门-66023007','environment','SET-01','管理部门','66023007','管理费用-营运费用-环保费',0,0,0,0,0,0,0,1),
('劳务费-SET-01-销售部门-66012907','labour','SET-01','销售部门','66012907','销售费用-人事费用-劳务费',0,0,0,0,0,0,0,0),
('劳务费-SET-01-管理部门-66022907','labour','SET-01','管理部门','66022907','管理费用-人事费用-劳务费',0,0,0,0,0,0,0,1),
('劳务费-SET-01-制造部门-50010106','labour','SET-01','制造部门','50010106','生产成本-劳务费',0,0,0,0,0,0,0,2),
('培训费-SET-01-管理部门-66022906','training','SET-01','管理部门','66022906','管理费用-人事费用-职工培训费',0,0,0,0,0,0,0,0),
('培训费-SET-01-制造部门-510199','training','SET-01','制造部门','510199','制造费用-其他费用',0,0,0,0,0,0,0,1),
('培训费-SET-01-销售部门-66012906','training','SET-01','销售部门','66012906','销售费用-人事费用-职工培训费',0,0,0,0,0,0,0,2),
('审计咨询服务费-SET-01-销售部门-66013204','audit','SET-01','销售部门','66013204','销售费用-行政费用-审计咨询服务费',0,0,0,0,0,0,0,0),
('审计咨询服务费-SET-01-管理部门-66023204','audit','SET-01','管理部门','66023204','管理费用-行政费用-审计咨询服务费',0,0,0,0,0,0,0,1),
('运杂费-SET-01-制造部门-510106','freight','SET-01','制造部门','510106','制造费用-物流费',0,0,0,0,0,0,0,0),
('运杂费-SET-01-销售部门-66013004','freight','SET-01','销售部门','66013004','销售费用-营运费用-运杂费',0,0,0,0,0,0,0,1),
('运杂费-SET-01-管理部门-66023004','freight','SET-01','管理部门','66023004','管理费用-营运费用-运杂费',0,0,0,0,0,0,0,2),
('修理费-SET-01-制造部门-510109','repair','SET-01','制造部门','510109','制造费用-修理费',0,0,0,0,0,0,0,0),
('修理费-SET-01-销售部门-66013002','repair','SET-01','销售部门','66013002','销售费用-营运费用-修理费',0,0,0,0,0,0,0,1),
('修理费-SET-01-管理部门-66023002','repair','SET-01','管理部门','66023002','管理费用-营运费用-修理费',0,0,0,0,0,0,0,2),
('易耗品-SET-01-制造部门-510107','supplies','SET-01','制造部门','510107','制造费用-物料易耗品',0,0,0,0,0,0,0,0),
('易耗品-SET-01-销售部门-66013003','supplies','SET-01','销售部门','66013003','销售费用-营运费用-低值易耗品',0,0,0,0,0,0,0,1),
('易耗品-SET-01-管理部门-66023003','supplies','SET-01','管理部门','66023003','管理费用-营运费用-低值易耗品',0,0,0,0,0,0,0,2),
('招聘费-SET-01-管理部门-66022908','recruitment','SET-01','管理部门','66022908','管理费用-人事费用-招聘费',0,0,0,0,0,0,0,0),
('其他费用-SET-01-制造部门-510199','other','SET-01','制造部门','510199','制造费用-其他费用',0,0,0,0,0,0,0,0),
('其他费用-SET-01-销售部门-66012999','other','SET-01','销售部门','66012999','销售费用-营运费用-其他费用',0,0,0,0,0,0,0,1),
('其他费用-SET-01-管理部门-66022999','other','SET-01','管理部门','66022999','管理费用-营运费用-其他费用',0,0,0,0,0,0,0,2),
('财产及相关的商业险-SET-01-销售部门-66013005','insurance','SET-01','销售部门','66013005','销售费用-营运费用-保险费',0,0,0,0,0,0,0,0),
('财产及相关的商业险-SET-01-管理部门-66023005','insurance','SET-01','管理部门','66023005','管理费用-营运费用-保险费',0,0,0,0,0,0,0,1),
('预付车辆加油费-SET-01-管理部门-130102','fuel','SET-01','管理部门','130102','待摊费用-待摊燃油费',0,0,0,0,0,0,0,0),
('软件使用权报销-SET-01-管理部门-180103','software','SET-01','管理部门','180103','长期待摊费用-软件服务费',0,0,0,0,0,0,0,0),
('项目的部门奖励-SET-01-制造部门-510199','reward','SET-01','制造部门','510199','制造费用-其他费用',0,0,0,0,0,0,0,0),
('项目的部门奖励-SET-01-销售部门-66012999','reward','SET-01','销售部门','66012999','销售费用-营运费用-其他营运费用',0,0,0,0,0,0,0,1),
('项目的部门奖励-SET-01-管理部门-66022999','reward','SET-01','管理部门','66022999','管理费用-营运费用-其他营运费用',0,0,0,0,0,0,0,2),
('工程进度款预付申请/质保金退还申请-SET-01-管理部门-224101','engineering-deposit-return','SET-01','管理部门','224101','其他应付款-应付供应商保证金、押金',0,0,0,0,0,0,0,0),
('工厂 装修改造-SET-01-制造部门-510110','factory-renovation','SET-01','制造部门','510110','制造费用-装修改造费',0,0,0,0,0,0,0,0),
('工程结算-SET-01-管理部门-180101','engineering-settlement','SET-01','管理部门','180101','长期待摊费用-装修费用',0,0,0,0,0,0,0,0),
('工程决算-SET-01-销售部门-180101','engineering-settlement','SET-01','销售部门','180101','长期待摊费用-装修费用',0,0,0,0,0,0,0,1),
('房租-SET-04-销售部门-112301','rent-invoice','SET-04','销售部门','112301','房租',0,0,0,0,0,0,0,0),
('退员工多缴社保费用-SET-01-管理部门-224103','social-refund','SET-01','管理部门','224103','冲对应部门社保费用',0,0,0,0,0,0,0,0),
('收到工伤赔偿款，及生育津贴-SET-01-管理部门-224103','injury-compensation','SET-01','管理部门','224103','其他应付款-应付个人款',0,0,0,0,0,0,0,0)
ON DUPLICATE KEY UPDATE form_node_id=VALUES(form_node_id),account_set_code=VALUES(account_set_code),department_fee_category=VALUES(department_fee_category),subject_code=VALUES(subject_code),subject_name=VALUES(subject_name),auxiliary_person=VALUES(auxiliary_person),auxiliary_department=VALUES(auxiliary_department),auxiliary_project=VALUES(auxiliary_project),auxiliary_supplier=VALUES(auxiliary_supplier),auxiliary_contract=VALUES(auxiliary_contract),auxiliary_bank_card=VALUES(auxiliary_bank_card),auxiliary_business_person=VALUES(auxiliary_business_person),sort_order=VALUES(sort_order);
COMMIT;
-- END: business menu and subject mapping seed
