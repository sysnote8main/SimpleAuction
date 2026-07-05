# SimpleAuction — GUI設計

> Hypixel Skyblock Auction House 風 UI、画面一覧、ItemBuilder、クリック処理

---

## 画面一覧

| 画面 | サイズ | 役割 |
|------|--------|------|
| `AuctionBrowserGUI` | 6行 (54) | メイン閲覧: カテゴリフィルター + ソート + ページネーション |
| `AuctionDetailGUI` | 6行 (54) | 個別Auction詳細: 入札・即決・自動入札 |
| `CreateAuctionGUI` | 6行 (54) | 出品作成: インベントリ選択 + 価格/期間設定 |
| `MyAuctionsGUI` | 6行 (54) | 自分の出品一覧 + キャンセル |
| `MyBidsGUI` | 6行 (54) | 自分が入札中の一覧 |

---

## Skyblock風レイアウト

```
AuctionBrowserGUI (54スロット)
┌───┬───┬───┬───┬───┬───┬───┬───┬───┐
│ 0 │ 1 │ 2 │ 3 │ 4 │ 5 │ 6 │ 7 │ 8 │  ← 装飾行 (MENU_BORDER)
├───┼───┼───┼───┼───┼───┼───┼───┼───┤
│ 9 │10 │11 │12 │13 │14 │15 │16 │17 │  ← 検索+カテゴリ+ソート
│ S │ALL│WPN│AMR│TL │MAT│...│SORT│ x │
├───┼───┼───┼───┼───┼───┼───┼───┼───┤
│18 │19 │20 │21 │22 │23 │24 │25 │26 │  ← アイテム一覧 (1/4)
├───┼───┼───┼───┼───┼───┼───┼───┼───┤
│27 │28 │29 │30 │31 │32 │33 │34 │35 │  ← アイテム一覧 (2/4)
├───┼───┼───┼───┼───┼───┼───┼───┼───┤
│36 │37 │38 │39 │40 │41 │42 │43 │44 │  ← アイテム一覧 (3/4)
├───┼───┼───┼───┼───┼───┼───┼───┼───┤
│45 │46 │47 │48 │49 │50 │51 │52 │53 │  ← ページネーション
│ ◀ │ x │MyA│ x │Pg1│ x │MyB│ ▶ │ CL│
└───┴───┴───┴───┴───┴───┴───┴───┴───┘
```

**凡例:**

- S=検索, ALL=全カテゴリ, WPN=武器, AMR=防具, TL=道具, MAT=素材, SORT=ソート切替
- MyA=自分の出品, MyB=自分の入札, Pg1=ページ表示, CL=閉じる
- x=装飾アイテム (クリック不可)
- ◀/▶=前/次のページ

---

## GUIクラス設計パターン

```java
// 全GUIはこの共通パターンに従う

public class AuctionBrowserGUI implements InventoryHolder {

    public interface Factory {
        AuctionBrowserGUI create(Player player);  // AssistedInject
    }

    private final Inventory inventory;
    private final Map<Integer, ClickHandler> clickActions = new HashMap<>();
    // ★ Service層への依存はコンストラクタインジェクション
    private final AuctionDao auctionDao;
    private final EconomyManager economy;
    private final AuctionDetailGUI.Factory detailFactory;

    private int page;
    private AuctionCategory currentCategory;
    private SortType currentSort;

    @AssistedInject
    public AuctionBrowserGUI(AuctionDao auctionDao, EconomyManager economy,
                             AuctionDetailGUI.Factory detailFactory,
                             @Assisted Player player) {
        this.inventory = Bukkit.createInventory(this, 54,
            Component.text("§8✦ Auction House"));
        refresh(player);
    }

    private void refresh(Player player) {
        inventory.clear();
        clickActions.clear();
        // 各スロットにアイテムをセット + クリックハンドラ登録
        buildSlots(player);
    }

    private void buildSlots(Player player) {
        // 行0: 装飾
        for (int i = 0; i < 9; i++)
            setSlot(i, ItemBuilder.menuBorder(), e -> e.setCancelled(true));

        // 行1: カテゴリ
        int slot = 10;
        for (var cat : AuctionCategory.displayOrder()) {
            boolean active = cat == currentCategory;
            setSlot(slot++, ItemBuilder.categoryItem(cat, active), e -> {
                this.currentCategory = cat;
                this.page = 0;
                refresh(player);
            });
        }

        // 行2-4: アイテム一覧 (DBから取得)
        // 行5: ページネーション
    }

    protected void setSlot(int slot, ItemStack item, ClickHandler handler) {
        inventory.setItem(slot, item);
        if (handler != null) clickActions.put(slot, handler);
    }

    @Override @NotNull
    public Inventory getInventory() { return inventory; }

    /** GUIListenerから呼ばれる */
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        ClickHandler handler = clickActions.get(slot);
        if (handler != null) handler.handle(event);
    }
}
```

