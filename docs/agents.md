---
description: 通过 llms.txt 和 Markdown 让 Agent 读取 Userver 文档。配置 Codex 或其他 MCP 客户端，用站点 API Key 核对服务权限并查询记录。
---

# Agent 与 MCP

让 Agent 帮你写接入代码时，先把[文档索引](/llms.txt)交给它。要查询你自己的站点、已开通服务或调用记录，再[连接站点 MCP](#mcp)。阅读公开文档无需登录或提供密钥。

## 让 Agent 读懂 Userver {#read}

复制这段话给能访问网页的编程助手，把第一行换成你自己的需求。

```tex
我要在 Node.js 项目里接入 Userver 的 AI 网关。
请先读 https://docs.userver.laiqi.club/llms.txt ，再按索引读取快速开始、API Key 和 AI 网关的 Markdown。
先列出所需环境变量，再写一个只查询模型列表的示例，说明怎样判断鉴权成功。
只使用环境变量名，不要索要或输出真实密钥，不要发起计费生成。


| 需要的资料 | 给 Agent 的入口 |
| --- | --- |
| 了解产品并按任务找文档 | [llms.txt 站点索引](/llms.txt) |
| 只读当前功能 | 在文档页点击「复制 Markdown」，也可以将 `.html` 换成 `.md` |
| 客户端无法浏览网页 | 下载 [llms-full.txt 全文](/llms-full.txt) 后作为文件提供，或只粘贴相关页面 |

## 连接站点 MCP {#mcp}

MCP（Model Context Protocol）让 Agent 通过客户端发现并调用工具。Userver 的站点 MCP 根据 API Key 确定站点，连接时无需填写数字 ID 或 UUID。

1. 在 [Userver 控制台](https://next.firco.cn/app/userver/console/website) 选择目标站点。还没有站点时，先[申请站点](https://next.firco.cn/app/userver/console/website/new)，审核通过后再继续。
2. 在「站点 API Key」中[创建一把独立密钥](/services/apikey#create)，例如 `agent-dev`。将密钥保存到客户端的密钥设置或环境变量，不要粘贴到对话或提交到代码库。
3. 打开同一站点的「站点开发 → MCP 连接」，点击「复制连接配置」。使用支持 **Streamable HTTP** 和 Bearer 鉴权的客户端。托管版地址是 `https://next.firco.cn/apiw/mcp`，其他部署请使用控制台显示的完整地址。

### Codex {#codex}

将以下配置加入 [Codex 配置文件](https://developers.openai.com/codex/mcp/) `~/.codex/config.toml`。首次只启用查询站点概览的工具。

```toml
[mcp_servers.userver]
url = "https://next.firco.cn/apiw/mcp"
bearer_token_env_var = "USERVER_API_KEY"
enabled_tools = ["userver_site_overview"]


安装 Codex CLI 后，在终端里运行以下命令，按提示粘贴密钥原值，无需加 `Bearer`。如果使用桌面客户端，请确保启动客户端的进程能读取 `USERVER_API_KEY`。

::: code-group

```bash [Bash]
read -rsp "站点 API Key " USERVER_API_KEY
echo
export USERVER_API_KEY
codex


```powershell [PowerShell 7]
$env:USERVER_API_KEY = Read-Host '站点 API Key' -MaskInpu
codex


:::

### 其他 MCP 客户端 {#client}

在客户端新增远程服务器，填写上面的地址。若有 Bearer Token 输入框，只填密钥原值。若使用自定义请求头，配置 `Authorization`，值为 `Bearer`、一个空格和站点密钥。控制台复制的 JSON 是连接参数，具体配置文件格式由客户端决定。

## 验证连接 {#verify}

让客户端重新加载工具列表，然后发出这条请求。

```tex
请只调用 Userver 的 userver_site_overview，参数为 {}。
告诉我站点名称、域名和已开通的服务，确认是否有 AI 网关。不要调用其他工具。


核对返回的 `title`、`domain` 和 `services` 与控制台一致。若站点不对，先断开连接并更换密钥。`tools/list` 表示服务器提供哪些工具，当前站点能使用哪些服务以概览为准。

## 查询业务数据 {#tools}

确认需要读取的数据后，再将对应工具名加入 Codex 的 `enabled_tools`，或在其他客户端中允许该工具。使用客户端发现的参数定义，工具所需权限以当前站点的服务为准。

| 需求 | 工具 | 参数示例 |
| --- | --- | --- |
| 确认站点与服务 | `userver_site_overview` | `{}` |
| 查看某日统计 | `userver_site_statistics` | `{"start":"2026-01-01","end":"2026-01-01"}` |
| 读取 [AI 调用记录](/services/ai#usage) | `userver_site_records` | `{"service":"ai","feature":"usage","page":0}` |
| 读取 [RSS 文章列表](/services/rss) | `userver_site_records` | `{"service":"rss","feature":"article","page":0}` |

列表从第 0 页开始。业务查询前先从概览里确认服务和功能标识。内容审核、新闻搜索、公开帖文、音视频转写等工具可能调用外部服务。提交任务前向用户确认具体操作和费用。

## 排查连接问题 {#troubleshooting}

- **没有出现工具**。确认地址以 `/apiw/mcp` 结尾，传输方式为 Streamable HTTP。检查客户端是否加载了配置及允许的工具列表。
- **返回 401**。确认客户端进程能读取环境变量，密钥仍有效，且只添加了一次 `Bearer`。站点 MCP 使用站点 API Key。用户登录令牌、个人委派 Key 和[用户授予 Agent 的凭据](/services/agent)均不能代替它。
- **概览正常，业务查询被拒绝**。检查 `services` 中的服务和功能，在[控制台](https://next.firco.cn/app/userver/console/website)选择对应站点并打开「服务中心」。需要调整权益时查看[套餐与服务](https://next.firco.cn/app/userver/pricing)。
- **HTTP 200 但没有结果**。使用自建客户端时，检查 JSON-RPC 的 `error`、`result.isError` 和 `result.content` 中的业务结果。站点工具会在文本内容里返回 `success`、`message` 和 `data`。
