# 玄学占卜平台（塔罗 + 六爻）

首页提供两个入口：**塔罗牌占卜**（原有功能）与 **六爻占卜**（新做，标 Beta）。
两者共用同一套 DeepSeek 解读通道，排盘/抽牌都在后端完成，AI 只负责生成解读文字。

```
tarot-backend/    Spring Boot 2.7 + Java 11，端口 8081
tarot-frontend/   纯静态页面（原生 HTML/CSS/JS，无构建步骤）
```

---

## 一、本地运行

### 0. 一键启动（推荐）

项目根目录下有三个启动脚本，任选一个：

| 文件 | 适用 | 说明 |
| --- | --- | --- |
| `start.bat` | **Windows 双击** | 最简单，双击即可 |
| `start.ps1` | Windows / PowerShell | 功能最全，见下方参数 |
| `start.sh` | Git Bash / Linux 服务器 | 以后部署到 Linux 用的就是它 |

```powershell
.\start.ps1                 # 一键启动：查环境 → 停旧服务 → 起服务 → 开浏览器
.\start.ps1 -Stop           # 只停止服务
.\start.ps1 -NoBrowser      # 启动但不开浏览器
.\start.ps1 -Port 8082      # 换端口
```

```bash
./start.sh                  # 同上（Git Bash / Linux）
./start.sh --jar            # 用打包好的 jar 启动（部署场景）
./start.sh --stop           # 只停止
```

脚本帮你处理了这台机器上最容易踩的三个坑：

1. **PATH 上的 `java` 是 Java 8**，而项目要 Java 11。脚本会自动找到 JDK 11+（优先读 JDK 自带的
   `release` 文件，比解析 `java -version` 稳），并通过 `JAVA_HOME` 交给 Maven。
2. **上一次没关干净、8081 还被占着**。脚本会先找到占用端口的进程并停掉。
3. **不会开一堆窗口**。后端在当前窗口前台运行，日志直接可见，`Ctrl + C` 即可停止。

> 注意：`start.sh` 在本机是 Windows PowerShell 环境里跑不起来（Git Bash 的 MSYS 需要命名管道，
> 受限环境下会报 `couldn't create signal pipe`）；它是给你在 Git Bash 或以后的 Linux 服务器上用的。

### 1. 手动启动后端

```bash
cd tarot-backend
mvn spring-boot:run
```

### 2. 直接访问

浏览器打开 <http://127.0.0.1:8081/>

后端已经配好把同级的 `tarot-frontend` 目录一起托管（见 `application.properties` 的
`spring.web.resources.static-locations` 最后一项 `file:../tarot-frontend/`），
所以**只跑这一个服务就够了**，页面和接口同源，不需要再开静态服务器，也没有跨域问题。

> 前提：`tarot-backend` 与 `tarot-frontend` 必须保持同级目录关系。

### 3. 如果你更习惯用 VSCode Live Server 之类单独跑前端

也可以。`js/common.js` 里的接口地址会自动判断：

| 打开方式 | 实际请求的接口 |
| --- | --- |
| 后端托管（`127.0.0.1:8081`） | `http://127.0.0.1:8081/api`（同源） |
| Live Server（`localhost:5500` 等） | `http://localhost:8081/api` |
| 局域网/手机访问（`192.168.x.x:5500`） | `http://192.168.x.x:8081/api` |
| 双击 html（`file://`） | `http://127.0.0.1:8081/api` |
| 线上域名 | 同源 `/api`（由 Nginx 反代到后端） |

要写死成固定地址，改 `js/common.js` 顶部的 `API_BASE_URL_OVERRIDE` 即可。

---

## 二、AI 解读与 DeepSeek Key

有两种用法，前端页面上都能切换：

1. **免费通道（访客不填 Key）**：使用**站长自己的**平台 Key 垫付，每个 IP **每天 5 次**，
   塔罗与六爻**共用同一份额度**。

   这个 Key 的读取优先级是：

   | 优先级 | 来源 | 用途 |
   | --- | --- | --- |
   | 1（高） | 环境变量 `PLATFORM_API_KEY` | **部署到服务器时用这个**，Key 不落盘到代码里 |
   | 2（低） | `application.properties` 里的 `platform.api-key` | 本地实训 / 演示的默认值，起服务即用 |

   本地直接 `mvn spring-boot:run` 就会用配置文件里那个 Key；上线时改成环境变量注入即可覆盖：

   ```bash
   # Linux / macOS
   PLATFORM_API_KEY=sk-上线用的key java -jar tarot-backend-1.0.0.jar

   # Windows PowerShell
   $env:PLATFORM_API_KEY="sk-上线用的key"; mvn spring-boot:run
   ```

   两边都为空时，免费通道关闭，页面会提示「服务器未配置平台 Key」并引导访客填自己的 Key。

   ⚠️ **注意**：**本仓库的 `application.properties` 没有填默认 Key**（`platform.api-key` 留空），`PLATFORM_API_KEY` 环境变量是免费通道唯一的 Key 来源；不设置的话只能由访客填写自己的 Key。
   - 不要把真实 Key 提交到公开仓库；在 DeepSeek 控制台给 Key 设好额度上限。
   - 额度是**按 IP** 记的，并且存在内存里：**重启服务就重置**，多实例部署也不会共享计数。
   - 部署到 Nginx 后面时，务必让 Nginx 转发 `X-Forwarded-For`，否则所有访客会被算成同一个 IP、
     共用 5 次额度（代码已优先读这个头）。

