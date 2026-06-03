# 后端项目面试问答文档

## 1. 项目定位

本项目可以包装为一个基于 Spring Boot 的智能图片管理与协作平台，核心能力包括公共图库、私有空间、团队空间、图片上传与处理、图片审核、图片检索、空间容量统计、团队 RBAC 权限、WebSocket 协同编辑、AI 扩图等。

技术栈：

- Java 17
- Spring Boot 2.7.6
- MyBatis-Plus
- MySQL
- Redis + Spring Session
- Caffeine 本地缓存
- Sa-Token 空间权限
- 腾讯云 COS 对象存储
- WebSocket
- Disruptor
- ShardingSphere 分表预研
- Jsoup
- Knife4j

核心模块：

- 用户模块：注册、登录、退出、管理员权限、会员兑换。
- 图片模块：上传、URL 上传、删除、编辑、审核、分页、搜索、批量抓取、批量编辑。
- 空间模块：私有空间、团队空间、空间等级、容量限制。
- 空间成员模块：成员添加、删除、角色管理。
- 权限模块：平台级 AOP 鉴权、空间级 Sa-Token 鉴权。
- 协同编辑模块：WebSocket 连接管理、编辑锁、消息广播、Disruptor 异步处理。
- 分析模块：空间容量、分类、标签、大小区间、用户上传趋势、空间排行。
- 存储模块：COS 上传、图片压缩、缩略图、主色调提取。

## 2. 60 秒项目介绍

面试官您好，我这个项目是一个图片管理与协作平台。用户可以上传图片到公共图库、私有空间或团队空间，系统会把图片上传到对象存储，并自动获取图片宽高、大小、格式、主色调，同时生成 WebP 压缩图和缩略图。

在业务层面，我实现了空间容量控制、图片审核、颜色检索、以图搜图、批量抓取图片、批量编辑图片元信息。权限方面，普通平台级接口使用自定义注解 + AOP 做管理员鉴权；团队空间使用 Sa-Token 扩展了一套空间维度 RBAC 权限，区分 viewer、editor、admin。

性能方面，图片列表做过 Redis + Caffeine 两级缓存；空间统计使用 SQL 聚合和 Java 侧统计结合；协同编辑使用 WebSocket 维护在线连接和编辑状态，并引入 Disruptor 将消息处理从 WebSocket 线程中解耦。

这个项目里我比较想展开的是：图片上传链路、空间权限模型、空间容量一致性、缓存设计、WebSocket 协同编辑、以及后续分表和分布式改造方案。

## 3. 项目亮点总结

### 3.1 图片上传链路

图片上传使用模板方法模式。`PictureUploadTemplate` 定义统一流程：

1. 校验图片。
2. 生成上传路径。
3. 创建临时文件。
4. 处理输入源。
5. 上传到 COS。
6. 获取图片信息。
7. 封装返回结果。
8. 清理临时文件。

本地文件上传由 `FilePictureUpload` 实现，URL 上传由 `UrlPictureUpload` 实现。

可以这样讲：

> 我把图片上传抽象成模板方法，因为本地文件和 URL 图片上传的大流程一致，只是校验方式、原始文件名获取方式、文件落地方式不同。这样后续如果要支持 Base64、第三方素材库，只需要新增子类，不需要改主流程。

### 3.2 对象存储与图片处理

项目使用腾讯云 COS 保存图片文件，MySQL 只保存图片元数据。`CosManager#putPictureObject` 在上传时使用 COS 图片处理能力：

- 返回原图信息。
- 转 WebP 压缩。
- 生成缩略图。
- 获取图片平均色值。

可以这样讲：

> 图片这类大对象不适合直接存 MySQL，否则会导致数据库体积膨胀、备份慢、查询和写入压力大。我的设计是对象存储保存文件，数据库保存元数据。这样后续可以非常自然地接入 CDN，数据库只承担结构化查询。

### 3.3 空间容量一致性

