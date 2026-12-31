# WorldSafe 发布手册

维护版按北京时间（Asia/Shanghai）使用 CalVer。Git 标签有小写 `v`，版本字段省略前缀。旧标签和已发布附件保持不变。

| 类型 | 当天首次 | 当天第二次 |
| --- | --- | --- |
| stable | `v2026.12.31` | `v2026.12.31.2` |
| alpha | `v2026.12.31-alpha.1` | `v2026.12.31-alpha.2` |
| beta | `v2026.12.31-beta.1` | `v2026.12.31-beta.2` |
| rc | `v2026.12.31-rc.1` | `v2026.12.31-rc.2` |

各类型独立计数。取当天已有标签的最大数字序号加一，次日重置。正式版没有 `.1`，不接受无效日期、跳号或覆盖旧标签。预发布不更新 Latest。

## 操作

1. 在 `master` 的 `changelog/pending.md` 写入本版说明，包含需要用户采取的升级、备份或回滚措施。每版单独准备，转正式版时也要写完整说明。
2. 将说明和代码合并到 `master`。选择 Actions → **Prepare CalVer release** → Run workflow，分支选 `master`，选择发布类型。此操作会提交版本和说明，并启动 [build-and-release.yml](../.github/workflows/build-and-release.yml) 的验证与发布。需要 Actions 写入分支和启动工作流的权限。
3. 检查后续验证工作流、GitHub Release、标签指向和附件。准备任务成功只代表验证已启动。若构建失败且尚无标签，当天修复后可从原验证工作流重试。跨日须将未发布的版本说明移回 `changelog/pending.md` 并重新编号。已发布版本有误时另发新版。

## 版本与校验

根目录 `gradle.properties` 的 `version` 是构建版本来源。手动提交版本变化也会启动验证与发布。工作流在构建前和上传前都校验日期、序号和版本说明。

在已同步所有远端标签的干净工作区执行以下命令。前两条只预览和测试，最后一条会准备下一版并将说明归档到 `changelog/<版本>.md`，不会创建标签或上传附件。

```sh
python3 scripts/calver.py --next stable
python3 tests/test_calver.py
python3 scripts/calver.py --prepare stable
```

Fabric 校验只覆盖构建、代码或元数据，不能代替游戏内验证。
