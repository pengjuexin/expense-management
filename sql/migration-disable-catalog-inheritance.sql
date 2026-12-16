-- 旧库在启动新版服务前执行。优先恢复节点自己的已发布版本，再保留原先继承的版本。
USE my_app;
SET NAMES utf8mb4;

DROP TEMPORARY TABLE IF EXISTS tmp_catalog_config_snapshot;
CREATE TEMPORARY TABLE tmp_catalog_config_snapshot AS
WITH RECURSIVE ancestors AS (
  SELECT child.node_id, parent.node_id AS ancestor_id, parent.parent_node_id,
         parent.own_form, parent.own_flow, parent.form_config_id, parent.flow_config_id, 1 AS depth
  FROM feikong_config_catalog_node child
  JOIN feikong_config_catalog_node parent ON parent.node_id = child.parent_node_id
  WHERE child.own_form = 0 OR child.own_flow = 0
  UNION ALL
  SELECT a.node_id, parent.node_id, parent.parent_node_id,
         parent.own_form, parent.own_flow, parent.form_config_id, parent.flow_config_id, a.depth + 1
  FROM ancestors a
  JOIN feikong_config_catalog_node parent ON parent.node_id = a.parent_node_id
  WHERE a.depth < 63
), ranked AS (
  SELECT a.*,
         ROW_NUMBER() OVER (PARTITION BY node_id ORDER BY (own_form = 1 AND form_config_id IS NOT NULL) DESC, depth) AS form_rank,
         ROW_NUMBER() OVER (PARTITION BY node_id ORDER BY (own_flow = 1 AND flow_config_id IS NOT NULL) DESC, depth) AS flow_rank
  FROM ancestors a
)
SELECT n.node_id,
       CASE WHEN n.own_form = 1 THEN n.form_config_id
            ELSE COALESCE(
              (SELECT v.version_id FROM feikong_config_version v
               WHERE v.config_kind = 'form' AND v.config_key = n.node_id AND v.version_status = 'PUBLISHED'
               ORDER BY v.version_no DESC LIMIT 1),
              CASE WHEN f.own_form = 1 THEN f.form_config_id END
            ) END AS form_config_id,
       CASE WHEN n.own_flow = 1 THEN n.flow_config_id
            ELSE COALESCE(
              (SELECT v.version_id FROM feikong_config_version v
               WHERE v.config_kind = 'flow' AND v.config_key = n.node_id AND v.version_status = 'PUBLISHED'
               ORDER BY v.version_no DESC LIMIT 1),
              CASE WHEN w.own_flow = 1 THEN w.flow_config_id END
            ) END AS flow_config_id
FROM feikong_config_catalog_node n
LEFT JOIN ranked f ON f.node_id = n.node_id AND f.form_rank = 1
LEFT JOIN ranked w ON w.node_id = n.node_id AND w.flow_rank = 1
WHERE n.own_form = 0 OR n.own_flow = 0;

START TRANSACTION;
UPDATE feikong_config_catalog_node n
JOIN tmp_catalog_config_snapshot s ON s.node_id = n.node_id
SET n.form_config_id = s.form_config_id, n.flow_config_id = s.flow_config_id,
    n.own_form = 1, n.own_flow = 1;
COMMIT;

DROP TEMPORARY TABLE tmp_catalog_config_snapshot;
