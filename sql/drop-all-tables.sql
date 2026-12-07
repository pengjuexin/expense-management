-- 本地数据库表清理脚本。
-- 此脚本会删除表结构及其中的数据
USE my_app;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS feikong_outbox_event;
DROP TABLE IF EXISTS feikong_voucher;
DROP TABLE IF EXISTS feikong_invoice_detail;
DROP TABLE IF EXISTS feikong_invoice_claim;
DROP TABLE IF EXISTS feikong_attachment;
DROP TABLE IF EXISTS feikong_resource;
DROP TABLE IF EXISTS feikong_approval_cc;
DROP TABLE IF EXISTS feikong_approval_log;
DROP TABLE IF EXISTS feikong_approval_task;
DROP TABLE IF EXISTS feikong_document_change;
DROP TABLE IF EXISTS feikong_approval_instance;
DROP TABLE IF EXISTS feikong_loan_doc;
DROP TABLE IF EXISTS feikong_advance_doc;
DROP TABLE IF EXISTS feikong_preapproval_doc;
DROP TABLE IF EXISTS feikong_reimbursement_doc;
DROP TABLE IF EXISTS feikong_document_sequence;
DROP TABLE IF EXISTS feikong_config_template_state;
DROP TABLE IF EXISTS feikong_config_template;
DROP TABLE IF EXISTS feikong_config_version;
DROP TABLE IF EXISTS feikong_config_default;
DROP TABLE IF EXISTS feikong_config_catalog;

SET FOREIGN_KEY_CHECKS = 1;
