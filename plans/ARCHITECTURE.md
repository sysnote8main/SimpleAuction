# SimpleAuction — アーキテクチャ設計

> ロック戦略、トランザクション順序、クラッシュ安全性、起動時リカバリ

---

## 基本原則

| 原則 | 内容 |
|------|------|
| **DBが真実源 (Source of Truth)** | すべての状態はDBが正。メモリキャッシュはDBのコピーに過ぎない |
| **先にDB、後にEconomy** | DBトランザクションが成功してからVault操作。Vault操作はrollback不可なのでbest-effort |
| **悲観的ロック** | オークション単位のMutexで同時実行を完全排除 |
| **補償トランザクション** | Economy操作失敗時はpending_actionsで再試行可能に |
| **起動時リカバリ** | 未完了の経済処理をonEnable時に再実行 |
| **べき等性** | 同じ処理が2回実行されても安全 |

---

## 1. AuctionLockManager — オークション単位排他制御

```java
@Singleton
public class AuctionLockManager {
    private final ConcurrentHashMap<String, ReentrantLock> locks = new ConcurrentHashMap<>();

    /** ロック獲得 → 実行 → 解放 (void) */
    public void executeWithLock(String auctionId, Runnable action);

    /** ロック獲得 → 実行 → 解放 (戻り値あり) */
    public <T> T executeWithLock(String auctionId, Supplier<T> action);
}
```

### 使用ルール

```
【絶対ルール】
  クリティカルパスは ALL AuctionLockManager を通る
  ── 入札 (placeBid / setAutoBid)
  ── 即決 (buyNow)
  ── 完了 (completeAuction)
  ── キャンセル (cancelAuction)

【例外】
  ── createAuction: 新規リソース作成なのでロック不要
  ── 読み取り専用クエリ: ロック不要
```

### メモリリーク防止

```java
// ロック解放後、待機スレッドがいなければマップから削除
private void cleanupIfUncontended(String auctionId, ReentrantLock lock) {
    if (!lock.hasQueuedThreads()) {
        locks.remove(auctionId, lock);
    }
}
```

---

## 2. 統一処理順序 (DB → Economy)

```
① LockManager.executeWithLock(auctionId)
    │
② DB BEGIN TRANSACTION (JDBI useTransaction)
    ├─ ステータス再検証 (Verify-Before-Act)
    ├─ メインデータ更新 (auction UPDATE / bid INSERT)
    ├─ pending_actions INSERT (経済操作のジャーナル)
    ├─ mail_items INSERT (オフライン配送キュー)
    └─ DB COMMIT  ★ ここまでがatomicでrollback可能 ★
    │
③ Vault経済操作 (best-effort, 逐次実行)
    ├─ withdraw(newBidder, amount)       → 失敗: pending FAILED
    ├─ deposit(prevBidder, amount)       → 失敗: pending FAILED
    ├─ deposit(seller, payout)           → 失敗: pending FAILED
    └─ pending UPDATE (COMPLETED/FAILED)
    │
④ Lock解放
```

**なぜDB先なのか:**

- Vaultの操作 (withdraw/deposit) は**ロールバック不可**
- DB更新が先なら、クラッシュ後もDBの状態は正しい (operation log付き)
- Vault操作が失敗しても、pending_actionsが記録されているので起動時に再試行可能

**なぜ専有ロック (pessimistic) なのか:**

- オークションは1つのリソースに対する競合 (最終的に1人しか落札できない)
- 楽観的ロック (versionカラム + retry) でも可能だが、実装が複雑になる
- クリティカルパスの実行時間は短い (DB2-3クエリ + Vault1-2API呼び出し ≪ 1s)
- Paperのスレッドモデル (RegionScheduler) と相性が良い

---

## 3. 全クリティカルパス詳細

### 3.1 createAuction (ロック不要)

```
player.inventory → serialize item → DB (auction + pending_fee) COMMIT
    → economy.withdraw(fee) → player.inventory.removeItem
```

| ステップ | 操作 | クラッシュ時 |
|---------|------|-------------|
| ① | ItemStackシリアライズ (メモリ内) | 影響なし |
| ② | DBトランザクション: INSERT auction + INSERT pending_action(fee) | ROLLBACK → 影響なし |
| ③ | DB COMMIT | → pending_action(fee) がPENDINGで残る |
| ④ | Vault withdraw(fee) | 成功→COMPLETED, 失敗→FAILED(起動時再試行) |
| ⑤ | inventory.removeItem | 成功。失敗時もauctionはACTIVEなので自動完了で戻る |

### 3.2 placeBid (ロック必要)

```
Lock獲得 → DB (auction+bid+pending_refund+pending_withdraw+延長) COMMIT
    → Vault withdraw(new) → Vault deposit(prev) → 自動入札発動
```

### 3.3 buyNow (ロック必要)

```
Lock獲得 → DB (auction bid/status + pending x2 + mail) COMMIT
    → Vault withdraw(buyer) → Vault deposit(seller) → mail配送
```

### 3.4 completeAuction (ロック必要, べき等性保証)

```
Lock獲得 → status=ACTIVE確認(べき等) → DB (status=COMPLETED + pending + mail) COMMIT
    → Vault処理 → Lock解放
```

### 3.5 cancelAuction (ロック必要)

```
Lock獲得 → status=ACTIVE確認 → 入札なし確認 → DB (status=CANCELLED + mail) COMMIT → Lock解放
    (入札ありならキャンセル不可)
```

---

## 4. pending_actions — 経済操作ジャーナル

### 役割

Vault操作はロールバック不可のため、**「やるべき操作」をDBトランザクション内で先に記録**する。
これにより:

