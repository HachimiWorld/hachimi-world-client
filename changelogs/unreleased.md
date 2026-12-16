## Enhancements 改进

1. Contributors can link an origin artist to a MusicBrainz or VocaDB artist, adding its external IDs, aliases and avatar. 贡献者可以将原曲库中的艺术家关联到 MusicBrainz 或 VocaDB 的艺术家，补上外部 ID、别名和头像。
2. Contributors can change an origin work's artists when editing it: add artists already on the site, remove them, or change their order. 贡献者编辑原曲时可以修改艺术家：添加站内已有的艺术家、移除或调整顺序。
3. Before linking an external entry, contributors see its details first: credits, release date, length, aliases and links to MusicBrainz or VocaDB, so versions with the same name can be told apart. 关联外部条目前会先显示条目详情：署名、发行日期、时长、别名，以及 MusicBrainz 或 VocaDB 的链接，便于区分同名的不同版本。
4. When the web app fails to load, it now explains why and offers a link to the lite web app. 网页端加载失败时显示原因，并提供轻量版入口。
5. You can now create playlists directly from the Me page. 现在可以在「我的」页面直接创建歌单。
6. You can now `@` mention other users in comments and moments: type `@` to pick from people you follow or search for anyone, tap highlighted mentions to open their profile, and view everyone who mentioned you under Mentions in Messages. 评论与动态现已支持 `@` 提及用户：输入 `@` 可从关注列表或搜索结果中快速选择，正文中的提及会高亮并可点击跳转主页，消息中心新增「@ 我的」频道。

## Fixes 修复

1. Fixed the web app freezing on startup in WeChat, QQ, and other WebView browsers without `navigator.mediaSession`, and guarded clipboard and `localStorage` access. 修复网页端在微信、QQ 等缺少 `navigator.mediaSession` 的内置浏览器中启动卡死的问题，并为剪贴板与 `localStorage` 访问加上兼容兜底。
