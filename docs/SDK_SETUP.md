\# Dahua NetSDK Setup



\## 项目目标



本项目用于基于 Dahua NetSDK Java 接口实现：



1\. 设备登录

2\. 实时预览

3\. 云台控制

4\. 设备断线重连

5\. 资源释放



\## 本地运行前准备



1\. 安装 JDK。

2\. 安装 Maven。

3\. 从大华官方 SDK 包中复制 win64 运行库到 `libs/win64/`。

4\. 确认 `pom.xml` 中已配置 JNA 依赖。

5\. 配置本地设备连接信息。



\## 注意事项



真实设备 IP、用户名、密码不要提交到 GitHub。

建议使用配置模板文件，例如 `application.example.yml`。

