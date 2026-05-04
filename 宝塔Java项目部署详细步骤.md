# 宝塔面板 Java 项目部署详细步骤

## 📋 前置准备

### 1. 服务器要求
- 阿里云 ECS 2核4G 或以上
- 系统：CentOS 7.9 / Ubuntu 20.04
- 已安装宝塔面板

### 2. 本地准备
- 项目已打包：`mvn clean package`
- JAR 文件路径：`target/yu-picture-backend-0.0.1-SNAPSHOT.jar`
- 数据库脚本：`sql/user.sql`

---

## 第一步：宝塔环境安装

### 1.1 登录宝塔面板
```
地址：http://服务器IP:8888/安全入口
用户名：安装时生成的用户名
密码：安装时生成的密码
```

### 1.2 安装必要软件
点击【软件商店】→ 安装以下软件：

| 软件 | 版本 | 用途 |
|------|------|------|
| Nginx | 1.24 | 反向代理 |
| MySQL | 5.7 | 数据库 |
| Redis | 7.0 | 缓存 |
| Java | 1.8 | 运行环境 |

安装方式：
1. 搜索软件名称
2. 选择版本
3. 点击【安装】→【极速安装】

---

## 第二步：数据库配置

### 2.1 创建数据库
点击【数据库】→【添加数据库】

填写信息：
```
数据库名：yu-picture
用户名：yupicture
密码：点击随机生成（保存好）
访问权限：本地服务器
```

### 2.2 导入数据表
1. 点击数据库右侧的【导入】
2. 选择本地文件 `sql/user.sql`
3. 或先上传到服务器再导入

### 2.3 创建远程访问用户（可选）
如需本地连接数据库调试：
```sql
-- 在宝塔数据库管理 → 点击【管理】
CREATE USER 'dev'@'%' IDENTIFIED BY '密码';
GRANT ALL PRIVILEGES ON yu_picture.* TO 'dev'@'%';
FLUSH PRIVILEGES;
```

**注意**：生产环境不要开放远程访问！

---

## 第三步：上传项目文件

### 3.1 创建项目目录
点击【文件】→ 进入 `/www/wwwroot`

点击【新建文件夹】→ 命名为 `yu-picture`

### 3.2 上传 JAR 包
方式一：宝塔上传
1. 进入 `/www/wwwroot/yu-picture`
2. 点击【上传】→ 选择本地的 JAR 文件

方式二：SCP 命令
```bash
scp target/yu-picture-backend-0.0.1-SNAPSHOT.jar root@服务器IP:/www/wwwroot/yu-picture/
```

### 3.3 创建配置文件
在 `/www/wwwroot/yu-picture` 创建 `application-prod.yml`：

```yaml
server:
  port: 8123
  servlet:
    context-path: /api

spring:
  application:
    name: yu-picture-backend
  servlet:
    multipart:
      max-file-size: 10MB
      max-request-size: 100MB
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/yu-picture?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=Asia/Shanghai
    username: yupicture
    password: 你的数据库密码
  redis:
    database: 0
    host: localhost
    port: 6379
    password: ''
    timeout: 5000

mybatis-plus:
  configuration:
    map-underscore-to-camel-case: false
  global-config:
    db-config:
      logic-delete-field: isDelete
      logic-delete-value: 1
      logic-not-delete-value: 0

knife4j:
  enable: false
  openapi:
    title: 接口文档
    version: 1.0.0
    group:
      default:
        api-rule: package
        api-rule-resources:
          - com.yupi.yupicturebackend.controller

# 腾讯云 COS 配置
cos:
  client:
    host: https://你的bucket.cos.ap-shanghai.myqcloud.com
    secretId: 你的SecretId
    secretKey: 你的SecretKey
    region: ap-shanghai
    bucket: 你的bucket名称
```

---

## 第四步：Java 项目部署

### 4.1 添加 Java 项目
点击【网站】→【Java项目】→【添加Java项目】

填写配置：
```
项目类型：Spring Boot
项目目录：/www/wwwroot/yu-picture
项目名称：yu-picture-backend
项目端口：8123
项目JDK：/usr/java/jdk1.8.0_xxx/bin/java

启动命令：
/usr/java/jdk1.8.0_xxx/bin/java -jar /www/wwwroot/yu-picture/yu-picture-backend-0.0.1-SNAPSHOT.jar --spring.config.location=/www/wwwroot/yu-picture/application-prod.yml --spring.profiles.active=prod

开机启动：✅ 勾选
```

### 4.2 启动项目
点击【提交】后：
1. 在项目列表中找到项目
2. 点击【启动】
3. 查看【日志】确认启动成功

### 4.3 查看日志
```
点击项目右侧【日志】按钮

正常启动日志：
Started YuPictureBackendApplication in x.xxx seconds
Tomcat started on port(s): 8123
```

---

## 第五步：Nginx 反向代理

### 5.1 添加站点
点击【网站】→【PHP项目】→【添加站点】

