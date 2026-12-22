# xtoy-java

`xtoy-java` 是一个 Java 多模块项目，用于沉淀在应用开发中反复使用的通用能力和外部服务接入契约。

## 模块划分

| 模块 | 职责 | 现有功能 |
| --- | --- | --- |
| [`xtoy-common`](xtoy-common/) | 提供可跨应用复用的工具和能力接口。包按功能组织，接口用自身的行为描述能力，具体框架或中间件通过适配器接入。 | 本地与分布式缓存、进程内事件发布、消息发布、任务拉取与分发、并发调度、分页遍历、内容读取和文本序列化。 |
| [`xtoy-business`](xtoy-business/) | 沉淀应用中反复出现的外部服务接入场景。网关及其请求、结果和异常类型共同约定操作语义，由具体供应商适配器实现。 | 短信、邮件、一键登录、IP 定位、短链创建、对象存储及临时凭证。 |

`xtoy-business` 依赖 `xtoy-common`，应用也可以单独引入 `xtoy-common`。

## 新增功能放在哪里

- 能用通用行为描述，并可在不同应用场景中复用的能力，放在 `xtoy-common`。例如，`dev.xtoy.common.cache` 按缓存作用范围提供 `XLocalCache` 和 `XDistributedCache`，Redis 或 Caffeine 的接入细节由适配器处理。通用类型按现有惯例使用 `X` 前缀。
- 围绕特定外部服务场景定义操作、参数和失败语义的能力，放在 `xtoy-business`。例如，`ShortLinkGateway` 约定短链创建所需的目标地址、别名和有效期，以及创建结果和供应商异常。
- 用到外部中间件时，按应用依赖的能力归类。例如，进程内事件和消息发布分别放在 `common.integration.event` 和 `common.integration.messaging`，路由和交付细节由接入方实现。
