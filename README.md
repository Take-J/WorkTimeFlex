# WorkTimeFlex（フレックスタイム制対応 勤怠管理システム）

職業訓練の制作課題として開発した、フレックスタイム制および中抜け（1日複数回の出退勤）に対応した Web 勤怠管理システムです。

---

## 主な機能

### 1. 認証・アクセス制御
- メールアドレスとパスワード（BCrypt ハッシュ照合）によるログイン認証（`/login`, `/logout`）
- インターセプター（`LoginCheckInterceptor`）による未ログイン時のアクセス遮断（画面遷移は `/login` へリダイレクト、API は `401 Unauthorized` を返却）
- 有効ユーザー（`is_active = TRUE`）のみログイン許可

### 2. 打刻・リアルタイム状況確認（`/dashboard`）
- Fetch API を用いた非同期打刻（**出勤 / 休憩開始 / 休憩終了 / 退勤**）
- **中抜け（1日複数セッション）対応**：一度退勤した後でも同日内に再出勤が可能
- **リアルタイム表示ウィジェット**：
  - 当日の実労働時間（退勤済みセッション合計 ＋ 進行中セッション経過時間）を自動カウント
  - 休憩時間カウントへの表示切替に対応
  - 同じチームに所属するメンバーの現在ステータスをポップアップで表示

### 3. 勤怠履歴・月次集計・修正申請（`/history`）
- 対象月ごとの日次勤怠サマリー表示（複数セッションを1日単位で集約）
- 月間サマリー表示：
  - 所定労働時間（平日：月〜金 × 8時間ベース）
  - 総労働時間 / 月間残業時間 / 不足時間
- 勤怠修正申請の送信および自分の申請履歴・審査結果の確認
- 自分の月間勤怠データの CSV エクスポート（UTF-8 BOM 付き）

### 4. 勤怠管理・承認（`/attendance/manage`）
- ロールレベルに応じた勤怠データの閲覧・ユーザー絞り込み
- 管理者による勤怠データの手動追加・修正（備考記録対応）
- 従業員からの勤怠修正申請に対する承認・却下
  - 承認時は勤怠データへ自動反映し、同日・同ユーザーの他の申請中レコードを自動却下
  - ステータス条件付き更新（`status = 'PENDING'`）による二重処理防止
- 全体／個人別の月間勤怠 CSV エクスポート

### 5. ユーザー管理（`/users`）
- 登録ユーザー一覧の確認
- 新規ユーザー登録（ログインユーザー自身の権限レベル以下のロールのみ付与可能）
- ユーザーの無効化（自分自身の無効化は禁止）

---

## 権限ロール一覧

`roles` テーブルの `role_level` に応じて機能へのアクセスを制御しています。

| ロール名 | レベル | 画面・機能権限 |
| --- | :---: | --- |
| `STAFF`（一般社員） | 2 | 打刻、自分の勤怠履歴・CSV出力、修正申請 |
| `ACCOUNTING`（経理） | 5 | 上記 ＋ 全社勤怠の閲覧（※編集・承認・CSV出力は不可） |
| `SECTION_CHIEF`（係長・課長） | 6 | 勤怠管理画面での閲覧・修正・承認/却下・CSV出力 |
| `DIRECTOR`（部長・役員） | 8 | 上記 ＋ 全社勤怠閲覧・ユーザー管理 |
| `ADMIN`（システム管理者） | 10 | 全機能利用可能 |

---

## 使用技術

- **言語 / ランタイム**: Java 21
- **フレームワーク**: Spring Boot（Web MVC / Thymeleaf / Validation）
- **ORM / DB**: MyBatis 4.0.1 / MySQL 8
- **セキュリティ**: Spring Security Crypto（`BCryptPasswordEncoder`）
- **フロントエンド**: Thymeleaf / HTML / CSS / JavaScript（Fetch API）
- **ビルドツール / IDE**: Maven / Eclipse（Pleiades）

---

## 環境構築手順

### 1. データベースの作成と初期データ投入
MySQL で `work_time_flex` データベースを作成し、ルート直下の [work_time_flexDB.sql](work_time_flexDB.sql) をインポートしてください。

```sql
CREATE DATABASE IF NOT EXISTS work_time_flex
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;
```

```bash
mysql -u root -p work_time_flex < work_time_flexDB.sql
```

> **既存の DB を利用している場合**:  
> 1日複数回の出勤打刻に対応するため、`attendances` テーブルに `uk_user_work_date` 制約が残っている場合は以下を実行してください。
> ```sql
> ALTER TABLE attendances
>   DROP INDEX uk_user_work_date,
>   ADD INDEX idx_user_work_date (user_id, work_date);
> ```

### 2. アプリケーション設定の確認
環境に合わせて [src/main/resources/application.properties](src/main/resources/application.properties) の DB 接続情報を設定してください。

```properties
spring.datasource.url=jdbc:mysql://127.0.0.1:3306/work_time_flex?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Tokyo
spring.datasource.username=root
spring.datasource.password=
```

### 3. 起動とアクセス
Pleiades（Eclipse）から Spring Boot アプリケーションとして起動するか、Maven で実行してください。

```bash
./mvnw spring-boot:run
```

起動後、ブラウザで `http://localhost:8080/` にアクセスするとログイン画面へ遷移します。

---

## テスト用アカウント（初期データ）

初期データ（`work_time_flexDB.sql`）に含まれるユーザー例です。

| メールアドレス | 氏名 | ロール | チーム |
| --- | --- | --- | --- |
| `take@example.com` | たけさん | `ADMIN` (Lv.10) | 未所属 |
| `bucho@example.com` | 高橋 部長 | `DIRECTOR` (Lv.8) | 開発部 |
| `kacho@example.com` | 鈴木 課長 | `SECTION_CHIEF` (Lv.6) | 開発部 |
| `tanaka@example.com` | 田中 一般 | `STAFF` (Lv.2) | 開発部 |
| `ito@example.com` | 伊藤 一般 | `STAFF` (Lv.2) | 開発部 |

※ パスワード：password123

---

## 仕様上の前提と今後の拡張予定

本課題では業務フローの実装と検証に焦点を当て、以下を現時点の前提・今後の拡張課題としています。

- **日勤帯（同日内完結）を前提**: 日付をまたぐ夜勤・深夜残業の自動跨ぎ集計や翌日退勤フラグは今後の拡張対象です。
- **所定労働時間の算出**: 月〜金の平日日数 × 8時間で算出しています（国民の祝日・会社休日のマスタ判定は今後対応予定）。
- **コアタイム・月次確定機能**: `teams` テーブル（コアタイム設定）および `monthly_summaries` テーブルを活用したアラート・月次締め機能の実装。
- **セキュリティ・テストの強化**: Spring Security Web による CSRF トークン保護、Service 層の単体テスト追加。
