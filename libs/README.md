# libs/

第三方运行/编译依赖（ASM、Gson、mapping-io、Mixin、MixinExtras、NightConfig、tiny-remapper、typetools）。

这些 `.jar` **不提交到仓库**。首次构建前运行：

```bash
python3 tools/fetch_libs.py
```

脚本会下载到本目录并校验 SHA-256（离线环境可自行从 Maven Central / Fabric Maven 下载同名文件放入本目录）。
第三方组件许可见仓库根目录 [NOTICE.md](../NOTICE.md)。
