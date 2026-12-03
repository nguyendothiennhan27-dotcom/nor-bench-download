#!/usr/bin/env node
// Làm rối giao diện: tách từng khối <script> (không có src=), bỏ khoảng trắng/chú thích
// bằng esbuild, KHÔNG đổi tên biến/hàm (giữ nguyên các lời gọi từ onclick="" và từ Java).
// Lỗi ở đâu thì giữ nguyên khối đó, không bao giờ làm hỏng build.
const fs = require('fs');
const { execFileSync } = require('child_process');

const path = process.argv[2];
if (!path) { console.error('dùng: node minify-ui.js <tệp.html>'); process.exit(1); }
const esbuildBin = process.env.ESBUILD_BIN || 'npx';
const esbuildArgs = (process.env.ESBUILD_BIN ? [] : ['--yes', 'esbuild@0.21.5']);

function minifyOne(code) {
  const args = [...esbuildArgs, '--minify-whitespace', '--minify-syntax', '--target=es2019', '--charset=utf8', '--loader=js'];
  const out = execFileSync(esbuildBin, args, { input: code, encoding: 'utf8', maxBuffer: 64 * 1024 * 1024 });
  return out;
}

const html = fs.readFileSync(path, 'utf8');
const re = /(<script(?![^>]*\bsrc=)[^>]*>)([\s\S]*?)(<\/script>)/g;
let out = '', last = 0, n = 0, ok = 0, failed = 0;
let m;
while ((m = re.exec(html)) !== null) {
  out += html.slice(last, m.index);
  n++;
  let mini = m[2];
  try {
    mini = minifyOne(m[2]);
    ok++;
  } catch (e) {
    failed++;
    console.warn(`cảnh báo: khối script #${n} làm rối lỗi, giữ nguyên bản gốc: ${String(e).slice(0, 200)}`);
  }
  out += m[1] + mini + m[3];
  last = re.lastIndex;
}
out += html.slice(last);

if (ok === 0 && n > 0) {
  console.warn('cảnh báo: không khối nào làm rối được, giữ nguyên tệp gốc.');
  process.exit(0); // không ghi đè, giữ tệp gốc nguyên vẹn
}
fs.writeFileSync(path, out, 'utf8');
console.log(`Làm rối xong: ${n} khối, ${ok} thành công, ${failed} giữ nguyên. ${Buffer.byteLength(html)} -> ${Buffer.byteLength(out)} byte.`);