2. **访客自填 Key**：在页面上填写自己的 DeepSeek API Key，**不限次数**。
   Key 存在浏览器 `localStorage`，不会上传服务器；换浏览器需要重填。

> 后端拿不到 Key 或调用 DeepSeek 失败时，会**自动降级**为本地排盘/牌面文字解读，
> 保证页面始终有内容可看，而不是只报一个错。

---

## 三、接口清单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/tarot/draw` | 抽牌。`{ deckType: 1\|2\|3, drawCount: 1-78 }` |
| POST | `/api/liuyao/divinate` | 起卦 + 装卦，返回本卦/变卦/纳甲六亲六神世应 |
| POST | `/api/ai/analyze` | AI 解读，塔罗与六爻共用，用 `type` 区分 |

`/api/ai/analyze` 请求体：

```jsonc
// 塔罗
{ "type": "tarot", "question": "…", "spreadType": "three",
  "cards": [{ "name": "…", "type": "…", "orientation": "正位", "meaning": "…" }],
  "userApiKey": "sk-…" }        // 可选，不传则走免费通道

// 六爻
{ "type": "liuyao", "question": "…",
  "hexagram": { /* 直接回传 /api/liuyao/divinate 返回的 result 对象 */ },
  "userApiKey": "sk-…" }        // 可选
```

`type` 省略时按 `tarot` 处理，**旧版前端不改代码也能继续用**。

---

## 四、六爻实现说明

### 起卦方式

| 方式 | 说明 |
| --- | --- |
| `coin` 铜钱摇卦 | 三枚铜钱掷六次，背为阳(3)、字为阴(2)。6 老阴(动)、7 少阳、8 少阴、9 老阳(动) |
| `number` 数字起卦 | 先天八卦数（乾一兑二离三震四巽五坎六艮七坤八），第一个数定上卦、第二个数定下卦，两数之和除以 6 定动爻 |
| `manual` 手动指定 | 由调用方给出六爻的阴阳与动静 |

### 装卦内容

- **卦宫与世应**：按京房八宫卦序表定卦宫、宫五行、世爻位置（本宫卦世在六爻、一世卦在初爻……游魂在四、归魂在三），应爻与世爻隔三位。
- **纳甲**：乾纳甲壬、坤纳乙癸，其余六卦各纳本干，内外卦分别取表。
- **六亲**：以卦宫五行为「我」，同我兄弟、我生子孙、生我父母、我克妻财、克我官鬼。
- **六神**：按日干起，甲乙青龙、丙丁朱雀、戊勾陈、己螣蛇、庚辛白虎、壬癸玄武，自初爻上排。
- **动爻变卦**：老阳、老阴为动爻，动则变（阳变阴、阴变阳），生成变卦并给出变爻的纳甲与六亲。
- **参考用神**：按所问之事的关键字给出取用建议（妻财／官鬼／父母／子孙／兄弟／世爻），并给出理由。

### 计算口径（已知近似，代码里都有注释）

- **日柱**：儒略日推算，绝对准确。日界按传统 **23:00 换日**（`GanZhiService.DAY_BOUNDARY_HOUR` 可改）。
- **年柱**：以立春换年；**月柱**：以十二「节」为界，月干用五虎遁；**时柱**：时干用五鼠遁。
- **节气**：用「寿星公式」近似推算，适用 2000—2099 年，**个别年份可能相差一天**。
  如需严谨排盘，可把 `GanZhiService` 里的节气计算换成专业万年历。
- **变爻六亲**：以**本卦之宫**为我（主流排盘口径）。
  想改成按变卦之宫论，把 `LiuyaoService.CHANGED_RELATIVE_BY_ORIGINAL_PALACE` 置为 `false`。
- 排盘结果里会带上 `note` 字段，把这些口径一并告诉前端和 AI，避免口径混淆。

### 暂未实现（后续可加）

- 伏神／飞神、卦身、六亲俱全性检查。
- 时间起卦（传统梅花时间起卦用农历月日，需要农历转换数据，故先用「数字起卦」覆盖确定性起卦的需求）。
- 六十四卦的完整卦辞爻辞文本（目前只带一句简要卦义）。

