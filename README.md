# Dungeon Finder GUI

Swing 桌面前端，调用根目录子模块 [`dungeon-finder`](../dungeon-finder) 引擎（JNI）。布局与交互对齐 MultiMonument Finder：左侧参数、右侧结果表、中英切换、开始/停止。

## 环境要求

- **Java 17+**
- 编译原生库：Windows 上需 **MSYS2 MinGW**（`C:\msys64\ucrt64\bin` 含 `gcc` / `g++` / `cmake` / `ninja`）
- 子模块指向本地兄弟仓库 `../dungeon-finder`（相对 URL）

## 初始化与构建

```bash
git submodule update --init --recursive
# 若本地 file 协议被拒绝：
#   git -c protocol.file.allow=always submodule update --init --recursive
# 再确保引擎内 cubiomes 已拉取：
#   git -C dungeon-finder submodule update --init --recursive

gradlew.bat buildNative DungeonFinderJar
```

输出：`build/libs/DungeonFinder-1.0.jar`（内嵌 `/native/windows/dungeonjni.dll` 等）。

也可：`run.bat`（自动选最新 JAR）。

手动指定库路径：

```bash
java -Djava.library.path=build/native -jar build/libs/DungeonFinder-1.0.jar
```

## 界面与 CLI 对应

| GUI | CLI (`dungeon-finder`) |
|-----|------------------------|
| 种子 / 种子文件 | `--seed` / 批量逐种子调用 |
| 版本 | `--version` |
| 线程数 | `--threads` |
| Min/Max XZ 或正方形边长 | `--min-x` … / 换算 AABB |
| 模式 single / multi | 默认单点 / `--multi` |
| 最少连数 | `--links`（仅 multi，≥2） |
| 怪物多选 | `--mob skeleton,zombie,spider,cave_spider` |
| 层 normal/deep | `--layer`（仅地牢；multi 忽略） |
| 来源 dungeon/mineshaft | `--source`（默认 all；multi 可混算） |
| 分块边长 | `--tile-size`（默认 2048；≤0 关闭） |
| 结果表 / 导出 CSV | CLI 文本输出 |
| 复制 `/tp` | 笼子坐标或 AFK 点 |

**单种子 Tab**：完整参数。  
**批量 Tab**：选一行一个种子的文本文件（`#` 注释；可取 CSV 首列），其余参数同单种子，顺序跑每个种子，结果带 `seed` 列。

## 验收提示

同一种子、同一 AABB、同一版本下，GUI 结果应与 CLI `dungeon-finder` 一致。停止按钮会置取消标志并丢弃未完成 worker 的后续结果。
