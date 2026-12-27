# 贡献指南

- 提 Issue 前先搜一下已有条目；报 Bug 请带上版本、机型、Root 管理器与最近输出。
- 代码保持纯 Java + XML、无 Gradle；构建方式见 README「构建」一节。
- 提交前请跑一次 `./build.sh` 并确认 `apksigner verify` 通过。
- 涉及界面或动态文案时，同步补 `I18n.java` 的中英文。
- 不要把 token、密码、订阅、节点密钥写进提交、截图或 Issue。
- 图片素材按 CC BY-NC-SA 4.0，新增素材请注明来源与作者；本项目禁止商用。