- クラッシュ後もpending_actionsを起動時リカバリで再実行できる
- 成功・失敗の追跡が可能
- 手動介入が必要なFAILEDを特定できる

### ActionType

| type | 意味 | 実行タイミング |
|------|------|--------------|
| `WITHDRAW` | プレイヤーから引き落とし | 入札時 / 即決時 / 手数料 |
| `DEPOSIT` | プレイヤーに入金 | 落札者送金 / 出品者支払い |
| `REFUND` | 前入札者に返金 | 新入札があったとき |

### 状態遷移

```
PENDING ──(成功)──→ COMPLETED
PENDING ──(失敗)──→ FAILED  (error_message に原因)
FAILED ──(手動or起動時再試行)──→ PENDING → COMPLETED
```

---

## 5. 起動時リカバリ (RecoveryManager)

### 実行順序 (onEnable内)

```java
RecoveryManager.recoverAll()
  ├─ Phase 1: recoverPendingActions()
  │   PENDING状態の全レコードを取得 → Vault操作を再実行
  │   成功→COMPLETED, 失敗→FAILED(ログ)
  │
  ├─ Phase 2: deliverPendingMails()
  │   オンラインプレイヤーの未配送mail_itemsを配送
  │
  └─ Phase 3: deliverReturnItems()
      オンラインプレイヤーの未配送return_itemsをアイテム化して付与

AuctionScheduler.catchUpExpired()
  └─ 期限切れACTIVEオークションを強制完了 (Lock内でべき等)
```

### Phase 1 詳細

```java
private void recoverPendingActions() {
    var pendings = pendingActionDao.findByStatus("PENDING");
    for (var action : pendings) {
        try {
            OfflinePlayer offline = Bukkit.getOfflinePlayer(action.getPlayerUuid());
            switch (action.getActionType()) {
                case WITHDRAW -> economy.withdraw(offline, action.getAmount());
                case DEPOSIT, REFUND -> economy.deposit(offline, action.getAmount());
            }
            pendingActionDao.updateStatus(action.getId(), "COMPLETED", null);
        } catch (Exception e) {
            pendingActionDao.updateStatus(action.getId(), "FAILED", e.getMessage());
        }
    }
}
```

### Phase 2 詳細

```java
private void deliverPendingMails() {
    for (Player player : Bukkit.getOnlinePlayers()) {
        var mails = mailItemDao.findUnclaimedByPlayer(player.getUniqueId());
        for (var mail : mails) {
            ItemStack item = ItemSerializer.deserialize(mail.getItemData());
            var leftover = player.getInventory().addItem(item);
            if (!leftover.isEmpty()) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftover.get(0));
            }
            mailItemDao.markClaimed(mail.getId());
        }
    }
}
```

---

## 6. クラッシュシナリオ保証表

| シナリオ | クラッシュ位置 | 起動後の挙動 | データ整合性 |
|----------|---------------|-------------|-------------|
| **出品** | DB insert後, economy前 | pending_action(fee) がPENDING → リカバリで引き落とし。アイテムは未削除だがauctionはACTIVE → 自動完了で戻る | ✅ 安全 |
| **出品** | economy後, item削除前 | 手数料引かれ済み。アイテム残存。auction ACTIVE → 自動完了で出品者に返金 | ✅ 安全 (手数料損の可能性は別途ログ監視) |
| **入札** | DB COMMIT後, withdraw前 | pending_action(WITHDRAW)がPENDING → リカバリで引き落とし。前入札者へのREFUNDもPENDING → 一緒に処理 | ✅ 安全 |
| **入札** | withdraw後, deposit前 | 新入札者は引落済み。前入札者へのREFUNDがPENDING → リカバリで返金 | ✅ 安全 |
| **即決** | DB COMMIT後, economy前 | WITHDRAW+DEPOSITがPENDING → リカバリで処理。mailも未配送 → リカバリで配送 | ✅ 安全 |
| **完了処理** | DB status=COMPLETED後, economy前 | pending_actionsがPENDING → リカバリで経済処理 + mail配送 | ✅ 安全 |
| **完了処理** | スケジューラ二重起動 | 2回目はstatus=COMPLETEDチェックでスキップ (Lock内で検証) | ✅ べき等 |
| **全般** | DBトランザクション中 | ROLLBACK → 変化なし | ✅ 安全 |

---

## 7. サーバー起動 → スケジューラ起動 全体シーケンス

```mermaid
sequenceDiagram
    participant P as Plugin
    participant DB as Database
    participant RM as RecoveryManager
    participant S as Scheduler

    P->>DB: initialize (HikariCP + Flyway)
    P->>RM: recoverAll()
    RM->>RM: Phase 1: pending_actions 再試行
    RM->>RM: Phase 2: mail_items 配送
    RM->>RM: Phase 3: return_items 配送
    P->>S: catchUpExpired()
    S->>DB: findExpiredActive(now, 100)
    loop Each expired auction
        S->>S: completeAuction() [Lock + べき等]
    end
    P->>S: start() [2秒周期で完了チェック]
```

---

## 8. 非同期処理パターン

```java
// GUIクリック → 非同期DBアクセス → メインスレッドで結果表示

// 1. 非同期スレッドでDBアクセス
Bukkit.getAsyncScheduler().runNow(plugin, task -> {
    try {
        bidManager.placeBid(player, auctionId, amount);
        // 2. 結果をメインスレッドで通知
        Bukkit.getGlobalRegionScheduler().run(plugin, t -> {
            player.sendMessage("§a入札しました！");
            player.openInventory(refreshedGUI.getInventory());
        });
    } catch (IllegalStateException e) {
        Bukkit.getGlobalRegionScheduler().run(plugin, t -> {
            player.sendMessage("§c" + e.getMessage());
        });
    }
});
```
