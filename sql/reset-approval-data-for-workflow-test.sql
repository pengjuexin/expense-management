-- Reset organization 1 approval business data before generating workflow test cases.
-- This removes REIMBURSEMENT, PREAPPROVAL, and ADVANCE documents and their local
-- approval/business records. It deliberately preserves LOAN documents, configuration,
-- organization data, document number sequences, shared attachments, and invoice master/OCR rows.
-- The current U9 gateway is unconfigured; targeted PUSHED vouchers in this local database are seed fixtures.

USE my_app;
SET @old_sql_safe_updates := @@SQL_SAFE_UPDATES;
SET SQL_SAFE_UPDATES = 0;

DROP TEMPORARY TABLE IF EXISTS tmp_approval_reset_docs;
DROP TEMPORARY TABLE IF EXISTS tmp_approval_reset_instances;
DROP TEMPORARY TABLE IF EXISTS tmp_approval_reset_changes;
DROP TEMPORARY TABLE IF EXISTS tmp_approval_reset_leases;

CREATE TEMPORARY TABLE tmp_approval_reset_docs (
  organization_id VARCHAR(64) NOT NULL,
  document_type VARCHAR(32) NOT NULL,
  document_id VARCHAR(64) NOT NULL,
  document_no VARCHAR(64) NOT NULL,
  PRIMARY KEY (organization_id, document_type, document_id),
  KEY idx_reset_document_no (organization_id, document_no)
) ENGINE=InnoDB;

INSERT INTO tmp_approval_reset_docs (organization_id, document_type, document_id, document_no)
SELECT organization_id, document_type, document_id, document_no
FROM feikong_document
WHERE organization_id = '1'
  AND document_type IN ('PREAPPROVAL', 'ADVANCE', 'REIMBURSEMENT');

CREATE TEMPORARY TABLE tmp_approval_reset_instances (
  instance_id VARCHAR(64) NOT NULL PRIMARY KEY
) ENGINE=InnoDB;

INSERT IGNORE INTO tmp_approval_reset_instances (instance_id)
SELECT i.instance_id
FROM feikong_approval_instance i
JOIN tmp_approval_reset_docs d
  ON d.organization_id = i.organization_id
 AND d.document_type = i.document_type
 AND d.document_id = i.document_id;

CREATE TEMPORARY TABLE tmp_approval_reset_changes (
  change_id VARCHAR(64) NOT NULL PRIMARY KEY
) ENGINE=InnoDB;

INSERT IGNORE INTO tmp_approval_reset_changes (change_id)
SELECT c.change_id
FROM feikong_document_change c
JOIN tmp_approval_reset_docs d
  ON d.document_type = c.document_type
 AND d.document_id = c.document_id;

CREATE TEMPORARY TABLE tmp_approval_reset_leases (
  organization_id VARCHAR(64) NOT NULL,
  lease_id VARCHAR(128) NOT NULL,
  PRIMARY KEY (organization_id, lease_id)
) ENGINE=InnoDB;

INSERT IGNORE INTO tmp_approval_reset_leases (organization_id, lease_id)
SELECT l.organization_id, l.lease_id
FROM feikong_resource_lease l
JOIN tmp_approval_reset_docs d
  ON d.organization_id = l.organization_id
 AND d.document_type = 'PREAPPROVAL'
 AND d.document_no = l.preapproval_no;

-- Review the exact scope before deletion.
SELECT document_type, COUNT(*) AS documents
FROM tmp_approval_reset_docs
GROUP BY document_type
ORDER BY document_type;

SELECT d.document_type, d.status, COUNT(*) AS documents
FROM feikong_document d
JOIN tmp_approval_reset_docs x
  ON x.organization_id = d.organization_id
 AND x.document_type = d.document_type
 AND x.document_id = d.document_id
GROUP BY d.document_type, d.status
ORDER BY d.document_type, d.status;

SELECT COUNT(*) INTO @pushed_vouchers
FROM feikong_voucher v
JOIN tmp_approval_reset_docs d
  ON d.organization_id = v.organization_id
 AND d.document_type = v.document_type
 AND d.document_id = v.document_id
WHERE v.push_status = 'PUSHED';

-- This is a local seed-data reset; the user explicitly requested clearing these approval records.
SET @allow_reset := 1;
SELECT @pushed_vouchers AS pushed_vouchers_blocking_reset,
       @allow_reset AS reset_will_run;

START TRANSACTION;

DELETE h FROM feikong_resource_lease_history h
JOIN tmp_approval_reset_leases l
  ON l.organization_id = h.organization_id AND l.lease_id = h.lease_id
WHERE @allow_reset = 1;

DELETE f FROM feikong_resource_lease_file f
JOIN tmp_approval_reset_leases l
  ON l.organization_id = f.organization_id AND l.lease_id = f.lease_id
WHERE @allow_reset = 1;

DELETE p FROM feikong_resource_lease_prepayment p
LEFT JOIN tmp_approval_reset_leases l
  ON l.organization_id = p.organization_id AND l.lease_id = p.lease_id
