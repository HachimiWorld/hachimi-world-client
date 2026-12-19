## Enhancements 改进

1. Added a "Behind the sound" creator strip woven into the Home page, surfacing creators alongside their representative tracks. 首页穿插新增「幕后神人」板块，展示创作者及其代表作。
2. Seamless CAPTCHA verification and auth polish across all platforms: form-inline verification on Web, Android, and iOS, automatic browser callback on Desktop, live loading states on auth buttons, localized auth error messages, and automatic next-step submission during registration once both the 6-digit code and verification are ready. 全平台无缝人机验证与登录注册体验优化：Web、Android 与 iOS 均支持表单内直接完成人机验证，桌面端验证通过后自动回跳继续；补齐登录/注册按钮提交中动画、认证错误提示本地化，以及注册输入 6 位验证码并通过人机验证后自动进入下一步。
3. Report real device models (e.g. phone model, Mac marketing name, browser + OS) on sign-in and token refresh across all five platforms, with rolling-upgrade fallback so existing sessions stay signed in. 五端登录与令牌续期改用真实设备型号（手机机型、Mac 营销型号、浏览器与系统等），并兼容滚动升级期间的旧令牌续期不掉线。