填写信息：
```
域名：你的域名 或 服务器IP
根目录：/www/wwwroot/yu-picture
PHP版本：纯静态
```

### 5.2 配置反向代理
点击站点右侧【设置】→【反向代理】→【添加反向代理】

填写信息：
```
代理名称：yu-picture-api
目标URL：http://127.0.0.1:8123
发送域名：$host
```

### 5.3 配置文件示例
宝塔生成的 Nginx 配置：

```nginx
server {
    listen 80;
    server_name 你的域名;
    
    location / {
        proxy_pass http://127.0.0.1:8123;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        
        # 文件上传大小限制
        client_max_body_size 10M;
        
        # 超时设置
        proxy_connect_timeout 60s;
        proxy_send_timeout 60s;
        proxy_read_timeout 60s;
    }
}
```

---

## 第六步：安全组配置

### 6.1 阿里云安全组
登录阿里云控制台 → ECS → 安全组 → 配置规则

**入方向规则**：
| 端口 | 授权对象 | 说明 |
|------|---------|------|
| 22 | 你的IP | SSH |
| 80 | 0.0.0.0/0 | HTTP |
| 443 | 0.0.0.0/0 | HTTPS |
| 8888 | 你的IP | 宝塔面板（限制IP）|
| 8123 | 127.0.0.1 | 仅本地访问 |

**注意**：8123 端口不要对外开放，通过 Nginx 反向代理访问！

### 6.2 宝塔防火墙
点击【安全】→【放行端口】
- 确认 80、443 已放行
- 确认 8888 已放行（建议限制IP）

---

## 第七步：SSL 证书配置（HTTPS）

### 7.1 申请证书
方式一：宝塔 SSL
1. 点击站点【设置】→【SSL】
2. 选择【Let's Encrypt】
3. 勾选【文件验证】
4. 点击【申请】

方式二：阿里云 SSL
1. 阿里云控制台申请免费证书
2. 下载 Nginx 版本证书
3. 上传到宝塔

### 7.2 强制 HTTPS
点击【SSL】→ 开启【强制HTTPS】

---

## 第八步：部署验证

### 8.1 测试接口
```bash
# 测试健康检查
curl http://你的域名/api/health

# 预期返回
{"code":0,"data":"ok","message":""}
```

### 8.2 测试文件上传
1. 访问接口文档：`http://你的域名/api/doc.html`
2. 测试用户注册接口
3. 测试图片上传接口

### 8.3 查看运行状态
宝塔面板 → Java项目 → 查看：
- CPU 使用率
- 内存占用
- 运行日志

---

## 第九步：运维管理

### 9.1 项目重启
```bash
# 方式一：宝塔面板
网站 → Java项目 → 停止 → 启动

# 方式二：SSH 命令
bt 16  # 查看Java项目列表
bt 17  # 重启指定项目
```

### 9.2 日志查看
```bash
# 实时日志
tail -f /www/wwwroot/yu-picture/app.log

# 宝塔日志
/www/server/panel/logs/request/
```

### 9.3 备份策略
```bash
# 数据库备份
宝塔面板 → 数据库 → 备份

# 文件备份
宝塔面板 → 计划任务 → 添加任务
- 任务类型：备份目录
- 执行周期：每天 2:00
- 备份目录：/www/wwwroot/yu-picture
```

---

## 🆘 常见问题

### Q1: 项目启动失败，端口被占用
```bash
# 查找占用 8123 的进程
netstat -tlnp | grep 8123

# 杀掉进程
kill -9 PID

# 或在宝塔修改项目端口
```

### Q2: 数据库连接失败
- 检查 MySQL 是否启动
- 检查用户名密码
- 检查数据库访问权限

### Q3: 文件上传失败
- 检查 Nginx `client_max_body_size` 配置
- 检查 COS 配置
- 检查文件权限

### Q4: 接口 404
- 检查 Nginx 反向代理配置
- 检查项目上下文路径 `/api`
- 检查项目是否正常运行

### Q5: 内存不足
```bash
# 修改 JVM 参数
java -Xms512m -Xmx1024m -jar xxx.jar
```

---

## 📁 目录结构参考

```
/www/wwwroot/yu-picture/
├── yu-picture-backend-0.0.1-SNAPSHOT.jar  # 项目JAR包
├── application-prod.yml                   # 生产环境配置
├── app.log                                # 运行日志
└── backup/                                # 备份目录
```

---

## ✅ 部署完成检查清单

- [ ] 宝塔面板可正常访问
- [ ] MySQL、Redis、Java 已安装
- [ ] 数据库已创建并导入数据
- [ ] JAR 包已上传到服务器
- [ ] 配置文件已修改（数据库密码、COS密钥）
- [ ] Java 项目已启动且无报错
- [ ] Nginx 反向代理已配置
- [ ] 安全组端口已放行
- [ ] 接口测试通过
- [ ] SSL 证书已配置（可选）
