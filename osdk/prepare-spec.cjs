// 把契约里的中文 tag 归一为英文 API 分组名，避免生成器的类名被中文污染。
// 用法: node osdk/prepare-spec.js <openapi.json> <out.json>
const fs = require('fs');

const TAG_MAP = {
  'OpenAPI 对象': 'OpenApiMeta',
  'OpenAPI 行为': 'OpenApiAction',
  'OpenAPI 函数': 'OpenApiFunction',
  'OpenAPI 属性': 'OpenApiProperty',
  'OpenAPI 关系': 'OpenApiRelation',
  'OpenAPI 行为调度': 'OpenApiScheduling',
};

const [, , src, dst] = process.argv;
if (!src || !dst) {
  console.error('usage: node prepare-spec.js <openapi.json> <out.json>');
  process.exit(1);
}

const spec = JSON.parse(fs.readFileSync(src, 'utf8'));
const seen = [];

for (const [path, item] of Object.entries(spec.paths || {})) {
  for (const op of Object.values(item)) {
    if (!op || typeof op !== 'object' || !Array.isArray(op.tags)) continue;
    op.tags = op.tags.map((tag) => {
      if (!TAG_MAP[tag]) {
        console.error(`unknown tag "${tag}" at ${path}, update TAG_MAP in ${__filename}`);
        process.exit(1);
      }
      if (!seen.includes(tag)) seen.push(tag);
      return TAG_MAP[tag];
    });
  }
}

const order = Object.keys(TAG_MAP);
spec.tags = order
  .filter((tag) => seen.includes(tag))
  .map((tag) => ({ name: TAG_MAP[tag], description: tag }));

fs.writeFileSync(dst, JSON.stringify(spec, null, 2));
console.log(`tags normalized -> ${dst}: ${spec.tags.map((t) => t.name).join(', ')}`);
