# コマンドと権限（v0.99.11）

ルートは `/motionrp`、短縮形は `/mrp` です。Minecraft標準の `/give` は変更しません。

| コマンド | 動作 | 権限・利用者 |
|---|---|---|
| `/motionrp`、`/motionrp gui` | 登録GUI（登録済み枠を右クリックで再生、左クリックで返却） | `motionrp.use`、プレイヤーのみ、初期値は全員 |
| `/motionrp view [on\|off]` | 演出表示切替・保存（省略で反転） | `motionrp.use`、プレイヤーのみ |
| `/motionrp accept [招待ID]` | 届いている二人用招待を承諾 | `motionrp.use`、プレイヤーのみ |
| `/motionrp laststop` | 最後の停止理由 | `motionrp.use`、プレイヤーのみ |
| `/motionrp reload` | 自分のリソースパックを再適用 | `motionrp.reload`、プレイヤーのみ、初期値OP |
| `/motionrp give controller [プレイヤー]` | 空の専用セットを配布 | `motionrp.give.controller`、初期値は全員 |
| `/motionrp give motion [プレイヤー]` | 入手可能な全種入り専用セットを配布 | `motionrp.give.motion`、OP／EmeraldREX91／コンソール・RCON限定 |
| `/motionrp status` | プラグイン・モデル・パック状態確認 | `motionrp.status`、初期値OP |
| `/motionrp configreload` | 設定再読込、再生中のモーションを停止 | `motionrp.configreload`、初期値OP |
| `/motionrp pack [status]` | パック状態確認 | `motionrp.pack`、初期値OP |
| `/motionrp pack publish` | 設定されたパック公開処理を予約 | `motionrp.pack`、初期値OP |

配布先省略時は自分です。コンソール・RCONでは配布先指定が必要です。他人への配布には、追加で `motionrp.give.others` とOP／EmeraldREX91／コンソール・RCONの条件が必要です。一般プレイヤーは自分用の空セットのみ取得できます。

`motionrp.admin`（初期値OP）は `motionrp.status`・`motionrp.configreload`・`motionrp.pack` の親権限です。配布の制限は解除しません。

`motionrp.use` はアイテム操作による登録・再生にも適用します。個別モーション配布（ID・個数指定）、`give all`、`fusion`・`broly`・`balse`・`emperor_penguin_2` の直接実行は廃止しました。二人用はアイテムから招待します。既存アイテム・登録内容は保持します。

他プラグインのリソースパック表示への影響を避けるため、`reload` は一般プレイヤーから実行できず、Tab候補にも表示しません。必要な担当者だけに `motionrp.reload` を許可できます。`motionrp.admin` や `motionrp.use` からは付与しません。

## LuckPerms

Bukkit標準の権限判定を使用するため、LuckPermsを追加するだけで設定できます。MotionRPからLuckPermsへの必須依存はありません。

```text
/lp group default permission set motionrp.give.controller true
/lp user <名前> permission set motionrp.use false
/lp group staff permission set motionrp.status true
/lp group admin permission set motionrp.admin true
/lp user EmeraldREX91 permission set motionrp.give.motion false
```

OP／EmeraldREX91の配布資格は固定です。他の非OPに `motionrp.give.motion true` や `motionrp.* true` を付けても全種セットは配布できません。配布資格を持つ人には、明示的な権限拒否を設定できます。EmeraldREX91は未設定なら全種セット・他人への配布を利用できますが、管理権限は自動付与しません。

アップグレード後はJARを差し替えて完全再起動してください。コマンド登録の変更は `/motionrp configreload` だけでは反映されません。

GUIで再生しても登録アイテムは消費しません。二人用の枠を右クリックすると近くの相手へ招待します。全種入り専用セットの内容を使う場合は、そのセットを手に持って `/motionrp gui` を実行してください。手に持たない場合は従来のプレイヤー保存の登録内容を開きます。