图片上传成功后，如果属于某个空间，会在数据库事务里同时：

- 保存或更新图片记录。
- 增加空间 `totalSize`。
- 增加空间 `totalCount`。

删除图片时也会在事务里：

- 删除图片记录。
- 扣减空间容量。

可以这样讲：

> 我把图片元数据和空间容量更新放在一个数据库事务里，保证业务元数据的一致性。但 COS 是外部系统，不参与本地事务，所以对象存储和数据库之间只能做到最终一致。更完整的方案是加入补偿任务，比如 DB 写失败后清理已上传对象，COS 删除失败后记录重试任务。

### 3.4 团队空间 RBAC 权限

项目有两层权限：

- 平台级权限：`@AuthCheck` + AOP，主要用于管理员接口。
- 空间级权限：Sa-Token + 自定义 `StpLogic` + `space_user` 角色关系。

空间角色：

- viewer：只能查看图片。
- editor：查看、上传、编辑、删除图片。
- admin：成员管理 + 图片全部权限。

权限配置在 `spaceUserAuthConfig.json`。

可以这样讲：

> 团队空间权限不能只用全局 userRole，因为同一个用户可能在 A 空间是 admin，在 B 空间只是 viewer。所以我把权限建模成 `spaceId + userId -> role -> permissionList`，这是资源维度的 RBAC。

### 3.5 WebSocket 协同编辑

协同编辑入口是 `/ws/picture/edit`。握手前会校验：

- 用户是否登录。
- 图片是否存在。
- 图片是否属于团队空间。
- 当前用户是否有 `picture:edit` 权限。

连接建立后，`PictureEditHandler` 维护两个状态：

- `pictureEditingUsers`：每张图片当前正在编辑的用户。
- `pictureSessions`：每张图片对应的 WebSocket 会话集合。

消息处理引入 Disruptor：

- WebSocket 收到消息后只负责投递事件。
- Disruptor 消费者根据消息类型处理进入编辑、编辑动作、退出编辑。

可以这样讲：

> 我引入 Disruptor 是为了把 WebSocket IO 线程和业务消息处理解耦，避免在连接线程里做复杂状态判断和广播。它相当于一个低延迟的内存事件队列，适合协同编辑这种实时消息分发场景。

### 3.6 缓存设计

图片分页列表提供过缓存版本接口，采用两级缓存：

1. Caffeine 本地缓存。
2. Redis 分布式缓存。
3. MySQL 数据库。

缓存 key 由查询条件 JSON 计算 MD5 得到。Redis 过期时间设置为 5 到 10 分钟随机值，减少缓存雪崩。

可以这样讲：

> 本地缓存访问速度快，可以减少 Redis 压力；Redis 能在多实例之间共享缓存。这个方案适合公共图库这种读多写少、短时间热点明显的场景。

注意：项目中这个缓存接口标了 `@Deprecated`，面试时可以说这是缓存方案预研或早期版本，不要说成当前核心生产接口。

### 3.7 分表预研

项目引入了 ShardingSphere，并实现了 `PictureShardingAlgorithm` 和 `DynamicShardingManager`。

设计思路：

- 公共图库走 `picture` 表。
- 团队空间或旗舰空间可以按 `spaceId` 拆到 `picture_{spaceId}` 表。
- 查询某个空间时根据 `spaceId` 路由到对应物理表。

注意：

当前项目启动类排除了 `ShardingSphereAutoConfiguration`，`DynamicShardingManager` 的 `@Component` 也被注释，所以这部分应表述为“分表方案预研 / 预留能力”，不能说成生产已完整启用。

## 4. 递进式面试问答

### Q1：你这个项目是做什么的？

答：

这是一个图片管理与协作平台。用户可以上传、管理、审核、搜索图片，也可以创建私有空间或团队空间进行图片资产管理。项目还支持团队成员权限控制、空间容量统计、WebSocket 协同编辑，以及 AI 扩图等功能。