---

## 五、部署到云服务器

1. 后端打成 jar：`cd tarot-backend && mvn clean package`，产物在 `target/tarot-backend-1.0.0.jar`。
2. 用环境变量注入平台 Key 后启动：
   ```bash
   PLATFORM_API_KEY=sk-xxx java -jar tarot-backend-1.0.0.jar
   ```
3. 前端两种放法：
   - **图省事**：把 `tarot-frontend` 目录放到 jar 同级，保留 `application.properties` 里的
     `file:../tarot-frontend/`；或把前端内容拷进 jar 的 `static/` 里。
   - **推荐**：用 Nginx 托管前端静态文件，并把 `/api` 反向代理到 `127.0.0.1:8081`，
     这样前后端同源，`js/common.js` 不需要改任何东西（会自动走同源 `/api`）。
     此时可以把 `application.properties` 里 `file:../tarot-frontend/` 那一项删掉。
4. 记得给 `RateLimitService` 的免费额度配上真实客户端 IP：
   如果前面挂了 Nginx，要确保转发 `X-Forwarded-For`，否则所有用户会被算成同一个 IP 共用 5 次。

---

## 六、本次改动清单

### 后端（新增）

- `model/Trigram.java` — 八卦枚举（含八卦编码、五行、卦符）
- `model/HexagramInfo.java` — 卦的基本信息（卦名、上下卦、卦宫、世应、卦义）
- `model/DivinationLine.java` — 装卦后的单爻
- `model/HexagramResult.java` — 完整排盘结果
- `model/GanZhi.java` — 干支（含旬空推算）
- `model/LiuyaoRequest.java` — 起卦请求体
- `service/HexagramRepository.java` — 六十四卦表、京房八宫卦序、八卦纳甲表、六亲/六神推演
- `service/GanZhiService.java` — 四柱推算、节气、月建
- `service/LiuyaoService.java` — 起卦 + 装卦
- `controller/LiuyaoController.java` — `POST /api/liuyao/divinate`

### 后端（修改）

- `service/AIService.java` — 抽出公用的调用与降级逻辑，新增六爻提示词；
  改用 Jackson 构造请求体（不再手工拼 JSON）、补上连接/读取超时
- `controller/AIController.java` — 支持 `type=tarot|liuyao`，共用免费额度，增加参数校验
- `controller/GlobalExceptionHandler.java` — 参数错误直接回显原因
- `resources/application.properties` — 增加前端静态目录，本地一个服务跑通前后端

### 前端

- `index.html` — 改为首页，两个入口卡片 + 说明
- `tarot.html` — 原塔罗页（从原 `index.html` 迁来），加了返回首页的导航
- `liuyao.html` + `js/liuyao.js` + `css/liuyao.css` — 六爻页（完整可用，标 Beta）
- `css/home.css` — 首页样式
- `js/common.js` — 新增：接口地址自适应、Markdown 渲染、Toast、API Key 本地记忆、赞助区注入
- `js/script.js` — 去掉与 `common.js` 重复的工具函数；接口地址改为自适应；
  修正重置牌库的选择器
- `js/tarot-images.js` — 图片路径改为相对路径
- **图片资源目录与文件名改为纯 ASCII**（见下）

### 关于图片路径的改动（重要）

原来 156 张塔罗牌图片放在 `images/major/正位/0-愚人.png` 这类**中文目录/文件名**下，
实测由 Spring Boot / Tomcat 托管时**全部 404**（非 ASCII 路径的静态资源解析不可靠），
塔罗页会因此静默降级成文字卡片。

现已重命名为纯 ASCII，并让文件名与后端返回的 `imageKey` 一一对应，例如：

```
images/major/upright/fool_upright.png
images/minor/cups/reversed/cup_01_reversed.png
images/back/back.webp            （原 images/卡背/卡背-1.webp）
```

`js/tarot-images.js` 的 156 条映射已同步重建，图片文件一个没少（159 → 159）。
这样无论用 Spring、Nginx、CDN 还是 `file://` 打开，路径都不会再出问题。
---

### 关于图片文件（仓库里没有）

本仓库**不含**塔罗牌图片（本地 `tarot-frontend/images/` 共 159 个文件、约 413 MB；`.gitignore` 里排除了 `*.png / *.jpg / *.webp`，原版仓库也只放了 `temp.txt` 占位）。
没有图片时前端会**自动降级为文字卡片**，功能不受影响。

要显示牌面，把图片按 `js/tarot-images.js` 里的路径放进 `tarot-frontend/images/`，例如：

```
images/major/upright/fool_upright.png
images/minor/cups/reversed/cup_01_reversed.png
images/back/back.webp
```
