<div align="center">

# 又一笔 (YiYouBi)

**一款极简主义的个人记账应用，支持 Android 原生 + Web 端 + 后端 API**

![Platform](https://img.shields.io/badge/Platform-Android%20%7C%20Web-blue)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0+-7F52FF?logo=kotlin)
![React](https://img.shields.io/badge/React-19-61DAFB?logo=react)
![License](https://img.shields.io/badge/License-MIT-green)
![Stars](https://img.shields.io/github/stars/yuanke110/yiyoubi?style=social)

[English](#english) | 中文

</div>

---

## 简介

又一笔是一款全平台记账应用，帮助你轻松管理个人财务。支持 AI 智能记账、小票 OCR 识别、预算管理、智能规则等丰富功能，让记账变得简单高效。

## 功能特性

### 核心功能
- **快速记账** — 数字键盘 + 分类网格 + 快捷金额，3 秒完成一笔记录
- **交易管理** — 搜索、筛选、日期分组，轻松找到任何一笔账
- **多账户支持** — 现金、银行卡、电子钱包等多账户管理
- **预算管理** — 月/周/年周期预算，进度条可视化，超支自动警告
- **报表分析** — 柱状图、饼图、日历视图，多维度财务分析

### 智能功能
- **AI 智能记账** — 文本/语音输入，自然语言自动解析金额、分类、备注
- **小票 OCR** — 拍照/选图 → 自适应二值化 → Tesseract OCR → AI 语义解析，零手动输入
- **智能规则** — 自定义条件/动作规则，自动化记账流程
- **储蓄规则** — 每周/每月自动存入，培养储蓄习惯
- **历史学习** — AI 根据你的纠正记录不断优化识别准确率

### 体验优化
- 首页余额卡片，眼睛图标一键隐藏金额
- 交易详情一键编辑
- Material 3 设计语言，支持动态取色

## 技术栈

| 模块 | 技术 |
|------|------|
| **Android** | Kotlin + Jetpack Compose + Room (KSP) + Navigation Compose |
| **Web** | React 19 + TypeScript + Tailwind CSS 4 + Zustand + Dexie (IndexedDB) |
| **Server** | Node.js + Express 5 + TypeScript + SQLite (sql.js) + JWT |
| **OCR** | Tesseract OCR + 自适应二值化预处理 |
| **AI** | 关键词解析 + 置信度评估 + 历史纠正学习 |

## 项目结构

```
又一笔/
├── android/          # Android 原生应用
│   ├── app/src/      # Kotlin 源码 (39 个文件)
│   ├── docs/         # 项目文档
│   └── scripts/      # 构建脚本
├── web/              # Web 前端 (React)
│   └── src/          # TypeScript + React 源码
├── server/           # 后端 API
│   └── src/          # Express + TypeScript 源码
└── README.md
```

## 快速开始

### Android

```bash
cd android
# 下载语音识别模型（首次构建需要）
./scripts/download-vosk-model.bat
# 用 Android Studio 打开项目，或命令行构建：
./gradlew assembleDebug
# APK 输出: app/build/outputs/apk/debug/app-debug.apk
```

要求：Android SDK 35，JDK 17

### Web

```bash
cd web
npm install
npm run dev
```

访问 `http://localhost:5173`

### Server

```bash
cd server
npm install
npm run dev
```

API 运行在 `http://localhost:3000`

## 权限说明

| 权限 | 用途 |
|------|------|
| `CAMERA` | 小票拍照 OCR 识别 |
| `READ_MEDIA_IMAGES` | 从相册选择小票图片 |
| `RECORD_AUDIO` | 语音输入记账 |

## 应用截图

> 欢迎补充截图到 `docs/screenshots/` 目录

| 首页 | 记账 | 报表 | 预算 |
|:----:|:----:|:----:|:----:|
| ![首页](docs/screenshots/home.png) | ![记账](docs/screenshots/record.png) | ![报表](docs/screenshots/reports.png) | ![预算](docs/screenshots/budget.png) |

## 开发路线

- [ ] Release 签名 APK
- [ ] 单元测试 / UI 测试
- [ ] 数据备份与导出
- [ ] 桌面小部件
- [ ] 多币种支持
- [ ] 暗色主题完善

## 许可证

本项目基于 [MIT License](LICENSE) 开源。

---

<div id="english">

## English

### Introduction

**YiYouBi** (又一笔) is a minimalist personal finance app with Android native, Web, and backend API support.

### Key Features

- **Quick Recording** — Number pad + category grid + quick amounts, log an entry in 3 seconds
- **AI Smart Bookkeeping** — Text/voice input with natural language parsing for amount, category, and notes
- **Receipt OCR** — Photo → adaptive binarization → Tesseract OCR → AI semantic parsing, zero manual input
- **Budget Management** — Weekly/monthly/yearly budgets with progress bars and overspending alerts
- **Smart Rules** — Custom condition/action rules for automated bookkeeping
- **Reports & Analytics** — Bar charts, pie charts, calendar views with multi-period switching
- **Savings Rules** — Automatic weekly/monthly deposits to build saving habits

### Tech Stack

| Module | Technologies |
|--------|-------------|
| **Android** | Kotlin + Jetpack Compose + Room (KSP) + Navigation Compose |
| **Web** | React 19 + TypeScript + Tailwind CSS 4 + Zustand + Dexie (IndexedDB) |
| **Server** | Node.js + Express 5 + TypeScript + SQLite (sql.js) + JWT |
| **OCR** | Tesseract OCR with adaptive binarization preprocessing |

### Quick Start

```bash
# Android (first time: download vosk model)
cd android && ./scripts/download-vosk-model.bat && ./gradlew assembleDebug

# Web
cd web && npm install && npm run dev

# Server
cd server && npm install && npm run dev
```

### License

[MIT License](LICENSE)

</div>
