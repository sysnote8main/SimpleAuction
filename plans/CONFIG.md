# SimpleAuction — 設定ファイル設計

> config.yml, messages.yml, PluginConfig, MessageConfig, ItemSerializer

---

## config.yml

```yaml
# SimpleAuction 設定ファイル

# ─── データベース設定 ───
database:
  # sqlite または mysql
  type: sqlite
  mysql:
    host: localhost
    port: 3306
    database: simpleauction
    user: root
    password: ""

# ─── オークション基本設定 ───
auction:
  # 1プレイヤーあたりの最大出品数
  max-listings-per-player: 10
  # デフォルトのオークション期間
  default-duration: 24h
  # 選択可能な期間 (CreateAuctionGUIで表示)
  durations:
    - 1h
    - 6h
    - 12h
    - 24h
    - 3d
    - 7d
  # 最低入札単位
  bid-step: 100
  # 自動延長時間 (終了間際に入札があった場合)
  extension-time: 5m
  # 自動延長判定閾値 (残り時間がこれ以下で延長)
  extension-threshold: 5m

# ─── 手数料設定 ───
fees:
  # 出品手数料 (固定額)
  listing-fee: 0
  # 出品手数料 (開始価格に対する%)
  listing-fee-percent: 0.0
  # 落札手数料 (落札額に対する%)
  commission: 0.05
  # 最低手数料額 (0 = 下限なし)
  minimum-commission: 0
  # 最高手数料額 (0 = 上限なし)
  maximum-commission: 0

# ─── GUI設定 ───
gui:
  # インベントリの行数
  rows: 6
  # 1ページあたりのアイテム表示数
  items-per-page: 36

# ─── 言語設定 ───
locale: ja_jp
```

---

## messages.yml

```yaml
prefix: "&7[&6SimpleAuction&7]&r "

commands:
  no-permission: "&cこのコマンドを使用する権限がありません。"
  player-only: "&cプレイヤーのみ実行可能です。"
  usage: "&c使用法: /ah [sell|view|mine|bids|cancel|reload]"
  auction-created: "&aオークションを出品しました！ ID: &f{id}"
  auction-not-found: "&cオークションが見つかりません。"
  auction-ended: "&cこのオークションは終了しています。"
  bid-placed: "&a入札しました！ &f{amount}"
  bid-error: "&c入札に失敗しました: {reason}"
  buy-now-success: "&a即決購入しました！"
  cancelled: "&aオークションをキャンセルしました。"
  no-self-bid: "&c自分の出品には入札できません。"
  limit-reached: "&c出品上限 ({limit}) に達しています。"
  reloaded: "&a設定をリロードしました。"
  cannot-cancel-with-bids: "&c入札があるためキャンセルできません。"

gui:
  title:
    browser: "&8✦ Auction House"
    detail: "&8Auction Detail"
    create: "&8Create Auction"
    my-auctions: "&8My Auctions"
    my-bids: "&8My Bids"
  button:
    buy-now: "&a&l即決購入 &7(right click)"
    bid: "&6&l入札"
    auto-bid: "&e&l自動入札設定"
    confirm: "&a&l確認"
    cancel: "&c&lキャンセル"
    previous-page: "&e◀ 前のページ"
    next-page: "&e次のページ ▶"
    close: "&c閉じる"
    my-auctions: "&6自分の出品"
    my-bids: "&6自分の入札"
    search: "&7&l🔍 検索"

item-lore:
  seller: "&7出品者: &f{name}"
  time-remaining: "&7残り時間: &e{time}"
  current-price: "&6★ &f{price}"
  buy-now-price: "&a即決: &6{price}"
  bid-count: "&7入札数: &f{count}"
  listing-id: "&8ID: {id}"
  separator: ""
  click-for-detail: "&7クリックで詳細"

recovery:
  pending-found: "&e未完了の経済処理が {count} 件見つかりました。処理を再試行します..."
  pending-completed: "&a{count} 件の経済処理を完了しました。"
```

---

## PluginConfig — Java実装