## ゴール・HRパフォーマンス（v0.97.0で復活）

すべてプレイヤー専用で、アイテム不要です。権限は `motionrp.performance`（初期値は全員）。LuckPermsで明示的に拒否されている場合はOPでも実行できません。

| コマンド | 内容 |
|---|---|
| `/goalperformance [ronaldo\|mbappe\|kneeslide\|kneeslide_fail\|kazu\|kane]` | 指定したゴールパフォーマンス。省略すると6種からランダム |
| `/hrperformance [yamakawa\|matsuda\|destasha]` | 指定したHRパフォーマンス。省略すると3種からランダム |
| `/goalperformance stop`・`/hrperformance stop` | 自分の再生を停止 |

Tab補完に対応します。従来の `/HRperformance` 表記と `siu`・`cr7`・`slide`・`knee_slide`・`dosukoi`・`atsuo` も利用可能です。

## ゴール系の速度と移動（v0.99.11）

ゴール系6種類は約1.5倍速で、いずれも助走から始まります。`/goalperformance kane`（`harry_kane`・`harrykane` も可）でケインのジャンプセレブレーションを再生できます。

ゴール系だけは再生中も方向キー・ジャンプが使えます。方向キーを入力すると自動助走から手動移動へ切り替わります。終了時に開始位置へ戻しません。HR系の速度と移動制限は従来どおりです。

v0.99.0では助走を約5歩/秒とし、接地中の足の移動量を自動助走の速度に合わせています。演出速度・コマンド・手動移動の操作は変更していません。

v0.99.1ではケインだけ、右膝を上げた空中姿勢・右肘の引き・拳の振り下ろしと着地のタイミングを修正しています。操作は変更していません。

v0.99.2ではケインだけ、助走の腕振り・踏み切りのため・拳の振り下ろしと全身のひねり・着地後の反動を強めています。操作は変更していません。

v0.99.11ではゴール系全般の自動助走を約6.2ブロック/秒へ上げ、前傾・腕振り・蹴り出しを強化しました。最初の3tickで加速し、方向キーを入力すると従来どおり手動移動へ切り替わります。

`/goalperformance kneeslide_fail`（`slide_fail`・`knee_slide_fail` も可）は膝スラの失敗版です。助走と滑り始めは通常版と同じで、滑り始めから約5tick後に膝が引っかかり、前へ大きく一回転した勢いのまま地面に倒れ込み、伸びた姿で終わります。権限は既存と同じ `motionrp.performance`（標準では全員）です。

`/goalperformance kneeslide_fail` は毎回、①一回転して派手に転倒、②一回転して着地、③回転せずにつまずいて転倒、の3種類から等確率で選びます。いずれも滑り始めから約5tick後に膝が引っかかります。Tab候補・ゴール系ランダムの選択枠は `kneeslide_fail` の1枠です。

得点の自動演出: システムチャットの `GOAL! 得点者: <プレイヤー名>` を本人が受信すると、ゴール系をランダム再生します。追加コマンドは不要です。権限 `motionrp.performance` を適用し、同じ得点者への40tick以内の重複通知はまとめます。通常のプレイヤーチャットとアクションバーは対象外です。

表示の自動ON: プロキシ上のサーバー名 `test` かつワールド名 `world` の参加・ワールド移動時に表示をONにして保存します。プロキシ名を取得できない場合だけ `visibility.server-name: test` を対象サーバーに設定します。手動OFFは次の参加・移動まで有効です。退出時の自動OFFはありません。

`/goalperformance auto [on|off]`: 得点時の自動再生を個人ごとに設定（省略で切替）。標準ON、設定を保存。権限 `motionrp.performance`。OFFでも手動再生は可能です。

`/motionrp pack sendall`: オンライン全員への必須リソースパック配布。権限 `motionrp.pack`（標準OP）、コンソール可。準備中は予約し、準備後送信。配布機能の有効化・パック公開が必要です。拒否・適用失敗時は切断します。
