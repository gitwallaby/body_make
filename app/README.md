# body_make の Android アプリ

公開ページ(リポジトリ直下の index.html)をそのまま同梱した Capacitor のアプリです。パッケージ名は com.gitwallaby.bodymake。

- 作り方: GitHub の Actions「APKを作る」。main に index.html か app/ の変更が入ると自動で動き、手動でも実行できます。鍵が登録されていれば、できた APK は Releases に付きます。
- 署名: GitHub の Secrets の BM_KEYSTORE_B64 と BM_KEYSTORE_PASSWORD(別名 bodymake)。無ければ仮の鍵で試作し、実行の画面にだけ置きます。鍵やパスワードはこのリポジトリに置きません。
- www/ はビルドのときに作ります(置かない)。
- アプリだけで動くもの: 通知(@capacitor/local-notifications)、書き出しの共有(@capacitor/filesystem と share)、Google の許可(BmAuthPlugin)、ホーム画面のウィジェット『呼吸を始める』(BreathWidget)とアイコン長押しの近道(どちらも BmOpenPlugin がページに画面の名前を渡す)、画面を消していても休憩の終わりを知らせる通知。
- Google(ドライブ同期・カレンダー)を使うには、Google Cloud で Drive と Calendar の API をオンにし、OAuth クライアント(Android。パッケージ名と署名の SHA-1)を登録します。