从后端角度看，这个项目不是简单 CRUD，主要复杂点在图片文件与元数据的一致性、空间容量控制、资源级权限、缓存优化、实时协同编辑和后续分表扩展。

追问：你觉得项目最大的技术难点是什么？

答：

我觉得最大难点是多个子系统之间的一致性和权限边界。比如图片上传涉及 COS 和 MySQL，不能天然强事务；空间容量涉及并发超额问题；团队空间权限不是全局角色，而是资源维度 RBAC；协同编辑还涉及 WebSocket 连接状态、单图编辑锁和消息广播。

### Q2：图片上传的完整流程是什么？

答：

图片上传流程大致是：

1. Controller 获取登录用户。
2. 判断用户是否有上传权限。
3. 如果传了 `spaceId`，校验空间是否存在以及容量是否足够。
4. 判断是本地文件还是 URL 图片。
5. 通过模板方法选择 `FilePictureUpload` 或 `UrlPictureUpload`。
6. 上传到 COS。
7. 获取图片宽高、大小、格式、主色调、缩略图 URL。
8. 构造 `Picture` 实体。
9. 填充审核状态。
10. 在事务中保存图片记录并更新空间容量。
11. 返回 `PictureVO`。

追问：为什么用模板方法？

答：

本地文件和 URL 上传的大流程相同，但具体校验和文件处理不同。模板方法可以复用主流程，把差异点交给子类实现，符合开闭原则。

追问：如果以后支持 Base64 上传怎么扩展？

答：

新增一个 `Base64PictureUpload` 继承 `PictureUploadTemplate`，实现校验、原始文件名获取、Base64 解码写入临时文件这几个差异方法即可，不需要改主流程。

### Q3：图片文件和数据库如何保持一致？

答：

数据库内部的一致性由事务保证，比如图片记录和空间容量更新在同一个事务中。对象存储 COS 不参与数据库事务，所以它和数据库之间只能做最终一致。

如果上传 COS 成功但数据库失败，应该记录补偿任务或立即删除 COS 文件。如果数据库删除成功但 COS 删除失败，也应该记录失败日志并定时重试。

追问：你项目里现在是强一致还是最终一致？

答：

数据库内部是事务一致；数据库和 COS 是最终一致。目前代码里已经有异步清理文件的思路，但还可以继续完善补偿任务、失败重试和清理状态表。

### Q4：空间容量控制是怎么做的？

答：

空间表里有 `maxSize`、`maxCount`、`totalSize`、`totalCount`。上传前先判断当前容量是否超过上限；上传成功后在事务里通过 SQL 原子累加空间容量。删除图片时在事务里扣减容量。

追问：并发上传时会不会超额？

答：

当前实现有可能。因为是先查容量再更新，多请求同时看到容量足够时，可能一起通过校验。更严谨的做法是把容量约束放到 update 条件里，例如：

```sql
update space
set totalSize = totalSize + ?,
    totalCount = totalCount + 1
where id = ?
  and totalSize + ? <= maxSize
  and totalCount + 1 <= maxCount
```

然后根据影响行数判断是否成功。数据库条件更新比单纯加分布式锁更可靠。

### Q5：用户登录和权限怎么做？

答：

用户登录后，项目把用户信息放入 HttpSession，同时调用 `StpKit.SPACE.login(userId)` 记录 Sa-Token 空间会话。配置里使用 Spring Session + Redis，所以 Session 可以跨实例共享。

权限上分两类：

- 平台级：`@AuthCheck` + AOP，用于管理员接口。
- 空间级：Sa-Token 自定义权限，用于团队空间操作。

追问：为什么需要 Sa-Token 的空间账号体系？

答：

因为空间权限是资源维度权限。普通的登录态只能证明“你是谁”，但不能证明“你在这个空间有什么权限”。所以项目用 `StpKit.SPACE` 单独维护空间权限上下文，通过 `StpInterfaceImpl` 动态返回当前请求的权限列表。

