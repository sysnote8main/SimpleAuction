package com.github.sysnote8main.simpleauction.auction;

import com.github.sysnote8main.simpleauction.config.PluginConfig;
import com.google.inject.Inject;
import com.google.inject.Singleton;

/**
 * 出品手数料、落札手数料の計算。
 */
@Singleton
public class AuctionFeeCalculator {

    private final PluginConfig config;

    @Inject
    public AuctionFeeCalculator(PluginConfig config) {
        this.config = config;
    }

    /**
     * 出品手数料を計算する (固定額 + 割合)。
     */
    public double calculateListingFee(double startPrice) {
        double fixed = config.getListingFee();
        double percent = startPrice * config.getListingFeePercent();
        return fixed + percent;
    }

    /**
     * 落札手数料 (運営手数料) を計算する。
     * 最低手数料・最高手数料の設定を反映する。
     */
    public double calculateCommission(double finalPrice) {
        double raw = finalPrice * config.getCommission();
        double min = config.getMinimumCommission();
        double max = config.getMaximumCommission();
        double result = Math.max(raw, min);
        if (max > 0) {
            result = Math.min(result, max);
        }
        return result;
    }
}