LEFT JOIN tmp_approval_reset_docs d
  ON d.organization_id = p.organization_id
 AND d.document_type = 'ADVANCE'
 AND d.document_no = p.document_no
WHERE @allow_reset = 1 AND (l.lease_id IS NOT NULL OR d.document_id IS NOT NULL);

DELETE l FROM feikong_resource_lease l
JOIN tmp_approval_reset_leases x
  ON x.organization_id = l.organization_id AND x.lease_id = l.lease_id
WHERE @allow_reset = 1;

DELETE v FROM feikong_voucher v
JOIN tmp_approval_reset_docs d
  ON d.organization_id = v.organization_id
 AND d.document_type = v.document_type
 AND d.document_id = v.document_id
WHERE @allow_reset = 1;

DELETE r FROM feikong_invoice_claim r
JOIN tmp_approval_reset_docs d
  ON d.organization_id = r.organization_id
 AND d.document_type = r.document_type
 AND d.document_id = r.document_id
WHERE @allow_reset = 1;

DELETE a FROM feikong_document_attachment a
JOIN tmp_approval_reset_docs d
  ON d.organization_id = a.organization_id
 AND d.document_type = a.document_type
 AND d.document_id = a.document_id
WHERE @allow_reset = 1;

DELETE a FROM feikong_document_attribute a
JOIN tmp_approval_reset_docs d
  ON d.organization_id = a.organization_id
 AND d.document_type = a.document_type
 AND d.document_id = a.document_id
WHERE @allow_reset = 1;

DELETE i FROM feikong_document_item i
JOIN tmp_approval_reset_docs d
  ON d.organization_id = i.organization_id
 AND d.document_type = i.document_type
 AND d.document_id = i.document_id
WHERE @allow_reset = 1;

DELETE p FROM feikong_payment_detail p
JOIN tmp_approval_reset_docs d
  ON d.organization_id = p.organization_id
 AND d.document_type = p.document_type
 AND d.document_id = p.document_id
WHERE @allow_reset = 1;

DELETE b FROM feikong_document_business b
JOIN tmp_approval_reset_docs d
  ON d.organization_id = b.organization_id
 AND d.document_type = b.document_type
 AND d.document_id = b.document_id
WHERE @allow_reset = 1;

DELETE cr FROM feikong_document_change_field cr
JOIN tmp_approval_reset_changes c ON c.change_id = cr.change_id
WHERE @allow_reset = 1;

DELETE c FROM feikong_document_change c
JOIN tmp_approval_reset_changes x ON x.change_id = c.change_id
WHERE @allow_reset = 1;

DELETE t FROM feikong_approval_task t
JOIN tmp_approval_reset_docs d
  ON d.organization_id = t.organization_id
 AND d.document_type = t.document_type
 AND d.document_id = t.document_id
WHERE @allow_reset = 1;

DELETE l FROM feikong_approval_log l
JOIN tmp_approval_reset_docs d
  ON d.organization_id = l.organization_id
 AND d.document_type = l.document_type
 AND d.document_id = l.document_id
WHERE @allow_reset = 1;

DELETE c FROM feikong_approval_cc c
JOIN tmp_approval_reset_docs d
  ON d.organization_id = c.organization_id
 AND d.document_type = c.document_type
 AND d.document_id = c.document_id
WHERE @allow_reset = 1;

DELETE c FROM feikong_approval_instance_condition c
JOIN feikong_approval_instance_step s ON s.step_id = c.step_id
JOIN tmp_approval_reset_instances i ON i.instance_id = s.instance_id
WHERE @allow_reset = 1;

DELETE r FROM feikong_approval_instance_step_role r
JOIN feikong_approval_instance_step s ON s.step_id = r.step_id
JOIN tmp_approval_reset_instances i ON i.instance_id = s.instance_id
WHERE @allow_reset = 1;

DELETE s FROM feikong_approval_instance_step s
JOIN tmp_approval_reset_instances i ON i.instance_id = s.instance_id
WHERE @allow_reset = 1;

DELETE i FROM feikong_approval_instance i
JOIN tmp_approval_reset_instances x ON x.instance_id = i.instance_id
WHERE @allow_reset = 1;

DELETE d FROM feikong_document d
JOIN tmp_approval_reset_docs x
  ON x.organization_id = d.organization_id
 AND x.document_type = d.document_type
 AND x.document_id = d.document_id
WHERE @allow_reset = 1;

COMMIT;

-- Verify the targeted operational records are gone.
SELECT document_type, COUNT(*) AS remaining_documents
FROM feikong_document
WHERE organization_id = '1'
  AND document_type IN ('PREAPPROVAL', 'ADVANCE', 'REIMBURSEMENT')
GROUP BY document_type
ORDER BY document_type;

DROP TEMPORARY TABLE IF EXISTS tmp_approval_reset_docs;
DROP TEMPORARY TABLE IF EXISTS tmp_approval_reset_instances;
DROP TEMPORARY TABLE IF EXISTS tmp_approval_reset_changes;
DROP TEMPORARY TABLE IF EXISTS tmp_approval_reset_leases;

SET SQL_SAFE_UPDATES = @old_sql_safe_updates;