### Q6：团队空间权限具体怎么判断？

答：

判断逻辑是：

1. 从请求中解析 `spaceId`、`pictureId` 或 `spaceUserId`。
2. 如果只有 `pictureId`，先查图片拿到 `spaceId`。
3. 如果是公共图库，判断是否是图片本人或管理员。
4. 如果是私有空间，判断是否是空间 owner 或管理员。
5. 如果是团队空间，查询 `space_user` 表得到当前用户角色。
6. 根据角色从配置文件中拿权限列表。
7. Sa-Token 判断当前接口要求的权限是否在权限列表中。

追问：为什么不用 if else 写死？

答：

权限配置放在 JSON 中，角色和权限关系更清晰，后续新增权限点不需要改大量业务代码。业务接口只声明需要什么权限，具体角色拥有哪些权限由配置和权限管理器决定。

### Q7：缓存是怎么做的？

答：

图片分页查询有一个缓存版本，使用 Caffeine + Redis 两级缓存：

1. 先查 Caffeine 本地缓存。
2. 本地未命中查 Redis。
3. Redis 未命中查 MySQL。
4. 查询结果写入 Redis 和本地缓存。

缓存 key 根据查询条件 JSON 做 MD5。Redis TTL 使用 300 到 600 秒随机值，降低缓存雪崩风险。

追问：什么是缓存穿透、击穿、雪崩？

答：

缓存穿透：查询不存在的数据，缓存和数据库都没有，请求一直打到 DB。解决方案是缓存空值、布隆过滤器、参数校验。

缓存击穿：热点 key 过期瞬间，大量请求同时打到 DB。解决方案是互斥锁、逻辑过期、热点永不过期。

缓存雪崩：大量 key 同时过期或 Redis 故障。解决方案是随机 TTL、多级缓存、限流降级、集群高可用。

追问：项目目前解决了哪些？

答：

项目通过两级缓存和随机 TTL 缓解 Redis 压力和雪崩问题。但对于热点 key 击穿，还可以增加互斥锁或逻辑过期。对于穿透，可以缓存空值或加布隆过滤器。

### Q8：WebSocket 协同编辑如何保证同一时间只有一个人编辑？

答：

项目维护了 `pictureEditingUsers`，key 是 `pictureId`，value 是当前编辑用户 ID。用户进入编辑时，如果这张图片没有编辑者，就记录当前用户；编辑动作只有当前编辑者才能广播；退出或断开连接时清理编辑状态。

追问：这里有没有并发问题？

答：

有一个细节可以优化：当前逻辑是 `containsKey` 后再 `put`，不是严格原子操作。高并发下两个用户可能同时通过判断。更好的方式是使用 `putIfAbsent`：

```java
Long oldUserId = pictureEditingUsers.putIfAbsent(pictureId, user.getId());
if (oldUserId == null) {
    // 成功进入编辑
}
```

追问：如果多实例部署怎么办？

答：

当前编辑状态存在单机内存，多实例部署会失效。可以用 Redis 或 Redisson 保存编辑锁，用 Redis Pub/Sub、消息队列或 WebSocket 网关同步广播事件。

### Q9：为什么引入 Disruptor？

答：

WebSocket 消息处理如果直接在 IO 线程中做状态判断和广播，可能阻塞连接处理。Disruptor 使用 RingBuffer 做高性能内存队列，可以让 WebSocket 线程只负责生产事件，消费者异步处理业务逻辑。

追问：Disruptor 和 BlockingQueue 有什么区别？

答：

Disruptor 使用预分配 RingBuffer，减少对象创建和 GC；通过序号控制生产消费，降低锁竞争，适合低延迟、高吞吐的事件处理。BlockingQueue 更通用，但在极致性能场景下吞吐和延迟不如 Disruptor。

### Q10：MySQL 表和索引怎么设计？

答：

核心表：

