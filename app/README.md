# body_make の Android アプリ

公開ページ(リポジトリ直下の index.html)をそのまま同梱した Capacitor のアプリです。パッケージ名は com.gitwallaby.bodymake。

- 作り方: GitHub の Actions「APKを作る」。main に index.html か app/ の変更が入ると自動で動き、手動でも実行できます。鍵が登録されていれば、できた APK は Releases に付きます。
- 署名: GitHub の Secrets の BM_KEYSTORE_B64 と BM_KEYSTORE_PASSWORD(別名 bodymake)。無ければ仮の鍵で試作し、実行の画面にだけ置きます。鍵やパスワードはこのリポジトリに置きません。いつもの鍵の指紋と違う APK ができたら、途中で止めて Releases に付けません(固定の鍵はビルド 7 から。それより前のアプリには上書きできず『パッケージが競合』になる)。
- www/ はビルドのときに作ります(置かない)。
- アプリだけで動くもの: 通知(@capacitor/local-notifications。予約は全部ページの部品 Notifier が扱う)、バックアップの保存(スマホの Documents/body_make。部品 FileOut)と書き出しの共有(@capacitor/filesystem と share)、Google の許可(BmAuthPlugin)、Garmin の個人用キーの置き場(BmKeyPlugin。スマホの自動の控えに入らない場所)と Garmin への通信(CapacitorHttp)、ホーム画面のウィジェット『ブレスワーク』(BreathWidget)とアイコン長押しの近道(どちらも BmOpenPlugin がページに画面の名前を渡す)、アプリを開かない食事記録(入力欄つきの通知=KcalNote と KcalReceiver、ウィジェット『食事記録』=FoodWidget と、食品・成分・数値・単位の小さな窓 KcalActivity(候補は KcalWords))、計画のリマインドの通知(TrainNote と TrainReceiver。4つのボタンの形は res/layout/note_plan.xml)。アプリを開かずに入れたものは QuickKcal にためて、BmQuickPlugin がページの部品 QuickLog に渡す、ほかのアプリからブレスワークの画面を直接開く住所 bodymake://breath(変えない)、画面を消していても休憩の終わりとタイマーの切り替わりを知らせる通知。
- Google(ドライブ同期・カレンダー)を使うには、Google Cloud で Drive と Calendar の API をオンにし、OAuth クライアント(Android。パッケージ名と署名の SHA-1)を登録します。
