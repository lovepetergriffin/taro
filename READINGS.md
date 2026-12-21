# 解读、记录与后台任务

## 使用

在塔罗页或六爻页输入问题，系统会按关键词给出可选的补充提示或牌阵建议。用户确认后，Java 创建一次独立的抽牌或排盘结果。结果页允许本地解读和针对同一结果的追问。已配置 DeepSeek 时还可以选择 AI 解读。点击「查看依据」可核对本轮引用。

默认将问题、原始结果和追问在本站数据库暂存 24 小时，刷新原链接可恢复。点「保存记录」后保留 30 天，当前浏览器的记录页列出最近 100 条已保存记录。删除会一并移除追问。到期的记录立即停止对外提供，清理任务每分钟运行一次。数据库文件和备份应按隐私数据管理。

浏览器通过随机生成的 256 位访问凭证识别自己的记录，服务端只存凭证摘要。清除浏览器数据、换域名或换设备后无法取回原记录。禁用持久化存储时，凭证仅能在当前标签页或页面中使用。个人密钥沿用浏览器设置，明确点击 AI 解读时才随请求发送到本站后端。个人密钥仅随内存任务传递，不写入数据库。生产环境使用 HTTPS。

## 运行

从源码构建需要 Java 11 以上和 Maven。在项目根目录执行以下命令。已包含 JAR 的运行包可以跳过 Maven 命令。

```sh
cd tarot-backend
mvn package
java -jar target/tarot-backend-1.0.0.jar
```

