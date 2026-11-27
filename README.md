# Mitama's Config Lib

一个给 Minecraft 模组复用的配置界面库，提供配置界面的一些常用控件。

分支说明：`main` 对应 1.21.1（Java 21），`26.1.x` 对应 26.1.2（Java 25）。

## 特性

- 标签页 + 全局搜索 + 平滑滚动列表。
- 布尔、数字、整数滑条、模式切换、文本、颜色、按钮等常用条目。
- 按键绑定、可折叠分组、列表增删项。
- 自定义提示框与描边按钮。
- 未保存更改检测与确认对话框。

## 构建

Fabric：

```bash
./gradlew build
```

NeoForge（使用根目录的 Gradle Wrapper）：

```bash
./gradlew -p neoforge build
```

<br />
