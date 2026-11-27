# Design QA

## Reference

- Requirements: `/Users/pengjuexin/Documents/武汉皇冠/需求说明书/皇冠费控配置管理模块需求.docx`
- The document screenshots are visual and behavior references only; implementation code was not copied from the document or prototype.
- Reference screenshots extracted for inspection: `/private/tmp/feikong-demand/image1.png` through `image17.png`.

## Screenshot inventory

| Screenshot | Size | Reference area |
| --- | ---: | --- |
| image1.png | 1267×700 | Staff and department management |
| image2.png–image5.png | 1269×730, 1267×623, 1268×416, 1268×545 | Roles, role members, member assignment and permission scope |
| image6.png–image7.png | 1265×537, 1269×509 | Configuration center and navigation tree |
| image8.png–image10.png | 2638×1236, 1267×704, 1269×641 | Form designer, field properties and templates |
| image11.png–image16.png | 1267×688, 1266×717, 1267×711, 1268×697, 2424×1288, 1266×688 | Approval flow designer, node properties and dialogs |
| image17.png | 1266×699 | Account and department management |

## Implementation capture

- Local demo URL: `http://127.0.0.1:3000/?demo=1`
- Requested browser: Safari. Launch was attempted after the user authorized it, but macOS could not start the installed Safari app (`kLSNoExecutableErr`; direct launch also exited with code 134).
- No implementation screenshots were captured. Therefore, visual matching against the document screenshots and interaction behavior in a rendered browser remain unverified.

## States to compare when browser capture is available

- Staff: company/department tree, child-department toggle, filters, table columns, add/edit employee and import/export actions.
- Roles: selected role card, member table, assignment dialog and permission-scope dialog.
- Configuration center: navigation tree, form canvas and property/template panel, flow graph, node properties, sign and condition dialogs.
- Accounts: account filters, expanded department hierarchy, category/count columns, and create/edit/delete/import/export actions.
- Related application documents: verify document fields and available actions reflect the configured form and approval flow.

final result: blocked
