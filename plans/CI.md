# SimpleAuction — CI/CD 設計

> GitHub Actions ワークフロー、gradleキャッシュ、成果物管理

---

## ワークフロー一覧

| ワークフロー | トリガー | 処理内容 | 所要時間目安 |
|-------------|---------|---------|------------|
| `build.yml` | push / PR (main, develop) | ビルド + テスト + JAR作成 | 3-5分 |
| `release.yml` | タグ push (v*) | ビルド + GitHub ReleasesへJAR公開 | 3-5分 |

---

## build.yml — Push / PR 時

```yaml
# .github/workflows/build.yml
name: Build & Test

on:
  push:
    branches: [main, develop]
  pull_request:
    branches: [main]

permissions:
  contents: read

jobs:
  build:
    runs-on: ubuntu-latest
    strategy:
      matrix:
        java: [21]
        distribution: [temurin]

    steps:
      # ─── チェックアウト ───
      - name: Checkout repository
        uses: actions/checkout@v4

      # ─── Java セットアップ ───
      - name: Setup Java ${{ matrix.java }} (${{ matrix.distribution }})
        uses: actions/setup-java@v4
        with:
          java-version: ${{ matrix.java }}
          distribution: ${{ matrix.distribution }}
          cache: gradle  # Gradleキャッシュ自動設定

      # ─── Gradle Wrapper キャッシュ ───
      - name: Cache Gradle packages
        uses: actions/cache@v4
        with:
          path: |
            ~/.gradle/caches
            ~/.gradle/wrapper
          key: ${{ runner.os }}-gradle-${{ hashFiles('**/*.gradle*', '**/gradle-wrapper.properties', '**/libs.versions.toml') }}
          restore-keys: |
            ${{ runner.os }}-gradle-

      # ─── 権限付与 ───
      - name: Grant execute permission to gradlew
        run: chmod +x gradlew

      # ─── ビルド (コンパイルのみ) ───
      - name: Build with Gradle
        run: ./gradlew build --no-daemon --parallel

      # ─── テスト ───
      - name: Run tests
        run: ./gradlew test --no-daemon
        # テスト結果は build/reports/tests/test/ に出力される

      # ─── テストレポートのアップロード (失敗時のみ) ───
      - name: Upload test report (on failure)
        if: failure()
        uses: actions/upload-artifact@v4
        with:
          name: test-report-java-${{ matrix.java }}
          path: build/reports/tests/
          retention-days: 7

      # ─── ShadowJar 生成 ───
      - name: Build shadowJar
        run: ./gradlew shadowJar --no-daemon

      # ─── JAR をアーティファクトとして保存 ───
      - name: Upload JAR artifact
        uses: actions/upload-artifact@v4
        with:
          name: SimpleAuction-build-${{ github.sha }}
          path: build/libs/SimpleAuction-*.jar
          retention-days: 30  # 30日間保持
```

---

## release.yml — タグプッシュ時

```yaml
# .github/workflows/release.yml
name: Release

on:
  push:
    tags:
      - 'v*'  # v1.0.0, v2.3.1, など

permissions:
  contents: write  # Releases作成に必要

jobs:
  release:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Setup Java 21 (Temurin)
        uses: actions/setup-java@v4
        with:
          java-version: 21
          distribution: temurin
          cache: gradle

      - name: Grant execute permission to gradlew
        run: chmod +x gradlew

      - name: Build & Test
        run: ./gradlew build test shadowJar --no-daemon

      # ─── バージョン名をタグから抽出 (v1.0.0 → 1.0.0) ───
      - name: Extract version
        id: version
        run: echo "version=${GITHUB_REF_NAME#v}" >> $GITHUB_OUTPUT

      # ─── GitHub Release 作成 ───
      - name: Create Release
        uses: softprops/action-gh-release@v2
        with:
          name: SimpleAuction ${{ steps.version.outputs.version }}
          tag_name: ${{ github.ref_name }}
          body: |
            ## SimpleAuction ${{ steps.version.outputs.version }}

            ### 変更点
            - このリリースの変更点をここに書く

            ### ダウンロード
            - `SimpleAuction-${{ steps.version.outputs.version }}.jar` をダウンロードして
              `plugins/` フォルダに配置してください。
          files: |
            build/libs/SimpleAuction-*.jar
          draft: false
          prerelease: false
        env:
          GITHUB_TOKEN: ${{ secrets.GITHUB_TOKEN }}
```

---

## マトリクスビルド (将来拡張用)

PaperプラグインはJava 21+ が基本だが、必要なら複数バージョンでのテストも可能:

```yaml
strategy:
  matrix:
    java: [21, 22]          # LTS + 最新
    distribution: [temurin]
```

---

## キャッシュ戦略

| キャッシュ対象 | キー | 保存場所 |
|--------------|------|---------|
| Gradle パッケージ | `os-arch-gradle-{hash}` | `~/.gradle/caches/` |
| Gradle Wrapper | `os-arch-gradle-{hash}` | `~/.gradle/wrapper/` |
| Paperweight cache | `os-arch-paperweight-{hash}` | `~/.gradle/caches/paperweight/` (自動) |

PaperweightがダウンロードするPaperサーバーバイナリ (mojang-mapped) は
`~/.gradle/caches/paperweight/` にキャッシュされるため、2回目以降のビルドが高速化。

---

## .gitignore 補足

```gitignore
# Gradle
.gradle/
build/

# IDE
.idea/
*.iml
*.ipr
*.iws
.vscode/

# OS
.DS_Store
Thumbs.db

# Plugin runtime
run/

# Paperweight cache (ローカルビルド用キャッシュ、CIでは再生成)
# .gradle/caches/paperweight/ はCIのGradleキャッシュで管理
```

---

## CI高速化のポイント

1. **Gradleキャッシュ**: `actions/setup-java` の `cache: gradle` で自動化
2. **Paperweightキャッシュ**: Paperのmojang-mapped jarがキャッシュされるので初回のみ遅い
3. **`--no-daemon`**: CIではGradle Daemonを起動しない (プロセス管理のオーバーヘッド回避)
4. **`--parallel`**: マルチモジュールビルドを並列化 (単一モジュールでもtest実行が並列化される)
5. **アーティファクト保持期間**: デフォルト90日→30日に短縮 (ストレージ節約)
