SET NAMES utf8mb4;

-- 各类文件夹表单默认只包含申请内容组件，不带基础信息、金额和事前审批关联字段
INSERT INTO feikong_config_default(config_kind,config_key,sort_order,config_json) VALUES
('folder-form','REIMBURSEMENT',46,CAST('{"schema":{"fields":[{"key":"description","label":"报销说明","type":"textarea"}]},"rules":{},"groups":[{"id":"folder-reimbursement-application","name":"申请内容","fields":[{"key":"description","label":"报销说明","type":"textarea"}]}],"formVersionId":1}' AS JSON)),
('folder-form','ADVANCE',47,CAST('{"schema":{"fields":[{"key":"expectedReturnDate","label":"预计核销日期","type":"date"},{"key":"reason","label":"申请说明","type":"textarea"}]},"rules":{},"groups":[{"id":"folder-advance-application","name":"申请内容","fields":[{"key":"expectedReturnDate","label":"预计核销日期","type":"date"},{"key":"reason","label":"申请说明","type":"textarea"}]}],"formVersionId":1}' AS JSON)),
('folder-form','LOAN',48,CAST('{"schema":{"fields":[{"key":"expectedReturnDate","label":"预计还款日期","type":"date","required":true},{"key":"reason","label":"借支说明","type":"textarea"}]},"rules":{},"groups":[{"id":"folder-loan-application","name":"申请内容","fields":[{"key":"expectedReturnDate","label":"预计还款日期","type":"date","required":true},{"key":"reason","label":"借支说明","type":"textarea"}]}],"formVersionId":1}' AS JSON)),
('folder-form','PREAPPROVAL',49,CAST('{"schema":{"fields":[{"key":"reason","label":"立项说明","type":"textarea","required":true}]},"rules":{},"groups":[{"id":"folder-preapproval-application","name":"申请内容","fields":[{"key":"reason","label":"立项说明","type":"textarea","required":true}]}],"formVersionId":1}' AS JSON)),
('folder-form','default',50,CAST('{"schema":{"fields":[{"key":"applicationDescription","label":"申请说明","type":"textarea"}]},"rules":{},"groups":[{"id":"folder-default-application","name":"申请内容","fields":[{"key":"applicationDescription","label":"申请说明","type":"textarea"}]}],"formVersionId":1}' AS JSON))
ON DUPLICATE KEY UPDATE sort_order=VALUES(sort_order),config_json=VALUES(config_json),updated_at=CURRENT_TIMESTAMP(3);