- `user`：用户账号、密码、角色、会员信息。
- `picture`：图片 URL、缩略图、分类、标签、大小、宽高、格式、主色调、审核状态、空间 ID、用户 ID。
- `space`：空间名称、等级、容量上限、当前容量、空间类型、创建人。
- `space_user`：空间成员关系，包含空间 ID、用户 ID、空间角色。

核心索引：

- `user.uk_userAccount`：保证账号唯一。
- `picture.idx_name`：图片名称查询。
- `picture.idx_category`：分类筛选。
- `picture.idx_tags`：标签筛选。
- `picture.idx_userId`：按用户查图片。
- `picture.idx_spaceId`：按空间查图片。
- `picture.idx_reviewStatus`：审核状态过滤。
- `space_user.uk_spaceId_userId`：保证用户在一个空间只有一个角色。

追问：tags 用 JSON 字符串存有什么问题？

答：

实现简单，但查询性能不好，like 很难有效利用索引。数据量大后应该拆成 `picture_tag` 关系表，或者使用 MySQL JSON 字段和函数索引。搜索场景可以接 Elasticsearch。

### Q11：图片审核流程怎么设计？

答：

图片有三种审核状态：

- 待审核。
- 通过。
- 拒绝。

管理员上传或编辑时自动通过，普通用户上传或编辑默认待审核。公共图库列表默认只展示审核通过的数据。管理员可以通过审核接口设置审核状态、审核人、审核信息和审核时间。

追问：为什么编辑后也要重新审核？

答：

因为用户可能通过编辑标题、简介、标签等绕过内容规范，所以非管理员编辑后需要重新进入审核态。

### Q12：颜色搜索怎么实现？

答：

上传图片时，COS 会返回图片平均色值，项目将其转成标准色存入 `picColor`。用户按颜色搜索时，系统查询空间内有主色调的图片，然后计算目标颜色和图片主色调的相似度，排序取前 12 张。

追问：数据量大后怎么优化？

答：

当前是在 Java 内存中计算，适合单空间图片数量不大的场景。数据量大后可以将 RGB 拆成三个字段，用 SQL 计算欧氏距离排序，或者使用向量检索。

### Q13：批量抓取图片怎么做？

答：

项目使用 Jsoup 请求 Bing 图片搜索页面，解析图片元素，取图片 URL，然后循环调用已有的 URL 上传流程。每张图上传失败时记录日志并跳过，不影响后续图片。

追问：这个能力上线有什么风险？

答：

风险包括版权问题、反爬问题、外链失效、恶意 URL、SSRF、安全内容审核等。真正上线需要限制来源、增加内容审核、限流、下载大小限制和 SSRF 防护。

### Q14：分表方案怎么讲？

答：

我做了基于 ShardingSphere 的分表预研，思路是公共图库保留在 `picture` 表，团队空间或大空间按 `spaceId` 拆到 `picture_{spaceId}`。这样空间内查询可以路由到单表，减少主表压力。

追问：这个分表功能现在完全启用了吗？

答：

当前项目为了部署方便没有完全启用。启动类排除了 ShardingSphere 自动配置，动态分表管理器也没有注册为 Spring Bean。所以这部分我会定义为分表方案预研和预留能力，而不是生产已落地能力。

追问：按 spaceId 分表有什么缺点？

答：

跨空间统计会变复杂；热点大空间仍可能成为单表热点；表数量过多会增加运维成本。更合理的做法是只对旗舰版或大团队空间建独立表，普通空间仍走公共表。

### Q15：空间分析模块怎么做？

答：

空间分析包括：

- 容量使用分析。
- 分类统计。
- 标签统计。
- 图片大小区间统计。
- 用户上传趋势。
- 空间排行。

分类统计使用 SQL `group by category`。标签因为当前是 JSON 字符串存储，所以查出来后在 Java 内存中展开统计。用户趋势按 day、week、month 使用 SQL 时间函数分组。

追问：大数据量下怎么优化？

答：