```java
@Singleton
public class PluginConfig {

    private final Plugin plugin;
    private FileConfiguration config;

    @Inject
    public PluginConfig(Plugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        plugin.reloadConfig();
        this.config = plugin.getConfig();
    }

    // ─── Database ───
    public String getDatabaseType() {
        return config.getString("database.type", "sqlite");
    }

    public MySQLConfig getMySQLConfig() {
        return new MySQLConfig(
            config.getString("database.mysql.host", "localhost"),
            config.getInt("database.mysql.port", 3306),
            config.getString("database.mysql.database", "simpleauction"),
            config.getString("database.mysql.user", "root"),
            config.getString("database.mysql.password", "")
        );
    }

    // ─── Auction ───
    public int getMaxListingsPerPlayer() {
        return config.getInt("auction.max-listings-per-player", 10);
    }

    public long getDefaultDuration() {
        return parseDuration(config.getString("auction.default-duration", "24h"));
    }

    public List<Long> getDurations() {
        return config.getStringList("auction.durations").stream()
            .map(this::parseDuration)
            .toList();
    }

    public double getBidStep() {
        return config.getDouble("auction.bid-step", 100);
    }

    public long getExtensionTime() {
        return parseDuration(config.getString("auction.extension-time", "5m"));
    }

    public long getExtensionThreshold() {
        return parseDuration(config.getString("auction.extension-threshold", "5m"));
    }

    // ─── Fees ───
    public double getListingFee() { return config.getDouble("fees.listing-fee", 0); }
    public double getListingFeePercent() { return config.getDouble("fees.listing-fee-percent", 0); }
    public double getCommission() { return config.getDouble("fees.commission", 0.05); }
    public double getMinimumCommission() { return config.getDouble("fees.minimum-commission", 0); }
    public double getMaximumCommission() { return config.getDouble("fees.maximum-commission", 0); }

    // ─── Duration Parser ───
    private long parseDuration(String str) {
        if (str.endsWith("d")) return Long.parseLong(str.replace("d", "")) * 86400000L;
        if (str.endsWith("h")) return Long.parseLong(str.replace("h", "")) * 3600000L;
        if (str.endsWith("m")) return Long.parseLong(str.replace("m", "")) * 60000L;
        if (str.endsWith("s")) return Long.parseLong(str.replace("s", "")) * 1000L;
        return Long.parseLong(str) * 1000L;
    }

    public record MySQLConfig(String host, int port, String database, String user, String password) {}
}
```

---

## ItemSerializer — ItemStack ↔ Base64

Paper 1.26+ で旧 `ItemStack.serialize()` が非推奨になったため、
リフレクションで新しい `asCompound()` API を優先する。

```java
public final class ItemSerializer {

    /** Paper 1.26+: ItemStack.asCompound() の有無でAPI分岐 */
    private static final boolean HAS_AS_COMPOUND = hasMethod("asCompound");

    public static String serialize(ItemStack item) {
        try {
            if (HAS_AS_COMPOUND) {
                // Paper 1.26+ new API
                var compound = item.asCompound();
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                DataOutputStream dos = new DataOutputStream(bos);
                compound.write(dos);
                dos.close();
                return Base64.getEncoder().encodeToString(bos.toByteArray());
            } else {
                // Fallback: Bukkit serialization
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                BukkitObjectOutputStream oos = new BukkitObjectOutputStream(bos);
                oos.writeObject(item);
                oos.close();
                return Base64.getEncoder().encodeToString(bos.toByteArray());
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to serialize ItemStack", e);
        }
    }

    @SuppressWarnings("deprecation")
    public static ItemStack deserialize(String data) {
        try {
            byte[] bytes = Base64.getDecoder().decode(data);
            if (HAS_AS_COMPOUND) {
                // Paper 1.26+ new API
                DataInputStream dis = new DataInputStream(new ByteArrayInputStream(bytes));
                var compound = org.bukkit.configuration.NBTConfiguration.deserializeNbt(dis);
                dis.close();
                return ItemStack.fromCompound(compound);
            } else {
                ByteArrayInputStream bis = new ByteArrayInputStream(bytes);
                BukkitObjectInputStream ois = new BukkitObjectInputStream(bis);
                return (ItemStack) ois.readObject();
            }
        } catch (IOException | ClassNotFoundException e) {
            throw new RuntimeException("Failed to deserialize ItemStack", e);
        }
    }

    private static boolean hasMethod(String name) {
        try {
            ItemStack.class.getMethod(name);
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }
}
```
