# assets-extras — RikkaHub Work 非必要大文件存放分支

本分支（`assets-extras`）是 **orphan 分支**（无历史、无源码），只用于存放 RikkaHub Work
APK 中「非必要内置、可按需下载」的大文件。主线（master）不引用本分支任何内容。

- 提取自：`3.4.0-work.5`（versionCode 225）的 `app/src/main/assets/`
- 用途：应用内按需下载（或手动下载后放置）
- 本分支不保证向后兼容，随版本更新覆盖

## 文件清单

| 路径 | 大小 | 说明 |
|---|---:|---|
| `st-runtime.zip` | 5,603,751 B | 酒馆（SillyTavern 兼容）运行时，解压后为 `st-runtime/` 目录（16 MB，含 vendor 第三方库）。仅「酒馆运行时」实验开关开启时需要 |
| `mingli-extras/de440s.bsp` | 32,726,016 B | JPL DE440s 星历（二进制） |
| `mingli-extras/node-jhora-engine.js` | 429,550 B | node-jhora 排盘引擎（JS） |
| `mingli-extras/horoscope-engine.js` | 1,052,298 B | 占星引擎（JS） |
| `mingli-extras/lunar-engine.js` | 560,163 B | 农历引擎（JS） |
| `SHA256SUMS` | — | 以上文件的 SHA-256 |

> 注：`mingli-extras/` 这 4 个文件在 3.4.0-work.5 的命理资产中**全仓无调用点**（吠陀走 Python 的 pyjhora，
> 与本分支的 node-jhora JS 引擎无关），从 APK 移除不影响功能；此处留档以防将来需要。

## 下载地址

分支名形式（可能被 CDN 缓存，建议发布时固定到 commit SHA）：

```
https://raw.githubusercontent.com/ziwa0213-crypto/rikkahub_work/assets-extras/st-runtime.zip
https://raw.githubusercontent.com/ziwa0213-crypto/rikkahub_work/assets-extras/mingli-extras/de440s.bsp
https://raw.githubusercontent.com/ziwa0213-crypto/rikkahub_work/assets-extras/mingli-extras/node-jhora-engine.js
https://raw.githubusercontent.com/ziwa0213-crypto/rikkahub_work/assets-extras/mingli-extras/horoscope-engine.js
https://raw.githubusercontent.com/ziwa0213-crypto/rikkahub_work/assets-extras/mingli-extras/lunar-engine.js
```

固定到 commit 的写法：把 `assets-extras` 换成 40 位 commit SHA。

## 校验

下载后应对照 `SHA256SUMS` 校验（或直接比对下表的 sha256）：

| 文件 | SHA-256 |
|---|---|
| `st-runtime.zip` | `fc0a43d12b083f13c87da0967678111f37e14f98aac3fc5a4de306c22195ed20` |
| `mingli-extras/de440s.bsp` | `c1c7feeab882263fc493a9d5a5b2ddd71b54826cdf65d8d17a76126b260a49f2` |
| `mingli-extras/node-jhora-engine.js` | `7f030c6f88f584701c5c38b86beefcc4dea4537a31c9159b917cffeb5d2aa931` |
| `mingli-extras/horoscope-engine.js` | `d211a041d1d88817338bbb137f10cdcf7e8793efe8602a94f476acbcfa54a4b1` |
| `mingli-extras/lunar-engine.js` | `20a356d14dd0d35f11921a8001e0138f978fe2d36591d76db0c4a417b29d5f75` |

## 使用方式（应用内）

- 取到文件后写入应用私有目录（如 `filesDir/st-runtime/`），与 APK 内 `assets/` 同名路径可直接替换
- `st-runtime.zip` 解压后得到 `st-runtime/` 目录
- 国内网络访问 `raw.githubusercontent.com` 可能失败，建议在设置中提供镜像/手动放置入口
