# SimpleAuction — コマンド・権限設計

> コマンド階層、権限ノード、Tab補完

---

## メインコマンド

```yaml
commands:
  ah:
    description: Open auction house
    aliases: [auction]
    usage: /ah [sell|view|mine|bids|cancel|reload]
```

---

## サブコマンド一覧

| コマンド | 引数 | 説明 | 権限 |
|----------|------|------|------|
| `/ah` | (なし) | メインGUIを開く | `simpleauction.use` |
| `/ah sell <price> [buyNow] [duration]` | price=開始価格, buyNow=即決価格(省略可), duration=期間(省略可) | 手持ちアイテムを即席出品 (GUI省略版) | `simpleauction.create` |
| `/ah view <id>` | id=オークションID | 指定オークションの詳細をGUI表示 | `simpleauction.use` |
| `/ah mine` | (なし) | 自分の出品一覧 (/ah my も可) | `simpleauction.use` |
| `/ah bids` | (なし) | 自分の入札一覧 | `simpleauction.use` |
| `/ah cancel <id>` | id=オークションID | 出品キャンセル | `simpleauction.use` |
| `/ah reload` | (なし) | コンフィグリロード + リカバリ再実行 | `simpleauction.reload` |

---

## AuctionCommand (コマンドルーター)

```java
@Singleton
public class AuctionCommand implements CommandExecutor {

    private final AuctionBrowserGUI.Factory browserFactory;
    private final MyAuctionsGUI.Factory myAuctionsFactory;
    private final MyBidsGUI.Factory myBidsFactory;
    private final CreateAuctionGUI.Factory createFactory;
    private final AuctionManager auctionManager;
    private final PluginConfig config;
    private final RecoveryManager recoveryManager;

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cプレイヤーのみ実行可能です");
            return true;
        }

        if (args.length == 0) {
            // /ah → メインGUI
            player.openInventory(browserFactory.create(player).getInventory());
            return true;
        }

        return switch (args[0].toLowerCase()) {
            case "sell" -> handleSell(player, args);
            case "view" -> handleView(player, args);
            case "mine", "my" -> handleMine(player);
            case "bids" -> handleBids(player);
            case "cancel" -> handleCancel(player, args);
            case "reload" -> handleReload(player);
            default -> {
                player.sendMessage("§c使用法: /ah [sell|view|mine|bids|cancel|reload]");
                yield true;
            }
        };
    }

    private boolean handleSell(Player player, String[] args) {
        if (!player.hasPermission("simpleauction.create")) {
            player.sendMessage("§c出品権限がありません");
            return true;
        }
        // 引数が足りなければCreateAuctionGUIを開く
        if (args.length < 2) {
            player.openInventory(createFactory.create(player).getInventory());
            return true;
        }
        // /ah sell <price> [buyNow] [duration] のパース→直接出品...省略
        return true;
    }

    private boolean handleReload(Player player) {
        if (!player.hasPermission("simpleauction.reload")) {
            player.sendMessage("§c権限がありません");
            return true;
        }
        config.reload();
        recoveryManager.recoverAll();  // pending_actions再試行
        player.sendMessage("§a設定をリロードしました");
        return true;
    }
}
```

---

## AuctionTabCompleter

```java
public class AuctionTabCompleter implements TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of(
        "sell", "view", "mine", "my", "bids", "cancel", "reload"
    );
    private static final List<String> DURATIONS = List.of(
        "1h", "6h", "12h", "24h", "3d", "7d"
    );

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd,
                                       String label, String[] args) {
        if (args.length <= 1) {
            return SUBCOMMANDS.stream()
                .filter(s -> s.startsWith(args[0].toLowerCase()))
                .toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("sell")) {
            return DURATIONS.stream()
                .filter(s -> s.startsWith(args[2].toLowerCase()))
                .toList();
        }
        return List.of();
    }
}
```

---

## 権限ノード一覧

| ノード | デフォルト | 説明 |
|--------|-----------|------|
| `simpleauction.use` | true | 基本コマンド使用権限 |
| `simpleauction.create` | true | 出品権限 |
| `simpleauction.reload` | op | コンフィグリロード |
| `simpleauction.bypass.limit` | op | 出品上限無視 |

```yaml
# plugin.yml
permissions:
  simpleauction.use:
    description: Allows basic auction commands
    default: true
  simpleauction.create:
    description: Allows creating auctions
    default: true
  simpleauction.reload:
    description: Allows reloading config
    default: op
  simpleauction.bypass.limit:
    description: Bypass max listings per player
    default: op
```
