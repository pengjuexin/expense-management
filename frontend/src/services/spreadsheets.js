/** 项目源码模块：实现文件名所示的页面、组件或基础功能。 */
/** 实现此模块的界面或数据处理逻辑；关键参数：value。 */
const escapeXml = (value) => String(value ?? '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;').replace(/'/g, '&apos;');
const encoder = new TextEncoder();

/** 实现此模块的界面或数据处理逻辑；关键参数：bytes。 */
function crc32(bytes) {
  let crc = 0xffffffff;
  for (const byte of bytes) {
    crc ^= byte;
    for (let bit = 0; bit < 8; bit += 1) crc = (crc >>> 1) ^ (crc & 1 ? 0xedb88320 : 0);
  }
  return (crc ^ 0xffffffff) >>> 0;
}
/** 实现此模块的界面或数据处理逻辑；关键参数：view、offset、value。 */
function write16(view, offset, value) { view.setUint16(offset, value, true); }
/** 实现此模块的界面或数据处理逻辑；关键参数：view、offset、value。 */
function write32(view, offset, value) { view.setUint32(offset, value >>> 0, true); }
/** 实现此模块的界面或数据处理逻辑；关键参数：chunks。 */
function joinBytes(chunks) {
  const length = chunks.reduce((sum, chunk) => sum + chunk.length, 0);
  const result = new Uint8Array(length); let offset = 0;
  chunks.forEach((chunk) => { result.set(chunk, offset); offset += chunk.length; });
  return result;
}
/** 实现此模块的界面或数据处理逻辑；关键参数：entries。 */
function zipStore(entries) {
  const localChunks = []; const centralChunks = []; let localOffset = 0;
  entries.forEach(([filename, text]) => {
    const name = encoder.encode(filename); const data = encoder.encode(text); const checksum = crc32(data);
    const local = new Uint8Array(30); const localView = new DataView(local.buffer);
    write32(localView, 0, 0x04034b50); write16(localView, 4, 20); write16(localView, 6, 0); write16(localView, 8, 0);
    write32(localView, 14, checksum); write32(localView, 18, data.length); write32(localView, 22, data.length);
    write16(localView, 26, name.length); write16(localView, 28, 0);
    localChunks.push(local, name, data);

    const central = new Uint8Array(46); const centralView = new DataView(central.buffer);
    write32(centralView, 0, 0x02014b50); write16(centralView, 4, 20); write16(centralView, 6, 20);
    write16(centralView, 8, 0); write16(centralView, 10, 0); write32(centralView, 16, checksum);
    write32(centralView, 20, data.length); write32(centralView, 24, data.length); write16(centralView, 28, name.length);
    write16(centralView, 30, 0); write16(centralView, 32, 0); write16(centralView, 34, 0); write16(centralView, 36, 0);
    write32(centralView, 38, 0); write32(centralView, 42, localOffset);
    centralChunks.push(central, name);
    localOffset += local.length + name.length + data.length;
  });
  const centralDirectory = joinBytes(centralChunks);
  const end = new Uint8Array(22); const endView = new DataView(end.buffer);
  write32(endView, 0, 0x06054b50); write16(endView, 4, 0); write16(endView, 6, 0);
  write16(endView, 8, entries.length); write16(endView, 10, entries.length);
  write32(endView, 12, centralDirectory.length); write32(endView, 16, localOffset); write16(endView, 20, 0);
  return joinBytes([joinBytes(localChunks), centralDirectory, end]);
}
/** 实现此模块的界面或数据处理逻辑；关键参数：index。 */
function columnName(index) {
  let number = index + 1; let name = '';
  while (number > 0) { const digit = (number - 1) % 26; name = String.fromCharCode(65 + digit) + name; number = Math.floor((number - 1) / 26); }
  return name;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：filename、rows。 */
export function downloadExcel(filename, rows) {
  const sheetRows = rows.map((row, rowIndex) => '<row r="' + (rowIndex + 1) + '">' + row.map((value, columnIndex) => {
    const cell = columnName(columnIndex) + (rowIndex + 1);
    return '<c r="' + cell + '" t="inlineStr"><is><t xml:space="preserve">' + escapeXml(value) + '</t></is></c>';
  }).join('') + '</row>').join('');
  const entries = [
    ['[Content_Types].xml', '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>'],
    ['_rels/.rels', '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>'],
    ['xl/workbook.xml', '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="数据" sheetId="1" r:id="rId1"/></sheets></workbook>'],
    ['xl/_rels/workbook.xml.rels', '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>'],
    ['xl/worksheets/sheet1.xml', '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>' + sheetRows + '</sheetData></worksheet>'],
  ];
  const blob = new Blob([zipStore(entries)], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' });
  const url = URL.createObjectURL(blob); const link = document.createElement('a');
  link.href = url; link.download = filename.toLowerCase().endsWith('.xlsx') ? filename : filename.replace(/\.xls$/i, '') + '.xlsx';
  link.click(); setTimeout(() => URL.revokeObjectURL(url), 1000);
}

/** 实现此模块的界面或数据处理逻辑；关键参数：text。 */
function parseDelimited(text) {
  const rows = []; let row = []; let value = ''; let quoted = false;
  const source = String(text).replace(/^\ufeff/, '');
  for (let i = 0; i < source.length; i += 1) {
    const char = source[i];
    if (char === '"' && quoted && source[i + 1] === '"') { value += '"'; i += 1; }
    else if (char === '"') quoted = !quoted;
    else if (char === ',' && !quoted) { row.push(value); value = ''; }
    else if ((char === '\n' || char === '\r') && !quoted) {
      if (char === '\r' && source[i + 1] === '\n') i += 1;
      row.push(value); if (row.some((cell) => cell.trim())) rows.push(row); row = []; value = '';
    } else value += char;
  }
  row.push(value); if (row.some((cell) => cell.trim())) rows.push(row);
  return rows;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：buffer、filename。 */
async function unzipEntry(buffer, filename) {
  const view = new DataView(buffer);
  const min = Math.max(0, view.byteLength - 65557);
  let eocd = -1;
  for (let offset = view.byteLength - 22; offset >= min; offset -= 1) {
    if (view.getUint32(offset, true) === 0x06054b50) { eocd = offset; break; }
  }
  if (eocd < 0) throw new Error('无法读取 Excel 压缩包');
  const entryCount = view.getUint16(eocd + 10, true);
  let cursor = view.getUint32(eocd + 16, true);
  const decoder = new TextDecoder();
  for (let index = 0; index < entryCount; index += 1) {
    if (view.getUint32(cursor, true) !== 0x02014b50) break;
    const method = view.getUint16(cursor + 10, true);
    const compressedSize = view.getUint32(cursor + 20, true);
    const nameLength = view.getUint16(cursor + 28, true);
    const extraLength = view.getUint16(cursor + 30, true);
    const commentLength = view.getUint16(cursor + 32, true);
    const localOffset = view.getUint32(cursor + 42, true);
    const name = decoder.decode(new Uint8Array(buffer, cursor + 46, nameLength));
    if (name === filename) {
      const localNameLength = view.getUint16(localOffset + 26, true);
      const localExtraLength = view.getUint16(localOffset + 28, true);
      const dataOffset = localOffset + 30 + localNameLength + localExtraLength;
      const compressed = new Uint8Array(buffer, dataOffset, compressedSize);
      if (method === 0) return compressed;
      if (method !== 8 || typeof DecompressionStream === 'undefined') throw new Error('当前浏览器无法解压 XLSX，请另存为 CSV 后导入');
      const stream = new Blob([compressed]).stream().pipeThrough(new DecompressionStream('deflate-raw'));
      return new Uint8Array(await new Response(stream).arrayBuffer());
    }
    cursor += 46 + nameLength + extraLength + commentLength;
  }
  return null;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：reference。 */
function columnIndex(reference) {
  const letters = String(reference || '').match(/^[A-Z]+/i)?.[0]?.toUpperCase() || 'A';
  return [...letters].reduce((value, char) => value * 26 + char.charCodeAt(0) - 64, 0) - 1;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：file。 */
async function readXlsx(file) {
  const buffer = await file.arrayBuffer();
  const [sheetBytes, sharedBytes] = await Promise.all([
    unzipEntry(buffer, 'xl/worksheets/sheet1.xml'), unzipEntry(buffer, 'xl/sharedStrings.xml'),
  ]);
  if (!sheetBytes) throw new Error('Excel 文件中没有第一张工作表');
  const parser = new DOMParser();
  const sharedDoc = sharedBytes ? parser.parseFromString(new TextDecoder().decode(sharedBytes), 'application/xml') : null;
  const shared = sharedDoc ? [...sharedDoc.getElementsByTagName('si')].map((item) => [...item.getElementsByTagName('t')].map((part) => part.textContent || '').join('')) : [];
  const sheet = parser.parseFromString(new TextDecoder().decode(sheetBytes), 'application/xml');
  const rows = [...sheet.getElementsByTagName('row')].map((row) => {
    const result = [];
    [...row.getElementsByTagName('c')].forEach((cell) => {
      const type = cell.getAttribute('t'); const index = columnIndex(cell.getAttribute('r'));
      let value = type === 'inlineStr' ? [...cell.getElementsByTagName('t')].map((part) => part.textContent || '').join('') : cell.getElementsByTagName('v')[0]?.textContent || '';
      if (type === 's') value = shared[Number(value)] || '';
      result[index] = value;
    });
    return result.map((value) => value ?? '');
  });
  return rows.filter((row) => row.some((value) => String(value).trim()));
}

/** 实现此模块的界面或数据处理逻辑；关键参数：file。 */
export async function readExcelRows(file) {
  const extension = file.name.split('.').pop().toLowerCase();
  if (extension === 'xlsx') return readXlsx(file);
  const text = await file.text();
  if (extension === 'xls' && /<table[\s>]/i.test(text)) {
    const documentNode = new DOMParser().parseFromString(text, 'text/html');
    return [...documentNode.querySelectorAll('table tr')].map((row) => [...row.querySelectorAll('th,td')].map((cell) => cell.textContent.trim())).filter((row) => row.length);
  }
  if (extension === 'csv' || extension === 'txt') return parseDelimited(text);
  throw new Error('请选择 .xlsx、Excel 模板 .xls 或 CSV 文件');
}
