---
description: 通过 Userver 创建支付单和收银台链接，查单确认支付、处理退款，并核对钱包流水与提现记录。
---

# 支付和钱包

在服务端创建支付单，把收银台地址交给用户，在服务端查单确认支付后再交付商品。控制台的 **支付和钱包** 可以查看支付订单、钱包流水和提现记录。

先按 [快速开始](/getting-started) 初始化服务端 SDK。下文用 `userver` 表示已初始化的客户端。 `accessId` 是付款用户在当前站点的标识，业务侧应持久化订单号、支付 UUID 和退款请求 ID。

## 支付订单 {#order}

### Node

```ts
const payment = await userver.payment.create({
  orderId: 'order-1001',
  goodsId: 'vip',
  goodsName: 'VIP',
  amount: 99,
  userAccessId: accessId,
  returnUrl: 'https://site.example.com/orders/1001',
})
if (payment.isf || !payment.data) throw new Error(payment.msg)
const payUrl = userver.payment.buildPayUrl(payment.data.uuid)
const paymentResult = await userver.payment.getResult(payment.data.uuid)

if (paymentResult.isf || !paymentResult.data) throw new Error(paymentResult.msg)
console.log(payUrl, paymentResult.data.paymentStatus)
```

### Java

```java
CreatePayment create = new CreatePayment(
        "order-1001", accessId, "vip", "VIP",
        "https://site.example.com/orders/1001", new BigDecimal("99"), null, null);
Result<UserverWebsitePayment> payment = userver.createPayment(create);
if (payment.isFailed()) throw new IllegalStateException(payment.getMessage());
String payUrl = userver.buildPayUrl(payment.getData().getUuid());
Result<UserverWebsitePayment> paymentResult = userver.getPaymentResult(payment.getData().getUuid());

if (paymentResult.isFailed()) throw new IllegalStateException(paymentResult.getMessage());
```

保存创建返回的 `uuid`。用户从 `returnUrl` 返回后，以服务端查询结果中的 `paymentStatus` 为准，核对业务订单号、到账金额和支付 UUID。收到支付回调后也可使用相同信息查单，交付流程按订单幂等执行。

## 退款 {#refund}

退款时，为同一次业务退款生成并保存一个 `requestId`。使用该 ID 查询退款结果，检查 `status` 和失败信息。

```ts
const refund = await userver.payment.refund({
  requestId: 'refund-order-1001-1',
  paymentUuid: payment.data.uuid,
  refundAmount: 99,
  refundReason: '用户申请退款',
})
if (refund.isf || !refund.data) throw new Error(refund.msg)
const result = await userver.payment.getRefund(refund.data.requestId)
if (result.isf || !result.data) throw new Error(result.msg)
console.log(result.data.status)
```

人工处理渠道退款后，可使用 `manualRefund` 登记交易凭证。未支付订单可以按业务需要使用 `cancel` 取消。Java 对应方法为 `refundPayment`、`getRefund`、`manualRefund` 和 `cancelPayment`。

## 钱包 {#wallet}

### Node

```ts
const wallet = await userver.wallet.get()
const transactions = await userver.wallet.listTransactions(0, 20)
const request = await userver.wallet.createUserTransferRequest({
  userAccessId: accessId,
  amount: 10,
  requestId: crypto.randomUUID(),
  title: '活动奖励',
  description: '活动 1001',
})
if (request.isf || !request.data) throw new Error(request.msg)
const transferred = await userver.wallet.transferUserRequestIfSufficient(request.data.uuid)
if (transferred.isf || !transferred.data) throw new Error(transferred.msg)
console.log(transferred.data.status)
```

### Java

```java
Result<UserverWallet> wallet = userver.wallet().get();
Result<UserverWalletTransactionPage> transactions = userver.wallet().listTransactions(0L, 20);

CreateWebsiteUserTransferRequest request = new CreateWebsiteUserTransferRequest();
request.setUserAccessId(accessId);
request.setAmount(new BigDecimal("10"));
request.setRequestId(UUID.randomUUID().toString());
request.setTitle("活动奖励");
request.setDescription("活动 1001");
Result<UserverWalletTransferRequest> created = userver.createWebsiteUserTransferRequest(request);
if (created.isFailed()) throw new IllegalStateException(created.getMessage());
Result<UserverWalletTransferRequest> transferred =
        userver.transferWebsiteUserRequestIfSufficient(created.getData().getUuid());

if (transferred.isFailed()) throw new IllegalStateException(transferred.getMessage());
```

钱包余额和流水以 U 点记账。创建转账请求返回请求 UUID，后续使用该 UUID 提交，避免重复创建。遇到余额不足时，查询钱包余额和原转账请求状态。

## 提现 {#cashout}

在站点配置对应的收款资料，确认可用余额后提交提现，再按提现 UUID 对账。

```ts
const cashout = await userver.wallet.createCashout({
  amount: 100,
  receiveType: 'ALIPAY',
  remark: '站点结算',
})
if (cashout.isf || !cashout.data) throw new Error(cashout.msg)
const cashouts = await userver.wallet.listCashouts(0, 20)
if (cashouts.isf) throw new Error(cashouts.msg)
console.log(cashout.data.uuid, cashout.data.status)
```

Java 使用 `userver.wallet().createCashout` 和 `userver.wallet().listCashouts`。提现提交后按状态追踪处理进度，遇到拒绝时查看该笔记录的处理备注。
