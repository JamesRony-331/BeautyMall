# 购物车接口

所有接口使用 `Authorization: Bearer <token>`，用户ID从登录信息读取。
查询接口支持可选参数 `userId`，传入时必须与登录用户ID一致，否则返回业务错误。
响应沿用 `ResponseVO`，业务异常交由 `AGlobalExceptionHandlerController` 处理。

| 方法 | 路径 | 请求体 | 说明 |
| --- | --- | --- | --- |
| POST | `/cart` | `{"skuId":10,"quantity":2}` | 加入购物车，返回购物车明细ID；同用户同SKU存在时调用更新service累加数量，否则插入 |
| GET | `/cart` 或 `/cart?userId=1` | 无 | 按用户ID查询购物车；不传时使用登录用户ID，只能查询本人，无记录返回空数组 |
| PUT | `/cart/{id}` | `{"quantity":3}` | 将数量设为3，id为购物车明细ID |
| DELETE | `/cart/{id}` | 无 | 删除当前用户的指定明细 |

数量必须为正整数，加入或修改时校验SKU存在、启用及库存足够；加入购物车不扣减或预占库存。
重复加入按 `user_id + sku_id` 判断，不合并同一商品的不同规格。
购物车写操作使用事务并锁定用户行，避免同用户并发请求重复插入或丢失累加数量。

## 数据库准备

购物车表名为 `cart_item`，字段与截图一致。
新建表可手动执行 `database/cart.sql`，脚本不会自动运行。
如果已有表，先核对实际表名、`id`自增及 `(user_id,sku_id)` 唯一索引；
`CREATE TABLE IF NOT EXISTS` 不会修改已有表结构，也不会替已有表补索引。

## 本地测试

使用项目要求的JDK 21执行 `mvn -o test`。
如果当前环境不允许Mockito动态附加代理，需通过Maven的 `-DargLine=-javaagent:<mockito-core.jar路径>` 指定本地Mockito代理。
