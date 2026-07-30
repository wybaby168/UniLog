# UniLog Website

UniLog 官方网站，包含产品首页、完整项目文档中心与公开 Java API 参考。

- 生产地址：<https://uni-log.flyfish.group>
- 文档中心：<https://uni-log.flyfish.group/docs>
- API 参考：<https://uni-log.flyfish.group/api>

## 本地运行

```bash
npm install
npm run dev
```

`npm run dev` 与 `npm run build` 会先执行 `scripts/sync-content.mjs`，从仓库根目录同步：

- `README.md` 与 `docs/*.md`
- 非示例模块中 `src/main/java` 下的全部公开 Java 类型及成员签名

因此官网文档与 API 参考始终由真实源码生成，不维护第二份手工副本。

## 验证

```bash
npm test
npm run lint
```

网站使用 vinext 生成 Cloudflare Worker 兼容的 ESM 构建产物。

## 发布

```bash
npm run deploy:cloudflare
```

发布脚本执行生产构建，将 `dist/server/index.js` 与静态资源部署为名为 `unilog`
的 Cloudflare Worker，并绑定 `uni-log.flyfish.group` Custom Domain。脚本自动读取
当前 Git 提交 SHA，写入 Cloudflare Worker 的版本标签和发布说明，使线上版本能够
反查到精确源码。

运行发布命令的 Cloudflare 身份需要 Workers、静态资源与 Workers Routes 写权限。
