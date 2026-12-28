# GitCove

给想在手机上顺手看 GitHub 的开发者：装上就能刷仓库、读代码、回议题，不用再在手机浏览器里缩着看网页。

<!-- 截图占位：如需展示，把主界面截图存为 screenshot.png 放仓库根目录，再取消下一行注释 -->
<!-- ![GitCove 探索页](screenshot.png) -->

## English

**Who it's for** — Developers, maintainers and students who want to keep up with GitHub on a phone instead of pinching and zooming the desktop site.

**Input → output** — Paste a personal access token once, and your repositories, stars, notifications and following feed show up as native Android lists. Search a repository, open it, and you can read its README, walk the file tree, switch branches, check commits and open issues right there. No token? Browsing trending and search still work, just at GitHub's lower anonymous rate.

**Install** — Download `app-debug.apk` (18.9 MB, Android 8.0+) from [Releases](https://github.com/caodax/GitCove/releases/latest) and tap to install. Or build it yourself:

```
git clone https://github.com/caodax/GitCove.git
cd GitCove
gradlew.bat assembleDebug
```

**Who it fits** — 1) Developers who read repos on the commute; 2) Maintainers who want issues and notifications within reach; 3) Students looking for a real API-backed Android sample to learn from.

## 中文说明

**给谁用** —— 想在手机上顺手看 GitHub 的开发者、维护者和学生。手机浏览器打开 GitHub 总要反复缩放、点进点出，GitCove 把这些做成了原生列表。

**输入 → 输出** —— 在「我的」里粘贴一次个人访问令牌，你的仓库、星标、通知和关注动态就以安卓原生列表呈现；搜索一个仓库点进去，能读 README、翻文件树、切分支、看提交、开议题。不填令牌也能浏览热门和搜索，只是额度只有每小时 60 次。

**安装** —— 从 [Releases](https://github.com/caodax/GitCove/releases/latest) 下载 `app-debug.apk`（18.9 MB，Android 8.0 及以上）装上即可；也可以自己编译：

```
git clone https://github.com/caodax/GitCove.git
cd GitCove
gradlew.bat assembleDebug
```

**适合这几类人** —— ① 通勤路上想刷仓库的开发者；② 需要随时看议题与通知的维护者；③ 想找一个真实调用 GitHub API 的安卓样例来学的学生。

**几句实话** —— 令牌经 Android Keystore 加密后只存在本机，退出登录或卸载即清除，不上传任何服务器。匿名访问每小时 60 次、超过 1 MB 的文件无法预览，这是 GitHub 的策略，不是应用故障。界面为简体中文，数据全部来自 GitHub 官方接口，没有演示数据。

**边界** —— GitCove 是个人学习作品，与 GitHub, Inc. 无隶属、赞助或合作关系。
