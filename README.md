# OAuth 应用管理插件

> 为 Halo 博客系统提供标准 OAuth 2.0 认证服务的插件

## 📝 插件简介

这是一个基于 Halo 平台开发的 **OAuth 2.0 认证服务提供商插件**，允许第三方应用通过标准的 OAuth 2.0 授权码流程（Authorization Code Flow）接入您的 Halo 站点，实现用户身份认证和授权。

## 📋 OAuth 2.0 核心规范

| 规范项          | 规范值                                       |
|--------------|-------------------------------------------|
| **认证方法**     | client_secret_basic                       |
| **授权类型**     | authorization_code                        |
| **授权地址**     | /login/oauth/authorize                             |
| **认证地址**     | /apis/api.oauthapp.kunkunyu.com/v1alpha1/oauth/-/token                              |
| **用户信息地址**   | /apis/api.oauthapp.kunkunyu.com/v1alpha1/user |
| **用户信息认证方法** | header                                    |
| **scopes**   | user_info                                      |
| **用户唯一属性**   | name                                      |