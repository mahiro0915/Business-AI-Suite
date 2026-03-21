# AI Doc Analyst

## アプリ概要
AI Doc Analyst は、PDF やテキストドキュメントを解析し、自然言語での質問に対して要約や回答を生成するツールです。ドキュメントの内容理解や情報検索にかかる時間を短縮し、ドキュメントを読む手間を大幅に減らします。

例: 「この契約書の第3条は何を規定しているか？」といった質問に、該当箇所を抽出して要約で応答します。

## 使用技術
- Java 17
- Spring Boot 4.0.3（pom.xml 規定）
- Thymeleaf（フロントエンド最小構成）
- Apache PDFBox（PDF パース）
- OpenAI Java クライアント（openai-java 4.0.0）
- CommonMark（Markdown パース）

## こだわったポイント
- AI のプロンプト設計（Prompt Engineering）: 質問の文脈を保持するためのテンプレート化、長文ドキュメントに対するチャンク分割とメタデータ付与による回答の精度向上。
- Spring Boot での API 設計: ファイルアップロード、解析ジョブの非同期処理、外部 API 呼び出し（OpenAI）に対する例外ハンドリングとタイムアウト設定。
- ドキュメント処理の堅牢性: PDF のレイアウト差異やエンコーディングに対する耐性を考慮したパーサー処理。

## 使い方（開発者向け簡易）
### 必要な環境変数
- `OPENAI_API_KEY` — OpenAI の API キー（必須）

Windows のコマンドプロンプトで一時的に設定する例:

```cmd
set OPENAI_API_KEY=sk-XXXXXXXXXXXX
```

永続的に設定する例:

```cmd
setx OPENAI_API_KEY "sk-XXXXXXXXXXXX"
```

### ビルド / 起動
プロジェクトルートで実行:

```cmd
cd /d C:\pleiades\2025-12\workspace\ai-doc-analyst
mvnw.cmd -DskipTests package
mvnw.cmd spring-boot:run
```

または生成された JAR を実行:

```cmd
java -jar target\ai-doc-analyst-0.0.1-SNAPSHOT.jar
```

### API の簡易テスト（curl）
ファイルアップロードや質問 API が用意されている場合の例:

```cmd
curl -X POST -F "file=@sample.pdf" -F "question=契約の有効期限を教えて" http://localhost:8080/ask
```

## 動作画面
- フロントエンドはシンプルなフォームでファイルアップロードと質問入力を行う UI です。実行すると解析結果（要約、該当テキスト、参照ページなど）を表示します。
- 実際の動作画面のスクリーンショットは別途 `docs/screenshots/` に配置します。画像はそちらを参照してください。

## 注意点
- API キーなどの機密情報はリポジトリにコミットしないでください。環境変数やシークレット管理サービスを利用してください。

---
