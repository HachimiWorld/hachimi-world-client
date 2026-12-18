## Enhancements 改进

1. Added a "Behind the sound" creator strip woven into the Home page, surfacing creators alongside their representative tracks. 首页穿插新增「幕后神人」板块，展示创作者及其代表作。
2. Streamlined sign-up and sign-in: removed the duplicate password confirmation field, added quick email domain chips (`@qq.com`, `@163.com`, `@gmail.com`, etc.), auto-submitted 6-digit verification codes (including pasting full notification text), pre-selected defaults on the profile step, and returned to your previous page after signing in. 简化注册与登录流程：移除重复的确认密码框，新增高频邮箱后缀快选、6 位验证码粘贴提取与自动提交、资料完善页默认预填，并在登录或注册完成后自动返回原页面。
3. Seamless CAPTCHA verification across all platforms: form-inline verification on Web, in-app verification on Android and iOS without leaving the app, and automatic browser callback on Desktop without clicking "Continue" manually. 全平台无缝人机验证：Web 端改为表单内直接完成验证，Android 与 iOS 改为端内弹窗验证，桌面端验证通过后自动回跳继续，无需再手动点击确认。
4. Added direct Sign in and Sign up actions on login-required pages and prompts. 在需登录页面与操作提示中补充直达登录与注册入口。
5. Device Management now displays actual phone, computer, and browser models instead of "Desktop Client", seamlessly migrating existing signed-in sessions on token refresh. 设备管理现已显示真实手机、电脑与浏览器型号（替代原先固定的“Desktop Client”），并在令牌续期时无感迁移既有登录会话。

## Fixes 修复

1. Fixed password length validation mismatch between client and server during registration and password reset, and avoided premature validation errors while typing. 修复注册与重置密码时客户端与服务端密码长度校验不一致的问题，并优化输入过程中的校验提示时机。
