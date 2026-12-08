-- Existing databases created with the former three-column ledger-subject table only.
-- Run once, then execute seed-ledger-subjects.sql to replace the data from the rule workbook.
ALTER TABLE feikong_ledger_subject
  ADD COLUMN available_auxiliary_accounting VARCHAR(255) NOT NULL DEFAULT '' COMMENT '可用辅助核算' AFTER subject_name,
  ADD COLUMN subject_attribute_name VARCHAR(255) NOT NULL DEFAULT '' COMMENT '标准科目属性名称' AFTER balance_direction;