---

## GUIListener — クリックイベント振り分け

```java
public class GUIListener implements Listener {

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof AuctionBrowserGUI h) h.handleClick(event);
        else if (holder instanceof AuctionDetailGUI h) h.handleClick(event);
        else if (holder instanceof CreateAuctionGUI h) h.handleClick(event);
        else if (holder instanceof MyAuctionsGUI h) h.handleClick(event);
        else if (holder instanceof MyBidsGUI h) h.handleClick(event);
    }
}
```

**非同期入札パターン (AuctionDetailGUI内):**

```java
private void handleBidButton(Player player, UUID auctionId, double amount) {
    // AsyncSchedulerでDBアクセス (ノンブロッキング)
    Bukkit.getAsyncScheduler().runNow(plugin, task -> {
        try {
            bidManager.placeBid(player, auctionId, amount);
            // 結果をメインスレッドで表示
            Bukkit.getGlobalRegionScheduler().run(plugin, t -> {
                player.sendMessage("§a入札しました！");
                player.closeInventory();
            });
        } catch (IllegalStateException e) {
            Bukkit.getGlobalRegionScheduler().run(plugin, t -> {
                player.sendMessage("§c" + e.getMessage());
            });
        }
    });
}
```

---

## ItemBuilder — GUIアイテム生成

```java
public final class ItemBuilder {

    /** 装飾用 (クリック無効) */
    public static ItemStack menuBorder()
    public static ItemStack menuBackground()

    /** カテゴリ */
    public static ItemStack categoryItem(AuctionCategory category, boolean active)
    //    ALL=HOPPER, WEAPON=DIAMOND_SWORD, ARMOR=DIAMOND_CHESTPLATE,
    //    TOOL=DIAMOND_PICKAXE, MATERIAL=OAK_LOG, FOOD=COOKED_BEEF,
    //    POTION=POTION, ENCHANTMENT=ENCHANTED_BOOK, BLOCK=GRASS_BLOCK,
    //    SPAWN_EGG=EGG, OTHER=BARRIER
    //    active時は §a§l● + カテゴリ名

    /** 検索 */
    public static ItemStack searchItem()
    //    COMPASS + "§7§l🔍 検索"

    /** ソート切替 */
    public static ItemStack sortItem(SortType current)
    //    currentに応じて表示/アイコンを変える

    /** オークション一覧の各行 */
    public static ItemStack auctionListingItem(Auction auction, EconomyManager economy)
    //    実際にはItemSerializerでデシリアライズして表示
    //    Lore: 価格, 出品者, 残り時間, 即決価格, ID

    /** ページネーション */
    public static ItemStack previousPageButton(boolean enabled)
    public static ItemStack nextPageButton(boolean enabled)
    public static ItemStack pageIndicator(int current, int total)

    /** ナビゲーション */
    public static ItemStack myAuctionsItem()
    public static ItemStack myBidsItem()
    public static ItemStack closeItem()

    /** 即決ボタン (AuctionDetailGUI) */
    public static ItemStack buyNowButton(double price)
    public static ItemStack bidButton()
    public static ItemStack autoBidButton()

    private static ItemStack item(Material material, String name, String... lore)
}
```

---

## CreateAuctionGUI の流れ

```
1. プレイヤーのインベントリを複製表示 (ダミーインベントリ)
2. プレイヤーがアイテムをクリック → 選択状態に
3. 価格入力 → AnvilGUI (TextInput) またはスロット選択
4. 期間選択 (1h/6h/12h/24h/3d/7d)
5. 確認画面 → AuctionManager.createAuction()
```

Paper 1.26+ では `io.papermc.paper.text.PaperComponents` と `InventoryView` のテキスト入力機能が使える。
または、チャットでの金額入力を `PlayerChatEvent` で受け付ける方式も選択肢。
