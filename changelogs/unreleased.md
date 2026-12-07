## Features 新功能

1. Publishing a derivative now lets you pick the original work from the origin library, or search and import it from MusicBrainz / VocaDB; linking an on-site derivative also fills in its original. 发布二创时可以从原曲库选择原作，或从 MusicBrainz / VocaDB 搜索并导入；关联站内二作时也会自动带入原作信息。
2. Searching an original's title or an artist's name now shows the matching origin works and artists above the song results. An exact match is shown first, with a button to play all its derivatives; open a card to see the original and the Hachimi songs derived from it. 搜索原曲名或原作者名字时，歌曲结果上方会显示原曲库中的原曲与原作者；名字完全一致的条目置顶，并可一键播放全部改编。点进去可以查看原曲与站内哈基米作品。
3. Contributors can review unverified origin works and artists in the Contributor Center: verify them, edit them, link a MusicBrainz / VocaDB entry, or merge duplicates. 贡献者可以在贡献者中心处理未确认的原曲与艺术家词条：确认、编辑、关联 MusicBrainz / VocaDB 条目，或合并重复词条。

## Enhancements 改进

1. The publish form is split into clear sections, with draft autosave, audio preview, and on-site search for the derivative song. 投稿页整理为分区表单，支持草稿自动保存、音频试听和站内二作搜索。
2. Clearing the publish form now asks for confirmation. 清空投稿表单前会先确认。
3. Song results in search are now a compact track list: the cover shows a play button under the pointer, and the song in the player is marked. 搜索的歌曲结果改为紧凑的曲目列表：悬停时封面显示播放图标，当前播放的歌曲会有标记。
4. In the full-screen player's info, an original that is in the origin library now opens its origin page. 全屏播放页信息中的原作若已收录于原曲库，点击即可进入对应的原曲页面。
5. Lists such as moments, follows, messages, notifications, recent plays and a user's page now fade between loading, empty and loaded, and their rows move into place as they're added or removed. Recent plays, the review list and the device list say so when they're empty. 动态、关注、消息、通知、最近播放、个人主页等列表在加载、空白与内容之间改为渐变切换，条目增删时也有过渡；最近播放、审核列表与设备列表为空时会给出提示。

## Fixes 修复

1. A saved draft is no longer overwritten by autosave before it is restored, and leaving an audio preview no longer records a play or stops the queue. 恢复草稿前不会被自动保存覆盖；退出试听后不再产生播放记录或停止队列。
2. A freshly posted comment or post could show an unformatted time when the server clock was slightly ahead of the device; timestamps within a minute of now read “Just now”. 服务器时钟略快于设备时，刚发布的评论或内容的时间可能显示异常；一分钟内的时间现在统一显示为“刚刚”。
3. Refreshing a list (moments, follows, recent plays, a user's works and playlists, reviews, the committee, devices) no longer flashes its empty state before the new items appear. 刷新动态、关注、最近播放、个人主页作品与歌单、审核、委员会与设备等列表时，不会再先闪一下空白提示。