在浏览器中打开 [本机页面](http://127.0.0.1:8081/)。运行时保持 `tarot-backend` 和 `tarot-frontend` 同级。H2 数据保存在工作目录下的 `.tarot-data/`，只由单个进程打开。更新 JAR 前先停掉旧进程。数据库、密钥和日志均不随源码发布。

## 解读依据与边界

- 牌义、牌阵位置、卦义、世应、动变和用神取自原始快照。追问不接受客户端替换的牌面或卦象。三张自定义牌沿用过去、现在、未来的次序。
- 本地模式按牌名、张数、爻位和问题关键词选择相关依据，再匹配职业、学习、关系、沟通等场景提示。它只能处理有限的关键词和场景。
- 每条记录最多 50 轮。AI 模式会把当前问题、原始问题、本次依据、场景提示、检索资料和相关历史发送给配置的模型服务。个人密钥按实际请求计费。
- 本地参考和模型回答都用于自我探索。校验可以拦截部分事实错误，无法验证所有自然语言推断。模型调用或校验失败时显示本地参考，不自动重试。

## Agent 开发指南

页面使用 `/api/readings`。从 [ReadingWorker](tarot-backend/src/main/java/com/tarot/service/ReadingWorker.java) 开始读，它按记录 ID 获取快照和已完成的问答，再调用 [ReadingAgent](tarot-backend/src/main/java/com/tarot/agent/ReadingAgent.java)。旧客户端的 `/api/ai/analyze` 继续走原有同步流程。

| 修改目标 | 入口 | 行为 |
|---|---|---|
| 牌位、爻位与引用 | [ReadingFacts](tarot-backend/src/main/java/com/tarot/agent/ReadingFacts.java) | 编号从 1 开始。区分明确指定的依据和推测的关注点，排盘事实只读快照 |
| 场景和本地建议 | [Topic](tarot-backend/src/main/java/com/tarot/agent/Topic.java) | 按顺序匹配关键词，最后使用通用提示 |
| 本地知识检索 | [KnowledgeBase](tarot-backend/src/main/java/com/tarot/agent/KnowledgeBase.java) 和 [资料文件](tarot-backend/src/main/resources/reading-knowledge.json) | 先匹配牌名或花色，再按领域关键词检索。初次模型请求最多附加三个依据的资料 |
| 多轮记忆 | [ConversationMemory](tarot-backend/src/main/java/com/tarot/agent/ConversationMemory.java) | 保留最近三轮，按主题索引更早的轮次。用连续双字匹配选出最多两条相关旧问答，提问优先，同分取较新轮次 |
| 提示词和调用预算 | [ModelSession](tarot-backend/src/main/java/com/tarot/agent/ModelSession.java) | 最多一批、每批两个工具。第二次请求关闭工具，每次输出上限 1200 tokens |
| 工具定义和参数 | [ReadingTools](tarot-backend/src/main/java/com/tarot/agent/ReadingTools.java) | 仅开放当前领域和对话可用的工具。拒绝未知工具、额外字段、类型不符和越界编号 |
| 回答校验 | [AnswerValidator](tarot-backend/src/main/java/com/tarot/agent/AnswerValidator.java) | 仅接受 analysis 和 refs。检查引用范围、去重、指定依据、常见事实断言和绝对化预测 |

### 如何维护资料

[资料文件](tarot-backend/src/main/resources/reading-knowledge.json) 中的 `cards` 按牌名精确查找，未命中时使用花色。例如给星币三单独添加一段提示，即可优先于星币组通用提示。分别在 `tarot` 和 `liuyao` 添加领域规则，多个匹配词用竖线分隔。修改后重新构建。资料是手写解读提示，未收录完整古籍。已有牌义和卦义保留在原始快照里，展示引用时不会采用模型生成的名称或方向。

### 工具范围

| 工具 | 参数 | 结果 |
|---|---|---|
| `read_turn` | seq | 本次记录的指定问答 |
| `search_history` | query，2 到 40 字 | 在本次记录全部已完成轮次中查找至多两条相关问答 |
| `get_card_detail` | ref | 指定牌的原始依据和解读提示 |
| `compare_cards` | left、right | 并列返回两个不同牌位的依据和资料 |
| `get_hexagram_detail` | ref | 指定依据、关联卦象和解读提示 |

工具没有写操作，也不接收其他记录的 ID。主题索引和检索结果在每次请求时生成，不另建记忆库。新增工具或规则时同步更新 [ReadingAgentTest](tarot-backend/src/test/java/com/tarot/agent/ReadingAgentTest.java)。

## API

新接口均要求请求头 `X-Reading-Token`，值为浏览器生成的 64 位小写十六进制随机串。记录 ID 和每轮请求 ID 分别为独立的 32 位小写十六进制随机串。成功响应包含 `success=true`，失败响应提供 `message`。

| 方法与路径 | 行为 |
|---|---|
| POST /api/readings/{id} | 创建快照。塔罗传 type=tarot、deckType、drawCount、custom 和 question。六爻传 type=liuyao、method、question 及该方式的参数。可选 saved |
| GET /api/readings/{id} | 返回 reading，包含原始结果、保存状态、免费额度和 turns |
| POST /api/readings/{id}/save | 将当前结果加入记录 |
| GET /api/readings | 读取当前浏览器的已保存记录 |
| DELETE /api/readings/{id} | 删除快照及关联任务 |
| POST /api/readings/{id}/turns | 提交 requestId、question 及 local。local=true 使用本地规则，否则有 userApiKey 时走个人通道，其余走平台通道 |

网络错误后用相同 ID 重发，服务端返回同一记录或轮次。修改问题或通道需要新的请求 ID。原来的三个同步接口继续可用，旧客户端不自动获得会话、去重和异步恢复能力。

## 单实例与故障处理

同一数据库只运行一个后端进程。默认使用 H2 文件库，提交时同步写盘。也可连接专用 PostgreSQL。升级前先停止所有旧进程并备份数据库。首次启动会移除旧队列索引和 turns 表中的 node_id、attempts 列，需有修改表结构的权限。

| 环境变量 | 含义 |
|---|---|
| TAROT_DB_URL | 例如 `jdbc:postgresql://127.0.0.1:5432/tarot` |
| TAROT_DB_USER、TAROT_DB_PASSWORD | 数据库用户名和密码 |
| TAROT_WORKERS | 后台线程数，默认 2，必须为正整数。原来设为 0 的部署请移除此设置 |
| PLATFORM_API_KEY | 平台免费通道密钥，留空时使用服务器配置文件的值 |
| TAROT_MODEL_URL、TAROT_MODEL_NAME | 默认沿用 DeepSeek 接口和模型名。更改地址会把请求和密钥发给目标服务，仅配置可信的兼容服务 |

任务创建、每日平台额度和请求去重在同一数据库事务中完成。按远端 IP 和上海日期最多接受 5 个平台请求，旧同步接口也使用这份额度。按受理次数计数，模型失败不退还。反向代理部署应配置可信代理和真实客户端地址，默认不直接信任客户端发送的转发头。

- 每条记录串行接受追问。事务提交后交给本机线程池，模型请求期间不持有数据库事务。运行和排队的任务总数上限为线程数加 100，超出上限时拒绝请求并回滚额度。
- 排队上限 180 秒，执行上限 225 秒。超时或重启时，未完成任务标记为中断，保留原始结果。用户可手动追问，已发送给模型的请求可能产生费用，系统不会自动重发。

## 验证

在 `tarot-backend` 下执行 `mvn test` 测试并发、权限、检索、模型引用和任务恢复。构建 JAR 后在项目根目录执行以下命令。

```sh
python3 tests/single_instance.py
node tests/frontend.cjs
```

单实例测试使用 18081 端口、本机模拟模型和临时 H2 文件库，在模型调用期间强制停止测试进程并重启。将 `TEST_DB_URL`、`TEST_DB_USER`、`TEST_DB_PASSWORD` 指向一个全新的临时 PostgreSQL 数据库可验证相同路径。测试会写入记录和额度，切勿指向生产数据库。浏览器测试需要已启动的本机应用和 Playwright Chromium，不发送真实付费请求。