分类、大小、趋势可以继续依赖 SQL 聚合和索引；标签建议拆表；空间排行可以用冗余字段或定时任务预聚合；复杂分析可以异步生成报表，避免在线接口扫大量数据。

### Q16：项目里有哪些安全问题和改进点？

答：

我会重点改这些：

1. 敏感配置不能放在 `application.yml`，要使用环境变量、配置中心或密钥管理。
2. 密码加密从固定盐 MD5 升级为 BCrypt、Argon2 或 PBKDF2。
3. URL 上传要防 SSRF，限制内网 IP、重定向、DNS rebinding。
4. 文件上传不能只看后缀和 Content-Type，还要校验真实文件头和内容安全。
5. 管理接口要加限流、审计日志和操作记录。
6. WebSocket 要校验 Origin 和鉴权 token，不能简单放开所有来源。

### Q17：你项目中有哪些可以主动承认的不足？

答：

可以主动说这些，显得你真的理解项目：

1. 分表是预研能力，当前没有完全启用。
2. `@Async` 自调用可能不会生效，需要拆到独立 Bean 或通过代理调用。
3. 空间容量并发控制应改成数据库条件更新。
4. 空间创建不能只依赖 JVM 锁，应增加数据库唯一索引兜底。
5. URL 上传需要加强 SSRF 防护。
6. tags 用 JSON 字符串查询简单，但不适合大规模搜索。
7. WebSocket 编辑锁存在本地内存中，只适合单机，多实例要外置到 Redis 或 Redisson。
8. MD5 密码和明文配置是安全短板。
9. 缓存接口已经标注 `@Deprecated`，需要完善缓存一致性策略后再正式启用。

## 5. 高频八股结合点

### 5.1 Spring

可能问题：

- Spring AOP 原理是什么？
- 为什么 `@Async` 自调用不生效？
- Spring 事务什么时候会失效？
- `@Transactional` 和 `TransactionTemplate` 有什么区别？
- 拦截器、过滤器、AOP 的区别是什么？

项目回答切入点：

- `AuthInterceptor` 使用 AOP 实现管理员权限校验。
- `PictureServiceImpl` 使用 `TransactionTemplate` 保证图片记录和空间容量更新一致。
- `clearPictureFile` 标注 `@Async`，但当前通过 `this` 调用，可能存在代理失效问题。

### 5.2 Redis

可能问题：

- Redis 在项目里用来做什么？
- Spring Session 为什么接 Redis？
- 缓存穿透、击穿、雪崩怎么解决？
- 分布式锁怎么实现？
- Redis 和本地缓存怎么配合？

项目回答切入点：

- Redis 存 Spring Session，支持多实例登录态共享。
- 图片列表做过 Redis + Caffeine 两级缓存。
- 空间创建和协同编辑未来可以用 Redis/Redisson 做分布式锁。

### 5.3 MySQL

可能问题：

- 索引为什么能加速查询？
- 联合索引最左前缀是什么？
- 分页查询如何优化？
- 事务隔离级别有哪些？
- 如何避免并发下容量超额？

项目回答切入点：

- `picture` 表按 `spaceId`、`reviewStatus`、`userId` 等建索引。
- `space_user` 使用唯一索引保证成员唯一。
- 容量并发控制应使用条件更新。

### 5.4 并发

可能问题：

- `synchronized` 和 ReentrantLock 区别？
- `ConcurrentHashMap` 如何保证线程安全？
- `putIfAbsent` 为什么比 containsKey + put 好？
- 单机锁和分布式锁有什么区别？

项目回答切入点：

- 创建空间用了基于 userId 的单机锁。
- WebSocket 编辑状态用了 `ConcurrentHashMap`。
- 协同编辑进入状态应优化为 `putIfAbsent`。

### 5.5 分布式与架构

可能问题：

- 对象存储和数据库如何保证一致性？
- 多实例 WebSocket 如何同步状态？
- 如何做分库分表？
- 如何设计补偿任务？
- 如何设计权限系统？

