---
description: 从申请 Userver 站点、创建 API Key 到验证站点身份，了解数字站点 ID 与 UUID 的区别，并初始化 Node.js、Java 和浏览器 SDK。
---

# 快速开始

首次接入时，先用只读请求验证站点密钥，再选择要接入的服务。如果你希望 Agent 查询站点，可直接看 [Agent 与 MCP](/agents#mcp)。

## 1. 选择或申请站点 {#site}

- **已有站点**时，登录 [Userver 控制台](https://next.firco.cn/app/userver/console/website)，找到目标域名，点击「进入站点」。
- **首次使用**时，先[查看套餐和服务](https://next.firco.cn/app/userver/pricing)，再[申请新站点](https://next.firco.cn/app/userver/console/website/new)。填写站点名称、域名和用途，提交后可在[站点列表](https://next.firco.cn/app/userver/console/website)查看申请记录。审核通过后即可进入站点。

进入站点后，在「服务中心」确认需要的服务已开通。站点数量或可用服务不足时，前往[管理订阅](https://next.firco.cn/app/userver/console/subscription)。套餐权益由同一账号下的站点共享。

### 准备接入信息 {#credentials}

| 变量 | 在哪里找 |
| --- | --- |
| `USERVER_BASE_URL` | 「站点开发」里的服务地址。托管版使用 `https://next.firco.cn`，末尾不加斜杠 |
| `WEBSITE_ID` | 「站点开发 → 接入信息」里的数字站点 ID，用于站点 API 的路径 |
| `WEBSITE_UUID` | [站点列表](https://next.firco.cn/app/userver/console/website)里的 UUID，也能在站点控制台地址的 `/website/` 后找到 |
| `API_KEY` | 在「站点 API Key」页面[创建站点密钥](/services/apikey#create)，创建后立即复制并保存在服务端 |

选用下面一种终端，按提示粘贴这四项值。密钥输入时不会回显。

::: code-group

```bash
read -rp "服务地址 " USERVER_BASE_URL
read -rp "站点 ID " WEBSITE_ID
read -rp "站点 UUID " WEBSITE_UUID
read -rsp "站点 API Key " API_KEY
echo
export USERVER_BASE_URL WEBSITE_ID WEBSITE_UUID API_KEY


```powershell [PowerShell 7]
$env:USERVER_BASE_URL = Read-Host '服务地址'
$env:WEBSITE_ID = Read-Host '站点 ID'
$env:WEBSITE_UUID = Read-Host '站点 UUID'
$env:API_KEY = Read-Host '站点 API Key' -MaskInpu


:::

## 2. 验证连接 {#verify}

在同一终端先用站点 MCP 的 userver_site_overview 核对站点 Key 和服务。HTTP 接入再用 AI 模型目录验证 AI 网关，响应只返回模型元数据，不会回传密钥。输出仅显示状态和模型数量。Bash 示例需要 curl 和 jq，PowerShell 7 可直接运行。

::: code-group

```bash
set -o pipefail
curl --fail-with-body "$USERVER_BASE_URL/api/ai/v1/models" -H "Authorization: Bearer $API_KEY" -H "Website-Uuid: $WEBSITE_UUID" | jq '{code, isf, count: (.data // [] | length)}'
```

```powershell [PowerShell 7]
$result = Invoke-RestMethod "$env:USERVER_BASE_URL/api/ai/v1/models" -Headers @{ Authorization = "Bearer $env:API_KEY"; 'Website-Uuid' = $env:WEBSITE_UUID }
```

:::

`isf` 为 `false` 表示成功。遇到 401 时请确认站点 UUID 与密钥属于同一站点，遇到业务错误请查看 [密钥权限](/services/apikey#permissions)。模型目录只在 AI 网关已开通时可用，其他服务先从[服务目录](/services)选择对应接口。

使用 HTTP 时，直接从 [服务目录](/services) 选择接口。站点接口通常以 `/apiw/w/{id}` 开头，`{id}` 填数字站点 ID，使用 `Authorization: Bearer <API_KEY>`。单独的路径见 [AI 网关](/services/ai)、[短链](/services/short-link)和[二维码](/services/qrcode)。
## 3. 安装 SDK

### Node 服务端

```bash
pnpm add "git+https://github.com/LaiQiInfoTech/uclient.git#<commit>&path:/uclient-node"


`<commit>` 填写完整提交 hash，git 依赖不跟随上游分支。`dist/` 不入库，安装时通过 `prepack` 构建，使用方需在 `pnpm-workspace.yaml` 放行构建脚本。

```yaml
onlyBuiltDependencies:
  - "@laiqi/uclient"


运行时要求 Node >= 26，包为 ESM，自带 TypeScript 类型，无运行时依赖。

### 浏览器与 UniApp

```bash
pnpm add "git+https://github.com/LaiQiInfoTech/uclient.git#<commit>&path:/uclient-js"


各入口直接指向 `src`，安装后无需构建。

### Java 与 Spring

以子模块或源码目录引入消费项目：

```bash
git submodule add https://github.com/LaiQiInfoTech/uclient.git third_party/uclien
git submodule update --init --recursive


在 `settings.gradle.kts` 引入构建。

```kotlin
includeBuild("third_party/uclient")


在 `build.gradle.kts` 声明依赖。

```kotlin
dependencies {
    implementation("cn.firco:uclient-spring")
}


坐标为 `cn.firco:uclient-core` 与 `cn.firco:uclient-spring`，Gradle 用源码构建替换同名模块，消费方无需声明版本。Java 版本与 Spring Boot BOM 见 [gradle.properties](https://github.com/LaiQiInfoTech/uclient/blob/main/gradle.properties)，需与消费方运行时一致。

## 4. 初始化服务端 SDK

### Node

```ts
import { Userver } from '@laiqi/uclient'

const userver = new Userver({
  baseUrl: process.env.USERVER_BASE_URL!,
  website: {
    id: Number(process.env.WEBSITE_ID),
    uuid: process.env.WEBSITE_UUID!,
    secret: process.env.API_KEY!,
  },
})

const keys = await userver.key.list()
if (keys.isf) throw new Error(keys.msg)
console.log(keys.data?.length)


### Java

```java
var origin = java.net.URI.create(System.getenv("USERVER_BASE_URL"));
var config = UserverConfig.builder()
    .protocol(origin.getScheme())
    .baseUrl(origin.getAuthority())
    .websiteCredential(new UserverWebsiteCredential(
        Long.parseLong(System.getenv("WEBSITE_ID")),
        System.getenv("WEBSITE_UUID"), System.getenv("API_KEY")))
    .build();
var userver = new Userver(config);
System.out.println(userver.keys().list().orThrow(UserverException::new).size());


### Spring

将站点 API Key 配置到 `userver.website.secret`。本地校验用户令牌另需站点签名密钥 `userver.user-token-secret`，单独使用 Java SDK 时通过 `.userTokenSecret(...)` 设置。请向站点管理方获取该值。

```java
@Bean
Userver userver(
        UserverFactory factory,
        @Value("${userver.website.id}") long id,
        @Value("${userver.website.uuid}") String uuid,
        @Value("${userver.website.secret}") String secret,
        @Value("${userver.user-token-secret}") String userTokenSecret) {
    return factory.site(
            "demo",
            "/api/demo/userver",
            "/api/demo/userver/callback",
            new UserverWebsiteCredential(id, uuid, secret),
            userTokenSecret);
}


Spring 应用配置：

```yaml
userver:
  base-url: userver.example.com
cache:
  cache-names: userver.user-info, userver.response-attachmen


## 5. 在浏览器中使用站点登录态

```ts
import { connectUserverAuth } from '@laiqi/uclient-js'

const client = await connectUserverAuth({
  site: 'demo',
  appBasePath: '/m',
  baseUrl: 'https://userver.example.com',
  loginPage: '/page/account/login',
  afterLogin: '/m/#/?view=me',
})

const response = await client.auth.fetch('/api/wallet')
const wallet = await response.json()


浏览器端登录态按站点隔离保存，accessToken 只保存在网站域的 `userver:{websiteId}:access_token`。

## 6. 校验站点用户令牌

Node 服务端：

```ts
import { verifyAccessToken, authorizeAccess, userverTokenAudience, Role } from '@laiqi/uclient'

const auth = verifyAccessToken(token, {
  secret: websiteUserTokenSecret,
  audience: userverTokenAudience(websiteUuid),
})
if (authorizeAccess(auth, Role.USER) !== 'PASS') throw new Error('unauthorized')


Java 服务端：

```java
AccessAuth auth = userver.authenticate("Bearer " + accessToken, Role.USER);
Result<UserverUserInfo> user = userver.getUserInfo(auth);


Spring 控制器：

```java
@GetMapping("/api/me")
public UserverUserInfo me(
        @UserverWebsiteUserAccessControl(site = "demo", role = Role.USER) AccessAuth auth) {
    return userver.getUserInfo(auth).orThrow(UserverException::new);
}


## 结果与错误

Node 与 Java 的站点请求统一返回 Userver 结果信封：

```ts
interface Result<T> {
  code: string
  msg: string
  data: T | null
  isf: boolean
}


`isf === false` 表示成功；`isf === true` 表示业务或传输失败，并保留 Userver 错误码。Node 的网络、超时和中断错误使用 `HTTP_ERROR`，非信封响应使用 `INVALID_RESPONSE`。Java 操作返回 `Result<T>`，HTTP 层使用 `IResponse<T>` 承接 JSON 信封。错误日志保留，向用户展示时转换为业务提示。
