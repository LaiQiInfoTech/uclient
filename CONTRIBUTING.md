# Contributing to uclient

感谢你愿意改进 uclient。提交前请遵守以下约定：

- 先阅读 [README](README.md) 与对应运行时的文档，确认改动属于公共 SDK 契约，不引入任何站点私有逻辑。
- 每个 Pull Request 聚焦一个独立问题，说明改动目的、影响范围与验证方式。
- 新增或修改公共 API 时，同时更新类型声明、运行时实现、测试与对应 README / `docs/` 文档。
- 保持 Node、浏览器、Java 与 Spring 契约一致；跨运行时改动需同时覆盖四个实现。
- 不要提交凭据、内部域名、业务项目名称或私有集成代码。

## 本地验证

```bash
pnpm docs:build
pnpm --dir uclient-node verify
pnpm --dir uclient-js verify
./gradlew build
```

提交 Pull Request 前请确认以上命令通过，并在描述中附上验证结果。