项目回答切入点：

- COS 和 DB 最终一致。
- WebSocket 状态外置到 Redis 或网关。
- ShardingSphere 按 `spaceId` 分表预研。
- 空间权限使用资源维度 RBAC。

## 6. 面试时建议的回答策略

### 6.1 不要只讲功能，要讲取舍

普通回答：

> 我实现了图片上传。

更好的回答：

> 我实现图片上传时没有把图片直接存数据库，而是用 COS 存文件、MySQL 存元数据。这样可以降低数据库压力，也方便后续接 CDN。上传链路里我用模板方法模式复用本地文件和 URL 上传的主流程。

### 6.2 不要回避缺点

普通回答：

> 这个功能已经做完了。

更好的回答：

> 当前版本可以满足单机和中小规模使用，但如果多实例部署，WebSocket 编辑锁需要从本地内存迁移到 Redis 或 Redisson；空间容量控制也要从先查后改优化为数据库条件更新。

### 6.3 主动把问题引到你准备过的点

例如面试官问：

> 你项目里 Redis 用在哪里？

不要只答：

> 用来存 Session。

可以答：

> 主要有两个方向。第一是 Spring Session 接 Redis，支持多实例共享登录态。第二是图片列表缓存，我做过 Redis + Caffeine 两级缓存。这个地方可以继续展开缓存穿透、击穿、雪崩和缓存一致性。

## 7. 可背诵的项目难点总结

这个项目的难点主要有四个。

第一是图片上传的一致性。图片文件在 COS，元数据在 MySQL，两个系统不能用本地事务强一致，所以我用数据库事务保证图片记录和空间容量一致，对 COS 文件清理采用异步和后续补偿思路。

第二是团队空间权限。它不是简单的用户角色，而是资源维度的权限。一个用户在不同空间可以有不同角色，所以我设计为 `spaceId + userId -> role -> permissionList`，并用 Sa-Token 扩展空间账号体系做动态鉴权。

第三是实时协同编辑。WebSocket 需要维护连接集合和图片编辑状态，同时还要避免多个用户同时编辑一张图。我用 `ConcurrentHashMap` 保存状态，并引入 Disruptor 解耦消息生产和消费。

第四是性能扩展。图片列表做了两级缓存预研；空间统计使用聚合查询；对于大空间图片数据，我预研了基于 ShardingSphere 的按空间分表方案。

## 8. 项目中建议继续修复或增强的点

这些点如果后续继续完善，会明显提升项目质量：

1. 移除配置文件中的明文密钥，改用环境变量或配置中心。
2. 密码加密改为 BCrypt。
3. URL 上传增加 SSRF 防护。
4. 空间容量更新改成条件 update。
5. 空间创建增加数据库唯一索引 `(userId, spaceType)`。
6. WebSocket 编辑锁改为 `putIfAbsent`。
7. 多实例下编辑锁和连接广播改为 Redis/Redisson/消息队列方案。
8. tags 拆成关系表，提升标签查询性能。
9. 缓存接口完善写后删除或版本号失效机制。
10. 分表功能如果要上线，需要恢复 ShardingSphere 自动配置并补充分表迁移和运维方案。
11. 给图片查询、空间容量、权限判断、上传失败补偿补充单元测试和集成测试。

## 9. 参考资料

- Spring Session Redis 官方文档：https://docs.spring.io/spring-session/reference/guides/boot-redis.html
- MyBatis-Plus 官方文档：https://baomidou.com/
- Caffeine Wiki：https://github.com/ben-manes/caffeine/wiki
- Apache ShardingSphere 官方文档：https://shardingsphere.apache.org/document/current/
- LMAX Disruptor：https://github.com/LMAX-Exchange/disruptor
- Sa-Token 官方文档：https://sa-token.cc/doc.html
- JavaGuide：https://javaguide.cn/
- 牛客面经讨论区：https://www.nowcoder.com/discuss
